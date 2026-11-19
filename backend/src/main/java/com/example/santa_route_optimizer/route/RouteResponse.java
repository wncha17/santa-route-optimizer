package com.example.santa_route_optimizer.route;

import com.example.santa_route_optimizer.map.Point;
import java.util.List;

/**
 * 필드 설명은 docs/API.md "경로 탐색" 응답 표 참고.
 * totalDistance 는 이동 비용이다 (도로 1칸 = 1, 눈길 1칸 = 3). 눈길이 없는 지도에서는 칸 수와 같다.
 * cumulativeCosts[i] 는 출발점에서 path[i] 칸까지의 누적 비용(누적합)이다. iOS 산타 이동 애니메이션이 칸마다 걸리는 시간을 여기서 읽는다.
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
        List<Integer> cumulativeCosts,
        DeliverySchedule schedule,
        String timeComplexity,
        long estimatedOperations,
        long operations,
        double elapsedMs,
        boolean optimalGuaranteed,
        DistanceAlgorithm distanceAlgorithm,
        String distanceComplexity
) {
}
