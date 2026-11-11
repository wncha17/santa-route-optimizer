import Foundation

/// 방문 순서 알고리즘. rawValue 는 API 의 algorithm 값과 같다.
enum Algorithm: String, Codable, CaseIterable, Identifiable {
    case bruteForce = "BRUTE_FORCE"
    case greedy = "GREEDY"
    case auto = "AUTO"

    var id: String { rawValue }

    var label: String {
        switch self {
        case .bruteForce: "완전탐색"
        case .greedy: "그리디"
        case .auto: "자동추천"
        }
    }
}

/// POST /api/routes 응답. (docs/API.md "경로 탐색")
struct RouteResult: Codable, Hashable {
    let mapId: Int
    let requestedAlgorithm: Algorithm
    let usedAlgorithm: Algorithm
    let recommendedAlgorithm: Algorithm
    let recommendReason: String
    let visitOrder: [Int]
    let totalDistance: Int
    let path: [Point]
    let timeComplexity: String
    let estimatedOperations: Int
    let operations: Int
    let elapsedMs: Double
    let optimalGuaranteed: Bool
}

/// 에러 응답 { code, message }
struct APIError: Codable, Hashable, Error {
    let code: String
    let message: String
}
