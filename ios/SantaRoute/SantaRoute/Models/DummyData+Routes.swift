import Foundation

/// 경로 탐색 더미 결과. 실제 서버의 POST /api/routes 응답을 지도 3개 × 알고리즘 3개 조합으로 저장해 둔 것이다.
/// Day 3에 API 호출로 바꾸면 이 파일은 지운다.
extension DummyData {

    /// API 를 부른 것처럼 결과 또는 에러를 돌려준다.
    static func routeOutcome(mapId: Int, algorithm: Algorithm) -> Result<RouteResult, APIError> {
        let key = "\(mapId)-\(algorithm.rawValue)"
        if let result = routes.results[key] {
            return .success(result)
        }
        if let error = routes.errors[key] {
            return .failure(error)
        }
        return .failure(APIError(code: "MAP_NOT_FOUND", message: "id가 \(mapId)인 지도가 없어요"))
    }

    private struct SavedRoutes: Decodable {
        let results: [String: RouteResult]
        let errors: [String: APIError]
    }

    private static let routes: SavedRoutes = {
        do {
            return try JSONDecoder().decode(SavedRoutes.self, from: Data(routesJSON.utf8))
        } catch {
            fatalError("더미 경로 JSON 디코딩 실패: \(error)")
        }
    }()

    // key = "지도 id-알고리즘"
    private static let routesJSON = """
    {
      "results": {
        "1-BRUTE_FORCE": {
          "mapId": 1,
          "requestedAlgorithm": "BRUTE_FORCE",
          "usedAlgorithm": "BRUTE_FORCE",
          "recommendedAlgorithm": "BRUTE_FORCE",
          "recommendReason": "집 4채 → 완전탐색 예상 96회 ≤ 1억 회",
          "visitOrder": [2, 3, 1, 4],
          "totalDistance": 22,
          "timeComplexity": "O(K!·K)",
          "estimatedOperations": 96,
          "operations": 54,
          "elapsedMs": 0.003,
          "optimalGuaranteed": true,
          "path": [{"row": 0, "col": 0}, {"row": 1, "col": 0}, {"row": 2, "col": 0}, {"row": 3, "col": 0}, {"row": 4, "col": 0}, {"row": 4, "col": 1}, {"row": 4, "col": 2}, {"row": 3, "col": 2}, {"row": 2, "col": 2}, {"row": 2, "col": 3}, {"row": 2, "col": 4}, {"row": 1, "col": 4}, {"row": 0, "col": 4}, {"row": 0, "col": 5}, {"row": 0, "col": 6}, {"row": 0, "col": 5}, {"row": 0, "col": 4}, {"row": 1, "col": 4}, {"row": 2, "col": 4}, {"row": 3, "col": 4}, {"row": 3, "col": 5}, {"row": 4, "col": 5}, {"row": 4, "col": 6}]
        },
        "1-GREEDY": {
          "mapId": 1,
          "requestedAlgorithm": "GREEDY",
          "usedAlgorithm": "GREEDY",
          "recommendedAlgorithm": "BRUTE_FORCE",
          "recommendReason": "집 4채 → 완전탐색 예상 96회 ≤ 1억 회",
          "visitOrder": [2, 3, 1, 4],
          "totalDistance": 22,
          "timeComplexity": "O(K²)",
          "estimatedOperations": 16,
          "operations": 10,
          "elapsedMs": 0.002,
          "optimalGuaranteed": false,
          "path": [{"row": 0, "col": 0}, {"row": 1, "col": 0}, {"row": 2, "col": 0}, {"row": 3, "col": 0}, {"row": 4, "col": 0}, {"row": 4, "col": 1}, {"row": 4, "col": 2}, {"row": 3, "col": 2}, {"row": 2, "col": 2}, {"row": 2, "col": 3}, {"row": 2, "col": 4}, {"row": 1, "col": 4}, {"row": 0, "col": 4}, {"row": 0, "col": 5}, {"row": 0, "col": 6}, {"row": 0, "col": 5}, {"row": 0, "col": 4}, {"row": 1, "col": 4}, {"row": 2, "col": 4}, {"row": 3, "col": 4}, {"row": 3, "col": 5}, {"row": 4, "col": 5}, {"row": 4, "col": 6}]
        },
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
          "path": [{"row": 0, "col": 0}, {"row": 1, "col": 0}, {"row": 2, "col": 0}, {"row": 3, "col": 0}, {"row": 4, "col": 0}, {"row": 4, "col": 1}, {"row": 4, "col": 2}, {"row": 3, "col": 2}, {"row": 2, "col": 2}, {"row": 2, "col": 3}, {"row": 2, "col": 4}, {"row": 1, "col": 4}, {"row": 0, "col": 4}, {"row": 0, "col": 5}, {"row": 0, "col": 6}, {"row": 0, "col": 5}, {"row": 0, "col": 4}, {"row": 1, "col": 4}, {"row": 2, "col": 4}, {"row": 3, "col": 4}, {"row": 3, "col": 5}, {"row": 4, "col": 5}, {"row": 4, "col": 6}]
        },
        "2-BRUTE_FORCE": {
          "mapId": 2,
          "requestedAlgorithm": "BRUTE_FORCE",
          "usedAlgorithm": "BRUTE_FORCE",
          "recommendedAlgorithm": "BRUTE_FORCE",
          "recommendReason": "집 7채 → 완전탐색 예상 35,280회 ≤ 1억 회",
          "visitOrder": [1, 4, 7, 5, 6, 3, 2],
          "totalDistance": 29,
          "timeComplexity": "O(K!·K)",
          "estimatedOperations": 35280,
          "operations": 3365,
          "elapsedMs": 0.037,
          "optimalGuaranteed": true,
          "path": [{"row": 3, "col": 3}, {"row": 2, "col": 3}, {"row": 1, "col": 3}, {"row": 0, "col": 3}, {"row": 0, "col": 2}, {"row": 1, "col": 2}, {"row": 2, "col": 2}, {"row": 3, "col": 2}, {"row": 3, "col": 1}, {"row": 3, "col": 0}, {"row": 4, "col": 0}, {"row": 5, "col": 0}, {"row": 6, "col": 0}, {"row": 6, "col": 1}, {"row": 6, "col": 2}, {"row": 6, "col": 3}, {"row": 6, "col": 4}, {"row": 5, "col": 4}, {"row": 4, "col": 4}, {"row": 4, "col": 5}, {"row": 4, "col": 6}, {"row": 5, "col": 6}, {"row": 5, "col": 7}, {"row": 5, "col": 8}, {"row": 4, "col": 8}, {"row": 3, "col": 8}, {"row": 2, "col": 8}, {"row": 1, "col": 8}, {"row": 0, "col": 8}, {"row": 0, "col": 7}]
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
          "path": [{"row": 3, "col": 3}, {"row": 3, "col": 2}, {"row": 3, "col": 1}, {"row": 3, "col": 0}, {"row": 4, "col": 0}, {"row": 5, "col": 0}, {"row": 6, "col": 0}, {"row": 6, "col": 1}, {"row": 6, "col": 2}, {"row": 6, "col": 3}, {"row": 6, "col": 4}, {"row": 5, "col": 4}, {"row": 4, "col": 4}, {"row": 4, "col": 5}, {"row": 4, "col": 6}, {"row": 5, "col": 6}, {"row": 5, "col": 7}, {"row": 5, "col": 8}, {"row": 4, "col": 8}, {"row": 3, "col": 8}, {"row": 2, "col": 8}, {"row": 1, "col": 8}, {"row": 0, "col": 8}, {"row": 0, "col": 7}, {"row": 0, "col": 6}, {"row": 0, "col": 5}, {"row": 1, "col": 5}, {"row": 2, "col": 5}, {"row": 2, "col": 4}, {"row": 2, "col": 3}, {"row": 1, "col": 3}, {"row": 0, "col": 3}, {"row": 0, "col": 2}]
        },
        "2-AUTO": {
          "mapId": 2,
          "requestedAlgorithm": "AUTO",
          "usedAlgorithm": "BRUTE_FORCE",
          "recommendedAlgorithm": "BRUTE_FORCE",
          "recommendReason": "집 7채 → 완전탐색 예상 35,280회 ≤ 1억 회",
          "visitOrder": [1, 4, 7, 5, 6, 3, 2],
          "totalDistance": 29,
          "timeComplexity": "O(K!·K)",
          "estimatedOperations": 35280,
          "operations": 3365,
          "elapsedMs": 0.036,
          "optimalGuaranteed": true,
          "path": [{"row": 3, "col": 3}, {"row": 2, "col": 3}, {"row": 1, "col": 3}, {"row": 0, "col": 3}, {"row": 0, "col": 2}, {"row": 1, "col": 2}, {"row": 2, "col": 2}, {"row": 3, "col": 2}, {"row": 3, "col": 1}, {"row": 3, "col": 0}, {"row": 4, "col": 0}, {"row": 5, "col": 0}, {"row": 6, "col": 0}, {"row": 6, "col": 1}, {"row": 6, "col": 2}, {"row": 6, "col": 3}, {"row": 6, "col": 4}, {"row": 5, "col": 4}, {"row": 4, "col": 4}, {"row": 4, "col": 5}, {"row": 4, "col": 6}, {"row": 5, "col": 6}, {"row": 5, "col": 7}, {"row": 5, "col": 8}, {"row": 4, "col": 8}, {"row": 3, "col": 8}, {"row": 2, "col": 8}, {"row": 1, "col": 8}, {"row": 0, "col": 8}, {"row": 0, "col": 7}]
        },
        "3-GREEDY": {
          "mapId": 3,
          "requestedAlgorithm": "GREEDY",
          "usedAlgorithm": "GREEDY",
          "recommendedAlgorithm": "GREEDY",
          "recommendReason": "집 12채 → 완전탐색 예상 5,748,019,200회 > 1억 회라 그리디(예상 144회)",
          "visitOrder": [3, 5, 7, 11, 10, 8, 6, 4, 2, 1, 9, 12],
          "totalDistance": 60,
          "timeComplexity": "O(K²)",
          "estimatedOperations": 144,
          "operations": 78,
          "elapsedMs": 0.005,
          "optimalGuaranteed": false,
          "path": [{"row": 0, "col": 0}, {"row": 1, "col": 0}, {"row": 2, "col": 0}, {"row": 2, "col": 1}, {"row": 2, "col": 0}, {"row": 3, "col": 0}, {"row": 4, "col": 0}, {"row": 4, "col": 1}, {"row": 4, "col": 2}, {"row": 5, "col": 2}, {"row": 6, "col": 2}, {"row": 6, "col": 1}, {"row": 6, "col": 0}, {"row": 7, "col": 0}, {"row": 8, "col": 0}, {"row": 9, "col": 0}, {"row": 9, "col": 1}, {"row": 9, "col": 2}, {"row": 8, "col": 2}, {"row": 8, "col": 3}, {"row": 8, "col": 4}, {"row": 9, "col": 4}, {"row": 9, "col": 5}, {"row": 9, "col": 6}, {"row": 8, "col": 6}, {"row": 8, "col": 7}, {"row": 7, "col": 7}, {"row": 6, "col": 7}, {"row": 6, "col": 8}, {"row": 6, "col": 7}, {"row": 6, "col": 6}, {"row": 6, "col": 5}, {"row": 5, "col": 5}, {"row": 4, "col": 5}, {"row": 4, "col": 6}, {"row": 4, "col": 7}, {"row": 4, "col": 8}, {"row": 4, "col": 9}, {"row": 4, "col": 10}, {"row": 3, "col": 10}, {"row": 2, "col": 10}, {"row": 2, "col": 11}, {"row": 1, "col": 11}, {"row": 0, "col": 11}, {"row": 0, "col": 10}, {"row": 0, "col": 9}, {"row": 0, "col": 10}, {"row": 0, "col": 11}, {"row": 1, "col": 11}, {"row": 2, "col": 11}, {"row": 3, "col": 11}, {"row": 4, "col": 11}, {"row": 4, "col": 10}, {"row": 5, "col": 10}, {"row": 6, "col": 10}, {"row": 7, "col": 10}, {"row": 7, "col": 11}, {"row": 8, "col": 11}, {"row": 8, "col": 10}, {"row": 8, "col": 9}, {"row": 9, "col": 9}]
        },
        "3-AUTO": {
          "mapId": 3,
          "requestedAlgorithm": "AUTO",
          "usedAlgorithm": "GREEDY",
          "recommendedAlgorithm": "GREEDY",
          "recommendReason": "집 12채 → 완전탐색 예상 5,748,019,200회 > 1억 회라 그리디(예상 144회)",
          "visitOrder": [3, 5, 7, 11, 10, 8, 6, 4, 2, 1, 9, 12],
          "totalDistance": 60,
          "timeComplexity": "O(K²)",
          "estimatedOperations": 144,
          "operations": 78,
          "elapsedMs": 0.005,
          "optimalGuaranteed": false,
          "path": [{"row": 0, "col": 0}, {"row": 1, "col": 0}, {"row": 2, "col": 0}, {"row": 2, "col": 1}, {"row": 2, "col": 0}, {"row": 3, "col": 0}, {"row": 4, "col": 0}, {"row": 4, "col": 1}, {"row": 4, "col": 2}, {"row": 5, "col": 2}, {"row": 6, "col": 2}, {"row": 6, "col": 1}, {"row": 6, "col": 0}, {"row": 7, "col": 0}, {"row": 8, "col": 0}, {"row": 9, "col": 0}, {"row": 9, "col": 1}, {"row": 9, "col": 2}, {"row": 8, "col": 2}, {"row": 8, "col": 3}, {"row": 8, "col": 4}, {"row": 9, "col": 4}, {"row": 9, "col": 5}, {"row": 9, "col": 6}, {"row": 8, "col": 6}, {"row": 8, "col": 7}, {"row": 7, "col": 7}, {"row": 6, "col": 7}, {"row": 6, "col": 8}, {"row": 6, "col": 7}, {"row": 6, "col": 6}, {"row": 6, "col": 5}, {"row": 5, "col": 5}, {"row": 4, "col": 5}, {"row": 4, "col": 6}, {"row": 4, "col": 7}, {"row": 4, "col": 8}, {"row": 4, "col": 9}, {"row": 4, "col": 10}, {"row": 3, "col": 10}, {"row": 2, "col": 10}, {"row": 2, "col": 11}, {"row": 1, "col": 11}, {"row": 0, "col": 11}, {"row": 0, "col": 10}, {"row": 0, "col": 9}, {"row": 0, "col": 10}, {"row": 0, "col": 11}, {"row": 1, "col": 11}, {"row": 2, "col": 11}, {"row": 3, "col": 11}, {"row": 4, "col": 11}, {"row": 4, "col": 10}, {"row": 5, "col": 10}, {"row": 6, "col": 10}, {"row": 7, "col": 10}, {"row": 7, "col": 11}, {"row": 8, "col": 11}, {"row": 8, "col": 10}, {"row": 8, "col": 9}, {"row": 9, "col": 9}]
        }
      },
      "errors": {
        "3-BRUTE_FORCE": {"code": "BRUTE_FORCE_TOO_SLOW", "message": "집 12채 → 완전탐색 예상 5,748,019,200회 > 1억 회 (약 57초). 그리디나 자동추천을 쓰세요"}
      }
    }
    """
}
