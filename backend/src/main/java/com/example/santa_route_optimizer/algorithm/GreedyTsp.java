package com.example.santa_route_optimizer.algorithm;

/**
 * 그리디(최근접 이웃) — 지금 위치에서 가장 가까운 집으로 간다.
 *
 * <p>핵심 아이디어
 * <ul>
 *   <li>매 단계 "지금 가장 좋아 보이는 선택"만 하고 되돌아보지 않는다.</li>
 *   <li>빠르지만 최적을 보장하지 않는다. 가까운 집만 따라가다 멀리 남은 집으로 되돌아오게 될 수 있다.
 *       (눈 마을: 그리디 32칸, 최적 29칸)</li>
 *   <li>거리가 같으면 번호가 작은 집을 고른다. (먼저 본 후보를 "더 짧을 때만" 바꾼다)</li>
 * </ul>
 *
 * <p>시간복잡도: K번 고르기 × 매번 후보 최대 K개 = O(K²).
 * 실제로 읽는 횟수는 K + (K-1) + ... + 1 = K(K+1)/2.
 */
public final class GreedyTsp {

    private GreedyTsp() {
    }

    /**
     * @param dist (K+1)×(K+1) 거리표. 0번 = 출발점, 1..K번 = 집. 모든 집에 갈 수 있어야 한다.
     */
    public static TspResult solve(int[][] dist) {
        int k = dist.length - 1;
        boolean[] visited = new boolean[k + 1];
        int[] order = new int[k];
        int current = 0;
        int total = 0;
        long operations = 0;

        for (int step = 0; step < k; step++) {
            int nearest = -1;
            int nearestDistance = Integer.MAX_VALUE;
            for (int house = 1; house <= k; house++) {
                if (visited[house]) {
                    continue;
                }
                operations++; // dist[current][house] 읽기
                int d = dist[current][house];
                if (d < nearestDistance) { // 같으면 바꾸지 않음 → 번호 작은 집 유지
                    nearest = house;
                    nearestDistance = d;
                }
            }
            visited[nearest] = true;
            order[step] = nearest;
            total += nearestDistance;
            current = nearest;
        }
        return new TspResult(order, total, operations);
    }

    /** 공식으로 계산한 예상 연산 수 K². */
    public static long estimatedOperations(int k) {
        return (long) k * k;
    }
}
