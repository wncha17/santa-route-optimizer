package com.example.santa_route_optimizer.map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.santa_route_optimizer.common.ApiException;
import com.example.santa_route_optimizer.common.ErrorCode;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MapServiceTest {

    /** CP3 문서 와이어프레임의 "우리 동네": 4번 집이 건물에 갇혀 있다. */
    private static final List<String> OUR_TOWN = List.of(
            "S......H.",
            ".#...#...",
            "..**.**..",
            ".#**H**#.",
            "..**.**..",
            "...###...",
            "H..#H#..H");

    private MapService mapService;

    @BeforeEach
    void setUp() {
        mapService = new MapService(new MapRepository());
    }

    // ---- POST /api/maps/check ----

    @Test
    @DisplayName("검사 · 우리 동네: 집 5채, 눈길 12칸, 갈 수 없는 집 4번 → 저장 불가")
    void checkFindsUnreachableHouse() {
        MapCheckResponse result = mapService.check(OUR_TOWN);

        assertThat(result.valid()).isFalse();
        assertThat(result.houseCount()).isEqualTo(5);
        assertThat(result.snowCount()).isEqualTo(12);
        assertThat(result.problem()).isNull();
        assertThat(result.unreachableHouses()).containsExactly(4);
    }

    @Test
    @DisplayName("검사 · 4번 집을 막던 건물 하나를 도로로 바꾸면 저장 가능")
    void checkPassesAfterOpeningWall() {
        List<String> opened = OUR_TOWN.stream().map(row -> row.equals("...###...") ? "...#.#..." : row).toList();

        MapCheckResponse result = mapService.check(opened);

        assertThat(result.valid()).isTrue();
        assertThat(result.unreachableHouses()).isEmpty();
    }

    @Test
    @DisplayName("검사 · 형식 문제(출발점 없음)는 problem 으로 알려 주고, 개수는 그대로 센다")
    void checkReportsProblem() {
        MapCheckResponse result = mapService.check(List.of("..H", "*.."));

        assertThat(result.valid()).isFalse();
        assertThat(result.problem()).isEqualTo("출발점 S는 정확히 1개여야 해요 (현재 0개)");
        assertThat(result.houseCount()).isEqualTo(1);
        assertThat(result.snowCount()).isEqualTo(1);
        assertThat(result.unreachableHouses()).isEmpty();
    }

    @Test
    @DisplayName("검사 · grid 가 없어도 에러 없이 problem 으로 알려 준다")
    void checkWithoutGrid() {
        MapCheckResponse result = mapService.check(null);

        assertThat(result.valid()).isFalse();
        assertThat(result.problem()).isEqualTo("grid는 1~15행이어야 해요");
    }

    @Test
    @DisplayName("검사 · 집 20채는 형식 문제")
    void checkTooManyHouses() {
        String[] rows = new String[3];
        Arrays.fill(rows, "HHHHHHHHHH");
        rows[0] = "SHHHHHHHHH";

        assertThat(mapService.check(List.of(rows)).problem()).isEqualTo("집 H는 1~19개여야 해요 (현재 29개)");
    }

    // ---- POST /api/maps ----

    @Test
    @DisplayName("저장 · 갈 수 없는 집이 있으면 UNREACHABLE_HOUSE 로 거절하고 id 를 쓰지 않는다")
    void createRejectsUnreachableHouse() {
        assertThatThrownBy(() -> mapService.create("우리 동네", OUR_TOWN))
                .hasMessage("출발점에서 갈 수 없는 집이 있어요: 4번")
                .extracting(e -> ((ApiException) e).getErrorCode())
                .isEqualTo(ErrorCode.UNREACHABLE_HOUSE);

        GridMap saved = mapService.create("열린 마을", List.of("S.H"));
        assertThat(saved.getId()).isEqualTo(1L); // 실패한 저장이 id 를 쓰지 않았다
        assertThat(mapService.findAll()).hasSize(1);
    }
}
