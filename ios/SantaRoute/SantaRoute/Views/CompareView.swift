import Charts
import SwiftUI

/// 알고리즘 비교 탭: 같은 지도에서 완전탐색 · 비트마스크 DP · 그리디를 한 번에 돌려 비교한다.
/// (POST /api/routes/compare) 지도를 고르면 바로 비교한다.
struct CompareView: View {
    @Environment(MapStore.self) private var store
    @State private var selectedMapId = 0
    @State private var outcome: Result<CompareResult, APIError>?

    private var selectedMap: GridMap? {
        store.maps.first { $0.id == selectedMapId }
    }

    var body: some View {
        NavigationStack {
            MapsGate { content }
                .navigationTitle("📊 알고리즘 비교")
                .toolbar {
                    ToolbarItem(placement: .primaryAction) {
                        MapPicker(selection: $selectedMapId)
                    }
                }
                .onChange(of: store.maps, initial: true) { selectedMapId = store.validId(selectedMapId) }
                .onChange(of: selectedMapId) { outcome = nil }
                .task(id: selectedMapId) { await compare() } // 지도가 바뀔 때마다 다시 비교
        }
    }

    @ViewBuilder
    private var content: some View {
        if let map = selectedMap {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    MapSummaryView(map: map)
                    switch outcome {
                    case .success(let result) where result.mapId == map.id:
                        CompareResultView(result: result, map: map)
                    case .failure(let error):
                        ErrorCardView(error: error)
                    default:
                        ProgressView("세 알고리즘을 돌려 보는 중…")
                            .frame(maxWidth: .infinity)
                            .padding(.top, 40)
                    }
                }
                .padding()
            }
            .refreshable { await compare() }
        } else {
            ProgressView()
        }
    }

    private func compare() async {
        let mapId = selectedMapId
        guard mapId != 0 else { return }
        let result: Result<CompareResult, APIError>
        do {
            result = .success(try await APIClient.shared.compare(mapId: mapId))
        } catch {
            if Task.isCancelled { return } // 탭을 떠나거나 지도를 바꿔서 취소된 요청은 에러로 보이지 않는다
            result = .failure(error as? APIError
                ?? APIError(code: "UNKNOWN", message: error.localizedDescription))
        }
        guard mapId == selectedMapId else { return } // 늦게 온 다른 지도의 결과는 버린다
        withAnimation { outcome = result }
    }
}

/// 추천 카드 + 연산 수 차트 + 알고리즘별 결과
private struct CompareResultView: View {
    let result: CompareResult
    let map: GridMap

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            VStack(alignment: .leading, spacing: 4) {
                Text("💡 추천: \(result.recommendedAlgorithm.label)")
                    .font(.headline)
                Text(result.recommendReason)
                    .font(.caption)
                    .foregroundStyle(.secondary)
                Text("거리표: \(result.distanceAlgorithm.label) · \(result.distanceComplexity)")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            .padding()
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(RoundedRectangle(cornerRadius: 16).fill(.green.opacity(0.1)))

            if let check = result.bfsCheck {
                BfsCheckCard(check: check)
            }

            OperationsChart(results: result.results)

            ForEach(result.results) { item in
                AlgorithmRow(item: item,
                             recommended: item.algorithm == result.recommendedAlgorithm,
                             optimalDistance: result.optimalDistance,
                             mstCost: result.mst.totalCost,
                             map: map)
            }

            MstCard(mst: result.mst, optimalDistance: result.optimalDistance,
                    greedyDistance: result.results.first { $0.algorithm == .greedy }?.totalDistance,
                    map: map)
        }
    }
}

/// 썰매 도로 최소 연결 (크루스칼 MST) + "최적 경로는 MST보다 짧을 수 없다"
private struct MstCard: View {
    let mst: MstResult
    let optimalDistance: Int?
    let greedyDistance: Int?
    let map: GridMap

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            VStack(alignment: .leading, spacing: 4) {
                Text("🛤️ 썰매 도로 최소 연결 (MST)")
                    .font(.headline)
                Text("출발점과 모든 집을 잇는 도로를 가장 싸게 깐다. 싼 도로부터 고르고, 이미 이어진 곳을 다시 잇는(사이클) 도로는 버린다 (크루스칼 + Union-Find).")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }

            GridMapView(map: map, roads: mst.roads.map(\.path))

            Grid(alignment: .leading, horizontalSpacing: 16, verticalSpacing: 6) {
                GridRow {
                    Text("도로 비용 합").foregroundStyle(.secondary)
                    Text(map.distanceText(mst.totalCost)).bold()
                }
                GridRow {
                    Text("시간복잡도").foregroundStyle(.secondary)
                    Text("\(mst.timeComplexity) · \(String(format: "%.3fms", mst.elapsedMs))")
                }
                GridRow {
                    Text("살펴본 간선").foregroundStyle(.secondary)
                    Text("후보 \(mst.candidateEdges)개 중 \(mst.examinedEdges)개 보고 완성")
                }
                GridRow {
                    Text("도로").foregroundStyle(.secondary)
                    Text(mst.roads.map { "\(name($0.from))–\(name($0.to)) (\($0.cost))" }.joined(separator: " · "))
                        .font(.caption.monospacedDigit())
                }
            }
            .font(.subheadline.monospacedDigit())

