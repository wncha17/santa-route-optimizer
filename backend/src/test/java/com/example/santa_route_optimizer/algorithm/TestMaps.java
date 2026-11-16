package com.example.santa_route_optimizer.algorithm;

import java.util.ArrayList;
import java.util.List;

/** 테스트용 더미 지도 (docs/API.md "더미 지도"와 같다) 와 입력 변환 도우미. */
public final class TestMaps {

    public static final String[] SMALL_VILLAGE = {
            "S..#..H",
            ".#.#.#.",
            "H.....#",
            ".#.#...",
            "..H.#.H"
    };

    public static final String[] SNOW_VILLAGE = {
            "..H.#..H.",
            ".#..#.#..",
            ".#.....#H",
            "H..S.#...",
            ".#.#.H.#.",
            "...#.#.H.",
            ".H...#..."
    };

    public static final String[] BIG_CITY = {
            "S...#....H..",
            ".##.#.##.##H",
            ".H#......#H.",
            ".##.###.##..",
            "H...#H......",
            "##.##.####.#",
            "H..#....H#..",
            ".#.#.##.##.H",
            ".#...#H.....",
            "H..#...#.H#."
    };

    /** 눈길(*) 비용 3. 가운데 집(3번)이 눈 호수에 둘러싸여 있다. */
    public static final String[] SNOWSTORM_VILLAGE = {
            "S.......H",
            ".#*****#.",
            ".*******.",
            "H***H***H",
            ".*******.",
            ".#*****#.",
            "H.......H"
    };

    private TestMaps() {
    }

    public static char[][] grid(String[] rows) {
        char[][] grid = new char[rows.length][];
        for (int r = 0; r < rows.length; r++) {
            grid[r] = rows[r].toCharArray();
        }
        return grid;
    }

    /** points[0] = 출발점 S, points[1..K] = 집 H (행 우선 순서) */
    public static int[][] points(String[] rows) {
        int[] start = null;
        List<int[]> houses = new ArrayList<>();
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                char ch = rows[r].charAt(c);
                if (ch == 'S') {
                    start = new int[]{r, c};
                } else if (ch == 'H') {
                    houses.add(new int[]{r, c});
                }
            }
        }
        int[][] points = new int[houses.size() + 1][];
        points[0] = start;
        for (int i = 0; i < houses.size(); i++) {
            points[i + 1] = houses.get(i);
        }
        return points;
    }

    /** BFS 거리표 (칸 수) */
    public static int[][] distanceTable(String[] rows) {
        return GridBfs.distanceTable(grid(rows), points(rows));
    }

    /** 다익스트라 거리표 (비용: 도로 1, 눈길 3) */
    public static int[][] costTable(String[] rows) {
        return GridDijkstra.distanceTable(grid(rows), points(rows));
    }
}
