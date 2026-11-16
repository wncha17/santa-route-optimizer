package com.example.santa_route_optimizer.map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.santa_route_optimizer.common.ApiException;
import com.example.santa_route_optimizer.common.ErrorCode;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GridMapTest {

    @Test
    @DisplayName("출발점과 집을 찾고, 집 번호는 행 우선 순서로 매긴다")
    void parsesStartAndHousesInRowMajorOrder() {
        GridMap map = new GridMap("작은 마을", List.of(
                "S..#..H",
                ".#.#.#.",
                "H.....#",
                ".#.#...",
                "..H.#.H"
        ));

        assertThat(map.getRows()).isEqualTo(5);
        assertThat(map.getCols()).isEqualTo(7);
        assertThat(map.getStart()).isEqualTo(new Point(0, 0));
        assertThat(map.getHouses()).containsExactly(
                new House(1, 0, 6),
                new House(2, 2, 0),
                new House(3, 4, 2),
                new House(4, 4, 6));
    }

    @Test
    @DisplayName("눈길 * 은 쓸 수 있는 문자다. 하나라도 있으면 hasSnow")
    void acceptsSnow() {
        GridMap snowy = new GridMap("눈길", List.of("S*H"));
        GridMap plain = new GridMap("도로", List.of("S.H"));

        assertThat(snowy.hasSnow()).isTrue();
        assertThat(plain.hasSnow()).isFalse();
    }

    @Test
    @DisplayName("출발점이 없으면 INVALID_MAP")
    void rejectsMissingStart() {
        assertInvalid(List.of("..H", "..."), "출발점 S는 정확히 1개");
    }

    @Test
    @DisplayName("행 길이가 다르면 INVALID_MAP")
    void rejectsJaggedGrid() {
        assertInvalid(List.of("S.H", ".."), "모든 행의 길이가 같아야");
    }

    @Test
    @DisplayName("허용되지 않는 문자가 있으면 INVALID_MAP")
    void rejectsUnknownCharacter() {
        assertInvalid(List.of("S.H", ".X."), "허용되지 않는 문자 'X' (row=1, col=1)");
    }

    @Test
    @DisplayName("집이 19채를 넘으면 INVALID_MAP")
    void rejectsTooManyHouses() {
        assertInvalid(List.of("SHHHHHHHHH", "HHHHHHHHHH", "H........."), "집 H는 1~19개여야 해요 (현재 20개)");
    }

    private void assertInvalid(List<String> grid, String messagePart) {
        assertThatThrownBy(() -> new GridMap("테스트", grid))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining(messagePart)
                .extracting(e -> ((ApiException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_MAP);
    }
}
