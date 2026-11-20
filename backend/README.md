# 🎅 산타 네비 — 백엔드

산타가 격자 지도 위 여러 집에 선물을 배달하는 경로를 찾고, 알고리즘별 정답(최적 여부)과 연산 수를 비교해 알맞은 알고리즘을 추천하는 API 서버입니다. iOS 앱(SwiftUI)은 모바일 저장소에 있습니다.

- Spring Boot 4.1 · Java 17 · Gradle, 저장소는 in-memory
- 알고리즘은 Spring 의존 없는 순수 Java로, 코딩테스트 풀이처럼 작성했습니다 (`src/main/java/.../algorithm/`).

## 실행
- 서버 (포트 8080): `./gradlew bootRun` 또는 IntelliJ에서 `SantaRouteOptimizerApplication` 실행. 켤 때 더미 지도 4개가 등록됩니다.
- 테스트: `./gradlew test` (JUnit 73개)

## 지도
`S` 출발점 · `H` 집 · `.` 도로 · `#` 건물(통과 불가) · `*` 눈길(통과 가능, 비용 3). 이동 비용 = 들어가는 칸의 비용. 산타는 모든 집을 한 번씩 들르면 끝납니다 (복귀 없음).

## API

| Method | URL | 설명 |
|---|---|---|
| GET | `/api/maps` | 지도 전체 조회 |
| POST | `/api/maps` | 지도 생성 `{ name, grid }` (갈 수 없는 집이 있으면 400 `UNREACHABLE_HOUSE`) |
| POST | `/api/maps/check` | 저장 없이 검사 `{ grid }` → 형식 문제 · 갈 수 없는 집 |
| POST | `/api/routes` | 경로 탐색 `{ mapId, algorithm: BRUTE_FORCE / BITMASK_DP / GREEDY / AUTO }` → 방문 순서 · 경로 · 연산 수 · 배달 일정 |
| POST | `/api/routes/compare` | 알고리즘 비교 `{ mapId }` → 알고리즘별 결과 · BFS 검증(눈길 지도) · MST |

```bash
curl -X POST localhost:8080/api/routes -H "Content-Type: application/json" -d '{"mapId":1,"algorithm":"AUTO"}'
```

## 알고리즘

K = 집 수, R·C = 지도 행·열, L = 경로 칸 수

| 하는 일 | 알고리즘 | 시간복잡도 | 클래스 |
|---|---|---|---|
| 거리표 (눈길 없음) | BFS | O(K·R·C) | `GridBfs` |
| 거리표 (눈길 있음) | 다익스트라 + 우선순위 큐 | O(K·R·C·log(R·C)) | `GridDijkstra` |
| 방문 순서 (최적) | 완전탐색 · 백트래킹 | O(K!·K) | `BruteForceTsp` |
| 방문 순서 (최적) | 비트마스크 DP | O(K²·2^K) | `BitmaskDpTsp` |
| 방문 순서 (최적 X) | 그리디 | O(K²) | `GreedyTsp` |
| 갈 수 없는 집 | DFS flood fill | O(R·C) | `ReachabilityDfs` |
| 구간 비용 · 도착 시각 | 누적합 | 만들기 O(L), 구간 O(1) | `RoutePrefixSum` |
| 썰매 도로 최소 연결 | 크루스칼 MST + Union-Find | O(K²·log K) | `KruskalMst` |

**자동 추천 (1억 연산 ≈ 1초)**: 완전탐색(집 10채까지) → 비트마스크 DP(11~18채) → 그리디(19채). 직접 고른 알고리즘이 1억 회를 넘으면 실행하지 않고 400 `TOO_SLOW`.

| 더미 지도 | 집 | 추천 | 최적 | 그리디 | MST 하한 |
|---|---|---|---|---|---|
| 작은 마을 | 4 | 완전탐색 | 22 | 22 | 22 |
| 눈 마을 | 7 | 완전탐색 | 29 | 32 | 24 |
| 큰 도시 | 12 | 비트마스크 DP | 53 | 60 | 52 |
| 눈보라 마을 (눈길) | 6 | 완전탐색 + 다익스트라 | 31 | 31 | 30 |

최적 경로도 모든 지점을 잇는 트리 중 하나라서 항상 **최적 ≥ MST**입니다. 최적을 계산할 수 없는 19채 지도에서도 MST로 하한을 압니다.
