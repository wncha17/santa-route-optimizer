import Foundation

/// 방문 순서 알고리즘. rawValue 는 API 의 algorithm 값과 같다.
enum Algorithm: String, Codable, CaseIterable, Identifiable {
    case bruteForce = "BRUTE_FORCE"
    case bitmaskDp = "BITMASK_DP"
    case greedy = "GREEDY"
    case auto = "AUTO"

    var id: String { rawValue }

    var label: String {
        switch self {
        case .bruteForce: "완전탐색"
        case .bitmaskDp: "비트마스크 DP"
        case .greedy: "그리디"
        case .auto: "자동추천"
        }
    }

    /// 세그먼트처럼 좁은 곳에 쓰는 짧은 이름
    var shortLabel: String {
        switch self {
        case .bitmaskDp: "DP"
        default: label
        }
    }
}

/// 거리표를 만든 알고리즘. 눈길이 없으면 BFS, 있으면 다익스트라.
enum DistanceAlgorithm: String, Codable {
    case bfs = "BFS"
    case dijkstra = "DIJKSTRA"

    var label: String {
        switch self {
        case .bfs: "BFS"
        case .dijkstra: "다익스트라"
        }
    }
}

/// POST /api/routes 응답. (docs/API.md "경로 탐색")
/// totalDistance 는 이동 비용 (도로 1, 눈길 3). 눈길이 없으면 칸 수와 같다.
struct RouteResult: Codable, Hashable {
    let mapId: Int
    let requestedAlgorithm: Algorithm
    let usedAlgorithm: Algorithm
    let recommendedAlgorithm: Algorithm
    let recommendReason: String
    let visitOrder: [Int]
    let totalDistance: Int
    let path: [Point]
    let cumulativeCosts: [Int]         // path 칸마다 출발점에서의 누적 비용 (누적합). 길이 = path
    let schedule: DeliverySchedule
    let timeComplexity: String
    let estimatedOperations: Int
    let operations: Int
    let elapsedMs: Double
    let optimalGuaranteed: Bool
    let distanceAlgorithm: DistanceAlgorithm
    let distanceComplexity: String
}

/// 배달 일정: 12/24 22:00 출발, 이동 비용 1마다 minutesPerCost 분. 서버가 누적합으로 계산한다.
struct DeliverySchedule: Codable, Hashable {
    let departureTime: String          // "12/24 22:00"
    let minutesPerCost: Int
    let stops: [Stop]

    struct Stop: Codable, Hashable, Identifiable {
        let visit: Int                 // 몇 번째로 들르는지 (1부터)
        let house: Int
        let pathIndex: Int             // path 에서 이 집에 도착하는 칸
        let legDistance: Int           // 앞 정류장에서 이 집까지 비용
        let cumulativeDistance: Int    // 출발점에서 이 집까지 누적 비용
        let arrivalMinutes: Int
        let arrivalTime: String        // "12/24 22:10"

        var id: Int { visit }
    }
}

/// POST /api/routes/compare 응답. (docs/API.md "알고리즘 비교")
struct CompareResult: Codable, Hashable {
    let mapId: Int
    let houseCount: Int
    let recommendedAlgorithm: Algorithm
    let recommendReason: String
    let optimalDistance: Int?          // 최적을 보장하는 알고리즘이 하나도 못 돌았으면 nil
    let results: [AlgorithmResult]
    let distanceAlgorithm: DistanceAlgorithm
    let distanceComplexity: String
    let bfsCheck: BfsCheck?            // 눈길 지도에서만 온다
    let mst: MstResult                 // 썰매 도로 최소 연결 (최적 경로의 하한)
}

/// 썰매 도로 최소 연결 (크루스칼 MST). 산타 경로도 모든 지점을 잇는 트리라서 totalCost ≤ 어떤 경로든.
struct MstResult: Codable, Hashable {
    let totalCost: Int
    let roads: [Road]                  // 비용 오름차순
    let timeComplexity: String
    let candidateEdges: Int            // 후보 간선 (K+1)·K/2
    let examinedEdges: Int             // 트리가 완성될 때까지 본 간선
    let elapsedMs: Double

    struct Road: Codable, Hashable, Identifiable {
        let from: Int                  // 0 = 출발점, 1..K = 집
        let to: Int
        let cost: Int
        let path: [Point]

        var id: String { "\(from)-\(to)" }
    }
}

/// 눈길 지도에서 "거리표를 BFS(칸 수)로 만들었다면?" vs 다익스트라
struct BfsCheck: Codable, Hashable {
    let algorithm: Algorithm
    let bfsVisitOrder: [Int]
    let bfsCellCount: Int              // BFS 가 보기에는 이만큼 (칸 수)
    let bfsTotalDistance: Int          // 그 길을 실제로 걸으면 드는 비용
    let dijkstraVisitOrder: [Int]
    let dijkstraTotalDistance: Int     // 정답
}

/// 비교 결과의 한 줄. TOO_SLOW 면 실행하지 않아서 실행 결과 필드가 nil 이다.
struct AlgorithmResult: Codable, Hashable, Identifiable {
    enum Status: String, Codable {
        case done = "DONE"
        case tooSlow = "TOO_SLOW"
    }

    let algorithm: Algorithm
    let status: Status
    let timeComplexity: String
    let estimatedOperations: Int
    let operations: Int?
    let totalDistance: Int?
    let visitOrder: [Int]?
    let elapsedMs: Double?
    let optimalGuaranteed: Bool
    let message: String?

    var id: Algorithm { algorithm }
}

/// 에러 응답 { code, message }
struct APIError: Codable, Hashable, Error {
    let code: String
    let message: String
}
