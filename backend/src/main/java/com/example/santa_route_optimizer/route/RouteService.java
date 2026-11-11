package com.example.santa_route_optimizer.route;

import com.example.santa_route_optimizer.algorithm.BruteForceTsp;
import com.example.santa_route_optimizer.algorithm.GreedyTsp;
import com.example.santa_route_optimizer.algorithm.GridBfs;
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
 * 1. 거리표 준비: 출발점과 집마다 BFS → (K+1)×(K+1) 거리표
 * 2. 도달 불가 집 검사
 * 3. 추천: 완전탐색 예상 연산 K!·K 가 1억 이하면 완전탐색, 넘으면 그리디
 * 4. 방문 순서 알고리즘 실행 (시간 측정은 이 단계만)
 * 5. 방문 순서대로 구간 경로를 이어 붙여 path 만들기
 */
@Service
@RequiredArgsConstructor
public class RouteService {

    /** 코테 기준 1억 연산 ≈ 1초 */
    static final long OPERATION_LIMIT = 100_000_000L;

    private final MapService mapService;

    public RouteResponse search(RouteRequest request) {
        if (request == null || request.mapId() == null || request.algorithm() == null) {
            throw new ApiException(ErrorCode.INVALID_REQUEST, "mapId와 algorithm을 모두 보내 주세요");
        }
        GridMap map = mapService.getById(request.mapId());
        char[][] grid = toCharGrid(map);
        int[][] points = toPoints(map);
        int k = map.getHouses().size();

        // 1~2. 거리표 + 도달 불가 검사
        int[][] dist = GridBfs.distanceTable(grid, points);
        checkReachable(dist);

        // 3. 추천
        long bruteForceEstimate = BruteForceTsp.estimatedOperations(k);
        Algorithm recommended = bruteForceEstimate <= OPERATION_LIMIT ? Algorithm.BRUTE_FORCE : Algorithm.GREEDY;
        Algorithm used = request.algorithm() == Algorithm.AUTO ? recommended : request.algorithm();
        if (used == Algorithm.BRUTE_FORCE && bruteForceEstimate > OPERATION_LIMIT) {
            throw new ApiException(ErrorCode.BRUTE_FORCE_TOO_SLOW, String.format(
                    "집 %d채 → 완전탐색 예상 %,d회 > 1억 회 (약 %,d초). 그리디나 자동추천을 쓰세요",
                    k, bruteForceEstimate, bruteForceEstimate / OPERATION_LIMIT));
        }

        // 4. 실행 + 시간 측정
        long startNanos = System.nanoTime();
        TspResult result = used == Algorithm.BRUTE_FORCE ? BruteForceTsp.solve(dist) : GreedyTsp.solve(dist);
        double elapsedMs = (System.nanoTime() - startNanos) / 1_000_000.0;

        // 5. 경로
        int[] order = result.getOrder();
        return new RouteResponse(
                map.getId(),
                request.algorithm(),
                used,
                recommended,
                recommendReason(k, bruteForceEstimate),
                toList(order),
                result.getTotalDistance(),
                buildPath(grid, points, order),
                used.getTimeComplexity(),
                used == Algorithm.BRUTE_FORCE ? bruteForceEstimate : GreedyTsp.estimatedOperations(k),
                result.getOperations(),
                Math.round(elapsedMs * 1000) / 1000.0, // 소수 셋째 자리까지
                used.isOptimalGuaranteed());
    }

    private static String recommendReason(int k, long bruteForceEstimate) {
        if (bruteForceEstimate <= OPERATION_LIMIT) {
            return String.format("집 %d채 → 완전탐색 예상 %,d회 ≤ 1억 회", k, bruteForceEstimate);
        }
        return String.format("집 %d채 → 완전탐색 예상 %,d회 > 1억 회라 그리디(예상 %,d회)",
                k, bruteForceEstimate, GreedyTsp.estimatedOperations(k));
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
    private static List<Point> buildPath(char[][] grid, int[][] points, int[] order) {
        List<Point> path = new ArrayList<>();
        path.add(new Point(points[0][0], points[0][1]));
        int previous = 0;
        for (int house : order) {
            List<int[]> segment = GridBfs.shortestPath(grid, points[previous], points[house]);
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
