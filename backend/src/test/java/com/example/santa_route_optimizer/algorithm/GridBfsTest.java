package com.example.santa_route_optimizer.algorithm;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GridBfsTest {

    @Test
    @DisplayName("작은 마을: 출발점과 집 4채 사이 거리표")
    void smallVillageDistanceTable() {
        int[][] table = TestMaps.distanceTable(TestMaps.SMALL_VILLAGE);

        //                     S   1   2   3   4
        assertThat(table).isDeepEqualTo(new int[][]{
                {0, 10, 2, 6, 10},  // S
                {10, 0, 8, 8, 8},   // 1
                {2, 8, 0, 4, 8},    // 2
                {6, 8, 4, 0, 8},    // 3
                {10, 8, 8, 8, 0}    // 4
        });
    }

    @Test
    @DisplayName("갈 수 없는 칸은 -1")
    void unreachableIsMinusOne() {
        String[] rows = {"S#H"};

        int[][] table = TestMaps.distanceTable(rows);

        assertThat(table[0][1]).isEqualTo(-1);
    }

    @Test
    @DisplayName("경로 복원: 길이는 거리+1, 한 칸씩 이어지고 건물을 지나지 않는다")
    void shortestPathIsValid() {
        char[][] grid = TestMaps.grid(TestMaps.SMALL_VILLAGE);
        int[][] points = TestMaps.points(TestMaps.SMALL_VILLAGE);

        List<int[]> path = GridBfs.shortestPath(grid, points[0], points[1]); // S → 1번 집 (거리 10)

        assertThat(path).hasSize(11);
        assertThat(path.get(0)).containsExactly(points[0]);
        assertThat(path.get(path.size() - 1)).containsExactly(points[1]);
        for (int i = 1; i < path.size(); i++) {
            int[] a = path.get(i - 1);
            int[] b = path.get(i);
            assertThat(Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1])).isEqualTo(1);
            assertThat(grid[b[0]][b[1]]).isNotEqualTo('#');
        }
    }

    @Test
    @DisplayName("경로 복원: 갈 수 없으면 빈 리스트")
    void shortestPathUnreachable() {
        char[][] grid = TestMaps.grid(new String[]{"S#H"});

        assertThat(GridBfs.shortestPath(grid, new int[]{0, 0}, new int[]{0, 2})).isEmpty();
    }
}
