package com.example.santa_route_optimizer.algorithm;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class KruskalMstTest {

    @Test
    @DisplayName("손으로 따라가기: 정점 4개, 비용 1·2·3 간선을 채택하고 사이클을 만드는 2를 버린다")
    void handExample() {
        //      0   1   2   3
        int[][] dist = {
                {0, 1, 2, 5},
                {1, 0, 2, 4},
                {2, 2, 0, 3},
                {5, 4, 3, 0}
        };
        // 정렬: (0,1,1) (0,2,2) (1,2,2) (2,3,3) (1,3,4) (0,3,5)
        // (0,1) 채택 → (0,2) 채택 → (1,2) 는 0-1-2 가 이미 한 덩어리라 버림 → (2,3) 채택, 3개라 끝
        KruskalMst.Result result = KruskalMst.solve(dist);

        assertThat(edges(result)).containsExactly("0-1:1", "0-2:2", "2-3:3");
        assertThat(result.totalCost()).isEqualTo(6);
        assertThat(result.candidateEdges()).isEqualTo(6);
        assertThat(result.examinedEdges()).isEqualTo(4);
    }

    @Test
    @DisplayName("Union-Find: 합친 뒤 find 는 같은 대표, 경로 압축으로 대표를 바로 가리킨다")
    void unionFind() {
        int[] parent = {0, 1, 2, 3, 4};

        assertThat(KruskalMst.union(parent, 0, 1)).isTrue();
        assertThat(KruskalMst.union(parent, 1, 2)).isTrue();
        assertThat(KruskalMst.union(parent, 3, 4)).isTrue();
        assertThat(KruskalMst.union(parent, 0, 2)).isFalse(); // 이미 같은 덩어리 → 이으면 사이클

        assertThat(KruskalMst.find(parent, 2)).isEqualTo(KruskalMst.find(parent, 0));
        assertThat(KruskalMst.find(parent, 4)).isNotEqualTo(KruskalMst.find(parent, 0));
        assertThat(parent[2]).isEqualTo(KruskalMst.find(parent, 0)); // 압축 후 대표를 바로 가리킴
    }

    @Test
    @DisplayName("작은 마을: MST 22 = 최적 경로 22 (최적 경로가 곧 MST)")
    void smallVillage() {
        KruskalMst.Result result = KruskalMst.solve(TestMaps.distanceTable(TestMaps.SMALL_VILLAGE));

        assertThat(edges(result)).containsExactly("0-2:2", "2-3:4", "1-2:8", "1-4:8");
        assertThat(result.totalCost()).isEqualTo(22);
        assertThat(result.examinedEdges()).isEqualTo(6);
    }

    @Test
    @DisplayName("눈 마을: MST 24 ≤ 최적 29 < 그리디 32")
    void snowVillage() {
        KruskalMst.Result result = KruskalMst.solve(TestMaps.distanceTable(TestMaps.SNOW_VILLAGE));

        assertThat(edges(result)).containsExactly("0-4:3", "0-5:3", "2-3:3", "5-6:3", "0-1:4", "3-6:4", "4-7:4");
        assertThat(result.totalCost()).isEqualTo(24);
        assertThat(result.examinedEdges()).isEqualTo(7);
    }

    @Test
    @DisplayName("큰 도시: MST 52 ≤ DP 최적 53, 후보 78개 중 27개만 보고 끝")
    void bigCity() {
        KruskalMst.Result result = KruskalMst.solve(TestMaps.distanceTable(TestMaps.BIG_CITY));

        assertThat(result.totalCost()).isEqualTo(52);
        assertThat(result.edges()).hasSize(12);
        assertThat(result.candidateEdges()).isEqualTo(78);
        assertThat(result.examinedEdges()).isEqualTo(27);
    }

    @Test
    @DisplayName("눈보라 마을(다익스트라 비용표): MST 30 ≤ 최적 31")
    void snowstorm() {
        KruskalMst.Result result = KruskalMst.solve(TestMaps.costTable(TestMaps.SNOWSTORM_VILLAGE));

        assertThat(edges(result)).containsExactly("0-2:3", "1-4:3", "2-5:3", "4-6:3", "0-1:8", "2-3:10");
        assertThat(result.totalCost()).isEqualTo(30);
    }

    @Test
    @DisplayName("MST 는 최적 경로의 하한: 네 지도 모두 MST ≤ 완전탐색 · DP 최적")
    void lowerBoundOfOptimalRoute() {
        int[][][] tables = {
                TestMaps.distanceTable(TestMaps.SMALL_VILLAGE),
                TestMaps.distanceTable(TestMaps.SNOW_VILLAGE),
                TestMaps.distanceTable(TestMaps.BIG_CITY),
                TestMaps.costTable(TestMaps.SNOWSTORM_VILLAGE)
        };
        for (int[][] dist : tables) {
            int mst = KruskalMst.solve(dist).totalCost();
            int optimal = BitmaskDpTsp.solve(dist).getTotalDistance();
            assertThat(mst).isLessThanOrEqualTo(optimal);
        }
    }

    private static List<String> edges(KruskalMst.Result result) {
        return result.edges().stream().map(e -> e[0] + "-" + e[1] + ":" + e[2]).toList();
    }
}
