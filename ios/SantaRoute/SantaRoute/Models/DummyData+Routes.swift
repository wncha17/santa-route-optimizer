import Foundation

/// #Preview 전용 경로 예시. 실제 서버의 POST /api/routes 응답을 저장해 둔 것이다.
/// 앱 실행 중에는 쓰지 않는다 (APIClient 가 서버에서 받아 온다).
extension DummyData {

    /// key = "지도 id-알고리즘" 에 해당하는 저장된 결과 또는 에러
    static func routeOutcome(mapId: Int, algorithm: Algorithm) -> Result<RouteResult, APIError> {
        let key = "\(mapId)-\(algorithm.rawValue)"
        if let result = routes.results[key] {
            return .success(result)
        }
        if let error = routes.errors[key] {
            return .failure(error)
        }
        return .failure(APIError(code: "NOT_SAVED", message: "저장된 예시가 없어요: \(key)"))
    }

    private struct SavedRoutes: Decodable {
        let results: [String: RouteResult]
        let errors: [String: APIError]
    }

    private static let routes: SavedRoutes = {
        do {
            return try JSONDecoder().decode(SavedRoutes.self, from: Data(routesJSON.utf8))
        } catch {
            fatalError("예시 경로 JSON 디코딩 실패: \(error)")
        }
    }()

    // 작은 마을 + 자동추천, 눈 마을 + 그리디, 큰 도시 + 완전탐색(시간 초과 에러)
    private static let routesJSON = """
    {
      "results": {
        "1-AUTO": {
          "mapId": 1,
          "requestedAlgorithm": "AUTO",
          "usedAlgorithm": "BRUTE_FORCE",
          "recommendedAlgorithm": "BRUTE_FORCE",
          "recommendReason": "집 4채 → 완전탐색 예상 96회 ≤ 1억 회",
          "visitOrder": [2, 3, 1, 4],
          "totalDistance": 22,
          "timeComplexity": "O(K!·K)",
          "estimatedOperations": 96,
          "operations": 54,
          "elapsedMs": 0.002,
          "optimalGuaranteed": true,
          "distanceAlgorithm": "BFS",
          "distanceComplexity": "O(K·R·C)",
          "path": [{"row": 0, "col": 0}, {"row": 1, "col": 0}, {"row": 2, "col": 0}, {"row": 3, "col": 0}, {"row": 4, "col": 0}, {"row": 4, "col": 1}, {"row": 4, "col": 2}, {"row": 3, "col": 2}, {"row": 2, "col": 2}, {"row": 2, "col": 3}, {"row": 2, "col": 4}, {"row": 1, "col": 4}, {"row": 0, "col": 4}, {"row": 0, "col": 5}, {"row": 0, "col": 6}, {"row": 0, "col": 5}, {"row": 0, "col": 4}, {"row": 1, "col": 4}, {"row": 2, "col": 4}, {"row": 3, "col": 4}, {"row": 3, "col": 5}, {"row": 4, "col": 5}, {"row": 4, "col": 6}]
        },
        "2-GREEDY": {
          "mapId": 2,
          "requestedAlgorithm": "GREEDY",
          "usedAlgorithm": "GREEDY",
          "recommendedAlgorithm": "BRUTE_FORCE",
          "recommendReason": "집 7채 → 완전탐색 예상 35,280회 ≤ 1억 회",
          "visitOrder": [4, 7, 5, 6, 3, 2, 1],
          "totalDistance": 32,
          "timeComplexity": "O(K²)",
          "estimatedOperations": 49,
          "operations": 28,
          "elapsedMs": 0.003,
          "optimalGuaranteed": false,
          "distanceAlgorithm": "BFS",
          "distanceComplexity": "O(K·R·C)",
          "path": [{"row": 3, "col": 3}, {"row": 3, "col": 2}, {"row": 3, "col": 1}, {"row": 3, "col": 0}, {"row": 4, "col": 0}, {"row": 5, "col": 0}, {"row": 6, "col": 0}, {"row": 6, "col": 1}, {"row": 6, "col": 2}, {"row": 6, "col": 3}, {"row": 6, "col": 4}, {"row": 5, "col": 4}, {"row": 4, "col": 4}, {"row": 4, "col": 5}, {"row": 4, "col": 6}, {"row": 5, "col": 6}, {"row": 5, "col": 7}, {"row": 5, "col": 8}, {"row": 4, "col": 8}, {"row": 3, "col": 8}, {"row": 2, "col": 8}, {"row": 1, "col": 8}, {"row": 0, "col": 8}, {"row": 0, "col": 7}, {"row": 0, "col": 6}, {"row": 0, "col": 5}, {"row": 1, "col": 5}, {"row": 2, "col": 5}, {"row": 2, "col": 4}, {"row": 2, "col": 3}, {"row": 1, "col": 3}, {"row": 0, "col": 3}, {"row": 0, "col": 2}]
        }
      },
      "errors": {
        "3-BRUTE_FORCE": {"code": "TOO_SLOW", "message": "집 12채 → 완전탐색 예상 5,748,019,200회 > 1억 회 (약 57초). 자동추천을 쓰면 알맞은 알고리즘을 골라줘요"}
      }
    }
    """
}
