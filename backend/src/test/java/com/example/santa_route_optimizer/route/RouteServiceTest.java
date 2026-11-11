package com.example.santa_route_optimizer.route;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.santa_route_optimizer.algorithm.TestMaps;
import com.example.santa_route_optimizer.common.ApiException;
import com.example.santa_route_optimizer.common.ErrorCode;
import com.example.santa_route_optimizer.map.GridMap;
import com.example.santa_route_optimizer.map.MapRepository;
import com.example.santa_route_optimizer.map.MapService;
import com.example.santa_route_optimizer.map.Point;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RouteServiceTest {

    private MapService mapService;
    private RouteService routeService;
    private long smallId;
    private long snowId;
    private long cityId;

    @BeforeEach
    void setUp() {
        mapService = new MapService(new MapRepository());
        routeService = new RouteService(mapService);
        smallId = mapService.create("작은 마을", List.of(TestMaps.SMALL_VILLAGE)).getId();
        snowId = mapService.create("눈 마을", List.of(TestMaps.SNOW_VILLAGE)).getId();
        cityId = mapService.create("큰 도시", List.of(TestMaps.BIG_CITY)).getId();
    }

    @Test
    @DisplayName("작은 마을 + AUTO → 완전탐색, 최적 22칸, 경로 23칸")
    void autoOnSmallVillageUsesBruteForce() {
        RouteResponse response = routeService.search(new RouteRequest(smallId, Algorithm.AUTO));

        assertThat(response.requestedAlgorithm()).isEqualTo(Algorithm.AUTO);
        assertThat(response.usedAlgorithm()).isEqualTo(Algorithm.BRUTE_FORCE);
        assertThat(response.recommendReason()).isEqualTo("집 4채 → 완전탐색 예상 96회 ≤ 1억 회");
        assertThat(response.visitOrder()).containsExactly(2, 3, 1, 4);
        assertThat(response.totalDistance()).isEqualTo(22);
        assertThat(response.timeComplexity()).isEqualTo("O(K!·K)");
        assertThat(response.estimatedOperations()).isEqualTo(96);
        assertThat(response.operations()).isEqualTo(54);
        assertThat(response.optimalGuaranteed()).isTrue();
        assertValidPath(response, mapService.getById(smallId));
    }

    @Test
    @DisplayName("눈 마을 + GREEDY → 32칸, 최적 보장 없음, 추천은 완전탐색")
    void greedyOnSnowVillage() {
        RouteResponse response = routeService.search(new RouteRequest(snowId, Algorithm.GREEDY));

        assertThat(response.usedAlgorithm()).isEqualTo(Algorithm.GREEDY);
        assertThat(response.recommendedAlgorithm()).isEqualTo(Algorithm.BRUTE_FORCE);
        assertThat(response.totalDistance()).isEqualTo(32);
        assertThat(response.estimatedOperations()).isEqualTo(49);
        assertThat(response.operations()).isEqualTo(28);
        assertThat(response.optimalGuaranteed()).isFalse();
        assertValidPath(response, mapService.getById(snowId));
    }

    @Test
    @DisplayName("큰 도시 + AUTO → 그리디 추천, 60칸")
    void autoOnBigCityUsesGreedy() {
        RouteResponse response = routeService.search(new RouteRequest(cityId, Algorithm.AUTO));

        assertThat(response.usedAlgorithm()).isEqualTo(Algorithm.GREEDY);
        assertThat(response.recommendReason()).contains("5,748,019,200회 > 1억 회");
        assertThat(response.totalDistance()).isEqualTo(60);
        assertValidPath(response, mapService.getById(cityId));
    }

    @Test
    @DisplayName("큰 도시 + BRUTE_FORCE → 시간 초과 에러 (실행하지 않음)")
    void bruteForceOnBigCityIsTooSlow() {
        assertThatThrownBy(() -> routeService.search(new RouteRequest(cityId, Algorithm.BRUTE_FORCE)))
                .isInstanceOf(ApiException.class)
                .hasMessage("집 12채 → 완전탐색 예상 5,748,019,200회 > 1억 회 (약 57초). 그리디나 자동추천을 쓰세요")
                .extracting(e -> ((ApiException) e).getErrorCode())
                .isEqualTo(ErrorCode.BRUTE_FORCE_TOO_SLOW);
    }

    @Test
    @DisplayName("갈 수 없는 집이 있으면 UNREACHABLE_HOUSE")
    void unreachableHouse() {
        long id = mapService.create("막힌 마을", List.of("S#H", "##.", "H..")).getId();

        assertThatThrownBy(() -> routeService.search(new RouteRequest(id, Algorithm.AUTO)))
                .hasMessage("출발점에서 갈 수 없는 집이 있어요: 1, 2번")
                .extracting(e -> ((ApiException) e).getErrorCode())
                .isEqualTo(ErrorCode.UNREACHABLE_HOUSE);
    }

    @Test
    @DisplayName("없는 지도면 MAP_NOT_FOUND, algorithm 이 없으면 INVALID_REQUEST")
    void invalidRequests() {
        assertThatThrownBy(() -> routeService.search(new RouteRequest(999L, Algorithm.AUTO)))
                .extracting(e -> ((ApiException) e).getErrorCode())
                .isEqualTo(ErrorCode.MAP_NOT_FOUND);
        assertThatThrownBy(() -> routeService.search(new RouteRequest(smallId, null)))
                .extracting(e -> ((ApiException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_REQUEST);
    }

    /** path: 출발점에서 시작, 길이 = 거리+1, 한 칸씩 이동, 건물 통과 없음, 방문 순서대로 집을 지남 */
    private static void assertValidPath(RouteResponse response, GridMap map) {
        List<Point> path = response.path();
        assertThat(path).hasSize(response.totalDistance() + 1);
        assertThat(path.get(0)).isEqualTo(map.getStart());
        for (int i = 1; i < path.size(); i++) {
            Point a = path.get(i - 1);
            Point b = path.get(i);
            assertThat(Math.abs(a.row() - b.row()) + Math.abs(a.col() - b.col())).isEqualTo(1);
            assertThat(map.getGrid().get(b.row()).charAt(b.col())).isNotEqualTo('#');
        }
        int last = response.visitOrder().get(response.visitOrder().size() - 1);
        Point lastHouse = new Point(map.getHouses().get(last - 1).row(), map.getHouses().get(last - 1).col());
        assertThat(path.get(path.size() - 1)).isEqualTo(lastHouse);
    }
}
