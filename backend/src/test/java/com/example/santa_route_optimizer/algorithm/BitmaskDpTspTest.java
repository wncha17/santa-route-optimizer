package com.example.santa_route_optimizer.algorithm;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BitmaskDpTspTest {

    @Test
    @DisplayName("작은 마을: 완전탐색과 같은 22칸 [2,3,1,4], 거리표 58번 읽음 (작은 K에서는 완전탐색 54회보다 많다)")
    void smallVillage() {
        TspResult result = BitmaskDpTsp.solve(TestMaps.distanceTable(TestMaps.SMALL_VILLAGE));

        assertThat(result.getTotalDistance()).isEqualTo(22);
        assertThat(result.getOrder()).containsExactly(2, 3, 1, 4);
        assertThat(result.getOperations()).isEqualTo(58);
    }

    @Test
    @DisplayName("눈 마을: 완전탐색과 같은 29칸, 같은 순서")
    void snowVillageMatchesBruteForce() {
        int[][] dist = TestMaps.distanceTable(TestMaps.SNOW_VILLAGE);

        TspResult dp = BitmaskDpTsp.solve(dist);
        TspResult bruteForce = BruteForceTsp.solve(dist);

        assertThat(dp.getTotalDistance()).isEqualTo(29);
        assertThat(dp.getOrder()).containsExactly(bruteForce.getOrder());
        assertThat(dp.getOperations()).isEqualTo(1369);
    }

    @Test
    @DisplayName("큰 도시: 최적 53칸 — 그리디(60칸)보다 7칸 짧다. 거리표 135,228번 읽음 (공식 589,824회)")
    void bigCity() {
        int[][] dist = TestMaps.distanceTable(TestMaps.BIG_CITY);

        TspResult result = BitmaskDpTsp.solve(dist);

        assertThat(result.getTotalDistance()).isEqualTo(53);
        assertThat(result.getOrder()).containsExactly(3, 5, 7, 11, 6, 8, 10, 12, 9, 4, 2, 1);
        assertThat(result.getOperations()).isEqualTo(135_228);
        assertThat(result.getTotalDistance()).isLessThan(GreedyTsp.solve(dist).getTotalDistance());
    }

    @Test
    @DisplayName("최적이 여러 개면 사전순으로 가장 앞선 순서")
    void tieBreaksLexicographically() {
        int[][] dist = {
                {0, 1, 1},
                {1, 0, 1},
                {1, 1, 0}
        };

        assertThat(BitmaskDpTsp.solve(dist).getOrder()).containsExactly(1, 2);
    }

    @Test
    @DisplayName("예상 연산 수 K²·2^K")
    void estimatedOperations() {
        assertThat(BitmaskDpTsp.estimatedOperations(4)).isEqualTo(256L);
        assertThat(BitmaskDpTsp.estimatedOperations(12)).isEqualTo(589_824L);
        assertThat(BitmaskDpTsp.estimatedOperations(18)).isEqualTo(84_934_656L);
        assertThat(BitmaskDpTsp.estimatedOperations(19)).isEqualTo(189_267_968L);
    }
}
