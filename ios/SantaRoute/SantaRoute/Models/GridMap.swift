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

extension GridMap {
    /// 그 칸의 문자 (S, H, ., #, *). 지도 밖이면 nil
    func symbol(at point: Point) -> Character? {
        guard grid.indices.contains(point.row) else { return nil }
        let row = Array(grid[point.row])
        return row.indices.contains(point.col) ? row[point.col] : nil
    }

    /// 눈길(*, 이동 비용 3)이 하나라도 있는지
    var hasSnow: Bool {
        grid.contains { $0.contains("*") }
    }

    /// 거리(이동 비용) 표기. 눈길이 없으면 비용 = 칸 수라서 "22칸", 있으면 칸 수와 다르니 "비용 31"
    func distanceText(_ distance: Int) -> String {
        hasSnow ? "비용 \(distance)" : "\(distance)칸"
    }
}
