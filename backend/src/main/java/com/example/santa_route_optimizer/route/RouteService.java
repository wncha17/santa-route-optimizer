package com.example.santa_route_optimizer.route;

import com.example.santa_route_optimizer.algorithm.BitmaskDpTsp;
import com.example.santa_route_optimizer.algorithm.BruteForceTsp;
import com.example.santa_route_optimizer.algorithm.GreedyTsp;
import com.example.santa_route_optimizer.algorithm.GridBfs;
import com.example.santa_route_optimizer.algorithm.GridDijkstra;
import com.example.santa_route_optimizer.algorithm.TspResult;
import com.example.santa_route_optimizer.common.ApiException;
import com.example.santa_route_optimizer.common.ErrorCode;
import com.example.santa_route_optimizer.map.GridMap;
import com.example.santa_route_optimizer.map.House;
import com.example.santa_route_optimizer.map.MapService;
import com.example.santa_route_optimizer.map.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 경로 탐색 흐름
 * 1. 거리표 준비: 출발점과 집마다 BFS(눈길이 있으면 다익스트라) → (K+1)×(K+1) 거리표
 * 2. 도달 불가 집 검사
 * 3. 추천: 예상 연산이 1억 이하인 알고리즘 중 최적을 보장하는 것 (완전탐색 → 비트마스크 DP → 그리디 순)
 * 4. 방문 순서 알고리즘 실행 (시간 측정은 이 단계만)
 * 5. 방문 순서대로 구간 경로를 이어 붙여 path 만들기
 */
@Service
@RequiredArgsConstructor
public class RouteService {

    /** 코테 기준 1억 연산 ≈ 1초 */
    static final long OPERATION_LIMIT = 100_000_000L;

    private final MapService mapService;

