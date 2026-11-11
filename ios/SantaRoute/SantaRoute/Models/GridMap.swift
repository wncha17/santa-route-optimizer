import Foundation

/// 격자 좌표. row, col 모두 0부터. (docs/API.md "지도 객체")
struct Point: Codable, Hashable {
    let row: Int
    let col: Int
}

/// 배달할 집. id 는 행 우선 순서로 1번부터.
struct House: Codable, Hashable, Identifiable {
    let id: Int
    let row: Int
    let col: Int
}

/// GET /api/maps 응답의 지도 하나와 같은 모양.
struct GridMap: Codable, Hashable, Identifiable {
    let id: Int
    let name: String
    let rows: Int
    let cols: Int
    let grid: [String]
    let start: Point
    let houses: [House]
}
