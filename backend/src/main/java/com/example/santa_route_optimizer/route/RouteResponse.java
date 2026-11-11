package com.example.santa_route_optimizer.route;

import com.example.santa_route_optimizer.map.Point;
import java.util.List;

/** 필드 설명은 docs/API.md "경로 탐색" 응답 표 참고. */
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
        boolean optimalGuaranteed
) {
}
