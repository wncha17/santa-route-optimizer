package com.example.santa_route_optimizer.algorithm;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GridDijkstraTest {

    @Test
    @DisplayName("눈보라 마을: 출발점과 집 6채 사이 비용표 (눈길 1칸 = 3)")
    void snowstormCostTable() {
        int[][] table = TestMaps.costTable(TestMaps.SNOWSTORM_VILLAGE);

        //                     S   1   2   3   4   5   6
        assertThat(table).isDeepEqualTo(new int[][]{
                {0, 8, 3, 11, 11, 6, 14},   // S
                {8, 0, 11, 11, 3, 14, 6},   // 1
                {3, 11, 0, 10, 14, 3, 11},  // 2
                {11, 11, 10, 0, 10, 11, 11}, // 3 (호수 한가운데)
                {11, 3, 14, 10, 0, 11, 3},  // 4
                {6, 14, 3, 11, 11, 0, 8},   // 5
                {14, 6, 11, 11, 3, 8, 0}    // 6
        });
    }

    @Test
    @DisplayName("BFS 칸 수와 다르다: 2번 집 → 가운데 3번 집은 4칸이지만 비용은 10 (눈길 3칸)")
    void costDiffersFromCellCount() {
        int[][] cells = TestMaps.distanceTable(TestMaps.SNOWSTORM_VILLAGE);
        int[][] cost = TestMaps.costTable(TestMaps.SNOWSTORM_VILLAGE);

        assertThat(cells[2][3]).isEqualTo(4);
        assertThat(cost[2][3]).isEqualTo(10);
        // 출발점 → 3번: BFS 는 7칸짜리 길을 찾지만, 가장 싼 비용은 11
        assertThat(cells[0][3]).isEqualTo(7);
        assertThat(cost[0][3]).isEqualTo(11);
    }

    @Test
    @DisplayName("BFS 가 찾은 길(칸 수 최소)은 비싸다: 5번 → 3번 BFS 경로 비용 13, 다익스트라 경로 비용 11")
    void bfsPathIsMoreExpensive() {
        char[][] grid = TestMaps.grid(TestMaps.SNOWSTORM_VILLAGE);
        int[][] points = TestMaps.points(TestMaps.SNOWSTORM_VILLAGE);

        List<int[]> bfsPath = GridBfs.shortestPath(grid, points[5], points[3]);
        List<int[]> dijkstraPath = GridDijkstra.shortestPath(grid, points[5], points[3]);

        assertThat(bfsPath).hasSize(8); // 7칸 이동
        assertThat(GridDijkstra.pathCost(grid, bfsPath)).isEqualTo(13);
        assertThat(GridDijkstra.pathCost(grid, dijkstraPath)).isEqualTo(11);
    }

    @Test
    @DisplayName("경로 복원: 비용표의 값과 같고, 한 칸씩 이어지고, 건물을 지나지 않는다")
    void shortestPathIsValid() {
        char[][] grid = TestMaps.grid(TestMaps.SNOWSTORM_VILLAGE);
        int[][] points = TestMaps.points(TestMaps.SNOWSTORM_VILLAGE);
        int[][] table = TestMaps.costTable(TestMaps.SNOWSTORM_VILLAGE);

        for (int i = 0; i < points.length; i++) {
            for (int j = 0; j < points.length; j++) {
                List<int[]> path = GridDijkstra.shortestPath(grid, points[i], points[j]);
                assertThat(path.get(0)).containsExactly(points[i]);
                assertThat(path.get(path.size() - 1)).containsExactly(points[j]);
                assertThat(GridDijkstra.pathCost(grid, path)).isEqualTo(table[i][j]);
                for (int s = 1; s < path.size(); s++) {
                    int[] a = path.get(s - 1);
                    int[] b = path.get(s);
                    assertThat(Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1])).isEqualTo(1);
                    assertThat(grid[b[0]][b[1]]).isNotEqualTo('#');
                }
            }
        }
    }

    @Test
    @DisplayName("눈길이 없으면 다익스트라 = BFS (비용이 모두 1이면 칸 수 = 비용)")
    void sameAsBfsWithoutSnow() {
        for (String[] map : List.of(TestMaps.SMALL_VILLAGE, TestMaps.SNOW_VILLAGE, TestMaps.BIG_CITY)) {
            assertThat(TestMaps.costTable(map)).isDeepEqualTo(TestMaps.distanceTable(map));
        }
    }

    @Test
    @DisplayName("갈 수 없으면 -1, 경로는 빈 리스트")
    void unreachable() {
        String[] rows = {"S#H"};

        assertThat(TestMaps.costTable(rows)[0][1]).isEqualTo(-1);
        assertThat(GridDijkstra.shortestPath(TestMaps.grid(rows), new int[]{0, 0}, new int[]{0, 2})).isEmpty();
    }

    @Test
    @DisplayName("눈보라 마을: 비용표로 순서를 정하면 31 — 완전탐색 · DP · 그리디 모두 같은 답")
    void tspOnCostTable() {
        int[][] cost = TestMaps.costTable(TestMaps.SNOWSTORM_VILLAGE);

        TspResult bruteForce = BruteForceTsp.solve(cost);
        TspResult dp = BitmaskDpTsp.solve(cost);
        TspResult greedy = GreedyTsp.solve(cost);

        assertThat(bruteForce.getTotalDistance()).isEqualTo(31);
        assertThat(bruteForce.getOrder()).containsExactly(2, 5, 6, 4, 1, 3);
        assertThat(bruteForce.getOperations()).isEqualTo(684);
        assertThat(dp.getOrder()).containsExactly(bruteForce.getOrder());
        assertThat(dp.getOperations()).isEqualTo(501);
        assertThat(greedy.getTotalDistance()).isEqualTo(31);
        assertThat(greedy.getOperations()).isEqualTo(21);
    }

    @Test
    @DisplayName("눈보라 마을: BFS 칸 수표로 순서를 정하면 26칸이지만, 그 길의 실제 비용은 36 (5 손해)")
    void tspOnCellTableCostsMore() {
        char[][] grid = TestMaps.grid(TestMaps.SNOWSTORM_VILLAGE);
        int[][] points = TestMaps.points(TestMaps.SNOWSTORM_VILLAGE);

        TspResult byCells = BruteForceTsp.solve(TestMaps.distanceTable(TestMaps.SNOWSTORM_VILLAGE));
        int realCost = 0;
        int previous = 0;
        for (int house : byCells.getOrder()) {
            realCost += GridDijkstra.pathCost(grid, GridBfs.shortestPath(grid, points[previous], points[house]));
            previous = house;
        }

        assertThat(byCells.getOrder()).containsExactly(2, 5, 3, 1, 4, 6);
        assertThat(byCells.getTotalDistance()).isEqualTo(26);
        assertThat(realCost).isEqualTo(36);
    }
}
