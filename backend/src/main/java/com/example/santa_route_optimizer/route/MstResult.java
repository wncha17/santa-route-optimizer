package com.example.santa_route_optimizer.route;

import com.example.santa_route_optimizer.map.Point;
import java.util.List;

/**
 * 썰매 도로 최소 연결 (크루스칼 MST). 출발점과 모든 집을 잇는 도로 비용의 최소 합.
 * 산타 경로도 모든 지점을 잇는 신장 트리 중 하나라서, totalCost 는 어떤 경로보다도 짧거나 같다 (최적 경로의 하한).
 *
 * @param totalCost      도로 비용 합
 * @param roads          채택한 도로 (비용 오름차순). from/to: 0 = 출발점, 1..K = 집 번호
 * @param timeComplexity O(K²·log K): 후보 간선 (K+1)·K/2개 정렬
 * @param candidateEdges 후보 간선 수
 * @param examinedEdges  트리가 완성될 때까지 살펴본 간선 수
 * @param elapsedMs      크루스칼 실행 시간 (도로 경로 복원은 빼고)
 */
public record MstResult(
        int totalCost,
        List<Road> roads,
        String timeComplexity,
        int candidateEdges,
        int examinedEdges,
        double elapsedMs
) {

    /** 도로 하나. path 는 from 에서 to 까지 실제로 지나가는 칸 (양 끝 포함). */
    public record Road(int from, int to, int cost, List<Point> path) {
    }
}
