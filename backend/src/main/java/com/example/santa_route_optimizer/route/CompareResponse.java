package com.example.santa_route_optimizer.route;

import java.util.List;

/**
 * POST /api/routes/compare 응답.
 * optimalDistance = 최적을 보장하는 알고리즘(완전탐색 · 비트마스크 DP) 중 하나라도 실행됐을 때의 최적 거리. 없으면 null.
 * bfsCheck = 눈길 지도에서만 채운다. 눈길이 없으면 null.
 * mst = 썰매 도로 최소 연결 (크루스칼). 최적 경로의 하한이라 optimalDistance 가 없는 큰 지도에서도 그리디를 평가할 수 있다.
 */
public record CompareResponse(
        long mapId,
        int houseCount,
        Algorithm recommendedAlgorithm,
        String recommendReason,
        Integer optimalDistance,
        List<AlgorithmResult> results,
        DistanceAlgorithm distanceAlgorithm,
        String distanceComplexity,
        BfsCheck bfsCheck,
        MstResult mst
) {
}
