package com.example.santa_route_optimizer.algorithm;

/** 방문 순서 알고리즘의 결과. */
public final class TspResult {

    private final int[] order;        // 방문한 집 번호 (1..K), 출발점 제외
    private final int totalDistance;  // 총 이동 칸 수
    private final long operations;    // 거리표 dist[i][j]를 읽은 횟수

    public TspResult(int[] order, int totalDistance, long operations) {
        this.order = order.clone();
        this.totalDistance = totalDistance;
        this.operations = operations;
    }

    public int[] getOrder() {
        return order.clone();
    }

    public int getTotalDistance() {
        return totalDistance;
    }

    public long getOperations() {
        return operations;
    }
}
