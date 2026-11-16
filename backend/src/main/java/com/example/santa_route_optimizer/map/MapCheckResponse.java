package com.example.santa_route_optimizer.map;

import java.util.List;

/**
 * POST /api/maps/check 응답.
 *
 * @param valid             저장해도 되는지 (형식 문제 없음 + 갈 수 없는 집 없음)
 * @param houseCount        집 H 개수
 * @param snowCount         눈길 * 칸 수
 * @param problem           형식 문제 (출발점 없음, 집 개수, 허용되지 않는 문자 …). 없으면 null
 * @param unreachableHouses 출발점에서 갈 수 없는 집 번호. 형식 문제가 있으면 검사하지 않아 빈 목록
 */
public record MapCheckResponse(
        boolean valid,
        int houseCount,
        int snowCount,
        String problem,
        List<Integer> unreachableHouses
) {
}
