package com.example.santa_route_optimizer.algorithm;

/**
 * 완전탐색(백트래킹) — 방문 순서 K!가지를 모두 따져서 최적을 보장한다.
 *
 * <p>핵심 아이디어 (코테 "순열 백트래킹" 기본형)
 * <ul>
 *   <li>visited[] 로 고른 집을 표시 → 재귀로 다음 집 고르기 → 돌아오면 표시 해제</li>
 *   <li>지금까지의 거리(sum)를 인자로 들고 내려간다. 순열을 다 만든 뒤 다시 더하지 않는다.</li>
 *   <li>가지치기: 중간 거리가 이미 지금까지의 최선 이상이면 더 내려가 볼 필요가 없다.</li>
 *   <li>번호 작은 집부터 시도하므로 순열이 사전순으로 나온다. "더 짧을 때만" 갱신하면
 *       최적이 여러 개일 때 사전순으로 가장 앞선 순서가 남는다.</li>
 * </ul>
 *
 * <p>시간복잡도: O(K!·K) — 순열 K!개 × 순열마다 거리 K번 (공식 기준).
 * 실제로 거리표를 읽는 횟수는 부분합 재사용과 가지치기 덕분에 훨씬 적다.
 * 예) 집 4채: 공식 96회, 가지치기 없는 백트래킹 64회, 가지치기 54회
 */
public final class BruteForceTsp {

    private final int[][] dist;
    private final int k;
    private final boolean[] visited;
    private final int[] current;

    private int[] bestOrder;
    private int bestDistance = Integer.MAX_VALUE;
    private long operations;

    private BruteForceTsp(int[][] dist) {
        this.dist = dist;
        this.k = dist.length - 1;
        this.visited = new boolean[k + 1];
        this.current = new int[k];
        this.bestOrder = new int[k];
    }

    /**
     * @param dist (K+1)×(K+1) 거리표. 0번 = 출발점, 1..K번 = 집. 모든 집에 갈 수 있어야 한다.
     */
    public static TspResult solve(int[][] dist) {
        BruteForceTsp solver = new BruteForceTsp(dist);
        solver.dfs(0, 0, 0);
        return new TspResult(solver.bestOrder, solver.bestDistance, solver.operations);
    }

    /** 공식으로 계산한 예상 연산 수 K!·K. (집은 최대 19채: 19!·19 ≈ 2.3×10^18 은 long 범위 안이다) */
    public static long estimatedOperations(int k) {
        long factorial = 1;
        for (int i = 2; i <= k; i++) {
            factorial *= i;
        }
        return factorial * k;
    }

    /**
     * @param depth 지금까지 방문한 집 수
     * @param last  마지막으로 있던 곳 (0 = 출발점)
     * @param sum   지금까지 이동 거리
     */
    private void dfs(int depth, int last, int sum) {
        if (depth == k) {
            if (sum < bestDistance) { // 같으면 갱신하지 않음 → 사전순으로 먼저 찾은 순서 유지
                bestDistance = sum;
                bestOrder = current.clone();
            }
            return;
        }
        for (int next = 1; next <= k; next++) {
            if (visited[next]) {
                continue;
            }
            operations++; // dist[last][next] 읽기
            int nextSum = sum + dist[last][next];
            if (nextSum >= bestDistance) {
                continue; // 가지치기: 이 길로는 지금 최선보다 짧아질 수 없다
            }
            visited[next] = true;
            current[depth] = next;
            dfs(depth + 1, next, nextSum);
            visited[next] = false; // 되돌리기 (백트래킹)
        }
    }
}
