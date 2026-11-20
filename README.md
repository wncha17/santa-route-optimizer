# 🎅 산타 네비 (santa-route-optimizer)

산타가 격자 지도 위 여러 집에 선물을 배달하는 경로를 찾는 iOS 앱입니다.
같은 지도를 여러 알고리즘으로 풀어 **정답(최적 여부)과 속도(연산 수)** 를 비교하고, 집 수에 맞는 알고리즘을 자동으로 추천합니다.

- 10일 프로젝트 (2026-11-11 ~), 1인 개발
- 목적: 코딩테스트(Java) 대비 알고리즘 학습. 알고리즘은 Spring 의존 없는 순수 Java로, 코테 풀이처럼 작성했습니다.
- iOS: SwiftUI · Swift Charts / 백엔드: Spring Boot 4.1 · Java 17 (in-memory 저장소)

## 화면

| 경로 탐색 (작은 마을, 자동추천) | 그리디가 최적이 아닌 경우 (눈 마을) | 1억 회를 넘으면 실행하지 않음 (큰 도시) |
|---|---|---|
| ![작은 마을](docs/images/small-auto.png) | ![눈 마을 그리디](docs/images/snow-greedy.png) | ![큰 도시 완전탐색](docs/images/city-brute-force-too-slow.png) |

| 산타 이동 시뮬레이션 (눈보라 마을) | 배달 일정 (누적합) | 썰매 도로 최소 연결 (큰 도시 MST) |
|---|---|---|
| ![산타 이동](docs/images/snowstorm-santa-done.png) | ![배달 일정](docs/images/snowstorm-schedule.png) | ![큰 도시 MST](docs/images/city-mst.png) |

탭 3개
1. 🛷 **경로 탐색**: 지도 · 알고리즘을 고르면 지도 위에 경로와 방문 순서를 그리고 결과 카드(추천 이유, 총 거리, 시간복잡도, 예상/실제 연산 수, 실행 시간, 최적 보장)를 보여 줍니다. [🛷 산타 출발]을 누르면 산타가 한 칸씩 이동하고(눈길은 3배 느리게) 배달 일정 카드에 도착 시각이 표시됩니다.
2. 📊 **알고리즘 비교**: 완전탐색 · 비트마스크 DP · 그리디를 한 번에 돌려 연산 수를 로그 눈금 차트로 비교합니다. 눈길 지도에서는 "BFS로 풀면 얼마나 틀리는지", 모든 지도에서 MST(최적 경로의 하한)를 함께 보여 줍니다.
3. ✏️ **지도 만들기**: 칸을 탭하거나 끌어서 🏠 🎅 🌲 ❄️ 를 칠하고, 칠할 때마다 서버가 "갈 수 없는 집"을 검사합니다. 저장하면 경로 탐색 탭에서 바로 열립니다.

## 지도

`S` 출발점 · `H` 집 · `.` 도로 · `#` 건물(통과 불가) · `*` 눈길(통과 가능, 비용 3)
이동 비용 = 들어가는 칸의 비용 (도로 1, 눈길 3). 산타는 모든 집을 한 번씩 들르면 끝나고 출발점으로 돌아오지 않습니다.

## 알고리즘

K = 집 수, R·C = 지도 행·열, L = 경로 칸 수

| 하는 일 | 알고리즘 | 시간복잡도 | 코드 |
|---|---|---|---|
| 거리표 (눈길 없음) | BFS, 출발점과 집마다 | O(K·R·C) | `GridBfs` |
| 거리표 (눈길 있음) | 다익스트라 + 우선순위 큐 | O(K·R·C·log(R·C)) | `GridDijkstra` |
| 방문 순서 (최적 보장) | 완전탐색 · 백트래킹 + 가지치기 | O(K!·K) | `BruteForceTsp` |
| 방문 순서 (최적 보장) | 비트마스크 DP (메모이제이션) | O(K²·2^K) | `BitmaskDpTsp` |
| 방문 순서 (최적 보장 X) | 그리디: 가장 가까운 집부터 | O(K²) | `GreedyTsp` |
| 갈 수 없는 집 찾기 | DFS flood fill | O(R·C) | `ReachabilityDfs` |
| 구간 비용 · 도착 시각 | 누적합 | 만들기 O(L), 구간 O(1) | `RoutePrefixSum` |
| 썰매 도로 최소 연결 | 크루스칼 MST + Union-Find | O(K²·log K) | `KruskalMst` |
| 산타 이동 애니메이션 | 시뮬레이션 | O(L) | iOS `SantaSimulation` |

