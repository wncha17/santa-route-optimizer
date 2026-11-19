package com.example.santa_route_optimizer.algorithm;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RoutePrefixSumTest {

    @Test
    @DisplayName("손으로 따라가기: S → 눈길 → H 는 누적 [0, 3, 4], 눈길 칸에서 집까지 구간 비용 1")
    void handExample() {
        char[][] grid = TestMaps.grid(new String[]{"S*H"});
        List<int[]> path = List.of(new int[]{0, 0}, new int[]{0, 1}, new int[]{0, 2});

        int[] prefix = RoutePrefixSum.build(grid, path);

        assertThat(prefix).containsExactly(0, 3, 4);
        assertThat(RoutePrefixSum.rangeCost(prefix, 0, 2)).isEqualTo(4);
        assertThat(RoutePrefixSum.rangeCost(prefix, 1, 2)).isEqualTo(1);
        assertThat(RoutePrefixSum.rangeCost(prefix, 1, 1)).isZero();
    }

    @Test
    @DisplayName("작은 마을 최적 순서 [2,3,1,4]: 구간 2·4·8·8, 누적 2·6·14·22 (눈길이 없어 누적 = 칸 수)")
    void smallVillageLegs() {
        Walk walk = walk(TestMaps.SMALL_VILLAGE, new int[]{2, 3, 1, 4}, false);

        assertThat(walk.legs()).containsExactly(2, 4, 8, 8);
        assertThat(walk.cumulative()).containsExactly(2, 6, 14, 22);
        for (int i = 0; i < walk.prefix().length; i++) {
            assertThat(walk.prefix()[i]).isEqualTo(i);
        }
    }

    @Test
    @DisplayName("눈보라 마을 최적 순서 [2,5,6,4,1,3]: 구간 3·3·8·3·3·11, 마지막 누적 = 총 비용 31")
    void snowstormLegs() {
        Walk walk = walk(TestMaps.SNOWSTORM_VILLAGE, new int[]{2, 5, 6, 4, 1, 3}, true);

        assertThat(walk.legs()).containsExactly(3, 3, 8, 3, 3, 11);
        assertThat(walk.cumulative()).containsExactly(3, 6, 14, 17, 20, 31);
        // 누적합으로 구한 구간 비용 = 거리표 값 (S→2, 2→5, ...)
        int[][] cost = TestMaps.costTable(TestMaps.SNOWSTORM_VILLAGE);
        assertThat(walk.legs()).containsExactly(cost[0][2], cost[2][5], cost[5][6], cost[6][4], cost[4][1], cost[1][3]);
    }

    @Test
    @DisplayName("구간 질문은 어떤 두 칸이든 누적합 뺄셈 = 직접 더한 값")
    void rangeCostMatchesDirectSum() {
        Walk walk = walk(TestMaps.SNOWSTORM_VILLAGE, new int[]{2, 5, 6, 4, 1, 3}, true);
        char[][] grid = TestMaps.grid(TestMaps.SNOWSTORM_VILLAGE);

        for (int from = 0; from < walk.path().size(); from++) {
            for (int to = from; to < walk.path().size(); to++) {
                int direct = 0;
                for (int i = from + 1; i <= to; i++) {
                    direct += GridDijkstra.moveCost(grid[walk.path().get(i)[0]][walk.path().get(i)[1]]);
                }
                assertThat(RoutePrefixSum.rangeCost(walk.prefix(), from, to)).isEqualTo(direct);
            }
        }
    }

    // ---- 도우미: 방문 순서대로 구간 최단 경로를 이어 붙이고 누적합을 만든다 (RouteService 와 같은 방식) ----

    private record Walk(List<int[]> path, int[] prefix, int[] legs, int[] cumulative) {
    }

    private static Walk walk(String[] rows, int[] order, boolean snow) {
        char[][] grid = TestMaps.grid(rows);
        int[][] points = TestMaps.points(rows);
        List<int[]> path = new ArrayList<>();
        path.add(points[0]);
        int[] stopIndices = new int[order.length];
        int previous = 0;
        for (int v = 0; v < order.length; v++) {
            List<int[]> segment = snow
                    ? GridDijkstra.shortestPath(grid, points[previous], points[order[v]])
                    : GridBfs.shortestPath(grid, points[previous], points[order[v]]);
            path.addAll(segment.subList(1, segment.size()));
            stopIndices[v] = path.size() - 1;
            previous = order[v];
        }

        int[] prefix = RoutePrefixSum.build(grid, path);
        int[] legs = new int[order.length];
        int[] cumulative = new int[order.length];
        int previousIndex = 0;
        for (int v = 0; v < order.length; v++) {
            legs[v] = RoutePrefixSum.rangeCost(prefix, previousIndex, stopIndices[v]);
            cumulative[v] = prefix[stopIndices[v]];
            previousIndex = stopIndices[v];
        }
        return new Walk(path, prefix, legs, cumulative);
    }
}
