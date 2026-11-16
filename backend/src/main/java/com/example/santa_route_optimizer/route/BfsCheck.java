package com.example.santa_route_optimizer.route;

import java.util.List;

/**
 * 눈길 지도에서 "거리표를 BFS(칸 수)로 만들었다면?"을 다익스트라와 비교한 결과.
 * 같은 방문 순서 알고리즘(algorithm)으로 두 거리표를 각각 풀었다.
 *
 * @param bfsCellCount      BFS 거리표 기준 총 칸 수 (BFS 가 보기에 "가장 짧은" 값)
 * @param bfsTotalDistance  그 순서·그 길을 실제로 걸었을 때의 비용 (눈길 = 3)
 * @param dijkstraTotalDistance 다익스트라 거리표로 정한 순서의 비용 (정답)
 */
public record BfsCheck(
        Algorithm algorithm,
        List<Integer> bfsVisitOrder,
        int bfsCellCount,
        int bfsTotalDistance,
        List<Integer> dijkstraVisitOrder,
        int dijkstraTotalDistance
) {
}