            lowerBound
                .font(.subheadline.bold())
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 16).fill(MapColor.sledRoad.opacity(0.12)))
    }

    /// 산타 경로도 모든 지점을 잇는 트리 → 최적 경로 ≥ MST
    @ViewBuilder
    private var lowerBound: some View {
        if let optimal = optimalDistance {
            if optimal == mst.totalCost {
                Text("최적 경로 \(optimal) = MST \(mst.totalCost): 최적 경로가 곧 최소 도로망이다")
                    .foregroundStyle(.green)
            } else {
                Text("최적 경로 \(optimal) ≥ MST \(mst.totalCost): 경로도 모든 지점을 잇는 트리라서 MST보다 짧을 수 없다")
                    .foregroundStyle(.green)
            }
        } else if let greedy = greedyDistance {
            if greedy == mst.totalCost {
                Text("최적을 계산하지 못해도 그리디 \(greedy) = 하한 \(mst.totalCost) → 그리디가 최적이다")
                    .foregroundStyle(.green)
            } else {
                Text("최적 경로는 하한 \(mst.totalCost) 이상: 그리디 \(greedy)는 최적보다 많아야 \(greedy - mst.totalCost) 더 길다")
                    .foregroundStyle(.orange)
            }
        }
    }

    private func name(_ index: Int) -> String {
        index == 0 ? "🎅" : "\(index)"
    }
}

/// 눈길 지도: 거리표를 BFS(칸 수)로 만들면 vs 다익스트라(비용)로 만들면
private struct BfsCheckCard: View {
    let check: BfsCheck

    private var loss: Int { check.bfsTotalDistance - check.dijkstraTotalDistance }

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            VStack(alignment: .leading, spacing: 4) {
                Text("❄️ 왜 다익스트라인가")
                    .font(.headline)
                Text("눈길이 있으면 칸 수가 적은 길이 가장 싼 길이 아니다. 같은 \(check.algorithm.label)로 거리표만 바꿔 풀어 봤다.")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            row(title: "BFS 거리표 (칸 수)",
                order: check.bfsVisitOrder,
                value: "\(check.bfsCellCount)칸 → 실제 비용 \(check.bfsTotalDistance)",
                color: .orange)
            row(title: "다익스트라 거리표 (비용)",
                order: check.dijkstraVisitOrder,
                value: "비용 \(check.dijkstraTotalDistance) ✅",
                color: .green)
            if loss > 0 {
                Text("BFS를 믿으면 비용이 \(loss) 더 든다")
                    .font(.subheadline.bold())
                    .foregroundStyle(.orange)
            }
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 16).fill(MapColor.snow.opacity(0.35)))
    }

    private func row(title: String, order: [Int], value: String, color: Color) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            HStack {
                Text(title)
                    .font(.subheadline.bold())
                Spacer()
                Text(value)
                    .font(.subheadline.bold().monospacedDigit())
                    .foregroundStyle(color)
            }
            Text((["🎅"] + order.map(String.init)).joined(separator: "→"))
                .font(.caption.monospacedDigit())
                .foregroundStyle(.secondary)
        }
    }
}

/// 알고리즘별 연산 수 (공식 vs 실제), 로그 눈금. 1억 회 선을 넘으면 실행하지 않는다.
private struct OperationsChart: View {
    let results: [AlgorithmResult]

    private static let limit = 100_000_000.0

    private struct Bar: Identifiable {
        let algorithm: String
        let kind: String
        let value: Double
        var id: String { algorithm + kind }
    }

    private var bars: [Bar] {
        results.flatMap { item -> [Bar] in
            let name = item.algorithm.label
            var list = [Bar(algorithm: name, kind: "공식(예상)", value: Double(max(item.estimatedOperations, 1)))]
            if let operations = item.operations {
                list.append(Bar(algorithm: name, kind: "실제", value: Double(max(operations, 1))))
            }
            return list
        }
    }

    /// y축 끝: 가장 큰 값보다 한 자리 위 (1억 선은 항상 보이게)
    private var top: Double {
        let largest = max(bars.map(\.value).max() ?? 1, Self.limit)
        return pow(10, (log10(largest)).rounded(.up) + 1)
    }