알고리즘 코드는 `backend/src/main/java/.../algorithm/`에 있고, 파일마다 핵심 아이디어 · 시간복잡도 · 코테 포인트 · 같이 풀 문제를 주석으로 정리했습니다.

**자동 추천 (1억 연산 ≈ 1초)**: 1억 회 안에 끝나는 알고리즘 중 최적을 보장하는 것을 먼저 고릅니다.

| 집 수 | 추천 | 근거 |
|---|---|---|
| 1~10채 | 완전탐색 | 10!·10 = 36,288,000 ≤ 1억 |
| 11~18채 | 비트마스크 DP | 11!·11 = 439,084,800 > 1억, 18²·2¹⁸ = 84,934,656 ≤ 1억 |
| 19채 | 그리디 | 19²·2¹⁹ = 189,267,968 > 1억 |

직접 고른 알고리즘이 1억 회를 넘으면 실행하지 않고 `TOO_SLOW`를 돌려줍니다.

### 더미 지도 결과

| 지도 | 집 | 추천 | 최적 | 그리디 | MST 하한 | 보여 주는 것 |
|---|---|---|---|---|---|---|
| 작은 마을 | 4 | 완전탐색 | 22칸 | 22칸 | 22 | 최적 경로가 곧 MST |
| 눈 마을 | 7 | 완전탐색 | 29칸 | 32칸 | 24 | 그리디는 최적을 보장하지 않는다 |
| 큰 도시 | 12 | 비트마스크 DP | 53칸 | 60칸 | 52 | 완전탐색은 57억 회라 DP로 |
| 눈보라 마을 | 6 + 눈 호수 | 완전탐색 (다익스트라 거리표) | 비용 31 | 비용 31 | 30 | BFS 칸 수로 정하면 실제 비용 36 |

MST는 "출발점과 모든 집을 잇는 가장 싼 도로망"입니다. 산타 경로도 모든 지점을 잇는 트리 중 하나라서 **최적 경로 ≥ MST**입니다. 그래서 최적을 계산할 수 없는 19채 지도에서도 그리디가 MST와 같으면 그리디가 최적이라는 걸 알 수 있습니다.

## API

| Method | URL | 설명 |
|---|---|---|
| GET | `/api/maps` | 지도 전체 조회 |
| POST | `/api/maps` | 지도 생성 (갈 수 없는 집이 있으면 거절) |
| POST | `/api/maps/check` | 저장 없이 검사: 형식 문제 · 갈 수 없는 집 |
| POST | `/api/routes` | 경로 탐색 `{ mapId, algorithm: BRUTE_FORCE / BITMASK_DP / GREEDY / AUTO }` + 배달 일정 |
| POST | `/api/routes/compare` | 알고리즘 비교 `{ mapId }` + BFS 검증(눈길) + MST |

요청 · 응답 형식과 에러 코드는 [docs/API.md](docs/API.md)에 있습니다.

## 실행

1. 백엔드 (포트 8080): `cd backend && ./gradlew bootRun`
   - IntelliJ에서는 `backend/` 폴더를 열고 `SantaRouteOptimizerApplication`을 실행합니다.
   - 서버를 켤 때 더미 지도 4개가 등록됩니다. 저장소가 in-memory라 재시작하면 직접 만든 지도는 사라집니다.
2. iOS: Xcode에서 `ios/SantaRoute/SantaRoute.xcodeproj`를 열고 iOS 시뮬레이터로 ⌘R (Xcode 27.2, iOS 27.2 시뮬레이터에서 확인)
   - 앱은 `http://localhost:8080`에 연결합니다. 시뮬레이터에서는 Mac의 localhost에 그대로 닿습니다.
3. 테스트: `cd backend && ./gradlew test` (JUnit 73개. 더미 지도의 정답 거리 · 방문 순서 · 연산 수를 코테 예제처럼 검증)

## 구조

```
santa-route-optimizer/
├── backend/     Spring Boot (common · map · route · algorithm)
├── ios/         SwiftUI 앱 (Models · Network · Views)
└── docs/        API.md(명세) · PLAN.md(일정) · STUDY-PHASE1.md(학습 노트) · MENTORING.md
```
