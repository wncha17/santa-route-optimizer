package com.example.santa_route_optimizer.algorithm;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BruteForceTspTest {

    @Test
    @DisplayName("작은 마을: 최적 22칸, 순서 2→3→1→4, 거리표 54번 읽음 (공식 96회)")
    void smallVillage() {
        TspResult result = BruteForceTsp.solve(TestMaps.distanceTable(TestMaps.SMALL_VILLAGE));

        assertThat(result.getTotalDistance()).isEqualTo(22);
        assertThat(result.getOrder()).containsExactly(2, 3, 1, 4);
        assertThat(result.getOperations()).isEqualTo(54);
    }

    @Test
    @DisplayName("눈 마을: 최적 29칸, 가지치기로 3,365번만 읽음 (공식 35,280회)")
    void snowVillage() {
        TspResult result = BruteForceTsp.solve(TestMaps.distanceTable(TestMaps.SNOW_VILLAGE));

        assertThat(result.getTotalDistance()).isEqualTo(29);
        assertThat(result.getOrder()).containsExactly(1, 4, 7, 5, 6, 3, 2);
        assertThat(result.getOperations()).isEqualTo(3365);
    }

    @Test
    @DisplayName("최적이 여러 개면 사전순으로 가장 앞선 순서")
    void tieBreaksLexicographically() {
        // 어느 순서로 가도 총 2칸: [1, 2] 와 [2, 1] 이 동률
        int[][] dist = {
                {0, 1, 1},
                {1, 0, 1},
                {1, 1, 0}
        };

        assertThat(BruteForceTsp.solve(dist).getOrder()).containsExactly(1, 2);
    }

    @Test
    @DisplayName("예상 연산 수 K!·K")
    void estimatedOperations() {
        assertThat(BruteForceTsp.estimatedOperations(4)).isEqualTo(96L);
        assertThat(BruteForceTsp.estimatedOperations(10)).isEqualTo(36_288_000L);
        assertThat(BruteForceTsp.estimatedOperations(12)).isEqualTo(5_748_019_200L);
    }
}
