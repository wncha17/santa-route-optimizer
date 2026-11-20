package com.example.santa_route_optimizer.route;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.example.santa_route_optimizer.algorithm.GridDijkstra;
import com.example.santa_route_optimizer.algorithm.TestMaps;
import com.example.santa_route_optimizer.common.ApiException;
import com.example.santa_route_optimizer.common.ErrorCode;
import com.example.santa_route_optimizer.map.GridMap;
import com.example.santa_route_optimizer.map.House;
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

    private MapRepository mapRepository;
    private MapService mapService;
    private RouteService routeService;
    private long smallId;
    private long snowId;
    private long cityId;
    private long hugeId;
    private long snowstormId;

    @BeforeEach
    void setUp() {
        mapRepository = new MapRepository();
        mapService = new MapService(mapRepository);
        routeService = new RouteService(mapService);
        smallId = mapService.create("작은 마을", List.of(TestMaps.SMALL_VILLAGE)).getId();
        snowId = mapService.create("눈 마을", List.of(TestMaps.SNOW_VILLAGE)).getId();
        cityId = mapService.create("큰 도시", List.of(TestMaps.BIG_CITY)).getId();
        hugeId = mapService.create("거대 마을", HUGE_TOWN).getId();
        snowstormId = mapService.create("눈보라 마을", List.of(TestMaps.SNOWSTORM_VILLAGE)).getId();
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
        assertThat(response.distanceAlgorithm()).isEqualTo(DistanceAlgorithm.BFS);
        assertThat(response.distanceComplexity()).isEqualTo("O(K·R·C)");
        assertValidPath(response, mapService.getById(smallId));
    }

    // ---- 배달 일정 (누적합) ----

    @Test
    @DisplayName("작은 마을 배달 일정: 22:00 출발, 비용 1 = 5분 → 22:10 · 22:30 · 23:10 · 23:50 도착")
    void scheduleOnSmallVillage() {
        RouteResponse response = routeService.search(new RouteRequest(smallId, Algorithm.AUTO));
        DeliverySchedule schedule = response.schedule();

        assertThat(schedule.departureTime()).isEqualTo("12/24 22:00");
        assertThat(schedule.minutesPerCost()).isEqualTo(5);
        assertThat(schedule.stops())
                .extracting(DeliverySchedule.Stop::visit, DeliverySchedule.Stop::house,
                        DeliverySchedule.Stop::legDistance, DeliverySchedule.Stop::cumulativeDistance,
                        DeliverySchedule.Stop::arrivalMinutes, DeliverySchedule.Stop::arrivalTime)
                .containsExactly(
                        tuple(1, 2, 2, 2, 10, "12/24 22:10"),
                        tuple(2, 3, 4, 6, 30, "12/24 22:30"),
                        tuple(3, 1, 8, 14, 70, "12/24 23:10"),
                        tuple(4, 4, 8, 22, 110, "12/24 23:50"));
        // 눈길이 없으면 누적 비용 = 칸 번호
        assertThat(response.cumulativeCosts()).hasSize(23);
        assertThat(response.cumulativeCosts().get(22)).isEqualTo(22);
    }

    @Test
    @DisplayName("눈보라 마을 배달 일정: 구간 3·3·8·3·3·11, 호수 속 3번 집은 자정을 넘겨 12/25 00:35 도착")
    void scheduleOnSnowstorm() {
        RouteResponse response = routeService.search(new RouteRequest(snowstormId, Algorithm.AUTO));

        assertThat(response.schedule().stops())
                .extracting(DeliverySchedule.Stop::house, DeliverySchedule.Stop::legDistance,
                        DeliverySchedule.Stop::cumulativeDistance)
                .containsExactly(tuple(2, 3, 3), tuple(5, 3, 6), tuple(6, 8, 14), tuple(4, 3, 17), tuple(1, 3, 20),
                        tuple(3, 11, 31));
        DeliverySchedule.Stop last = response.schedule().stops().get(5);
        assertThat(last.arrivalMinutes()).isEqualTo(155);
        assertThat(last.arrivalTime()).isEqualTo("12/25 00:35");
    }

    @Test
    @DisplayName("눈보라 마을 + AUTO → 거리표는 다익스트라, 완전탐색으로 비용 31, 경로 비용 합 = 31")
    void autoOnSnowstormUsesDijkstra() {
        RouteResponse response = routeService.search(new RouteRequest(snowstormId, Algorithm.AUTO));

        assertThat(response.distanceAlgorithm()).isEqualTo(DistanceAlgorithm.DIJKSTRA);
        assertThat(response.distanceComplexity()).isEqualTo("O(K·R·C·log(R·C))");
        assertThat(response.usedAlgorithm()).isEqualTo(Algorithm.BRUTE_FORCE);
        assertThat(response.visitOrder()).containsExactly(2, 5, 6, 4, 1, 3);
        assertThat(response.totalDistance()).isEqualTo(31);
        assertThat(response.operations()).isEqualTo(684);
        assertValidPath(response, mapService.getById(snowstormId));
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
        // 지도 생성 API 는 이제 이런 지도를 거절한다. 경로 탐색의 방어 검사를 보려고 저장소에 직접 넣는다.
        long id = mapRepository.save(new GridMap("막힌 마을", List.of("S#H", "##.", "H.."))).getId();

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
    @DisplayName("비교 · 눈보라 마을: BFS 로 순서를 정하면 26칸·비용 36, 다익스트라로 정하면 비용 31")
    void compareSnowstormHasBfsCheck() {
        CompareResponse response = routeService.compare(new CompareRequest(snowstormId));

        assertThat(response.distanceAlgorithm()).isEqualTo(DistanceAlgorithm.DIJKSTRA);
        assertThat(response.optimalDistance()).isEqualTo(31);
        BfsCheck check = response.bfsCheck();
        assertThat(check).isNotNull();
        assertThat(check.algorithm()).isEqualTo(Algorithm.BRUTE_FORCE);
        assertThat(check.bfsVisitOrder()).containsExactly(2, 5, 3, 1, 4, 6);
        assertThat(check.bfsCellCount()).isEqualTo(26);
        assertThat(check.bfsTotalDistance()).isEqualTo(36);
        assertThat(check.dijkstraVisitOrder()).containsExactly(2, 5, 6, 4, 1, 3);
        assertThat(check.dijkstraTotalDistance()).isEqualTo(31);
    }

    @Test
    @DisplayName("비교 · 눈 마을: 세 알고리즘 모두 실행, 완전탐색 = DP = 29칸, 그리디 32칸, 눈길이 없어 bfsCheck 없음")
    void compareSnowVillage() {
        CompareResponse response = routeService.compare(new CompareRequest(snowId));

        assertThat(response.recommendedAlgorithm()).isEqualTo(Algorithm.BRUTE_FORCE);
        assertThat(response.distanceAlgorithm()).isEqualTo(DistanceAlgorithm.BFS);
        assertThat(response.bfsCheck()).isNull();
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

    /** path: 출발점에서 시작, 한 칸씩 이동, 건물 통과 없음, 칸 비용의 합 = totalDistance, 마지막 집에서 끝남 */
    // ---- 썰매 도로 최소 연결 (MST) ----

    @Test
    @DisplayName("큰 도시 비교: MST 52 ≤ DP 최적 53, 도로 12개, 도로마다 실제 칸 경로의 비용 = 도로 비용")
    void compareBigCityMst() {
        CompareResponse response = routeService.compare(new CompareRequest(cityId));
        MstResult mst = response.mst();

        assertThat(mst.totalCost()).isEqualTo(52);
        assertThat(mst.totalCost()).isLessThanOrEqualTo(response.optimalDistance());
        assertThat(mst.timeComplexity()).isEqualTo("O(K²·log K)");
        assertThat(mst.candidateEdges()).isEqualTo(78);
        assertThat(mst.examinedEdges()).isEqualTo(27);
        assertValidRoads(mst, mapService.getById(cityId));
    }

    @Test
    @DisplayName("거대 마을(19채): 최적은 계산하지 못하지만 그리디 19 = MST 하한 19 → 그리디가 최적")
    void compareHugeTownMstProvesGreedyOptimal() {
        CompareResponse response = routeService.compare(new CompareRequest(hugeId));
        AlgorithmResult greedy = response.results().get(2);

        assertThat(response.optimalDistance()).isNull();
        assertThat(greedy.totalDistance()).isEqualTo(19);
        assertThat(response.mst().totalCost()).isEqualTo(19);
        assertValidRoads(response.mst(), mapService.getById(hugeId));
    }

    @Test
    @DisplayName("눈보라 마을 MST 는 다익스트라 비용표로: 30 ≤ 최적 31, 3번 집은 눈 호수를 건너는 도로 비용 10")
    void compareSnowstormMst() {
        CompareResponse response = routeService.compare(new CompareRequest(snowstormId));

        assertThat(response.mst().totalCost()).isEqualTo(30);
        assertThat(response.mst().roads())
                .extracting(MstResult.Road::from, MstResult.Road::to, MstResult.Road::cost)
                .containsExactly(tuple(0, 2, 3), tuple(1, 4, 3), tuple(2, 5, 3), tuple(4, 6, 3), tuple(0, 1, 8),
                        tuple(2, 3, 10));
        assertValidRoads(response.mst(), mapService.getById(snowstormId));
    }

    /** 도로가 K개이고, 각 도로 path 가 from → to 로 한 칸씩 이어지며, 지나가는 비용 합이 도로 비용과 같은지 */
    private static void assertValidRoads(MstResult mst, GridMap map) {
        assertThat(mst.roads()).hasSize(map.getHouses().size());
        int total = 0;
        for (MstResult.Road road : mst.roads()) {
            List<Point> path = road.path();
            assertThat(path.get(0)).isEqualTo(pointOf(map, road.from()));
            assertThat(path.get(path.size() - 1)).isEqualTo(pointOf(map, road.to()));
            int cost = 0;
            for (int i = 1; i < path.size(); i++) {
                Point a = path.get(i - 1);
                Point b = path.get(i);
                assertThat(Math.abs(a.row() - b.row()) + Math.abs(a.col() - b.col())).isEqualTo(1);
                cost += GridDijkstra.moveCost(map.getGrid().get(b.row()).charAt(b.col()));
            }
            assertThat(cost).isEqualTo(road.cost());
            total += road.cost();
        }
        assertThat(total).isEqualTo(mst.totalCost());
    }

    /** 0 = 출발점, 1..K = 집 */
    private static Point pointOf(GridMap map, int index) {
        if (index == 0) {
            return map.getStart();
        }
        House house = map.getHouses().get(index - 1);
        return new Point(house.row(), house.col());
    }

    private static void assertValidPath(RouteResponse response, GridMap map) {
        List<Point> path = response.path();
        assertThat(path.get(0)).isEqualTo(map.getStart());
        int cost = 0;
        for (int i = 1; i < path.size(); i++) {
            Point a = path.get(i - 1);
            Point b = path.get(i);
            char cell = map.getGrid().get(b.row()).charAt(b.col());
            assertThat(Math.abs(a.row() - b.row()) + Math.abs(a.col() - b.col())).isEqualTo(1);
            assertThat(cell).isNotEqualTo('#');
            cost += GridDijkstra.moveCost(cell);
        }
        assertThat(cost).isEqualTo(response.totalDistance());
        if (!map.hasSnow()) {
            assertThat(path).hasSize(response.totalDistance() + 1); // 눈길이 없으면 비용 = 칸 수
        }
        int last = response.visitOrder().get(response.visitOrder().size() - 1);
        Point lastHouse = new Point(map.getHouses().get(last - 1).row(), map.getHouses().get(last - 1).col());
        assertThat(path.get(path.size() - 1)).isEqualTo(lastHouse);
        assertValidSchedule(response, map);
    }

    /** 누적합 · 배달 일정이 path 와 맞는지: 누적 비용은 0에서 시작해 totalDistance 로 끝나고, 정류장 칸은 그 집 위치다. */
    private static void assertValidSchedule(RouteResponse response, GridMap map) {
        List<Integer> cumulative = response.cumulativeCosts();
        assertThat(cumulative).hasSize(response.path().size());
        assertThat(cumulative.get(0)).isZero();
        assertThat(cumulative.get(cumulative.size() - 1)).isEqualTo(response.totalDistance());
        for (int i = 1; i < cumulative.size(); i++) {
            Point cell = response.path().get(i);
            int cost = GridDijkstra.moveCost(map.getGrid().get(cell.row()).charAt(cell.col()));
            assertThat(cumulative.get(i) - cumulative.get(i - 1)).isEqualTo(cost);
        }

        List<DeliverySchedule.Stop> stops = response.schedule().stops();
        assertThat(stops).extracting(DeliverySchedule.Stop::house).containsExactlyElementsOf(response.visitOrder());
        int legSum = 0;
        for (DeliverySchedule.Stop stop : stops) {
            House house = map.getHouses().get(stop.house() - 1);
            assertThat(response.path().get(stop.pathIndex())).isEqualTo(new Point(house.row(), house.col()));
            assertThat(stop.cumulativeDistance()).isEqualTo(cumulative.get(stop.pathIndex()));
            assertThat(stop.arrivalMinutes()).isEqualTo(stop.cumulativeDistance() * RouteService.MINUTES_PER_COST);
            legSum += stop.legDistance();
        }
        assertThat(legSum).isEqualTo(response.totalDistance());
        assertThat(stops.get(stops.size() - 1).pathIndex()).isEqualTo(response.path().size() - 1);
    }
}
