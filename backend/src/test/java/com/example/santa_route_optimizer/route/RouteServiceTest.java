package com.example.santa_route_optimizer.route;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.example.santa_route_optimizer.algorithm.TestMaps;
import com.example.santa_route_optimizer.common.ApiException;
import com.example.santa_route_optimizer.common.ErrorCode;
import com.example.santa_route_optimizer.map.GridMap;
import com.example.santa_route_optimizer.map.MapRepository;
import com.example.santa_route_optimizer.map.MapService;
import com.example.santa_route_optimizer.map.Point;
import com.example.santa_route_optimizer.route.AlgorithmResult.Status;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RouteServiceTest {

    /** 집 19채, 모두 길로 이어진 지도 — 비트마스크 DP도 1억 회를 넘는 크기 */
    private static final List<String> HUGE_TOWN = List.of("SHHHHHHHHH", "HHHHHHHHHH");

    private MapService mapService;
    private RouteService routeService;
    private long smallId;
    private long snowId;
    private long cityId;
    private long hugeId;

    @BeforeEach
    void setUp() {
        mapService = new MapService(new MapRepository());
        routeService = new RouteService(mapService);
        smallId = mapService.create("작은 마을", List.of(TestMaps.SMALL_VILLAGE)).getId();
        snowId = mapService.create("눈 마을", List.of(TestMaps.SNOW_VILLAGE)).getId();
        cityId = mapService.create("큰 도시", List.of(TestMaps.BIG_CITY)).getId();
        hugeId = mapService.create("거대 마을", HUGE_TOWN).getId();
    }

    // ---- 추천 규칙 ----

    @Test
    @DisplayName("추천 경계: 집 10채까지 완전탐색, 11~18채 비트마스크 DP, 19채 그리디")
    void recommendationBoundaries() {
        assertThat(RouteService.recommend(10)).isEqualTo(Algorithm.BRUTE_FORCE);
        assertThat(RouteService.recommend(11)).isEqualTo(Algorithm.BITMASK_DP);
        assertThat(RouteService.recommend(18)).isEqualTo(Algorithm.BITMASK_DP);
        assertThat(RouteService.recommend(19)).isEqualTo(Algorithm.GREEDY);
    }

    // ---- POST /api/routes ----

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
    @DisplayName("큰 도시 + AUTO → 비트마스크 DP 추천, 최적 53칸")
    void autoOnBigCityUsesBitmaskDp() {
        RouteResponse response = routeService.search(new RouteRequest(cityId, Algorithm.AUTO));

        assertThat(response.usedAlgorithm()).isEqualTo(Algorithm.BITMASK_DP);
        assertThat(response.recommendReason()).isEqualTo(
                "집 12채 → 완전탐색 예상 5,748,019,200회는 너무 많고, 비트마스크 DP 예상 589,824회 ≤ 1억 회");
        assertThat(response.totalDistance()).isEqualTo(53);
        assertThat(response.visitOrder()).containsExactly(3, 5, 7, 11, 6, 8, 10, 12, 9, 4, 2, 1);
        assertThat(response.timeComplexity()).isEqualTo("O(K²·2^K)");
        assertThat(response.estimatedOperations()).isEqualTo(589_824);
        assertThat(response.operations()).isEqualTo(135_228);
        assertThat(response.optimalGuaranteed()).isTrue();
        assertValidPath(response, mapService.getById(cityId));
    }

    @Test
    @DisplayName("큰 도시 + BRUTE_FORCE → TOO_SLOW (실행하지 않음)")
    void bruteForceOnBigCityIsTooSlow() {
        assertThatThrownBy(() -> routeService.search(new RouteRequest(cityId, Algorithm.BRUTE_FORCE)))
                .isInstanceOf(ApiException.class)
                .hasMessage("집 12채 → 완전탐색 예상 5,748,019,200회 > 1억 회 (약 57초). 자동추천을 쓰면 알맞은 알고리즘을 골라줘요")
                .extracting(e -> ((ApiException) e).getErrorCode())
                .isEqualTo(ErrorCode.TOO_SLOW);
    }

    @Test
    @DisplayName("집 19채 + AUTO → 그리디, BITMASK_DP 를 직접 고르면 TOO_SLOW")
    void hugeTownUsesGreedy() {
        RouteResponse response = routeService.search(new RouteRequest(hugeId, Algorithm.AUTO));

        assertThat(response.usedAlgorithm()).isEqualTo(Algorithm.GREEDY);
        assertThat(response.recommendReason()).isEqualTo(
                "집 19채 → 비트마스크 DP 예상 189,267,968회도 1억 회를 넘어 그리디(예상 361회)");
        assertValidPath(response, mapService.getById(hugeId));
        assertThatThrownBy(() -> routeService.search(new RouteRequest(hugeId, Algorithm.BITMASK_DP)))
                .extracting(e -> ((ApiException) e).getErrorCode())
                .isEqualTo(ErrorCode.TOO_SLOW);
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

    // ---- POST /api/routes/compare ----

    @Test
    @DisplayName("비교 · 큰 도시: 완전탐색은 건너뛰고, DP 53칸(최적) vs 그리디 60칸")
    void compareBigCity() {
        CompareResponse response = routeService.compare(new CompareRequest(cityId));

        assertThat(response.houseCount()).isEqualTo(12);
        assertThat(response.recommendedAlgorithm()).isEqualTo(Algorithm.BITMASK_DP);
        assertThat(response.optimalDistance()).isEqualTo(53);
        assertThat(response.results())
                .extracting(AlgorithmResult::algorithm, AlgorithmResult::status, AlgorithmResult::totalDistance)
                .containsExactly(
                        tuple(Algorithm.BRUTE_FORCE, Status.TOO_SLOW, null),
                        tuple(Algorithm.BITMASK_DP, Status.DONE, 53),
                        tuple(Algorithm.GREEDY, Status.DONE, 60));
        AlgorithmResult bruteForce = response.results().get(0);
        assertThat(bruteForce.estimatedOperations()).isEqualTo(5_748_019_200L);
        assertThat(bruteForce.operations()).isNull();
        assertThat(bruteForce.message()).contains("1억 회");
    }

    @Test
    @DisplayName("비교 · 눈 마을: 세 알고리즘 모두 실행, 완전탐색 = DP = 29칸, 그리디 32칸")
    void compareSnowVillage() {
        CompareResponse response = routeService.compare(new CompareRequest(snowId));

        assertThat(response.recommendedAlgorithm()).isEqualTo(Algorithm.BRUTE_FORCE);
        assertThat(response.optimalDistance()).isEqualTo(29);
        assertThat(response.results())
                .extracting(AlgorithmResult::algorithm, AlgorithmResult::totalDistance, AlgorithmResult::operations)
                .containsExactly(
                        tuple(Algorithm.BRUTE_FORCE, 29, 3_365L),
                        tuple(Algorithm.BITMASK_DP, 29, 1_369L),
                        tuple(Algorithm.GREEDY, 32, 28L));
    }

    @Test
    @DisplayName("비교 · 집 19채: 그리디만 실행되고 최적 거리는 모른다(null)")
    void compareHugeTown() {
        CompareResponse response = routeService.compare(new CompareRequest(hugeId));

        assertThat(response.recommendedAlgorithm()).isEqualTo(Algorithm.GREEDY);
        assertThat(response.optimalDistance()).isNull();
        assertThat(response.results())
                .extracting(AlgorithmResult::status)
                .containsExactly(Status.TOO_SLOW, Status.TOO_SLOW, Status.DONE);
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
