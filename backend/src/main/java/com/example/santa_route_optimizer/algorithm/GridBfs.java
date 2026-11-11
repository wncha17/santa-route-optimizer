package com.example.santa_route_optimizer.algorithm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 격자 BFS — 모든 이동 비용이 1인 그래프의 최단거리.
 *
 * <p>핵심 아이디어
 * <ul>
 *   <li>큐는 "가까운 칸부터" 꺼낸다. 그래서 어떤 칸을 처음 방문할 때의 거리가 곧 최단거리다.</li>
 *   <li>dist 배열을 -1로 채워 두면 "방문 여부"와 "거리"를 한 배열로 관리할 수 있다.</li>
 *   <li>경로 복원: 방문할 때 "어느 칸에서 왔는지(prev)"를 적어 두고, 도착점에서 거꾸로 따라간다.</li>
 * </ul>
 *
 * <p>시간복잡도: BFS 한 번 O(R·C). 출발점 + 집 K채에서 한 번씩 → O(K·R·C)
 */
public final class GridBfs {

    // 상, 하, 좌, 우 (이 순서가 경로 복원 시 동률 처리 순서가 된다)
    private static final int[] DR = {-1, 1, 0, 0};
    private static final int[] DC = {0, 0, -1, 1};

    private GridBfs() {
    }

    /** (sr, sc)에서 모든 칸까지의 최단거리. 갈 수 없는 칸은 -1. */
    public static int[][] distancesFrom(char[][] grid, int sr, int sc) {
        int rows = grid.length;
        int cols = grid[0].length;
        int[][] dist = new int[rows][cols];
        for (int[] row : dist) {
            Arrays.fill(row, -1);
        }

        ArrayDeque<int[]> queue = new ArrayDeque<>();
        dist[sr][sc] = 0;
        queue.add(new int[]{sr, sc});

        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            for (int d = 0; d < 4; d++) {
                int nr = cur[0] + DR[d];
                int nc = cur[1] + DC[d];
                if (nr < 0 || nr >= rows || nc < 0 || nc >= cols) {
                    continue; // 지도 밖
                }
                if (grid[nr][nc] == '#' || dist[nr][nc] != -1) {
                    continue; // 건물이거나 이미 방문
                }
                dist[nr][nc] = dist[cur[0]][cur[1]] + 1;
                queue.add(new int[]{nr, nc});
            }
        }
        return dist;
    }

    /**
     * 점들 사이의 최단거리표.
     *
     * @param points points[0] = 출발점, points[1..K] = 집. 각 원소는 {row, col}
     * @return table[i][j] = i번 점 → j번 점 최단거리 (갈 수 없으면 -1)
     */
    public static int[][] distanceTable(char[][] grid, int[][] points) {
        int n = points.length;
        int[][] table = new int[n][n];
        for (int i = 0; i < n; i++) {
            int[][] dist = distancesFrom(grid, points[i][0], points[i][1]); // 점마다 BFS 한 번
            for (int j = 0; j < n; j++) {
                table[i][j] = dist[points[j][0]][points[j][1]];
            }
        }
        return table;
    }

    /**
     * from → to 최단 경로가 지나가는 칸 목록 (양 끝 포함). 갈 수 없으면 빈 리스트.
     * 길이는 최단거리 + 1 이다.
     */
    public static List<int[]> shortestPath(char[][] grid, int[] from, int[] to) {
        int rows = grid.length;
        int cols = grid[0].length;
        // prev[r][c] = 이 칸에 오기 직전 칸의 번호(r * cols + c). 아직 방문 안 했으면 -1
        int[][] prev = new int[rows][cols];
        for (int[] row : prev) {
            Arrays.fill(row, -1);
        }

        ArrayDeque<int[]> queue = new ArrayDeque<>();
        prev[from[0]][from[1]] = from[0] * cols + from[1]; // 출발점은 자기 자신을 가리킨다
        queue.add(from);

        while (!queue.isEmpty() && prev[to[0]][to[1]] == -1) { // 도착하면 바로 멈춘다
            int[] cur = queue.poll();
            for (int d = 0; d < 4; d++) {
                int nr = cur[0] + DR[d];
                int nc = cur[1] + DC[d];
                if (nr < 0 || nr >= rows || nc < 0 || nc >= cols) {
                    continue;
                }
                if (grid[nr][nc] == '#' || prev[nr][nc] != -1) {
                    continue;
                }
                prev[nr][nc] = cur[0] * cols + cur[1];
                queue.add(new int[]{nr, nc});
            }
        }

        List<int[]> path = new ArrayList<>();
        if (prev[to[0]][to[1]] == -1) {
            return path; // 갈 수 없음
        }
        // 도착점에서 출발점까지 prev 를 따라 거꾸로 걷고, 마지막에 뒤집는다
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
}
