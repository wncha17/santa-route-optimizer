import Foundation

/// POST /api/maps/check 응답. 저장하지 않고 격자만 검사한 결과.
struct MapCheck: Codable, Hashable {
    let valid: Bool                 // 저장해도 되는지
    let houseCount: Int
    let snowCount: Int
    let problem: String?            // 형식 문제 (출발점 없음 등). 없으면 nil
    let unreachableHouses: [Int]    // 출발점에서 갈 수 없는 집 번호 (서버가 DFS 로 찾음)
}
