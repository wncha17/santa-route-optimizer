import SwiftUI

/// 격자 지도. 경로(route)가 있으면 지나가는 칸을 칠하고, 선과 방문 순서 번호를 그린다.
///
/// 세 겹으로 그린다.
/// ① 바닥: 도로 · 건물 · 눈길 · 경로가 지나가는 칸의 색
/// ② 경로 선: 칸 가운데를 이은 빨간 선
/// ③ 기호: 🎅 🏠 🌲 ❄️ 와 번호 (빨강 = 집 번호, 초록 = 방문 순서)
/// 시뮬레이션 중이면 지나온 길을 진하게 그리고, 움직이는 산타와 배달한 집의 🎁 를 얹는다.
struct GridMapView: View {
    let map: GridMap
    var route: RouteResult? = nil
    var simulation: SantaSimulation? = nil
    var roads: [[Point]] = []          // 썰매 도로(MST): 도로마다 지나가는 칸

    var body: some View {
        // Swift 문자열은 인덱스로 바로 접근할 수 없어서 [[Character]] 로 한 번 바꿔 둔다
        let cells = map.grid.map { Array($0) }
        let houseIds = houseIdsByPoint
        let pathCells = Set(route?.path ?? [])
        let steps = visitSteps
        let delivered = simulation?.deliveredHouses ?? []

        CellGrid(rows: map.rows, cols: map.cols) { r, c in
            Rectangle().fill(floorColor(cells[r][c], onPath: pathCells.contains(Point(row: r, col: c))))
        }
        .padding(1)
        .background(MapColor.gridLine)
        .overlay {
            ForEach(roads.indices, id: \.self) { i in
                RouteLineView(path: roads[i], cols: map.cols, color: MapColor.sledRoad)
            }
        }
        .overlay {
            if let route {
                RouteLineView(path: route.path, cols: map.cols)
                    .opacity(simulation == nil ? 1 : 0.35) // 시뮬레이션 중에는 갈 길을 흐리게
            }
        }
        .overlay {
            if let simulation {
                RouteLineView(path: trail(of: simulation), cols: map.cols)
            }
        }
        .overlay {
            CellGrid(rows: map.rows, cols: map.cols) { r, c in
                let houseId = houseIds[Point(row: r, col: c)]
                SymbolCellView(symbol: cells[r][c], houseId: houseId, visitStep: houseId.flatMap { steps[$0] },
                               delivered: houseId.map { delivered.contains($0) } ?? false,
                               santaLeft: simulation != nil)
            }
            .padding(1)
        }
        .overlay {
            // 도착하면 산타 표시를 걷어 마지막 집의 🎁 가 가려지지 않게 한다
            if let simulation, !simulation.isFinished {
                SantaMarker(position: simulation.position, cols: map.cols)
                    .transition(.opacity)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: 8))
    }

    /// 지나온 길. 산타가 다음 칸으로 미끄러지는 동안 선은 한 칸 뒤에서 따라간다.
    private func trail(of simulation: SantaSimulation) -> [Point] {
        let end = simulation.isFinished ? simulation.index : max(simulation.index - 1, 0)
        return Array(simulation.path[...end])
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
struct CellGrid<Cell: View>: View {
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

/// 칸 크기와 칸 가운데 좌표. 바깥 여백 1pt + 칸 사이 간격 1pt 를 빼고 남은 너비를 칸 수로 나눈다.
private struct CellMetrics {
    let cell: CGFloat

    init(width: CGFloat, cols: Int) {
        cell = (width - 2 - CGFloat(cols - 1)) / CGFloat(cols)
    }

    func center(_ p: Point) -> CGPoint {
        CGPoint(x: 1 + CGFloat(p.col) * (cell + 1) + cell / 2,
                y: 1 + CGFloat(p.row) * (cell + 1) + cell / 2)
    }
}

/// 경로 칸들의 가운데를 순서대로 잇는 선
private struct RouteLineView: View {
    let path: [Point]
    let cols: Int
    var color = MapColor.route

    var body: some View {
        GeometryReader { geo in
            let metrics = CellMetrics(width: geo.size.width, cols: cols)
            Path { line in
                guard let first = path.first else { return }
                line.move(to: metrics.center(first))
                for point in path.dropFirst() {
                    line.addLine(to: metrics.center(point))
                }
            }
            .stroke(color.opacity(0.55),
                    style: StrokeStyle(lineWidth: max(2, metrics.cell * 0.14), lineCap: .round, lineJoin: .round))
        }
        .allowsHitTesting(false)
    }
}

/// 움직이는 산타. 위치가 바뀌면 withAnimation 으로 칸 사이를 미끄러진다.
private struct SantaMarker: View {
    let position: Point
    let cols: Int

    var body: some View {
        GeometryReader { geo in
            let metrics = CellMetrics(width: geo.size.width, cols: cols)
            Text("🎅")
                .font(.system(size: metrics.cell * 0.7))
                .frame(width: metrics.cell * 1.05, height: metrics.cell * 1.05)
                .background(Circle().fill(.white).shadow(radius: 2))
                .position(metrics.center(position))
        }
        .allowsHitTesting(false)
    }
}

/// 칸 하나의 기호와 번호
private struct SymbolCellView: View {
    let symbol: Character
    let houseId: Int?
    let visitStep: Int?
    var delivered = false   // 시뮬레이션에서 배달을 마친 집
    var santaLeft = false   // 시뮬레이션 중: 출발점의 🎅 는 흐리게 (움직이는 산타가 따로 있다)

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
                        .opacity(symbol == "S" && santaLeft ? 0.3 : 1)
                }
            }
            .overlay(alignment: .topLeading) {
                if delivered {
                    Text("🎁")
                        .font(.system(size: 60))
                        .minimumScaleFactor(0.1)
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                        .scaleEffect(0.45, anchor: .topLeading)
                        .transition(.scale)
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
    static let sledRoad = Color(red: 0.80, green: 0.55, blue: 0.10)      // 썰매 도로(MST): 금색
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

#Preview("시뮬레이션 중 (눈보라 마을)") {
    if case .success(let route) = DummyData.routeOutcome(mapId: 4, algorithm: .auto) {
        var simulation = SantaSimulation(route: route)
        for _ in 0..<15 { simulation.step() }
        return GridMapView(map: DummyData.maps[3], route: route, simulation: simulation)
            .padding()
    }
    return EmptyView()
}