    /** POST /api/routes — 알고리즘 하나로 경로 탐색 */
    public RouteResponse search(RouteRequest request) {
        if (request == null || request.mapId() == null || request.algorithm() == null) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "mapId와 algorithm을 모두 보내 주세요");
        }
        Prepared p = prepare(request.mapId());

        Algorithm recommended = recommend(p.k());
        Algorithm used = request.algorithm() == Algorithm.AUTO ? recommended : request.algorithm();
        long estimated = estimatedOperations(used, p.k());
        if (estimated > OPERATION_LIMIT) {
            throw new ApiException(ErrorCode.TOO_SLOW, tooSlowMessage(used, p.k(), estimated));
        }

        Timed run = run(used, p.dist());
        int[] order = run.result().getOrder();
        return new RouteResponse(
                p.map().getId(),
                request.algorithm(),
                used,
                recommended,
                recommendReason(p.k()),
                toList(order),
                run.result().getTotalDistance(),
                buildPath(p.grid(), p.points(), order, p.distanceAlgorithm()),
                used.getTimeComplexity(),
                estimated,
                run.result().getOperations(),
                run.elapsedMs(),
                used.isOptimalGuaranteed(),
                p.distanceAlgorithm(),
                p.distanceAlgorithm().getTimeComplexity());
    }

    /** POST /api/routes/compare — 같은 지도에서 모든 알고리즘을 돌려 비교. 1억 회를 넘는 알고리즘은 실행하지 않는다. */
    public CompareResponse compare(CompareRequest request) {
        if (request == null || request.mapId() == null) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "mapId를 보내 주세요");
        }
        Prepared p = prepare(request.mapId());

        Algorithm recommended = recommend(p.k());
        List<AlgorithmResult> results = new ArrayList<>();
        Integer optimalDistance = null;
        AlgorithmResult recommendedResult = null;
        for (Algorithm algorithm : Algorithm.RUNNABLE) {
            long estimated = estimatedOperations(algorithm, p.k());
            if (estimated > OPERATION_LIMIT) {
                results.add(AlgorithmResult.tooSlow(algorithm, estimated, tooSlowMessage(algorithm, p.k(), estimated)));
                continue;
            }
            Timed run = run(algorithm, p.dist());
            TspResult r = run.result();
            AlgorithmResult done = AlgorithmResult.done(algorithm, estimated, r.getOperations(), r.getTotalDistance(),
                    toList(r.getOrder()), run.elapsedMs());
            results.add(done);
            if (algorithm.isOptimalGuaranteed() && optimalDistance == null) {
                optimalDistance = r.getTotalDistance();
            }
            if (algorithm == recommended) {
                recommendedResult = done; // 추천 알고리즘은 항상 1억 회 이내라 여기서 반드시 채워진다
            }
        }
        BfsCheck bfsCheck = p.map().hasSnow() ? bfsCheck(p, recommendedResult) : null;
        return new CompareResponse(p.map().getId(), p.k(), recommended, recommendReason(p.k()),
                optimalDistance, results, p.distanceAlgorithm(), p.distanceAlgorithm().getTimeComplexity(),
                bfsCheck);
    }

    /**
     * 눈길 지도에서 "거리표를 BFS 로 만들었다면?"
     * BFS 칸 수표로 같은 알고리즘을 돌려 순서를 정하고, 그 순서대로 BFS 가 찾은 길을 실제로 걸었을 때의 비용을 잰다.
     */
    private static BfsCheck bfsCheck(Prepared p, AlgorithmResult dijkstraResult) {
        int[][] cellTable = GridBfs.distanceTable(p.grid(), p.points());
        TspResult byCells = run(dijkstraResult.algorithm(), cellTable).result();
        int realCost = 0;
        int previous = 0;
        for (int house : byCells.getOrder()) {
            realCost += GridDijkstra.pathCost(p.grid(), GridBfs.shortestPath(p.grid(), p.points()[previous], p.points()[house]));
            previous = house;
        }
        return new BfsCheck(dijkstraResult.algorithm(), toList(byCells.getOrder()), byCells.getTotalDistance(), realCost,
                dijkstraResult.visitOrder(), dijkstraResult.totalDistance());
    }

    // ---- 추천 규칙 ----

    static long estimatedOperations(Algorithm algorithm, int k) {
        return switch (algorithm) {
            case BRUTE_FORCE -> BruteForceTsp.estimatedOperations(k);
            case BITMASK_DP -> BitmaskDpTsp.estimatedOperations(k);
            case GREEDY -> GreedyTsp.estimatedOperations(k);
            case AUTO -> throw new IllegalArgumentException("AUTO 는 실행하는 알고리즘이 아니다");
        };
    }

    /** 1억 회 안에 끝나는 알고리즘 중 최적을 보장하는 것을 먼저 고른다. */
    static Algorithm recommend(int k) {
        if (BruteForceTsp.estimatedOperations(k) <= OPERATION_LIMIT) {
            return Algorithm.BRUTE_FORCE;
        }
        if (BitmaskDpTsp.estimatedOperations(k) <= OPERATION_LIMIT) {
            return Algorithm.BITMASK_DP;
        }
        return Algorithm.GREEDY;
    }

    private static String recommendReason(int k) {
        long bruteForce = BruteForceTsp.estimatedOperations(k);
        long bitmaskDp = BitmaskDpTsp.estimatedOperations(k);
        return switch (recommend(k)) {
            case BRUTE_FORCE -> String.format("집 %d채 → 완전탐색 예상 %,d회 ≤ 1억 회", k, bruteForce);
            case BITMASK_DP -> String.format("집 %d채 → 완전탐색 예상 %,d회는 너무 많고, 비트마스크 DP 예상 %,d회 ≤ 1억 회",
                    k, bruteForce, bitmaskDp);
            default -> String.format("집 %d채 → 비트마스크 DP 예상 %,d회도 1억 회를 넘어 그리디(예상 %,d회)",
                    k, bitmaskDp, GreedyTsp.estimatedOperations(k));
        };
    }

    private static String tooSlowMessage(Algorithm algorithm, int k, long estimated) {
        return String.format("집 %d채 → %s 예상 %,d회 > 1억 회 (약 %,d초). 자동추천을 쓰면 알맞은 알고리즘을 골라줘요",
                k, algorithm.getLabel(), estimated, estimated / OPERATION_LIMIT);
    }

    // ---- 실행 ----

    private record Timed(TspResult result, double elapsedMs) {
    }

    private static Timed run(Algorithm algorithm, int[][] dist) {
        long startNanos = System.nanoTime();
        TspResult result = switch (algorithm) {
            case BRUTE_FORCE -> BruteForceTsp.solve(dist);
            case BITMASK_DP -> BitmaskDpTsp.solve(dist);
            case GREEDY -> GreedyTsp.solve(dist);
            case AUTO -> throw new IllegalArgumentException("AUTO 는 실행하는 알고리즘이 아니다");
        };
        double elapsedMs = (System.nanoTime() - startNanos) / 1_000_000.0;
        return new Timed(result, Math.round(elapsedMs * 1000) / 1000.0); // 소수 셋째 자리까지
    }

    // ---- 거리표 준비 ----

    /** 지도 조회 → 격자 · 점 · 거리표, 도달 불가 검사까지 */
    private record Prepared(GridMap map, char[][] grid, int[][] points, int[][] dist, int k,
                            DistanceAlgorithm distanceAlgorithm) {
    }

    private Prepared prepare(long mapId) {
        GridMap map = mapService.getById(mapId);
        char[][] grid = toCharGrid(map);
        int[][] points = toPoints(map);
        // 모든 이동 비용이 같으면 BFS 로 충분하고, 눈길(비용 3)이 섞이면 다익스트라가 필요하다
        DistanceAlgorithm distanceAlgorithm = map.hasSnow() ? DistanceAlgorithm.DIJKSTRA : DistanceAlgorithm.BFS;
        int[][] dist = distanceAlgorithm == DistanceAlgorithm.DIJKSTRA
                ? GridDijkstra.distanceTable(grid, points)
                : GridBfs.distanceTable(grid, points);
        checkReachable(dist);
        return new Prepared(map, grid, points, dist, map.getHouses().size(), distanceAlgorithm);
    }

    private static void checkReachable(int[][] dist) {
        StringJoiner unreachable = new StringJoiner(", ");
        for (int house = 1; house < dist.length; house++) {
            if (dist[0][house] == -1) {
                unreachable.add(String.valueOf(house));
            }
        }
        if (unreachable.length() > 0) {
            throw new ApiException(ErrorCode.UNREACHABLE_HOUSE, "출발점에서 갈 수 없는 집이 있어요: " + unreachable + "번");
        }
    }

    /** 출발점 → 방문 순서대로 구간 최단 경로를 이어 붙인다. 구간의 첫 칸은 앞 구간의 끝과 같아서 뺀다. */
    private static List<Point> buildPath(char[][] grid, int[][] points, int[] order, DistanceAlgorithm distanceAlgorithm) {
        List<Point> path = new ArrayList<>();
        path.add(new Point(points[0][0], points[0][1]));
        int previous = 0;
        for (int house : order) {
            List<int[]> segment = distanceAlgorithm == DistanceAlgorithm.DIJKSTRA
                    ? GridDijkstra.shortestPath(grid, points[previous], points[house])
                    : GridBfs.shortestPath(grid, points[previous], points[house]);
            for (int i = 1; i < segment.size(); i++) {
                path.add(new Point(segment.get(i)[0], segment.get(i)[1]));
            }
            previous = house;
        }
        return path;
    }

    private static char[][] toCharGrid(GridMap map) {
        List<String> rows = map.getGrid();
        char[][] grid = new char[rows.size()][];
        for (int r = 0; r < rows.size(); r++) {
            grid[r] = rows.get(r).toCharArray();
        }
        return grid;
    }

    /** points[0] = 출발점, points[i] = i번 집 */
    private static int[][] toPoints(GridMap map) {
        List<House> houses = map.getHouses();
        int[][] points = new int[houses.size() + 1][];
        points[0] = new int[]{map.getStart().row(), map.getStart().col()};
        for (House house : houses) {
            points[house.id()] = new int[]{house.row(), house.col()};
        }
        return points;
    }

    private static List<Integer> toList(int[] order) {
        List<Integer> list = new ArrayList<>(order.length);
        for (int house : order) {
            list.add(house);
        }
        return list;
    }
}
