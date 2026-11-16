package com.example.santa_route_optimizer.algorithm;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ReachabilityDfsTest {

    /** CP3 문서 와이어프레임의 "우리 동네": 4번 집이 건물(#)에 갇혀 있다. */
    static final String[] OUR_TOWN = {
            "S......H.",
            ".#...#...",
            "..**.**..",
            ".#**H**#.",
            "..**.**..",
            "...###...",
            "H..#H#..H"
    };

    @Test
    @DisplayName("더미 지도 4개는 모든 집에 갈 수 있다")
    void dummyMapsAreFullyReachable() {
        for (String[] map : List.of(TestMaps.SMALL_VILLAGE, TestMaps.SNOW_VILLAGE, TestMaps.BIG_CITY,
                TestMaps.SNOWSTORM_VILLAGE)) {
            assertThat(ReachabilityDfs.unreachableHouses(TestMaps.grid(map))).isEmpty();
        }
    }

    @Test
    @DisplayName("우리 동네: 건물에 둘러싸인 4번 집만 갈 수 없다")
    void ourTownHouseFourIsWalledIn() {
        assertThat(ReachabilityDfs.unreachableHouses(TestMaps.grid(OUR_TOWN))).containsExactly(4);
    }

    @Test
    @DisplayName("출발점이 건물에 막히면 모든 집에 갈 수 없다")
    void blockedStart() {
        String[] blocked = {"S#H", "##.", "H.."};

        assertThat(ReachabilityDfs.unreachableHouses(TestMaps.grid(blocked))).containsExactly(1, 2);
    }

    @Test
    @DisplayName("눈길은 비싸지만 막히지 않는다")
    void snowIsPassable() {
        assertThat(ReachabilityDfs.unreachableHouses(TestMaps.grid(new String[]{"S*H"}))).isEmpty();
    }

    @Test
    @DisplayName("집도 지나갈 수 있다: 1번 집을 지나야 2번 집에 간다")
    void housesArePassable() {
        String[] map = {"S#.", "H#H", "..."};

        assertThat(ReachabilityDfs.unreachableHouses(TestMaps.grid(map))).isEmpty();
    }

    @Test
    @DisplayName("칠해진 칸 수: 우리 동네는 건물이 아닌 54칸 중 53칸, 눈보라 마을은 59칸 모두")
    void visitedCellCount() {
        assertThat(countVisited(OUR_TOWN)).isEqualTo(53);
        assertThat(countVisited(TestMaps.SNOWSTORM_VILLAGE)).isEqualTo(59);
    }

    private static int countVisited(String[] rows) {
        char[][] grid = TestMaps.grid(rows);
        int[][] points = TestMaps.points(rows);
        boolean[][] visited = ReachabilityDfs.reachableFrom(grid, points[0][0], points[0][1]);
        int count = 0;
        for (boolean[] row : visited) {
            for (boolean v : row) {
                if (v) {
                    count++;
                }
            }
        }
        return count;
    }
}
