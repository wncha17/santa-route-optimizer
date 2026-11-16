package com.example.santa_route_optimizer.map;

import com.example.santa_route_optimizer.common.ApiException;
import com.example.santa_route_optimizer.common.ErrorCode;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;

/**
 * 격자 지도. 생성할 때 검증하고, grid 에서 출발점과 집 목록을 계산해 둔다.
 * 검증 규칙은 docs/API.md "지도 생성" 참고.
 */
@Getter
public class GridMap {

    public static final int MAX_NAME_LENGTH = 20;
    public static final int MAX_SIZE = 15;
    // 19채 = 비트마스크 DP도 1억 회를 넘어 그리디가 추천되는 첫 크기.
    // 20채부터는 완전탐색 예상 연산 20!·20 이 long 범위를 넘는다.
    public static final int MAX_HOUSES = 19;

    private Long id; // 저장소가 저장할 때 붙여준다
    private final String name;
    private final List<String> grid;
    private final int rows;
    private final int cols;
    private final Point start;
    private final List<House> houses;
    @Getter(AccessLevel.NONE) // isSnow() 대신 아래 hasSnow() 를 쓴다
    private final boolean snow; // 눈길(*)이 하나라도 있으면 true → 거리표를 다익스트라로 만든다

    public GridMap(String name, List<String> grid) {
        validateName(name);
        validateShape(grid);

        this.name = name.strip();
        this.grid = List.copyOf(grid);
        this.rows = grid.size();
        this.cols = grid.get(0).length();

        // 행 우선으로 훑으면 집 번호가 자연스럽게 1, 2, 3... 순서가 된다
        Point foundStart = null;
        int startCount = 0;
        boolean foundSnow = false;
        List<House> foundHouses = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                char ch = grid.get(r).charAt(c);
                switch (ch) {
                    case 'S' -> {
                        foundStart = new Point(r, c);
                        startCount++;
                    }
                    case 'H' -> foundHouses.add(new House(foundHouses.size() + 1, r, c));
                    case '*' -> foundSnow = true;
                    case '.', '#' -> { }
                    default -> throw invalid(
                            "허용되지 않는 문자 '%c' (row=%d, col=%d). S, H, ., #, * 만 쓸 수 있어요", ch, r, c);
                }
            }
        }

        if (startCount != 1) {
            throw invalid("출발점 S는 정확히 1개여야 해요 (현재 %d개)", startCount);
        }
        if (foundHouses.isEmpty() || foundHouses.size() > MAX_HOUSES) {
            throw invalid("집 H는 1~%d개여야 해요 (현재 %d개)", MAX_HOUSES, foundHouses.size());
        }
        this.start = foundStart;
        this.houses = List.copyOf(foundHouses);
        this.snow = foundSnow;
    }

    public boolean hasSnow() {
        return snow;
    }

    void assignId(long id) {
        this.id = id;
    }

    /** 저장하지 않고 격자만 검사할 때 쓴다 (지도 만들기 화면). 이름은 저장할 때 따로 검사한다. */
    static GridMap forCheck(List<String> grid) {
        return new GridMap("검사용", grid);
    }

    /** 코테 입력처럼 char[][] 로 바꾼다. 알고리즘은 이 형태를 받는다. */
    public char[][] toCharGrid() {
        char[][] cells = new char[rows][];
        for (int r = 0; r < rows; r++) {
            cells[r] = grid.get(r).toCharArray();
        }
        return cells;
    }

    private static void validateName(String name) {
        if (name == null || name.isBlank()) {
            throw invalid("지도 이름을 입력해 주세요");
        }
        if (name.strip().length() > MAX_NAME_LENGTH) {
            throw invalid("지도 이름은 %d자 이하여야 해요", MAX_NAME_LENGTH);
        }
    }

    private static void validateShape(List<String> grid) {
        if (grid == null || grid.isEmpty() || grid.size() > MAX_SIZE) {
            throw invalid("grid는 1~%d행이어야 해요", MAX_SIZE);
        }
        for (int r = 0; r < grid.size(); r++) {
            if (grid.get(r) == null) {
                throw invalid("grid %d행이 비어 있어요", r);
            }
        }
        int cols = grid.get(0).length();
        if (cols < 1 || cols > MAX_SIZE) {
            throw invalid("grid는 1~%d열이어야 해요", MAX_SIZE);
        }
        for (int r = 1; r < grid.size(); r++) {
            if (grid.get(r).length() != cols) {
                throw invalid("모든 행의 길이가 같아야 해요 (0행 %d칸, %d행 %d칸)", cols, r, grid.get(r).length());
            }
        }
    }

    private static ApiException invalid(String format, Object... args) {
        return new ApiException(ErrorCode.INVALID_MAP, String.format(format, args));
    }
}
