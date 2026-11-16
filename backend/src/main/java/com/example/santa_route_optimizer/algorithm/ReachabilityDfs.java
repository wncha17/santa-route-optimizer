package com.example.santa_route_optimizer.algorithm;

import java.util.ArrayList;
import java.util.List;

/**
 * DFS 플러드 필(flood fill) — 출발점에서 갈 수 있는 칸을 모두 칠하고, 칠해지지 않은 집을 찾는다.
 *
 * <p>핵심 아이디어
 * <ul>
 *   <li>한 칸에서 상하좌우로 갈 수 있는 이웃이 있으면 그쪽으로 끝까지 파고들고(재귀), 막히면 돌아온다.</li>
 *   <li>"어디까지 갈 수 있나"만 궁금하면 거리를 잴 필요가 없다. 그래서 BFS 대신 코드가 짧은 DFS 로 충분하다.</li>
 *   <li>집과 눈길은 지나갈 수 있다(눈길은 비싸지만 막히지 않음). 건물(#)만 벽이다.</li>
 *   <li>visited 표시는 재귀로 들어가기 <b>전에</b> 한다. 늦게 하면 같은 칸을 여러 번 들어가 무한 재귀가 될 수 있다.</li>
 * </ul>
 *
 * <p>시간복잡도: 모든 칸을 많아야 한 번씩 방문 → O(R·C).
 *
 * <p>코테 주의: 재귀 깊이가 칸 수만큼 깊어질 수 있다. 이 앱은 최대 15×15 = 225칸이라 괜찮지만,
 * 1000×1000 격자처럼 크면 StackOverflowError 가 난다. 그때는 ArrayDeque 를 스택으로 쓰는 반복문 DFS 나 BFS 로 바꾼다.
 */
public final class ReachabilityDfs {

    // 상, 하, 좌, 우
    private static final int[] DR = {-1, 1, 0, 0};
    private static final int[] DC = {0, 0, -1, 1};

    private ReachabilityDfs() {
    }

    /** (sr, sc)에서 갈 수 있는 칸이면 true. */
    public static boolean[][] reachableFrom(char[][] grid, int sr, int sc) {
        boolean[][] visited = new boolean[grid.length][grid[0].length];
        dfs(grid, sr, sc, visited);
        return visited;
    }

    /**
     * 출발점(S)에서 갈 수 없는 집의 번호 목록 (행 우선 번호, 1부터). 모두 갈 수 있으면 빈 리스트.
     * grid 에는 S 가 정확히 하나 있어야 한다.
     */
    public static List<Integer> unreachableHouses(char[][] grid) {
        int[] start = findStart(grid);
        boolean[][] visited = reachableFrom(grid, start[0], start[1]);

        List<Integer> unreachable = new ArrayList<>();
        int houseNumber = 0;
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < grid[r].length; c++) {
                if (grid[r][c] == 'H') {
                    houseNumber++; // 행 우선으로 훑으며 만나는 순서 = 집 번호
                    if (!visited[r][c]) {
                        unreachable.add(houseNumber);
                    }
                }
            }
        }
        return unreachable;
    }

    private static void dfs(char[][] grid, int r, int c, boolean[][] visited) {
        visited[r][c] = true;
        for (int d = 0; d < 4; d++) {
            int nr = r + DR[d];
            int nc = c + DC[d];
            if (nr < 0 || nr >= grid.length || nc < 0 || nc >= grid[0].length) {
                continue; // 지도 밖
            }
            if (visited[nr][nc] || grid[nr][nc] == '#') {
                continue; // 이미 칠했거나 건물
            }
            dfs(grid, nr, nc, visited);
        }
    }

    private static int[] findStart(char[][] grid) {
        for (int r = 0; r < grid.length; r++) {
            for (int c = 0; c < grid[r].length; c++) {
                if (grid[r][c] == 'S') {
                    return new int[]{r, c};
                }
            }
        }
        throw new IllegalArgumentException("출발점 S가 없다");
    }
}
