package com.example.santa_route_optimizer.algorithm;

import java.util.Arrays;

/**
 * 비트마스크 DP — 완전탐색이 반복하는 계산을 저장해서 최적을 훨씬 빨리 찾는다. (백준 2098 외판원 순회와 같은 틀)
 *
 * <p>핵심 아이디어
 * <ul>
 *   <li>상태 = (지금 있는 곳 cur, 지금까지 방문한 집 집합 visited).
 *       방문 순서가 달라도 "같은 집들을 돌고 같은 곳에 서 있으면" 남은 최소 거리는 같다.</li>
 *   <li>집합은 정수 하나의 비트로 표현한다. i번 집을 방문했으면 (i-1)번째 비트가 1.
 *       예) 집 4채, 1번·3번 방문 → 0b0101</li>
 *   <li>memo[cur][visited] = 그 상태에서 남은 집을 모두 도는 최소 거리. 한 번 계산하면 저장해 두고 다시 쓴다.</li>
 *   <li>최적 순서 복원: 출발점에서 번호 작은 집부터 "이 집으로 가도 최소 거리가 유지되나"를 확인하며 고른다.
 *       그래서 최적이 여러 개면 완전탐색처럼 사전순으로 가장 앞선 순서가 나온다.</li>
 * </ul>
 *
 * <p>시간복잡도: 상태 K·2^K개 × 상태마다 다음 집 후보 K개 = O(K²·2^K).
 * K=12면 완전탐색 약 57억 회 → DP 약 59만 회(공식). 메모리는 O(K·2^K).
 * 단, 집이 아주 적으면 표를 채우는 비용 때문에 가지치기한 완전탐색보다 느릴 수 있다. (집 4채: DP 58회, 완전탐색 54회)
 */
public final class BitmaskDpTsp {

    private static final int UNKNOWN = -1;

    private final int[][] dist;
    private final int k;
    private final int allVisited;   // 모든 집을 방문한 집합 = 하위 k비트가 모두 1
    private final int[][] memo;     // memo[cur][visited]
    private long operations;

    private BitmaskDpTsp(int[][] dist) {
        this.dist = dist;
        this.k = dist.length - 1;
        this.allVisited = (1 << k) - 1;
        this.memo = new int[k + 1][1 << k];
        for (int[] row : memo) {
            Arrays.fill(row, UNKNOWN);
        }
    }

    /**
     * @param dist (K+1)×(K+1) 거리표. 0번 = 출발점, 1..K번 = 집. 모든 집에 갈 수 있어야 한다.
     */
    public static TspResult solve(int[][] dist) {
        BitmaskDpTsp solver = new BitmaskDpTsp(dist);
        int best = solver.remaining(0, 0);
        return new TspResult(solver.restoreOrder(), best, solver.operations);
    }

    /** 공식으로 계산한 예상 연산 수 K²·2^K. */
    public static long estimatedOperations(int k) {
        return (long) k * k * (1L << k);
    }

    /** cur 에 서 있고 visited 를 방문했을 때, 남은 집을 모두 도는 최소 거리 */
    private int remaining(int cur, int visited) {
        if (visited == allVisited) {
            return 0; // 다 돌았다. 출발점으로 돌아가지 않으므로 0
        }
        if (memo[cur][visited] != UNKNOWN) {
            return memo[cur][visited]; // 이미 계산한 상태 → 바로 꺼내 쓴다 (DP의 핵심)
        }
        int best = Integer.MAX_VALUE;
        for (int next = 1; next <= k; next++) {
            int bit = 1 << (next - 1);
            if ((visited & bit) != 0) {
                continue; // 이미 방문한 집
            }
            operations++; // dist[cur][next] 읽기
            int cost = dist[cur][next] + remaining(next, visited | bit);
            if (cost < best) {
                best = cost;
            }
        }
        memo[cur][visited] = best;
        return best;
    }

    /** memo 를 따라가며 최적 순서를 복원한다. 번호 작은 집부터 확인 → 사전순으로 가장 앞선 최적 순서 */
    private int[] restoreOrder() {
        int[] order = new int[k];
        int cur = 0;
        int visited = 0;
        for (int step = 0; step < k; step++) {
            for (int next = 1; next <= k; next++) {
                int bit = 1 << (next - 1);
                if ((visited & bit) != 0) {
                    continue;
                }
                operations++; // dist[cur][next] 읽기
                // 이 집으로 가도 "남은 최소 거리"가 그대로면 최적 경로 위에 있다
                if (dist[cur][next] + remaining(next, visited | bit) == remaining(cur, visited)) {
                    order[step] = next;
                    cur = next;
                    visited |= bit;
                    break;
                }
            }
        }
        return order;
    }
}
