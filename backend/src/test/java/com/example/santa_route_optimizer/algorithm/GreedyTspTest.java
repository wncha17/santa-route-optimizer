package com.example.santa_route_optimizer.algorithm;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GreedyTspTest {

    @Test
    @DisplayName("작은 마을: 그리디도 최적과 같은 22칸, 읽기 10회 = 4+3+2+1")
    void smallVillage() {
        TspResult result = GreedyTsp.solve(TestMaps.distanceTable(TestMaps.SMALL_VILLAGE));

        assertThat(result.getTotalDistance()).isEqualTo(22);
        assertThat(result.getOrder()).containsExactly(2, 3, 1, 4);
        assertThat(result.getOperations()).isEqualTo(10);
    }

    @Test
    @DisplayName("눈 마을: 그리디 32칸 — 최적(29칸)보다 3칸 길다")
    void snowVillageIsNotOptimal() {
        int[][] dist = TestMaps.distanceTable(TestMaps.SNOW_VILLAGE);

        TspResult greedy = GreedyTsp.solve(dist);

        assertThat(greedy.getTotalDistance()).isEqualTo(32);
        assertThat(greedy.getOrder()).containsExactly(4, 7, 5, 6, 3, 2, 1);
        assertThat(greedy.getTotalDistance()).isGreaterThan(BruteForceTsp.solve(dist).getTotalDistance());
    }

    @Test
    @DisplayName("큰 도시: 집 12채도 즉시, 60칸, 읽기 78회 = 12·13/2")
    void bigCity() {
        TspResult result = GreedyTsp.solve(TestMaps.distanceTable(TestMaps.BIG_CITY));

        assertThat(result.getTotalDistance()).isEqualTo(60);
        assertThat(result.getOrder()).containsExactly(3, 5, 7, 11, 10, 8, 6, 4, 2, 1, 9, 12);
        assertThat(result.getOperations()).isEqualTo(78);
    }

    @Test
    @DisplayName("거리가 같으면 번호가 작은 집")
    void tieBreaksBySmallerNumber() {
        int[][] dist = {
                {0, 1, 1},
                {1, 0, 1},
                {1, 1, 0}
        };

        assertThat(GreedyTsp.solve(dist).getOrder()).containsExactly(1, 2);
    }
}
