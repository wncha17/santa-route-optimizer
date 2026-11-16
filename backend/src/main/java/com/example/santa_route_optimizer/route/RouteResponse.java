package com.example.santa_route_optimizer.route;

import com.example.santa_route_optimizer.map.Point;
import java.util.List;

/**
 * 필드 설명은 docs/API.md "경로 탐색" 응답 표 참고.
 * totalDistance 는 이동 비용이다 (도로 1칸 = 1, 눈길 1칸 = 3). 눈길이 없는 지도에서는 칸 수와 같다.
 */
public record RouteResponse(
        long mapId,
        Algorithm requestedAlgorithm,
        Algorithm usedAlgorithm,
        Algorithm recommendedAlgorithm,
        String recommendReason,
        List<Integer> visitOrder,
        int totalDistance,
        List<Point> path,
        String timeComplexity,
        long estimatedOperations,
        long operations,
        double elapsedMs,
        boolean optimalGuaranteed,
        DistanceAlgorithm distanceAlgorithm,
        String distanceComplexity
) {
}
