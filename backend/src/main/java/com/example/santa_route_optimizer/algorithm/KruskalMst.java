package com.example.santa_route_optimizer.algorithm;

import java.util.ArrayList;
import java.util.List;

/**
 * 크루스칼 MST(최소 신장 트리) + Union-Find — 썰매 도로 최소 연결.
 *
 * <p>문제: 출발점과 집 K채를 모두 잇는 썰매 전용 도로를 깔 때, 도로 비용의 합을 가장 작게.
 * 두 지점 사이 도로 비용 = 거리표 값 (격자 최단거리). 그래서 정점 K+1개, 간선 (K+1)·K/2개인 완전 그래프다.
 *
 * <p>핵심 아이디어 (코테 "크루스칼" 기본형)
 * <ul>
 *   <li>간선을 비용이 작은 순서로 정렬한다.</li>
 *   <li>하나씩 보면서 "두 끝이 아직 다른 덩어리"면 채택한다. 같은 덩어리면 사이클이 생기니 버린다.</li>
 *   <li>덩어리 판정은 Union-Find: find(x) = x 가 속한 덩어리의 대표, union(a, b) = 두 덩어리를 합치기.</li>
 *   <li>정점이 n개면 간선 n-1개를 채택한 순간 끝난다 (트리 완성).</li>
 *   <li>비용이 같으면 (from, to) 번호가 작은 간선을 먼저 본다. 그래서 답이 항상 같다.</li>
 * </ul>
 *
 * <p>왜 탐욕이 맞나 (컷 성질): 아직 안 이어진 두 덩어리를 잇는 간선 중 가장 싼 것은 어떤 MST 에든 들어갈 수 있다.
 * 같은 "탐욕"이라도 방문 순서 그리디(GreedyTsp)는 최적을 보장하지 못하지만, MST 크루스칼은 보장한다.
 *
 * <p>경로와의 관계: 산타 경로(출발점 → 모든 집, 복귀 없음)도 정점을 모두 잇는 신장 트리 중 하나다.
 * 그래서 MST 비용 ≤ 최적 경로 비용. 최적을 계산할 수 없는 큰 지도(19채)에서도 MST 로 "이보다 짧을 수 없다"는 하한을 안다.
 *
 * <p>시간복잡도: 간선 E = (K+1)·K/2 = O(K²). 정렬 O(E log E) = O(K² log K), Union-Find 는 거의 O(1)씩 (경로 압축).
 *
 * <p>코테 포인트
 * <ul>
 *   <li>find 는 경로 압축: parent[x] = find(parent[x]) 로 대표를 바로 가리키게 한다. 이게 없으면 한쪽으로 긴 사슬이 생겨 느려진다.</li>
 *   <li>간선은 int[]{from, to, cost} 로 담고 Comparator 로 정렬하는 형태가 가장 흔하다.</li>
 *   <li>채택한 간선 수가 n-1 이 아니면 그래프가 끊겨 있다 (모두 잇는 게 불가능).</li>
 *   <li>같이 풀 문제: 백준 1197 최소 스패닝 트리, 1647 도시 분할 계획, 프로그래머스 섬 연결하기, 백준 1717 집합의 표현(Union-Find).</li>
 * </ul>
 */
public final class KruskalMst {

    private KruskalMst() {
    }

    /**
     * @param edges          채택한 간선 {from, to, cost} (채택한 순서 = 비용 오름차순)
     * @param totalCost      채택한 간선 비용의 합
     * @param candidateEdges 후보 간선 수 (K+1)·K/2
     * @param examinedEdges  트리가 완성될 때까지 실제로 살펴본 간선 수
     */
    public record Result(List<int[]> edges, int totalCost, int candidateEdges, int examinedEdges) {
    }

    /**
     * @param dist (K+1)×(K+1) 거리표. 0번 = 출발점, 1..K번 = 집. 모든 지점끼리 갈 수 있어야 한다.
     */
    public static Result solve(int[][] dist) {
        int n = dist.length;

        // 1. 간선 목록 (i < j 만: 거리표가 대칭이라 한 번씩만)
        List<int[]> candidates = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                candidates.add(new int[]{i, j, dist[i][j]});
            }
        }

        // 2. 비용 오름차순, 같으면 from, to 가 작은 순
        candidates.sort((a, b) -> {
            if (a[2] != b[2]) {
                return Integer.compare(a[2], b[2]);
            }
            if (a[0] != b[0]) {
                return Integer.compare(a[0], b[0]);
            }
            return Integer.compare(a[1], b[1]);
        });

        // 3. 싼 간선부터, 다른 덩어리를 잇는 것만 채택
        int[] parent = new int[n];
        for (int i = 0; i < n; i++) {
            parent[i] = i; // 처음엔 모두 자기 혼자 덩어리
        }
        List<int[]> chosen = new ArrayList<>();
        int total = 0;
        int examined = 0;
        for (int[] edge : candidates) {
            if (chosen.size() == n - 1) {
                break; // 트리 완성
            }
            examined++;
            if (union(parent, edge[0], edge[1])) {
                chosen.add(edge);
                total += edge[2];
            }
        }
        return new Result(chosen, total, candidates.size(), examined);
    }

    /** x 가 속한 덩어리의 대표. 찾으면서 지나온 칸이 대표를 바로 가리키게 한다 (경로 압축). */
    static int find(int[] parent, int x) {
        if (parent[x] == x) {
            return x;
        }
        parent[x] = find(parent, parent[x]);
        return parent[x];
    }

    /** a, b 의 덩어리를 합친다. 이미 같은 덩어리면(이으면 사이클) false. */
    static boolean union(int[] parent, int a, int b) {
        int rootA = find(parent, a);
        int rootB = find(parent, b);
        if (rootA == rootB) {
            return false;
        }
        parent[rootB] = rootA;
        return true;
    }
}
