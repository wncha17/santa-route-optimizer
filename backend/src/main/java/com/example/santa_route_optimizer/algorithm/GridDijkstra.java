package com.example.santa_route_optimizer.algorithm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

/**
 * 격자 다익스트라 — 칸마다 이동 비용이 다를 때의 최단거리. (도로 1, 눈길 * 3)
 *
 * <p>왜 BFS 로는 안 되나
 * <ul>
 *   <li>BFS 는 "먼저 도착한 길 = 칸 수가 가장 적은 길"을 찾는다. 비용이 모두 같을 때만 그게 가장 싼 길이다.</li>
 *   <li>눈길이 섞이면 칸 수는 적어도 비용은 큰 길이 먼저 도착할 수 있다. (눈보라 마을: BFS 경로 비용 36, 다익스트라 31)</li>
 * </ul>
 *
 * <p>핵심 아이디어 (코테 "다익스트라" 기본형)
 * <ul>
 *   <li>큐 대신 우선순위 큐(힙)를 쓴다. 꺼낼 때마다 "지금까지 비용이 가장 작은 칸"이 나온다.</li>
 *   <li>꺼낸 칸의 비용은 더 줄어들 수 없다(비용이 음수가 아니므로). 그래서 그 칸은 확정이다.</li>
 *   <li>이웃의 비용을 더 싸게 갱신할 수 있으면(relax) 힙에 다시 넣는다. 같은 칸이 여러 번 들어갈 수 있어서,
 *       꺼냈을 때 기록보다 비싼 항목은 버린다(stale 항목 건너뛰기).</li>
 *   <li>이동 비용 = 들어가는 칸의 비용. 출발 칸은 0.</li>
 * </ul>
 *
 * <p>시간복잡도: 칸 V = R·C, 간선 E ≈ 4V → 한 번에 O(E log V) = O(R·C·log(R·C)).
 * 출발점 + 집 K채에서 한 번씩 → O(K·R·C·log(R·C))
 */
public final class GridDijkstra {

    public static final int ROAD_COST = 1;
    public static final int SNOW_COST = 3;

    // 상, 하, 좌, 우 (GridBfs 와 같은 순서)
    private static final int[] DR = {-1, 1, 0, 0};
    private static final int[] DC = {0, 0, -1, 1};

    private GridDijkstra() {
    }

    /** 그 칸에 들어갈 때 드는 비용 */
    public static int moveCost(char cell) {
        return cell == '*' ? SNOW_COST : ROAD_COST;
    }

    /** 경로(양 끝 포함)를 따라 걸을 때의 총 비용. 첫 칸(출발)은 세지 않는다. */
    public static int pathCost(char[][] grid, List<int[]> path) {
        int total = 0;
        for (int i = 1; i < path.size(); i++) {
            total += moveCost(grid[path.get(i)[0]][path.get(i)[1]]);
        }
        return total;
    }

    /** (sr, sc)에서 모든 칸까지의 최소 비용. 갈 수 없는 칸은 -1. */
    public static int[][] distancesFrom(char[][] grid, int sr, int sc) {
        int[][] dist = run(grid, sr, sc, null, null);
        for (int[] row : dist) {
            for (int c = 0; c < row.length; c++) {
                if (row[c] == Integer.MAX_VALUE) {
                    row[c] = -1; // BFS 와 같이 "갈 수 없음"은 -1 로 맞춘다
                }
            }
        }
        return dist;
    }

    /**
     * 점들 사이의 최소 비용표.
     *
     * @param points points[0] = 출발점, points[1..K] = 집. 각 원소는 {row, col}
     * @return table[i][j] = i번 점 → j번 점 최소 비용 (갈 수 없으면 -1)
     */
    public static int[][] distanceTable(char[][] grid, int[][] points) {
        int n = points.length;
        int[][] table = new int[n][n];
        for (int i = 0; i < n; i++) {
            int[][] dist = distancesFrom(grid, points[i][0], points[i][1]); // 점마다 다익스트라 한 번
            for (int j = 0; j < n; j++) {
                table[i][j] = dist[points[j][0]][points[j][1]];
            }
        }
        return table;
    }

    /** from → to 최소 비용 경로가 지나가는 칸 목록 (양 끝 포함). 갈 수 없으면 빈 리스트. */
    public static List<int[]> shortestPath(char[][] grid, int[] from, int[] to) {
        int cols = grid[0].length;
        int[][] prev = new int[grid.length][cols];
        for (int[] row : prev) {
            Arrays.fill(row, -1);
        }
        int[][] dist = run(grid, from[0], from[1], to, prev);

        List<int[]> path = new ArrayList<>();
        if (dist[to[0]][to[1]] == Integer.MAX_VALUE) {
            return path; // 갈 수 없음
        }
        // 도착점에서 prev 를 따라 거꾸로 걷고, 마지막에 뒤집는다 (GridBfs 와 같은 방법)
        int r = to[0];
        int c = to[1];
        while (true) {
            path.add(new int[]{r, c});
            if (r == from[0] && c == from[1]) {
                break;
            }
            int p = prev[r][c];
            r = p / cols;
            c = p % cols;
        }
        Collections.reverse(path);
        return path;
    }

    /**
     * 다익스트라 본체. target 이 있으면 그 칸이 확정되는 순간 멈춘다.
     * prev 가 있으면 "이 칸에 오기 직전 칸 번호(r * cols + c)"를 기록한다.
     */
    private static int[][] run(char[][] grid, int sr, int sc, int[] target, int[][] prev) {
        int rows = grid.length;
        int cols = grid[0].length;
        int[][] dist = new int[rows][cols];
        for (int[] row : dist) {
            Arrays.fill(row, Integer.MAX_VALUE);
        }

        // 힙 항목 = {지금까지 비용, row, col}. 비용이 작은 것부터 꺼낸다.
        PriorityQueue<int[]> heap = new PriorityQueue<>((a, b) -> Integer.compare(a[0], b[0]));
        dist[sr][sc] = 0;
        heap.add(new int[]{0, sr, sc});

        while (!heap.isEmpty()) {
            int[] cur = heap.poll();
            int d = cur[0];
            int r = cur[1];
            int c = cur[2];
            if (d > dist[r][c]) {
                continue; // 이미 더 싼 값으로 확정된 칸 (오래된 항목)
            }
            if (target != null && r == target[0] && c == target[1]) {
                break; // 도착점이 확정됐다
            }
            for (int k = 0; k < 4; k++) {
                int nr = r + DR[k];
                int nc = c + DC[k];
                if (nr < 0 || nr >= rows || nc < 0 || nc >= cols || grid[nr][nc] == '#') {
                    continue;
                }
                int nd = d + moveCost(grid[nr][nc]);
                if (nd < dist[nr][nc]) { // 더 싸게 갈 수 있으면 갱신 (relax)
                    dist[nr][nc] = nd;
                    if (prev != null) {
                        prev[nr][nc] = r * cols + c;
                    }
                    heap.add(new int[]{nd, nr, nc});
                }
            }
        }
        return dist;
    }
}
