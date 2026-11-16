import SwiftUI

/// 지도 만들기 탭: 도구를 골라 칸을 탭(또는 끌기)해서 마을을 그리고 저장한다.
/// 칸을 바꿀 때마다 서버(POST /api/maps/check)가 DFS 로 "갈 수 없는 집"을 찾아 주고, 그 집은 빨간 테두리로 보인다.
struct MapEditorView: View {
    @Environment(MapStore.self) private var store
    /// 저장한 지도를 경로 탐색 탭에서 열기
    var onOpenInRoute: (Int) -> Void

    @State private var name = "우리 동네"
    @State private var cells: [[Character]] = MapEditorView.starter(rows: 7, cols: 9)
    @State private var tool: EditorTool = .house

    @State private var check: MapCheck?
    @State private var checkError: APIError?
    @State private var isSaving = false
    @State private var saveError: APIError?
    @State private var savedMap: GridMap?

    private var rows: Int { cells.count }
    private var cols: Int { cells.first?.count ?? 0 }
    private var gridStrings: [String] { cells.map { String($0) } }
    private var trimmedName: String { name.trimmingCharacters(in: .whitespaces) }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    nameAndSize
                    toolPicker
                    EditorGridView(cells: cells,
                                   unreachable: Set(check?.unreachableHouses ?? []),
                                   paint: paint)
                    checkLine
                    saveSection
                }
                .padding()
            }
            .navigationTitle("✏️ 지도 만들기")
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    Button("처음부터") { reset() }
                }
            }
            // 칸이 바뀔 때마다 검사. 연달아 칠하면 앞의 요청은 취소되고 마지막 것만 보낸다.
            .task(id: gridStrings) { await runCheck() }
            .onChange(of: gridStrings) { savedMap = nil; saveError = nil }
            .onChange(of: name) { savedMap = nil; saveError = nil }
        }
    }

    // MARK: - 화면 조각

    private var nameAndSize: some View {
        VStack(alignment: .leading, spacing: 8) {
            TextField("지도 이름 (1~20자)", text: $name)
                .textFieldStyle(.roundedBorder)
            HStack {
                Stepper("행 \(rows)", value: Binding(get: { rows }, set: { resize(rows: $0, cols: cols) }), in: 1...15)
                Stepper("열 \(cols)", value: Binding(get: { cols }, set: { resize(rows: rows, cols: $0) }), in: 1...15)
            }
            .font(.subheadline.monospacedDigit())
        }
    }

    private var toolPicker: some View {
        VStack(alignment: .leading, spacing: 6) {
            Picker("도구", selection: $tool) {
                ForEach(EditorTool.allCases) { tool in
                    Text(tool.emoji).tag(tool)
                }
            }
            .pickerStyle(.segmented)
            Text("\(tool.emoji) \(tool.help)")
                .font(.caption)
                .foregroundStyle(.secondary)
        }
    }

    /// 집 수 · 눈길 칸 수 + 문제 (형식 문제 / 갈 수 없는 집) 또는 "저장할 수 있어요"
    private var checkLine: some View {
        VStack(alignment: .leading, spacing: 6) {
            if let check {
                Text("집 \(check.houseCount)채 · 눈길 \(check.snowCount)칸")
                    .font(.subheadline.monospacedDigit())
                if let problem = check.problem {
                    Label(problem, systemImage: "exclamationmark.triangle.fill")
                        .foregroundStyle(.red)
                } else if !check.unreachableHouses.isEmpty {
                    Label("갈 수 없는 집: \(check.unreachableHouses.map(String.init).joined(separator: ", "))번 (빨간 테두리)",
                          systemImage: "nosign")
                        .foregroundStyle(.red)
                } else {
                    Label("모든 집에 갈 수 있어요", systemImage: "checkmark.circle.fill")
                        .foregroundStyle(.green)
                }
            } else if let checkError {
                Label(checkError.message, systemImage: "wifi.exclamationmark")
                    .foregroundStyle(.red)
            } else {
                ProgressView("검사 중…")
            }
        }
        .font(.subheadline.bold())
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 12).fill(isReady ? Color.green.opacity(0.1) : Color.red.opacity(0.08)))
    }

    @ViewBuilder
    private var saveSection: some View {
        if let savedMap {
            VStack(alignment: .leading, spacing: 10) {
                Label("'\(savedMap.name)' 저장했어요", systemImage: "checkmark.seal.fill")
                    .font(.headline)
                    .foregroundStyle(.green)
                Button {
                    onOpenInRoute(savedMap.id)
                } label: {
                    Text("🛷 경로 탐색에서 보기")
                        .font(.headline)
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .tint(.red)
                .controlSize(.large)
            }
        } else {
            VStack(alignment: .leading, spacing: 8) {
                Button {
                    Task { await save() }
                } label: {
                    HStack(spacing: 8) {
                        if isSaving {
                            ProgressView()
                        }
                        Text(saveLabel)
                    }
                    .font(.headline)
                    .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .tint(.red)
                .controlSize(.large)
                .disabled(!isReady || isSaving)
                if let saveError {
                    ErrorCardView(error: saveError)
                }
            }
        }
    }

    // MARK: - 상태

    /// 저장 버튼을 켜도 되는지: 이름이 있고, 서버 검사를 통과했다
    private var isReady: Bool {
        !trimmedName.isEmpty && trimmedName.count <= 20 && check?.valid == true
    }

    private var saveLabel: String {
        if isSaving { return "저장 중…" }
        if trimmedName.isEmpty { return "이름을 입력해 주세요" }
        if trimmedName.count > 20 { return "이름은 20자 이하로" }
        return check?.valid == true ? "💾 저장" : "저장 (문제를 고치면 켜져요)"
    }

    // MARK: - 동작

    /// 칸 하나를 지금 도구로 바꾼다. 출발점은 하나만: 새로 찍으면 이전 출발점은 도로가 된다.
    private func paint(row: Int, col: Int) {
        let symbol = tool.symbol
        guard cells[row][col] != symbol else { return }
        if symbol == "S" {
            for r in cells.indices {
                for c in cells[r].indices where cells[r][c] == "S" {
                    cells[r][c] = "."
                }
            }
        }
        cells[row][col] = symbol
    }

    /// 크기를 바꾸면 겹치는 칸은 그대로 두고, 늘어난 칸은 도로, 줄어든 칸은 잘라낸다.
    private func resize(rows newRows: Int, cols newCols: Int) {
        cells = (0..<newRows).map { r in
            (0..<newCols).map { c in
                r < rows && c < cols ? cells[r][c] : "."
            }
        }
    }

    private func reset() {
        name = "우리 동네"
        cells = Self.starter(rows: 7, cols: 9)
        tool = .house
    }

    private func runCheck() async {
        try? await Task.sleep(for: .milliseconds(250)) // 연달아 칠하는 동안은 기다린다
        guard !Task.isCancelled else { return }
        let grid = gridStrings
        do {
            let result = try await APIClient.shared.checkMap(grid: grid)
            guard !Task.isCancelled, grid == gridStrings else { return }
            check = result
            checkError = nil
        } catch {
            guard !Task.isCancelled else { return }
            check = nil
            checkError = error as? APIError
                ?? APIError(code: "UNKNOWN", message: error.localizedDescription)
        }
    }

    private func save() async {
        isSaving = true
        defer { isSaving = false }
        do {
            let map = try await APIClient.shared.createMap(name: trimmedName, grid: gridStrings)
            await store.load() // 두 탭의 지도 목록에 바로 나타나게
            withAnimation { savedMap = map }
        } catch {
            saveError = error as? APIError
                ?? APIError(code: "UNKNOWN", message: error.localizedDescription)
        }
    }

    /// 처음 화면: 왼쪽 위 출발점, 오른쪽 아래 집 하나 (이 상태로도 저장할 수 있다)
    static func starter(rows: Int, cols: Int) -> [[Character]] {
        var cells = Array(repeating: Array(repeating: Character("."), count: cols), count: rows)
        cells[0][0] = "S"
        cells[rows - 1][cols - 1] = "H"
        return cells
    }
}

/// 그리기 도구
enum EditorTool: String, CaseIterable, Identifiable {
    case house, start, building, snow, road

    var id: String { rawValue }

    var symbol: Character {
        switch self {
        case .house: "H"
        case .start: "S"
        case .building: "#"
        case .snow: "*"
        case .road: "."
        }
    }

    var emoji: String {
        switch self {
        case .house: "🏠"
        case .start: "🎅"
        case .building: "🌲"
        case .snow: "❄️"
        case .road: "⬜"
        }
    }

    var help: String {
        switch self {
        case .house: "집 · 1~19채"
        case .start: "출발점 · 하나만 (새로 찍으면 옮겨져요)"
        case .building: "건물 · 지나갈 수 없어요"
        case .snow: "눈길 · 지나갈 수 있지만 1칸 비용 3"
        case .road: "도로 · 지우개"
        }
    }
}

/// 편집용 격자: 손가락으로 탭하거나 끌면 지나간 칸마다 paint 가 불린다.
private struct EditorGridView: View {
    let cells: [[Character]]
    let unreachable: Set<Int>
    let paint: (_ row: Int, _ col: Int) -> Void

    @State private var lastPainted: Point?

    private var rows: Int { cells.count }
    private var cols: Int { cells.first?.count ?? 0 }

    /// 행 우선으로 훑으며 매긴 집 번호 (서버와 같은 규칙)
    private var houseNumbers: [Point: Int] {
        var numbers: [Point: Int] = [:]
        for r in 0..<rows {
            for c in 0..<cols where cells[r][c] == "H" {
                numbers[Point(row: r, col: c)] = numbers.count + 1
            }
        }
        return numbers
    }

    var body: some View {
        let numbers = houseNumbers
        CellGrid(rows: rows, cols: cols) { r, c in
            let houseId = numbers[Point(row: r, col: c)]
            EditorCellView(symbol: cells[r][c],
                           houseId: houseId,
                           blocked: houseId.map { unreachable.contains($0) } ?? false)
        }
        .padding(1)
        .background(MapColor.gridLine)
        .clipShape(RoundedRectangle(cornerRadius: 8))
        .overlay {
            GeometryReader { geo in
                Color.clear
                    .contentShape(Rectangle())
                    .gesture(
                        DragGesture(minimumDistance: 0)
                            .onChanged { value in
                                guard let cell = cell(at: value.location, width: geo.size.width),
                                      cell != lastPainted else { return }
                                lastPainted = cell
                                paint(cell.row, cell.col)
                            }
                            .onEnded { _ in lastPainted = nil }
                    )
            }
        }
    }

    /// 손가락 위치 → 칸. 칸 크기 공식은 경로 선을 그릴 때와 같다 (바깥 여백 1pt, 칸 사이 1pt)
    private func cell(at location: CGPoint, width: CGFloat) -> Point? {
        guard cols > 0 else { return nil }
        let size = (width - 2 - CGFloat(cols - 1)) / CGFloat(cols)
        let col = Int((location.x - 1) / (size + 1))
        let row = Int((location.y - 1) / (size + 1))
        guard (0..<rows).contains(row), (0..<cols).contains(col) else { return nil }
        return Point(row: row, col: col)
    }
}

private struct EditorCellView: View {
    let symbol: Character
    let houseId: Int?
    let blocked: Bool

    var body: some View {
        Rectangle()
            .fill(floor)
            .overlay {
                if let emoji {
                    Text(emoji)
                        .font(.system(size: 60))
                        .minimumScaleFactor(0.1)
                        .padding(symbol == "*" ? 8 : 2)
                        .opacity(symbol == "*" ? 0.45 : 1)
                }
            }
            .overlay(alignment: .topTrailing) {
                if let houseId {
                    Text("\(houseId)")
                        .font(.system(size: 9, weight: .bold))
                        .foregroundStyle(.white)
                        .padding(.horizontal, 3)
                        .background(Capsule().fill(MapColor.badge))
                }
            }
            .overlay {
                if blocked {
                    Rectangle().stroke(Color.red, lineWidth: 3)
                }
            }
    }

    private var floor: Color {
        switch symbol {
        case "#": MapColor.building
        case "*": MapColor.snow
        default: MapColor.road
        }
    }

    private var emoji: String? {
        switch symbol {
        case "S": "🎅"
        case "H": "🏠"
        case "#": "🌲"
        case "*": "❄️"
        default: nil
        }
    }
}

#Preview {
    MapEditorView(onOpenInRoute: { _ in })
        .environment(MapStore())
}
