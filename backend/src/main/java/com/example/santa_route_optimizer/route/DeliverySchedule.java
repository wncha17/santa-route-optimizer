package com.example.santa_route_optimizer.route;

import java.util.List;

/**
 * 배달 일정: 산타는 12/24 22:00에 출발하고, 이동 비용 1마다 5분이 걸린다 (눈길 1칸 = 15분).
 * 구간 비용과 누적 비용은 경로의 누적합(RoutePrefixSum)에서 뺄셈 한 번으로 구한다.
 */
public record DeliverySchedule(
        String departureTime,
        int minutesPerCost,
        List<Stop> stops
) {

    /**
     * @param visit              몇 번째로 들르는지 (1부터)
     * @param house              집 번호
     * @param pathIndex          path 에서 이 집에 도착하는 칸의 위치
     * @param legDistance        바로 앞 정류장(출발점 또는 앞 집)에서 이 집까지의 비용
     * @param cumulativeDistance 출발점에서 이 집까지의 누적 비용. 마지막 집은 totalDistance 와 같다
     * @param arrivalMinutes     출발 후 몇 분 뒤 도착하는지 = cumulativeDistance × minutesPerCost
     * @param arrivalTime        도착 예정 시각 (예: "12/24 22:10", 자정을 넘기면 "12/25 00:35")
     */
    public record Stop(
            int visit,
            int house,
            int pathIndex,
            int legDistance,
            int cumulativeDistance,
            int arrivalMinutes,
            String arrivalTime
    ) {
    }
}
