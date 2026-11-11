import SwiftUI

/// 격자 지도. 칸은 정사각형이고, 크기는 주어진 너비에 맞춰 자동으로 정해진다.
struct GridMapView: View {
    let map: GridMap

    var body: some View {
        // Swift 문자열은 인덱스로 바로 접근할 수 없어서 [[Character]] 로 한 번 바꿔 둔다
        let cells = map.grid.map { Array($0) }
        let houseIds = Dictionary(uniqueKeysWithValues: map.houses.map { (Point(row: $0.row, col: $0.col), $0.id) })

        VStack(spacing: 1) {
            ForEach(0..<map.rows, id: \.self) { r in
                HStack(spacing: 1) {
                    ForEach(0..<map.cols, id: \.self) { c in
                        CellView(symbol: cells[r][c], houseId: houseIds[Point(row: r, col: c)])
                    }
                }
            }
        }
        .padding(1)
        .background(MapColor.gridLine)
        .clipShape(RoundedRectangle(cornerRadius: 8))
    }
}

/// 칸 하나. S 🎅 / H 🏠(번호) / # 🌲 / . 도로
private struct CellView: View {
    let symbol: Character
    let houseId: Int?

    var body: some View {
        Rectangle()
            .fill(symbol == "#" ? MapColor.building : MapColor.road)
            .aspectRatio(1, contentMode: .fit)
            .overlay {
                if let emoji {
                    Text(emoji)
                        .font(.system(size: 60))
                        .minimumScaleFactor(0.1)
                        .padding(2)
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

/// 지도는 다크 모드에서도 눈 덮인 보드처럼 밝게 보이도록 색을 고정한다.
enum MapColor {
    static let road = Color(red: 0.97, green: 0.98, blue: 1.0)
    static let building = Color(red: 0.83, green: 0.92, blue: 0.85)
    static let gridLine = Color(red: 0.80, green: 0.84, blue: 0.88)
    static let badge = Color(red: 0.80, green: 0.10, blue: 0.15)
}

#Preview {
    GridMapView(map: DummyData.maps[2])
        .padding()
}
