package com.example.santa_route_optimizer.map;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** 서버가 뜰 때 더미 지도 3개를 등록한다. 격자는 docs/API.md "더미 지도"와 같다. */
@Component
@RequiredArgsConstructor
public class DummyMapInitializer implements ApplicationRunner {

    private final MapService mapService;

    @Override
    public void run(ApplicationArguments args) {
        // 1. 집 4채 — 완전탐색 96회
        mapService.create("작은 마을", List.of(
                "S..#..H",
                ".#.#.#.",
                "H.....#",
                ".#.#...",
                "..H.#.H"
        ));

        // 2. 집 7채 — 그리디가 최적보다 긴 경로를 내는 지도
        mapService.create("눈 마을", List.of(
                "..H.#..H.",
                ".#..#.#..",
                ".#.....#H",
                "H..S.#...",
                ".#.#.H.#.",
                "...#.#.H.",
                ".H...#..."
        ));

        // 3. 집 12채 — 완전탐색 약 57억 회라 그리디 추천
        mapService.create("큰 도시", List.of(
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
        ));

        // 4. 집 6채 + 눈길(*, 비용 3) — BFS(칸 수)로 순서를 정하면 비용 36, 다익스트라로 정하면 31
        mapService.create("눈보라 마을", List.of(
                "S.......H",
                ".#*****#.",
                ".*******.",
                "H***H***H",
                ".*******.",
                ".#*****#.",
                "H.......H"
        ));
    }
}