    /// 1, 1천, 100만, 10억 … (1000배씩)
    private var ticks: [Double] {
        stride(from: 0.0, through: log10(top), by: 3).map { pow(10, $0) }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("연산 수 비교 (로그 눈금)")
                .font(.headline)
            Text("빨간 점선(1억 회 ≈ 1초)을 넘는 알고리즘은 실행하지 않는다")
                .font(.caption)
                .foregroundStyle(.secondary)
            Chart {
                ForEach(bars) { bar in
                    // 로그 눈금에는 0이 없어서 막대를 1부터 그린다 (기본값인 0부터 그리면 막대가 안 보인다)
                    BarMark(x: .value("알고리즘", bar.algorithm),
                            yStart: .value("연산 수", 1.0),
                            yEnd: .value("연산 수", bar.value))
                        .foregroundStyle(by: .value("종류", bar.kind))
                        .position(by: .value("종류", bar.kind))
                }
                RuleMark(y: .value("1억 회", Self.limit))
                    .foregroundStyle(.red)
                    .lineStyle(StrokeStyle(lineWidth: 1, dash: [4, 3]))
                    .annotation(position: .top, alignment: .trailing) {
                        Text("1억 회 ≈ 1초")
                            .font(.caption2)
                            .foregroundStyle(.red)
                    }
            }
            .chartYScale(domain: 1...top, type: .log)
            .chartYAxis {
                AxisMarks(values: ticks) { value in
                    AxisGridLine()
                    AxisValueLabel {
                        if let v = value.as(Double.self) {
                            Text(Self.koreanUnit(v))
                        }
                    }
                }
            }
            .chartForegroundStyleScale(["공식(예상)": Color.gray.opacity(0.45), "실제": Color.blue])
            .frame(height: 240)
        }
        .padding()
        .background(RoundedRectangle(cornerRadius: 16).fill(.background.secondary))
    }

    /// 10^n 을 "1천", "100만", "10억", "1조" … 로
    private static func koreanUnit(_ value: Double) -> String {
        let units: [(Double, String)] = [(1e16, "경"), (1e12, "조"), (1e8, "억"), (1e4, "만"), (1e3, "천")]
        for (base, name) in units where value >= base {
            return "\(Int((value / base).rounded()))\(name)"
        }
        return "\(Int(value))"
    }
}

/// 알고리즘 한 줄: 이름 · 복잡도 · 최적 여부 + 거리 · 연산 수 · 시간 · 방문 순서
private struct AlgorithmRow: View {
    let item: AlgorithmResult
    let recommended: Bool
    let optimalDistance: Int?
    var mstCost: Int? = nil   // 최적을 모를 때 하한으로 쓴다
    let map: GridMap

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(alignment: .firstTextBaseline, spacing: 8) {
                Text(item.algorithm.label)
                    .font(.headline)
                Text(item.timeComplexity)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                if recommended {
                    Text("추천")
                        .font(.caption.bold())
                        .padding(.horizontal, 8)
                        .padding(.vertical, 2)
                        .background(Capsule().fill(.green.opacity(0.15)))
                        .foregroundStyle(.green)
                }
                Spacer()
                verdict
                    .font(.subheadline.bold())
            }

            switch item.status {
            case .done:
                stats
            case .tooSlow:
                Text("⏱️ 실행하지 않음 — \(item.message ?? "")")
                    .font(.subheadline)
                    .foregroundStyle(.red)
            }
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 16).fill(.background.secondary))
        .overlay {
            if recommended {
                RoundedRectangle(cornerRadius: 16).stroke(.green, lineWidth: 2)
            }
        }
    }

    /// 최적과 비교한 결과: ✅ 최적 / +7칸 / 시간 초과 / 최적 미확인
    @ViewBuilder
    private var verdict: some View {
        if item.status == .tooSlow {
            Text("시간 초과").foregroundStyle(.red)
        } else if let distance = item.totalDistance, let optimal = optimalDistance {
            if distance == optimal {
                Text("✅ 최적").foregroundStyle(.green)
            } else {
                Text("최적보다 +\(distance - optimal)\(map.hasSnow ? "" : "칸")").foregroundStyle(.orange)
            }
        } else if let distance = item.totalDistance, distance == mstCost {
            Text("✅ 최적 (MST 하한)").foregroundStyle(.green)
        } else {
            Text("최적 미확인").foregroundStyle(.secondary)
        }
    }

    private var stats: some View {
        Grid(alignment: .leading, horizontalSpacing: 16, verticalSpacing: 6) {
            if let distance = item.totalDistance {
                statRow("총 거리", map.distanceText(distance))
            }
            statRow("연산 수", "예상 \(item.estimatedOperations.formatted())회 · 실제 \((item.operations ?? 0).formatted())회")
            if let elapsed = item.elapsedMs {
                statRow("실행 시간", String(format: "%.3fms", elapsed))
            }
            if let order = item.visitOrder {
                statRow("방문 순서", (["🎅"] + order.map(String.init)).joined(separator: "→"))
            }
        }
        .font(.subheadline)
    }

    private func statRow(_ title: String, _ value: String) -> some View {
        GridRow {
            Text(title)
                .foregroundStyle(.secondary)
            Text(value)
                .monospacedDigit()
        }
    }
}

#Preview {
    CompareView()
        .environment(MapStore())
}
