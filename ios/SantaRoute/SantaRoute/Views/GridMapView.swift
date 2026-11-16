import SwiftUI

/// 격자 지도. 경로(route)가 있으면 지나가는 칸을 칠하고, 선과 방문 순서 번호를 그린다.
///
/// 세 겹으로 그린다.
/// ① 바닥: 도로 · 건물 · 눈길 · 경로가 지나가는 칸의 색
/// ② 경로 선: 칸 가운데를 이은 빨간 선
/// ③ 기호: 🎅 🏠 🌲 ❄️ 와 번호 (빨강 = 집 번호, 초록 = 방문 순서)
struct GridMapView: View {
    let map: GridMap
    var route: RouteResult? = nil

    var body: some View {
        // Swift 문자열은 인덱스로 바로 접근할 수 없어서 [[Character]] 로 한 번 바꿔 둔다
        let cells = map.grid.map { Array($0) }
        let houseIds = houseIdsByPoint
        let pathCells = Set(route?.path ?? [])
        let steps = visitSteps

        CellGrid(rows: map.rows, cols: map.cols) { r, c in
            Rectangle().fill(floorColor(cells[r][c], onPath: pathCells.contains(Point(row: r, col: c))))
        }
        .padding(1)
        .background(MapColor.gridLine)
        .overlay {
            if let route {
                RouteLineView(path: route.path, rows: map.rows, cols: map.cols)
            }
        }
        .overlay {
            CellGrid(rows: map.rows, cols: map.cols) { r, c in
                let houseId = houseIds[Point(row: r, col: c)]
                SymbolCellView(symbol: cells[r][c], houseId: houseId, visitStep: houseId.flatMap { steps[$0] })
            }
            .padding(1)
        }
        .clipShape(RoundedRectangle(cornerRadius: 8))
    }

    private var houseIdsByPoint: [Point: Int] {
        Dictionary(uniqueKeysWithValues: map.houses.map { (Point(row: $0.row, col: $0.col), $0.id) })
    }

    /// 집 번호 → 몇 번째로 방문하는지 (1부터)
    private var visitSteps: [Int: Int] {
        guard let route else { return [:] }
        var steps: [Int: Int] = [:]
        for (index, houseId) in route.visitOrder.enumerated() {
            steps[houseId] = index + 1
        }
        return steps
    }

    private func floorColor(_ symbol: Character, onPath: Bool) -> Color {
        switch symbol {
        case "#": MapColor.building
        case "*": onPath ? MapColor.snowRouteCell : MapColor.snow // 경로가 지나가도 눈길인 걸 알아볼 수 있게
        default: onPath ? MapColor.routeCell : MapColor.road
        }
    }
}

/// rows × cols 정사각형 칸. 칸 사이 간격 1pt 가 격자선이 된다.
private struct CellGrid<Cell: View>: View {
    let rows: Int
    let cols: Int
    @ViewBuilder let cell: (Int, Int) -> Cell

    var body: some View {
        VStack(spacing: 1) {
            ForEach(0..<rows, id: \.self) { r in
                HStack(spacing: 1) {
                    ForEach(0..<cols, id: \.self) { c in
                        cell(r, c)
                            .aspectRatio(1, contentMode: .fit)
                    }
                }
            }
        }
    }
}

/// 경로 칸들의 가운데를 순서대로 잇는 선
private struct RouteLineView: View {
    let path: [Point]
    let rows: Int
    let cols: Int

    var body: some View {
        GeometryReader { geo in
            // 바깥 여백 1pt + 칸 사이 간격 1pt 를 빼고 남은 너비를 칸 수로 나눈다
            let cell = (geo.size.width - 2 - CGFloat(cols - 1)) / CGFloat(cols)
            let center = { (p: Point) in
                CGPoint(x: 1 + CGFloat(p.col) * (cell + 1) + cell / 2,
                        y: 1 + CGFloat(p.row) * (cell + 1) + cell / 2)
            }
            Path { line in
                guard let first = path.first else { return }
                line.move(to: center(first))
                for point in path.dropFirst() {
                    line.addLine(to: center(point))
                }
            }
            .stroke(MapColor.route.opacity(0.55),
                    style: StrokeStyle(lineWidth: max(2, cell * 0.14), lineCap: .round, lineJoin: .round))
        }
        .allowsHitTesting(false)
    }
}

/// 칸 하나의 기호와 번호
private struct SymbolCellView: View {
    let symbol: Character
    let houseId: Int?
    let visitStep: Int?

    var body: some View {
        Color.clear
            .overlay {
                if symbol == "*" {
                    // 눈길은 작고 흐리게: 경로 선이 위에 보이도록
                    Text("❄️")
                        .font(.system(size: 60))
                        .minimumScaleFactor(0.1)
                        .padding(8)
                        .opacity(0.45)
                } else if let emoji {
                    Text(emoji)
                        .font(.system(size: 60))
                        .minimumScaleFactor(0.1)
                        .padding(2)
                }
            }
            .overlay(alignment: .topTrailing) {
                if let houseId {
                    NumberBadge(number: houseId, color: MapColor.badge)
                }
            }
            .overlay(alignment: .bottomLeading) {
                if let visitStep {
                    NumberBadge(number: visitStep, color: MapColor.stepBadge)
                }
            }
    }

    private var emoji: String? {
        switch symbol {
        case "S": "🎅"
        case "H": "🏠"
        case "#": "🌲"
        default: nil
        }
    }
}

private struct NumberBadge: View {
    let number: Int
    let color: Color

    var body: some View {
        Text("\(number)")
            .font(.system(size: 9, weight: .bold))
            .foregroundStyle(.white)
            .padding(.horizontal, 3)
            .background(Capsule().fill(color))
    }
}

/// 지도는 다크 모드에서도 눈 덮인 보드처럼 밝게 보이도록 색을 고정한다.
enum MapColor {
    static let road = Color(red: 0.97, green: 0.98, blue: 1.0)
    static let building = Color(red: 0.83, green: 0.92, blue: 0.85)
    static let gridLine = Color(red: 0.80, green: 0.84, blue: 0.88)
    static let badge = Color(red: 0.80, green: 0.10, blue: 0.15)
    static let stepBadge = Color(red: 0.10, green: 0.55, blue: 0.25)
    static let route = Color(red: 0.85, green: 0.15, blue: 0.20)
    static let routeCell = Color(red: 1.0, green: 0.90, blue: 0.90)
    static let snow = Color(red: 0.80, green: 0.90, blue: 1.0)
    static let snowRouteCell = Color(red: 0.88, green: 0.82, blue: 0.95) // 눈길 + 경로: 파랑과 분홍 사이
}

#Preview("경로 없음") {
    GridMapView(map: DummyData.maps[2])
        .padding()
}

#Preview("경로 있음") {
    if case .success(let route) = DummyData.routeOutcome(mapId: 2, algorithm: .greedy) {
        GridMapView(map: DummyData.maps[1], route: route)
            .padding()
    }
}
