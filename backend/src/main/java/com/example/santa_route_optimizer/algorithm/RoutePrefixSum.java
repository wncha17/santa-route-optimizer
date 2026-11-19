package com.example.santa_route_optimizer.algorithm;

import java.util.List;

/**
 * 누적합(prefix sum) — 경로를 따라가며 "여기까지 오는 데 든 비용"을 미리 더해 둔다.
 *
 * <p>왜 필요한가
 * <ul>
 *   <li>"3번째로 들른 집에서 5번째로 들른 집까지 비용은?" 같은 구간 질문을 받을 때마다 칸 비용을 다시 더하면
 *       질문 하나에 O(L)이 든다. (L = 경로 칸 수)</li>
 *   <li>한 번 O(L)로 누적합을 만들어 두면, 어떤 구간이든 뺄셈 한 번 O(1)로 답한다.</li>
 * </ul>
 *
 * <p>핵심 아이디어 (코테 "구간 합" 기본형)
 * <ul>
 *   <li>prefix[i] = 출발점에서 path[i] 칸까지 오는 데 든 비용. prefix[0] = 0 (출발 칸은 세지 않는다).</li>
 *   <li>prefix[i] = prefix[i-1] + (path[i] 칸에 들어가는 비용). 도로 1, 눈길 3.</li>
 *   <li>path[a] → path[b] 구간 비용 = prefix[b] - prefix[a]. (a ≤ b)</li>
 * </ul>
 *
 * <p>시간복잡도: 만들기 O(L), 구간 질문 하나 O(1). 질문이 Q개면 O(L + Q) (매번 더하면 O(L·Q)).
 *
 * <p>코테 포인트
 * <ul>
 *   <li>보통 문제는 배열 a[1..n]에 prefix[0] = 0, prefix[i] = prefix[i-1] + a[i]로 잡고
 *       [l, r] 합 = prefix[r] - prefix[l-1]. 여기서는 path[0](출발 칸)의 비용이 0이라 a[i] = path[i] 비용인 셈이고,
 *       "a 칸에서 b 칸까지 이동" = a+1..b 칸에 들어가는 비용의 합 = prefix[b] - prefix[a].</li>
 *   <li>합이 int 범위를 넘을 수 있으면 long 배열로 만든다. (여기서는 15×15 지도라 int 로 충분)</li>
 *   <li>같이 풀 문제: 백준 11659 구간 합 구하기 4, 11660 구간 합 구하기 5(2차원), 프로그래머스 연속 부분 수열 합.</li>
 * </ul>
 */
public final class RoutePrefixSum {

    private RoutePrefixSum() {
    }

    /** prefix[i] = 출발점(path[0])에서 path[i]까지 오는 비용. 길이는 path 와 같다. O(L) */
    public static int[] build(char[][] grid, List<int[]> path) {
        int[] prefix = new int[path.size()];
        for (int i = 1; i < path.size(); i++) {
            int[] cell = path.get(i);
            prefix[i] = prefix[i - 1] + GridDijkstra.moveCost(grid[cell[0]][cell[1]]);
        }
        return prefix;
    }

    /** path[from] → path[to] 구간 비용. O(1) */
    public static int rangeCost(int[] prefix, int from, int to) {
        return prefix[to] - prefix[from];
    }
}
