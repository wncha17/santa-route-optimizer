# Phase 1 학습 노트 — 산타 네비 (Day 1~3)

> Phase 1에서 만든 모든 것을 공부용으로 정리한 문서다. 각 절마다 실제 코드 파일 링크를 달았으니 코드와 나란히 읽으면 좋다.
> 기준 커밋: `7ecb8bc` (2026-11-11)

**이 문서를 읽고 나면**
- 격자 BFS, 순열 백트래킹(+가지치기), 그리디를 "왜 이렇게 짜는지"까지 설명할 수 있다.
- 입력 크기를 보고 시간복잡도로 알고리즘을 고를 수 있다. (1억 연산 ≈ 1초)
- 버튼 한 번에 iOS 앱 → Spring 서버 → 알고리즘 → 화면까지 무슨 일이 일어나는지 따라갈 수 있다.

**추천 읽는 순서**: 1장 → 2장 → **3~6장 (알고리즘, 코테 핵심)** → 7~8장 (앱 구조) → 10장 복습 퀴즈

---

## 목차
1. [한눈에 보기](#1-한눈에-보기)
2. [문제 정의 — 이 문제는 무엇인가](#2-문제-정의--이-문제는-무엇인가)
3. [BFS — 거리표 만들기](#3-bfs--거리표-만들기)
4. [완전탐색(백트래킹) — 모든 순서 따져 보기](#4-완전탐색백트래킹--모든-순서-따져-보기)
5. [그리디 — 가장 가까운 집부터](#5-그리디--가장-가까운-집부터)
6. [알고리즘 고르기 — 1억 연산 ≈ 1초](#6-알고리즘-고르기--1억-연산--1초)
7. [백엔드 구조 (Spring Boot)](#7-백엔드-구조-spring-boot)
8. [iOS 구조 (SwiftUI)](#8-ios-구조-swiftui)
9. [결정과 이유 (트레이드오프 기록)](#9-결정과-이유-트레이드오프-기록)
10. [복습 퀴즈](#10-복습-퀴즈)
11. [다음 단계: Phase 2 미리보기](#11-다음-단계-phase-2-미리보기)
- [부록: 파일 지도 · 실행 방법 · 용어](#부록)

---

## 1. 한눈에 보기

### 1.1 무엇을 만들었나

<img src="images/small-auto.png" width="300" align="right" alt="경로 탐색 화면">

**산타 네비**: 산타가 격자 마을의 집들에 선물을 배달하는 **가장 짧은 방문 순서**를 찾고, 알고리즘별로 **시간복잡도와 실제 연산 수**를 비교해 알맞은 알고리즘을 추천한다.

핵심 화면 하나에 모든 기능이 있다.
- 지도 선택 (작은 마을 · 눈 마을 · 큰 도시)
- 격자 지도: 🎅 출발점, 🏠 집, 🌲 건물
- 알고리즘 선택: 완전탐색 · 그리디 · 자동추천
- 결과: 지도 위 빨간 경로 + 방문 순서(초록 번호) + 결과 카드

<br clear="right">

### 1.2 전체 구조

```
[iOS 앱]   RouteSearchView ── 버튼 탭
                │
                ▼
           APIClient ──── POST /api/routes {"mapId":1,"algorithm":"AUTO"} ────┐
                                                                               │ HTTP (JSON)
[백엔드]                                                                       ▼
                                                                       RouteController
                                                                               │
                                                                        RouteService
                                              ┌────────────────────────┼─────────────────────┐
                                              ▼                        ▼                     ▼
                                         MapService            GridBfs (거리표)    BruteForceTsp / GreedyTsp
                                              │                    └── algorithm/ 패키지: Spring 없는 순수 Java ──┘
                                        MapRepository (메모리)
```

### 1.3 Day별로 한 일

| Day | 백엔드 | iOS | 문서 |
|---|---|---|---|
| 1 | 폴더 정리 · git, 지도 API (`GET/POST /api/maps`), 지도 검증, 공통 에러 처리 | 프로젝트 생성, 격자 지도 (더미 데이터) | `API.md`, `PLAN.md` |
| 2 | `GridBfs`, `BruteForceTsp`, `GreedyTsp`, `POST /api/routes`, 테스트 24개 | 알고리즘 선택, 결과 · 에러 카드 (저장된 응답) | |
| 3 | — | 실제 API 연동, 경로 선 · 방문 순서, 로딩 · 에러 화면 | CP2 시연 시나리오 |

### 1.4 요청 하나 따라가기 — "작은 마을 + 자동추천"

버튼 한 번에 일어나는 일을 순서대로 적으면 이렇다. 이 문서의 나머지는 각 단계를 자세히 푸는 것이다.

| # | 어디서 | 무슨 일 | 결과 |
|---|---|---|---|
| 1 | iOS `RouteSearchView` | 🛷 경로 탐색 버튼 탭 | `search()` 실행 |
| 2 | iOS `APIClient` | `POST /api/routes` 전송 | `{"mapId":1,"algorithm":"AUTO"}` |
| 3 | `RouteController` → `RouteService` | 요청 검증, 지도 조회 | 5×7 격자, 집 4채 |
| 4 | `GridBfs.distanceTable` | 출발점 + 집 4채에서 BFS 5번 | 5×5 거리표 ([3장](#3-bfs--거리표-만들기)) |
| 5 | `RouteService` | 도달 불가 집 검사 | 모두 갈 수 있음 |
| 6 | `RouteService` | 추천: 4!·4 = 96 ≤ 1억 | 완전탐색 ([6장](#6-알고리즘-고르기--1억-연산--1초)) |
| 7 | `BruteForceTsp.solve` | 순서 24가지를 가지치기하며 탐색 | 2→3→1→4, 22칸, 거리표 54번 읽음 ([4장](#4-완전탐색백트래킹--모든-순서-따져-보기)) |
| 8 | `GridBfs.shortestPath` × 4 | 구간 경로 이어 붙이기 | S→2 (2칸) + 2→3 (4칸) + 3→1 (8칸) + 1→4 (8칸) = 23칸짜리 `path` |
| 9 | iOS | JSON → `RouteResult` 디코딩 | 지도에 경로, 아래에 결과 카드 |

---

## 2. 문제 정의 — 이 문제는 무엇인가

### 2.1 지도 규칙

| 기호 | 뜻 |
|---|---|
| `S` | 산타 출발점 (1개) |
| `H` | 배달할 집 (1~16채) |
| `.` | 도로 |
| `#` | 건물 (통과 불가) |

- 상하좌우로만 움직이고, 한 칸 = 거리 1.
- **집 번호는 행 우선**: 위→아래, 왼쪽→오른쪽으로 훑으며 1번부터 매긴다.
- **출발점으로 돌아오지 않는다.** 모든 집을 한 번씩 방문하면 끝.

```
작은 마을 (5×7)          집 번호
S . . # . . H           . . . . . . 1
. # . # . # .           . . . . . . .
H . . . . . #    →      2 . . . . . .
. # . # . . .           . . . . . . .
. . H . # . H           . . 3 . . . 4
```

### 2.2 이 문제의 정체: 외판원 문제(TSP)

"모든 지점을 한 번씩 들르는 가장 짧은 순서"는 유명한 **외판원 문제(TSP, Traveling Salesman Problem)** 다. 여기서는 출발점이 정해져 있고 돌아오지 않는 버전이다.

TSP는 **빠르면서 항상 정답인 방법이 알려지지 않은** 대표 문제(NP-hard)다. 그래서 상황에 따라 전략을 바꾼다.

| 전략 | 정답 보장 | 속도 | 이 프로젝트 |
|---|---|---|---|
| 모든 순서를 다 해 본다 | ✅ | 매우 느림 O(K!·K) | 완전탐색 (Phase 1) |
| 중복 계산을 저장한다 | ✅ | 덜 느림 O(K²·2^K) | 비트마스크 DP (Day 4) |
| 그때그때 가장 좋아 보이는 걸 고른다 | ❌ | 매우 빠름 O(K²) | 그리디 (Phase 1) |

> **이 프로젝트의 핵심 메시지**: "정답 vs 속도"의 트레이드오프를 숫자(연산 수)로 보여주고, 입력 크기에 맞는 알고리즘을 고른다.

### 2.3 핵심 아이디어: 두 단계로 쪼개기

격자 위에서 바로 "방문 순서"를 고민하면 너무 복잡하다. 그래서 문제를 둘로 나눈다.

```
① BFS로 "관심 있는 점(출발점 + 집)들 사이의 최단거리"만 뽑는다
     격자 35칸  ──압축──▶  5×5 거리표 (점 5개짜리 완전 그래프)

② 거리표만 보고 "방문 순서"를 정한다  ← TSP (완전탐색 / 그리디)

③ 정한 순서대로 구간 최단 경로를 이어 붙인다  → 지도에 그릴 path
```

> **코테 포인트**: 큰 격자나 그래프를 "필요한 점들 사이의 거리표"로 압축하는 패턴은 자주 나온다. 여러 지점을 들러야 하는 최단 경로 문제를 보면 먼저 이 압축을 떠올리자.

---

## 3. BFS — 거리표 만들기

📄 [`GridBfs.java`](../backend/src/main/java/com/example/santa_route_optimizer/algorithm/GridBfs.java) · 테스트 [`GridBfsTest.java`](../backend/src/test/java/com/example/santa_route_optimizer/algorithm/GridBfsTest.java)

### 3.1 왜 BFS인가

모든 이동 비용이 1일 때, BFS는 **가까운 칸부터 차례로** 방문한다. 큐는 먼저 넣은 것을 먼저 꺼내므로 거리 0인 칸 → 거리 1인 칸들 → 거리 2인 칸들 … 순서로 나온다. 그래서 **어떤 칸을 처음 방문할 때의 거리가 곧 최단거리**다.

### 3.2 코드

```java
// 상, 하, 좌, 우
private static final int[] DR = {-1, 1, 0, 0};
private static final int[] DC = {0, 0, -1, 1};

public static int[][] distancesFrom(char[][] grid, int sr, int sc) {
    int rows = grid.length;
    int cols = grid[0].length;
    int[][] dist = new int[rows][cols];
    for (int[] row : dist) {
        Arrays.fill(row, -1);            // ① -1 = 아직 방문 안 함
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
                continue;                // ② 범위 체크를 배열 접근보다 먼저
            }
            if (grid[nr][nc] == '#' || dist[nr][nc] != -1) {
                continue;                // 건물이거나 이미 방문
            }
            dist[nr][nc] = dist[cur[0]][cur[1]] + 1;   // ③ 큐에 넣을 때 방문 표시
            queue.add(new int[]{nr, nc});
        }
    }
    return dist;
}
```

### 3.3 손으로 따라가기: 작은 마을, 출발점 S에서

`distancesFrom(grid, 0, 0)`의 결과다. 숫자는 S에서 그 칸까지의 최단거리다.

```
 지도            BFS 거리
S . . # . . H     0  1  2  #  8  9 10
. # . # . # .     1  #  3  #  7  # 11
H . . . . . #     2  3  4  5  6  7  #
. # . # . . .     3  #  5  #  7  8  9
. . H . # . H     4  5  6  7  #  9 10
```

- 큐에서 나오는 순서: `(0,0)` → `(1,0)` `(0,1)` → `(2,0)` `(0,2)` → `(3,0)` `(2,1)` `(1,2)` → … 거리 0, 1, 1, 2, 2, 3, 3, 3 … **거리 순서대로** 나온다.
- 1번 집 `(0,6)`은 S와 같은 줄인데 거리가 **10**이다. `(0,3)`이 건물이라 아래로 돌아가야 하기 때문이다.

### 3.4 거리표 (점 사이 최단거리)

출발점과 집마다 BFS를 한 번씩, 총 5번 돌려서 만든 표다. ([`GridBfsTest`](../backend/src/test/java/com/example/santa_route_optimizer/algorithm/GridBfsTest.java)의 기대값과 같다.)

|   | S | 1 | 2 | 3 | 4 |
|---|---|---|---|---|---|
| **S** | 0 | 10 | 2 | 6 | 10 |
| **1** | 10 | 0 | 8 | 8 | 8 |
| **2** | 2 | 8 | 0 | 4 | 8 |
| **3** | 6 | 8 | 4 | 0 | 8 |
| **4** | 10 | 8 | 8 | 8 | 0 |

- 대칭이다 (`d[i][j] == d[j][i]`). 양방향으로 같은 길을 쓰기 때문이다.
- 갈 수 없으면 `-1`이 들어간다. `RouteService`는 `d[0][j] == -1`인 집이 있으면 `UNREACHABLE_HOUSE` 에러를 낸다.

### 3.5 경로 복원 — 어느 칸을 지나가는가

거리만으로는 지도에 선을 그릴 수 없다. BFS를 돌 때 **"이 칸에 어느 칸에서 왔는지(prev)"** 를 적어 두고, 도착점에서 거꾸로 따라간다.

```java
// prev[r][c] = 직전 칸의 번호 (r * cols + c). 아직 방문 안 했으면 -1
prev[from[0]][from[1]] = from[0] * cols + from[1];   // 출발점은 자기 자신
...
prev[nr][nc] = cur[0] * cols + cur[1];               // BFS 중 기록

// 도착점에서 출발점까지 거꾸로 걷고, 마지막에 뒤집는다
int r = to[0], c = to[1];
while (true) {
    path.add(new int[]{r, c});
    if (r == from[0] && c == from[1]) break;
    int p = prev[r][c];
    r = p / cols;            // 번호 → 행
    c = p % cols;            // 번호 → 열
}
Collections.reverse(path);
```

- **좌표 두 개를 정수 하나로**: `r * cols + c`로 저장하면 `int[][]` 하나로 충분하다. 되돌릴 때는 `/ cols`와 `% cols`를 쓴다.
- 경로 길이 = 최단거리 + 1 (양 끝 칸 포함).
- 최단 경로가 여러 개면 방향 배열 순서(상 → 하 → 좌 → 우)에 따라 하나로 정해진다.
- 구간들을 이어 붙일 때는 구간의 첫 칸이 앞 구간의 마지막 칸과 같으니 빼고 붙인다 (`RouteService.buildPath`).

### 3.6 시간복잡도

| 작업 | 복잡도 | 작은 마을 | 큰 도시 |
|---|---|---|---|
| BFS 한 번 | O(R·C) | 35칸 | 120칸 |
| 거리표 (점 K+1개) | O(K·R·C) | 5 × 35 = 175 | 13 × 120 = 1,560 |

방문 순서 알고리즘(완전탐색 수억 회)에 비하면 아주 작다. 그래서 알고리즘 비교에서는 거리표 시간을 빼고 순서 정하기만 잰다.

### 3.7 코테 체크리스트 ✅
- [ ] `dist`를 `-1`로 채우면 `visited` 배열이 따로 필요 없다.
- [ ] **큐에 넣을 때** 방문 표시를 한다. 꺼낼 때 하면 같은 칸이 여러 번 들어가 느려진다.
- [ ] 범위 체크를 배열 접근보다 **먼저** 한다. (`ArrayIndexOutOfBounds` 방지)
- [ ] 방향은 `DR`, `DC` 배열과 `for (int d = 0; d < 4; d++)`.
- [ ] 큐는 `ArrayDeque`. `LinkedList`보다 빠르다.
- [ ] 가중치가 1이 아니면 BFS는 틀린다 → 다익스트라 (Day 5).

### 3.8 같이 풀어볼 문제
- 백준 2178 미로 탐색 — 이 프로젝트의 `distancesFrom`과 거의 같다
- 프로그래머스 게임 맵 최단거리
- 백준 7576 토마토 — 시작점이 여러 개인 BFS
- 백준 1697 숨바꼭질 — 격자가 아닌 1차원 BFS
- 백준 2206 벽 부수고 이동하기 — 상태(벽을 부쉈는지)를 더한 BFS

---

## 4. 완전탐색(백트래킹) — 모든 순서 따져 보기

📄 [`BruteForceTsp.java`](../backend/src/main/java/com/example/santa_route_optimizer/algorithm/BruteForceTsp.java) · 테스트 [`BruteForceTspTest.java`](../backend/src/test/java/com/example/santa_route_optimizer/algorithm/BruteForceTspTest.java)

### 4.1 아이디어

집이 K채면 방문 순서는 K! 가지다. 전부 만들어 보고 가장 짧은 것을 고르면 **반드시 최적**이다. 순서(순열)를 만드는 표준 방법이 **백트래킹**이다: 하나 고르고 → 더 깊이 → 돌아오면 고른 것을 되돌린다.

### 4.2 코드 — 코테 "순열 백트래킹" 기본형

```java
private void dfs(int depth, int last, int sum) {   // 방문한 집 수, 마지막 위치(0=출발점), 지금까지 거리
    if (depth == k) {                               // 모든 집 방문 = 순열 완성
        if (sum < bestDistance) {                   // 같으면 갱신 안 함 → 사전순 앞선 순서 유지
            bestDistance = sum;
            bestOrder = current.clone();            // ⚠️ clone 안 하면 이후에 내용이 바뀐다
        }
        return;
    }
    for (int next = 1; next <= k; next++) {         // 번호 작은 집부터 → 순열이 사전순으로 나온다
        if (visited[next]) continue;
        operations++;                               // 거리표 읽기 1회
        int nextSum = sum + dist[last][next];
        if (nextSum >= bestDistance) continue;      // ✂️ 가지치기
        visited[next] = true;                       // 고르고
        current[depth] = next;
        dfs(depth + 1, next, nextSum);              // 더 깊이
        visited[next] = false;                      // 되돌리기 (백트래킹)
    }
}
```

`bestDistance`는 `Integer.MAX_VALUE`로 시작한다. 처음 완성한 순열이 무조건 최선이 된다.

### 4.3 상태 공간 트리 따라가기 (집 3채짜리 예시)

작은 예시로 손으로 따라가 보자. 거리표:

|   | S | 1 | 2 | 3 |
|---|---|---|---|---|
| **S** | 0 | 2 | 4 | 5 |
| **1** | 2 | 0 | 3 | 4 |
| **2** | 4 | 3 | 0 | 1 |
| **3** | 5 | 4 | 1 | 0 |

괄호 안은 그 지점까지의 부분합이다.

```
S (0)
├─ 1 (2)
│  ├─ 2 (5)
│  │  └─ 3 (6)   ✅ 완성: 1→2→3 = 6  → 최선 = 6
│  └─ 3 (6)      ✂️ 6 ≥ 6 → 가지치기
├─ 2 (4)
│  ├─ 1 (7)      ✂️ 7 ≥ 6
│  └─ 3 (5)
│     └─ 1 (9)   ✂️ 9 ≥ 6
└─ 3 (5)
   ├─ 1 (9)      ✂️ 9 ≥ 6
   └─ 2 (6)      ✂️ 6 ≥ 6
```

- 거리표를 읽은 횟수(트리의 화살표 수) = **11번**
- 가지치기가 없었다면 = 3 + 6 + 6 = **15번** (순열 6개를 끝까지)
- 공식 K!·K = 3!·3 = **18번**

### 4.4 실제 연산 수가 공식보다 적은 이유

| 지도 | 공식 K!·K | 가지치기 없는 백트래킹 | 가지치기 있음 (현재 구현) |
|---|---|---|---|
| 작은 마을 (K=4) | 96 | 64 | **54** |
| 눈 마을 (K=7) | 35,280 | 13,699 | **3,365** |

1. **공식 K!·K**는 "순열마다 처음부터 K번 더한다"고 센 값이다.
2. **백트래킹은 앞부분을 공유한다.** `1→2→3`과 `1→2→4`는 `1→2`까지 같은 계산을 쓴다. 그래서 읽는 횟수 = 트리의 간선 수 = P(K,1) + P(K,2) + … + P(K,K). K=4면 4 + 12 + 24 + 24 = 64.
3. **가지치기**는 가망 없는 가지를 통째로 버린다. 눈 마을에서는 공식의 1/10 아래로 줄었다.

> ⚠️ 가지치기 효과는 지도마다 다르고, 최악의 경우에는 거의 줄지 않는다. 그래서 **추천 규칙은 최악의 경우인 공식 K!·K로 판단한다** ([6장](#6-알고리즘-고르기--1억-연산--1초)).

### 4.5 집 수(K)별 연산 수

| K | 공식 K!·K | 가지치기 없는 백트래킹 | 1억/초 기준 |
|---|---|---|---|
| 4 | 96 | 64 | 즉시 |
| 7 | 35,280 | 13,699 | 즉시 |
| 8 | 322,560 | 109,600 | 0.003초 |
| 9 | 3,265,920 | 986,409 | 0.03초 |
| **10** | **36,288,000** | 9,864,100 | **0.36초 ✅** |
| **11** | **439,084,800** | 108,505,111 | **4.4초 ❌** |
| 12 | 5,748,019,200 | 1,302,061,344 | 57초 ❌ |
| 13 | 80,951,270,400 | 16,926,797,485 | 13분 ❌ |

집이 1채 늘 때마다 약 (K+1)배로 늘어난다. **10채와 11채 사이에서 1초를 넘는다.**

### 4.6 동률 처리 — `<` 하나의 의미

- 번호 작은 집부터 시도하므로 순열은 사전순으로 만들어진다: `[1,2,3]`, `[1,3,2]`, `[2,1,3]`, …
- `sum < bestDistance`일 때만 갱신하면, 같은 거리의 순서가 나중에 나와도 **먼저 찾은(사전순으로 앞선) 순서가 남는다**.
- 가지치기 조건 `nextSum >= bestDistance`의 `=`도 같은 역할이다. 같은 거리가 될 가지를 미리 버린다.

결과가 하나로 정해지니 테스트 기대값도 하나로 쓸 수 있다.

### 4.7 코테 체크리스트 ✅
- [ ] `visited[next] = false` **되돌리기**를 빼먹지 않는다.
- [ ] 최선 순서를 저장할 때 `current.clone()`. 배열을 그대로 대입하면 이후 탐색이 내용을 바꾼다.
- [ ] 최솟값은 `Integer.MAX_VALUE`로 시작한다.
- [ ] 부분합을 **인자로 들고 내려간다**. 다 만든 뒤 다시 더하지 않는다.
- [ ] 가지치기는 **거리가 음수가 아닐 때만** 안전하다. 음수 간선이 있으면 "지금 크다 = 나중에도 크다"가 깨진다.
- [ ] 입력 범위가 N ≤ 10 정도면 순열 완전탐색을 의심해 보자.

### 4.8 같이 풀어볼 문제
- 백준 15649 N과 M (1) — 순열 백트래킹 템플릿
- 백준 10971 외판원 순회 2 — 이 프로젝트와 거의 같다 (돌아오는 버전)
- 백준 14889 스타트와 링크 — 조합 백트래킹

---

## 5. 그리디 — 가장 가까운 집부터

📄 [`GreedyTsp.java`](../backend/src/main/java/com/example/santa_route_optimizer/algorithm/GreedyTsp.java) · 테스트 [`GreedyTspTest.java`](../backend/src/test/java/com/example/santa_route_optimizer/algorithm/GreedyTspTest.java)

### 5.1 아이디어

지금 위치에서 **아직 안 간 집 중 가장 가까운 곳**으로 간다. 이것을 K번 반복한다. 되돌아보지 않으니 빠르다.

### 5.2 코드

```java
for (int step = 0; step < k; step++) {
    int nearest = -1;
    int nearestDistance = Integer.MAX_VALUE;
    for (int house = 1; house <= k; house++) {
        if (visited[house]) continue;
        operations++;                        // 거리표 읽기 1회
        int d = dist[current][house];
        if (d < nearestDistance) {           // 같으면 바꾸지 않음 → 번호 작은 집 유지
            nearest = house;
            nearestDistance = d;
        }
    }
    visited[nearest] = true;
    order[step] = nearest;
    total += nearestDistance;
    current = nearest;
}
```

- 시간복잡도: K번 고르기 × 후보 최대 K개 = **O(K²)**
- 실제 읽기 횟수: K + (K−1) + … + 1 = **K(K+1)/2** → 작은 마을 10회, 눈 마을 28회, 큰 도시 78회

### 5.3 그리디는 왜 틀릴 수 있나 — 눈 마을

<table>
<tr>
<td align="center"><img src="images/snow-greedy.png" width="360" alt="눈 마을 그리디 경로"><br><b>그리디: 32칸</b> ⚠️</td>
<td align="center"><img src="images/snow-brute-force.png" width="360" alt="눈 마을 완전탐색 경로"><br><b>완전탐색: 29칸</b> ✅</td>
</tr>
</table>

초록 번호가 방문 순서다. 구간별 거리로 비교하면 차이가 한눈에 보인다.

| | 처음 | 가운데 (같음) | 끝 | 합계 |
|---|---|---|---|---|
| 그리디 | S→4 **(3)** | 4→7→5→6→3→2 (20) | 2→1 **(9)** | **32** |
| 최적 | S→1 **(4)** + 1→4 **(5)** | 4→7→5→6→3→2 (20) | — | **29** |

- 두 경로는 가운데 20칸이 **완전히 같고**, 1번 집을 언제 들르느냐만 다르다.
- 처음에 1번 집을 들르면 4 + 5 = **9칸**, 마지막으로 미루면 3 + 9 = **12칸**이다.
- 그리디는 첫 걸음에서 "3칸 vs 4칸"만 보고 4번 집을 골랐다. 그 대가로 마지막에 1번 집까지 9칸을 되돌아갔다. → **3칸 손해**

덤으로, S에서 4번 집과 5번 집은 둘 다 거리 3이다. 동률이라 번호가 작은 4번이 선택됐다.

> **핵심**: 지금 가장 좋아 보이는 선택이 전체에서도 최선이라는 보장은 없다. 그리디가 정답이 되려면 "지금의 선택이 나중 선택을 망치지 않는다"는 **증명**이 필요하다.

### 5.4 그래도 그리디를 쓰는 이유

<img src="images/city-auto-greedy.png" width="360" align="right" alt="큰 도시 자동추천(그리디)">

큰 도시(집 12채)에서 완전탐색은 57초가 걸린다. 그리디는 **78번 읽고 즉시** 60칸짜리 경로를 낸다. 최적(53칸, Day 4 DP로 확인 예정)보다 7칸 길지만, 기다릴 수 없을 때는 "충분히 좋은 답을 바로" 주는 게 낫다.

<br clear="right">

### 5.5 코테 체크리스트 ✅
- [ ] 그리디 풀이는 **반례부터 찾아본다**. 반례가 바로 떠오르면 DP나 완전탐색을 고민한다.
- [ ] 정렬 후 하나씩 고르는 형태가 많다. (끝나는 시간 순, 큰 단위 순 …)
- [ ] 동률일 때 무엇을 고를지 문제 조건을 꼭 확인한다.

### 5.6 같이 풀어볼 문제
- 백준 1931 회의실 배정 — 그리디가 정답인 대표 문제 (끝나는 시간 순 정렬)
- 백준 11047 동전 0 — 동전 단위가 서로 배수일 때만 그리디가 정답

---

## 6. 알고리즘 고르기 — 1억 연산 ≈ 1초

📄 [`RouteService.java`](../backend/src/main/java/com/example/santa_route_optimizer/route/RouteService.java)

### 6.1 추천 규칙

```java
static final long OPERATION_LIMIT = 100_000_000L;   // 코테 기준 1억 연산 ≈ 1초

long bruteForceEstimate = BruteForceTsp.estimatedOperations(k);   // K!·K
Algorithm recommended = bruteForceEstimate <= OPERATION_LIMIT ? Algorithm.BRUTE_FORCE : Algorithm.GREEDY;
Algorithm used = request.algorithm() == Algorithm.AUTO ? recommended : request.algorithm();
if (used == Algorithm.BRUTE_FORCE && bruteForceEstimate > OPERATION_LIMIT) {
    throw new ApiException(ErrorCode.BRUTE_FORCE_TOO_SLOW, ...);   // 실행하지 않고 바로 거절
}
```

- **실행하기 전에** 공식으로 판단한다. 코테에서 문제의 입력 범위를 보고 알고리즘을 고르는 것과 같은 사고방식이다.
- 완전탐색을 직접 골랐는데 너무 크면, 57초 동안 서버를 붙잡는 대신 **바로 에러**를 돌려준다.

<img src="images/city-brute-force-too-slow.png" width="420" alt="시간 초과 예상 카드">

### 6.2 입력 크기별 허용 복잡도 (코테 어림표)

1초 제한 기준의 대략적인 어림이다. 언어나 상수에 따라 달라진다.

| 입력 크기 N | 가능한 복잡도 | 대표 알고리즘 |
|---|---|---|
| N ≤ 10 | O(N!) | 순열 완전탐색 ← Phase 1 |
| N ≤ 20 | O(2^N · N²) | 비트마스크 DP ← Day 4 |
| N ≤ 500 | O(N³) | 플로이드-워셜 |
| N ≤ 5,000 | O(N²) | 이중 반복문 |
| N ≤ 1,000,000 | O(N log N) | 정렬, 힙, 다익스트라 |
| N ≤ 1억 | O(N) | 누적합, 투포인터 |

### 6.3 시간 측정

```java
long startNanos = System.nanoTime();
TspResult result = used == Algorithm.BRUTE_FORCE ? BruteForceTsp.solve(dist) : GreedyTsp.solve(dist);
double elapsedMs = (System.nanoTime() - startNanos) / 1_000_000.0;
```

- 경과 시간은 `currentTimeMillis()`가 아니라 `nanoTime()`으로 잰다. (시스템 시계 변경에 영향받지 않는다)
- 방문 순서 알고리즘만 잰다. 거리표와 경로 복원은 모든 알고리즘에 공통이라 빼야 공정하다.
- 첫 요청은 JIT 컴파일 전이라 느리게 나올 수 있다. 같은 요청을 다시 보내면 빨라진다.

---

## 7. 백엔드 구조 (Spring Boot)

### 7.1 패키지와 계층

| 패키지 | 클래스 | 역할 |
|---|---|---|
| `common` | `ErrorCode`, `ApiException`, `ErrorResponse`, `GlobalExceptionHandler` | 모든 에러를 `{code, message}` 한 형식으로 |
| `map` | `MapController` → `MapService` → `MapRepository` | 지도 조회 · 생성 |
| `map` | `GridMap`, `Point`, `House` | 지도 도메인 (검증 + 출발점 · 집 계산) |
| `map` | `CreateMapRequest`, `MapResponse`, `DummyMapInitializer` | DTO, 서버 시작 시 더미 지도 3개 등록 |
| `route` | `RouteController` → `RouteService` | 경로 탐색 흐름 (거리표 → 추천 → 실행 → 경로) |
| `route` | `Algorithm`, `RouteRequest`, `RouteResponse` | 알고리즘 종류, DTO |
| `algorithm` | `GridBfs`, `BruteForceTsp`, `GreedyTsp`, `TspResult` | **Spring 없는 순수 Java**. 코테 풀이처럼 입력(배열) → 출력 |

```
Controller : HTTP 요청/응답만 담당 (JSON ↔ 객체)
    ▼
Service    : 흐름과 규칙 (검증, 추천, 시간 측정)
    ▼
Repository : 저장 · 조회 (지금은 메모리)

algorithm  : 어디에도 의존하지 않는 계산 → 단위 테스트가 쉽고, 코테 코드로 그대로 쓸 수 있다
```

### 7.2 `POST /api/routes` 처리 흐름

```java
public RouteResponse search(RouteRequest request) {
    // 0. 요청 검증 → INVALID_REQUEST
    GridMap map = mapService.getById(request.mapId());          // 없으면 MAP_NOT_FOUND
    char[][] grid = toCharGrid(map);
    int[][] points = toPoints(map);                             // [0] = 출발점, [i] = i번 집

    int[][] dist = GridBfs.distanceTable(grid, points);         // 1. 거리표
    checkReachable(dist);                                       // 2. 도달 불가 → UNREACHABLE_HOUSE

    // 3. 추천 (6.1)  4. 실행 + 시간 측정 (6.3)
    // 5. 방문 순서대로 구간 경로 이어 붙이기
    return new RouteResponse(..., buildPath(grid, points, order), ...);
}
```

### 7.3 에러 처리를 한 곳에서

```java
// 어디서든 이렇게 던지면
throw new ApiException(ErrorCode.MAP_NOT_FOUND, "id가 99인 지도가 없어요");

// @RestControllerAdvice 가 받아서 HTTP 응답으로 바꾼다
@ExceptionHandler(ApiException.class)
public ResponseEntity<ErrorResponse> handleApiException(ApiException e) {
    ErrorCode code = e.getErrorCode();
    return ResponseEntity.status(code.getStatus())
            .body(new ErrorResponse(code.name(), e.getMessage()));
}
```

| code | HTTP | 언제 |
|---|---|---|
| `INVALID_REQUEST` | 400 | JSON 문법 오류, `algorithm`에 없는 값, 필수 값 누락 |
| `INVALID_MAP` | 400 | 지도 생성 검증 실패 |
| `UNREACHABLE_HOUSE` | 400 | 출발점에서 갈 수 없는 집 |
| `BRUTE_FORCE_TOO_SLOW` | 400 | 완전탐색 예상 연산 > 1억 |
| `MAP_NOT_FOUND` | 404 | 없는 지도 id |

- 컨트롤러마다 try-catch를 쓰지 않아도 된다.
- iOS는 `code`를 보고 카드 제목(⏱️ 시간 초과, 🚧 갈 수 없는 집)을 고른다.
- `algorithm: "DIJKSTRA"`처럼 enum에 없는 값은 JSON 변환 단계에서 실패한다(`HttpMessageNotReadableException`). 이것도 같은 형식으로 바꿔 준다.

### 7.4 지도 검증 — 생성자에서 끝낸다

📄 [`GridMap.java`](../backend/src/main/java/com/example/santa_route_optimizer/map/GridMap.java)

```java
for (int r = 0; r < rows; r++) {
    for (int c = 0; c < cols; c++) {
        char ch = grid.get(r).charAt(c);
        switch (ch) {
            case 'S' -> { foundStart = new Point(r, c); startCount++; }
            case 'H' -> foundHouses.add(new House(foundHouses.size() + 1, r, c));  // 행 우선 → 번호 1, 2, 3…
            case '.', '#' -> { }
            default -> throw invalid("허용되지 않는 문자 '%c' (row=%d, col=%d)…", ch, r, c);
        }
    }
}
```

- 검증 규칙: 이름 1~20자, 1~15행 · 1~15열, 모든 행 길이 같음, 문자는 `S H . #`만, `S` 정확히 1개, `H` 1~16개.
- **생성자에서 검증**하면 잘못된 `GridMap` 객체는 아예 만들어질 수 없다. 이후 코드는 "지도가 올바르다"고 믿고 쓸 수 있다.
- 집 번호를 따로 정렬할 필요가 없다. 행 우선으로 훑으면서 만나는 순서가 곧 번호다.

### 7.5 메모리 저장소

📄 [`MapRepository.java`](../backend/src/main/java/com/example/santa_route_optimizer/map/MapRepository.java)

```java
private final ConcurrentSkipListMap<Long, GridMap> store = new ConcurrentSkipListMap<>();
private final AtomicLong sequence = new AtomicLong();

public GridMap save(GridMap map) {
    map.assignId(sequence.incrementAndGet());
    store.put(map.getId(), map);
    return map;
}
```

- `ConcurrentSkipListMap` = **여러 요청이 동시에 와도 안전한 TreeMap**. key(id) 순으로 정렬돼 있어서 목록 조회가 자동으로 id 순이다.
- `AtomicLong`은 동시 요청에서도 id가 겹치지 않게 1씩 올린다.
- `new GridMap(...)`에서 검증에 실패하면 `save`까지 가지 않으니 **id가 낭비되지 않는다**. (실패 3번 뒤 새 지도는 id 5를 받았다.)
- 서버를 재시작하면 비워지고, `DummyMapInitializer`가 더미 지도 3개를 다시 등록한다.

### 7.6 DTO는 `record`

```java
public record RouteRequest(Long mapId, Algorithm algorithm) { }
```

- JSON 모양을 그대로 옮긴 불변 데이터 클래스다. 생성자, getter(`mapId()`), `equals`가 자동으로 생긴다.
- `mapId`를 `long`이 아니라 `Long`으로 둔 이유: 요청에 빠지면 `null`이 되어 "누락"을 알아챌 수 있다.

### 7.7 테스트 전략 — 코테 예제처럼

| 테스트 | 수 | 무엇을 | 방식 |
|---|---|---|---|
| `GridMapTest` | 5 | 집 번호 매기기, 검증 실패 4종 | 단위 |
| `GridBfsTest` | 4 | 작은 마을 거리표, -1, 경로 복원 | 단위 |
| `BruteForceTspTest` | 4 | 최적 거리 · 순서 · **연산 수**, 사전순 동률 | 단위 |
| `GreedyTspTest` | 4 | 그리디 거리 · 순서 · 연산 수, 눈 마을이 최적보다 김 | 단위 |
| `RouteServiceTest` | 6 | AUTO 추천, 에러 4종, 경로 유효성 | Spring 없이 `new`로 조립 |
| `contextLoads` | 1 | 서버가 뜨고 더미 지도 3개가 검증을 통과 | Spring 전체 |

- **기대값은 Python으로 따로 계산했다.** 같은 코드로 기대값을 만들면 버그도 같이 복사되니까, 독립적으로 구현한 값과 맞춰 봤다.
- 경로는 정답 하나를 비교하지 않고 **성질**을 검사한다: 길이 = 거리 + 1, 한 칸씩 이동, 건물 통과 없음, 마지막 칸 = 마지막 집.

---

## 8. iOS 구조 (SwiftUI)

### 8.1 파일 구성

| 파일 | 역할 |
|---|---|
| [`ContentView.swift`](../ios/SantaRoute/SantaRoute/ContentView.swift) | 첫 화면. Day 4에 TabView로 바뀔 자리 |
| [`Views/RouteSearchView.swift`](../ios/SantaRoute/SantaRoute/Views/RouteSearchView.swift) | 핵심 화면. 상태 관리와 API 호출 |
| [`Views/GridMapView.swift`](../ios/SantaRoute/SantaRoute/Views/GridMapView.swift) | 격자 지도 + 경로 선 + 번호 |
| [`Views/ResultCardView.swift`](../ios/SantaRoute/SantaRoute/Views/ResultCardView.swift) | 결과 카드, 에러 카드 |
| [`Network/APIClient.swift`](../ios/SantaRoute/SantaRoute/Network/APIClient.swift) | 서버 통신 (`URLSession` + async/await) |
| [`Models/GridMap.swift`](../ios/SantaRoute/SantaRoute/Models/GridMap.swift), [`RouteResult.swift`](../ios/SantaRoute/SantaRoute/Models/RouteResult.swift) | API JSON과 같은 모양의 `Codable` 모델 |
| `Models/DummyData*.swift` | #Preview 전용 예시 (실제 응답 저장본) |

### 8.2 화면 상태 (`@State`)

| 상태 | 뜻 | 바뀌면 |
|---|---|---|
| `maps` | 서버에서 받은 지도 목록 | 상단 메뉴 갱신 |
| `selectedMapId` | 고른 지도 | 지도 다시 그림, 결과 지움 |
| `mapsError` | 지도 로딩 실패 | "지도를 불러오지 못했어요" 화면 |
| `algorithm` | 고른 알고리즘 | 결과 지움 |
| `outcome` | `Result<RouteResult, APIError>?` | 결과 카드 또는 에러 카드, 지도에 경로 |
| `isSearching` | 탐색 중인지 | 버튼에 스피너 |

`outcome`을 `Result` 하나로 둔 이유: "성공 결과"와 "에러"가 동시에 있을 수 없다는 사실을 타입으로 표현한다. 둘 다 `nil`이면 아직 탐색 전이다.

### 8.3 서버 통신

```swift
private func send<T: Decodable>(_ request: URLRequest) async throws -> T {
    let data: Data
    let response: URLResponse
    do {
        (data, response) = try await URLSession.shared.data(for: request)
    } catch {
        throw APIError(code: "NETWORK", message: "서버에 연결할 수 없어요. …")   // 서버 꺼짐
    }
    guard let http = response as? HTTPURLResponse else { … }
    guard (200..<300).contains(http.statusCode) else {
        // 400 · 404 는 서버가 { code, message } 를 내려준다 → 그대로 APIError 로
        throw (try? JSONDecoder().decode(APIError.self, from: data)) ?? APIError(code: "HTTP_\(http.statusCode)", …)
    }
    return try JSONDecoder().decode(T.self, from: data)
}
```

- `async/await`: 응답을 기다리는 동안 화면이 멈추지 않는다. 콜백 지옥 없이 위에서 아래로 읽힌다.
- 제네릭 `send<T>` 하나로 지도 목록(`[GridMap]`)과 경로 결과(`RouteResult`)를 모두 처리한다.
- 서버 에러 형식이 하나(7.3)라서 앱도 `APIError` 하나로 받는다.
- 시뮬레이터는 Mac의 `localhost`에 바로 접근할 수 있고, ATS(앱 보안 정책) 예외 설정도 필요 없었다. 실제 아이폰에서는 `localhost`가 아이폰 자신이라 서버 주소를 바꿔야 한다. (Day 8 배포)

### 8.4 늦게 온 응답 버리기

```swift
private func search() async {
    let mapId = selectedMapId          // 요청 보낼 때의 값을 기억
    let requested = algorithm
    isSearching = true
    defer { isSearching = false }      // 성공하든 실패하든 끝나면 스피너 끄기
    let result = … await APIClient.shared.searchRoute(mapId: mapId, algorithm: requested) …
    // 기다리는 동안 사용자가 지도나 알고리즘을 바꿨다면, 이 결과는 지금 화면과 맞지 않는다
    guard mapId == selectedMapId, requested == algorithm else { return }
    withAnimation { outcome = result }
}
```

네트워크는 언제 끝날지 모른다. 응답이 오기 전에 화면 상태가 바뀔 수 있다는 점(경쟁 상태, race condition)을 항상 생각해야 한다.

### 8.5 지도 그리기 — 세 겹

```
③ 기호     🎅 🏠 🌲 + 빨간 번호(집 번호) + 초록 번호(방문 순서)
② 경로 선   칸 가운데를 순서대로 잇는 빨간 Path
① 바닥     도로(흰색) · 건물(연두) · 경로가 지나가는 칸(연분홍)
```

선을 맨 위에 그리면 집과 산타 이모지를 가린다. 그래서 바닥과 기호 사이에 끼워 넣었다.

칸 가운데 좌표 공식 (바깥 여백 1pt, 칸 사이 간격 1pt):

```
칸 크기  cell = (전체 너비 − 2 − (열 수 − 1)) / 열 수
가운데 x = 1 + col × (cell + 1) + cell / 2
가운데 y = 1 + row × (cell + 1) + cell / 2
```

서버가 준 `path`(칸 목록)를 이 공식으로 화면 좌표로 바꾸고 `Path`로 잇는다.

### 8.6 Codable — JSON과 모델을 같은 모양으로

```swift
struct RouteResult: Codable {
    let visitOrder: [Int]          // JSON 키 "visitOrder" 와 이름이 같으면 자동 변환
    let totalDistance: Int
    let usedAlgorithm: Algorithm   // "BRUTE_FORCE" → .bruteForce (rawValue)
    …
}
```

Day 1~2에는 **실제 서버 응답을 그대로 저장해 더미로** 썼다. 그래서 Day 3에 API로 바꿀 때 모델(`GridMap`, `RouteResult`)과 결과 카드는 하나도 고치지 않았다. 바뀐 건 "데이터를 어디서 가져오는지"(로딩 · 에러 상태)뿐이다.

---

## 9. 결정과 이유 (트레이드오프 기록)

| 결정 | 이유 |
|---|---|
| 출발점으로 **돌아오지 않는다** | 배달은 마지막 집에서 끝난다. 문제가 단순해지고 화면도 깔끔하다. |
| 동률 규칙을 정했다 (사전순 / 번호 작은 집) | 결과가 하나로 정해져야 테스트 기대값을 쓸 수 있다. |
| 시간 초과를 **실행 전에** 판단 | 57초 걸릴 일을 서버가 붙잡지 않는다. 코테의 "입력 범위 보고 판단"과 같다. |
| 완전탐색에 가지치기 추가 | 같은 정답을 훨씬 적은 연산으로 낸다. 단, 추천 판단은 최악(공식)으로 한다. |
| 연산 수를 "거리표 읽기"로 센다 | 알고리즘끼리 같은 잣대로 비교할 수 있다. |
| `algorithm/` 은 Spring 없는 순수 Java | 코테 코드처럼 읽고, 단위 테스트가 쉽다. |
| Java 17 유지 | 코테 환경과 맞추기 위해서다. |
| 저장소는 메모리 | Phase 1 목표(핵심 화면 작동)에 DB는 필요 없다. 부차적인 건 최소로. |
| 실제 응답을 저장해 더미로 사용 | 더미 → API 전환 때 모델과 결과 카드는 그대로 썼다. |
| 버튼 비활성화 대신 "탐색 중 누름 무시" | iOS 새 디자인에서 비활성 버튼은 빨간 배경이 사라져 거의 안 보였다. |
| 결과 카드로 자동 스크롤하지 않음 | 스크롤되면 경로가 그려진 지도가 가려진다. |
| 기능 브랜치 → main → push | 작업 단위가 커밋 기록에 남고, 두 기기(iMac · MacBook)가 GitHub로 맞춰진다. |

---

## 10. 복습 퀴즈

답을 먼저 떠올려 보고 펼쳐 보자.

<details>
<summary><b>Q1.</b> BFS에서 방문 표시를 "큐에서 꺼낼 때" 하면 어떤 문제가 생길까?</summary>

같은 칸이 큐에 여러 번 들어간다. 꺼내기 전까지는 방문 안 한 것으로 보여서, 이웃 여러 곳에서 그 칸을 중복으로 넣기 때문이다. 결과(거리)는 맞을 수 있지만 큐가 커져서 느려지고 메모리 초과가 날 수 있다. → **넣을 때 표시**.
</details>

<details>
<summary><b>Q2.</b> 눈길(이동 비용 3)이 섞인 지도에서 BFS 거리표는 왜 틀릴까?</summary>

BFS는 "먼저 도착한 경로 = 짧은 경로"라고 가정한다. 이 가정은 모든 이동 비용이 같을 때만 성립한다. 비용이 다르면 칸 수는 적어도 비용이 큰 경로가 먼저 도착할 수 있다. → 우선순위 큐로 "지금까지 비용이 가장 작은 것"부터 꺼내는 **다익스트라** (Day 5).
</details>

<details>
<summary><b>Q3.</b> 백트래킹에서 <code>visited[next] = false</code>를 빼먹으면?</summary>

한 번 고른 집이 계속 "방문함"으로 남는다. 첫 순열 `[1, 2, …, K]`를 완성하고 나면 모든 집이 방문 표시라서, 돌아와도 고를 집이 없다. 결국 **순열 하나만** 보고 끝나서 최적이 아닐 수 있다.
</details>

<details>
<summary><b>Q4.</b> 가지치기 조건 <code>nextSum >= bestDistance</code>를 <code>></code>로 바꾸면?</summary>

최적 거리와 순서는 그대로다. 완성 시점의 갱신 조건이 `<`라서 동률 순서로 바뀌지 않는다. 하지만 최선과 같은 거리가 될 가지를 버리지 않으니 **연산 수가 늘어난다**: 작은 마을 54 → 60회, 눈 마을 3,365 → 3,890회.
</details>

<details>
<summary><b>Q5.</b> 그리디에서 <code>d &lt; nearestDistance</code>를 <code>&lt;=</code>로 바꾸면 동률 처리는?</summary>

같은 거리면 나중에 본 후보로 바뀌니까 **번호가 큰 집**이 선택된다. 눈 마을이라면 첫 걸음에서 S→4(3)와 S→5(3) 중 5번이 선택되어 경로 전체가 달라진다.
</details>

<details>
<summary><b>Q6.</b> 집이 11채인 지도에 자동추천을 쓰면 어떤 알고리즘이 선택될까? 이유는?</summary>

그리디. 11!·11 = 439,084,800 > 1억이라 1초 안에 끝난다는 보장이 없다 (약 4.4초). 10채면 36,288,000이라 완전탐색이다.
</details>

<details>
<summary><b>Q7.</b> 완전탐색의 실제 연산 수가 공식 K!·K보다 적은 이유 두 가지는?</summary>

① 백트래킹은 순열의 공통 앞부분 계산을 공유한다 (부분합을 들고 내려감). ② 가지치기로 가망 없는 가지를 통째로 버린다.
</details>

<details>
<summary><b>Q8.</b> 경로 복원에서 <code>prev</code>에 좌표 대신 <code>r * cols + c</code>를 저장하면 무엇이 좋고, 어떻게 되돌릴까?</summary>

좌표 두 개를 정수 하나로 저장하니 `int[][] prev` 하나면 된다 (`int[][][]`나 객체가 필요 없다). 되돌릴 때는 `r = p / cols`, `c = p % cols`.
</details>

<details>
<summary><b>Q9.</b> (iOS) 탐색 버튼을 누르고 응답이 오기 전에 지도를 바꾸면 어떻게 되나?</summary>

요청 보낼 때의 `mapId`와 `algorithm`을 기억해 뒀다가, 응답이 왔을 때 지금 화면 값과 다르면 결과를 버린다. 그래서 다른 지도의 경로가 잘못 그려지지 않는다.
</details>

<details>
<summary><b>Q10.</b> 지도 검증을 <code>GridMap</code> 생성자에서 하면 좋은 점은?</summary>

검증을 통과하지 못한 지도는 객체로 존재할 수 없다. 그래서 저장소, 경로 탐색 등 이후 코드는 "출발점이 정확히 하나, 행 길이가 같음" 같은 조건을 다시 확인하지 않아도 된다. 실패하면 저장 전에 예외가 나서 id도 낭비되지 않는다.
</details>

---

## 11. 다음 단계: Phase 2 미리보기

| Day | 주제 | 이번 문서와의 연결 |
|---|---|---|
| 4 | **비트마스크 DP** `dp[방문한 집 집합][마지막 집]` | 완전탐색이 반복하는 계산("같은 집들을 방문하고 같은 집에 서 있는 상태")을 저장한다. O(K²·2^K): K=12면 144 × 4,096 = **589,824회**로 큰 도시의 최적(53칸)을 즉시 찾는다. 그리디(60칸)보다 7칸 짧다. |
| 4 | 알고리즘 비교 탭 | 같은 지도에서 세 알고리즘을 한 번에 돌려 표로 비교한다. |
| 5 | **다익스트라 + 힙** | Q2의 답. 눈길(비용 3)이 생기면 BFS 대신 `PriorityQueue`. |
| 6 | **DFS (flood fill)** | 지도를 만들 때 출발점에서 갈 수 없는 집을 미리 찾는다. |

같이 풀어볼 문제: 백준 2098 외판원 순회 (비트마스크 DP), 1753 최단경로 (다익스트라)

---

## 부록

### A. 파일 지도

```
backend/src/main/java/com/example/santa_route_optimizer/
├── algorithm/   GridBfs · BruteForceTsp · GreedyTsp · TspResult      ← 3~5장
├── route/       RouteController · RouteService · Algorithm · DTO      ← 6장, 7.2
├── map/         MapController · MapService · MapRepository · GridMap  ← 7.4, 7.5
└── common/      ErrorCode · ApiException · GlobalExceptionHandler     ← 7.3

backend/src/test/java/.../   algorithm/*Test · route/RouteServiceTest · map/GridMapTest   ← 7.7

ios/SantaRoute/SantaRoute/
├── Views/       RouteSearchView · GridMapView · ResultCardView        ← 8장
├── Network/     APIClient                                             ← 8.3
└── Models/      GridMap · RouteResult · DummyData*                    ← 8.6

docs/   API.md (명세) · PLAN.md (일정) · STUDY-PHASE1.md (이 문서)
```

### B. 직접 돌려 보기

```bash
cd backend && ./gradlew test        # 테스트 24개
cd backend && ./gradlew bootRun     # 서버 (포트 8080)
```

서버를 켠 뒤 다른 터미널에서:

```bash
curl -s localhost:8080/api/maps
curl -s -X POST localhost:8080/api/routes -H 'Content-Type: application/json' -d '{"mapId":2,"algorithm":"GREEDY"}'
```

iOS: Xcode에서 `ios/SantaRoute/SantaRoute.xcodeproj`를 열고 iPhone 시뮬레이터로 ⌘R.

> 💡 공부 팁: `BruteForceTsp.dfs`의 가지치기 `if (nextSum >= bestDistance) { continue; }` 블록을 주석 처리하고 `./gradlew test`를 돌려 보자. 거리와 순서 검사는 통과하지만, 연산 수가 54 → 64, 3,365 → 13,699로 바뀌어 연산 수 검사가 실패한다. 확인한 뒤에는 되돌려 두자.

### C. 용어 정리

| 용어 | 뜻 |
|---|---|
| TSP (외판원 문제) | 모든 지점을 한 번씩 방문하는 가장 짧은 순서를 찾는 문제 |
| BFS (너비 우선 탐색) | 가까운 것부터 차례로 탐색. 비용이 모두 같을 때 최단거리 |
| 백트래킹 | 하나 고르고 → 더 깊이 → 되돌리기를 반복하며 모든 경우를 만드는 방법 |
| 가지치기 | 답이 될 가망이 없는 탐색 가지를 미리 잘라내는 것 |
| 그리디 | 매 순간 가장 좋아 보이는 선택만 하는 방법. 빠르지만 정답 보장 X |
| 시간복잡도 | 입력 크기가 커질 때 연산 수가 늘어나는 정도 (O 표기) |
| 상태 공간 트리 | 백트래킹이 만드는 선택들의 나무. 간선 수 = 실제 연산 수 |
| DTO | 계층 사이에서 데이터를 옮기는 객체 (여기서는 요청 · 응답) |
| `record` (Java) | 불변 데이터 클래스. 생성자 · getter · equals 자동 생성 |
| `Codable` (Swift) | JSON ↔ 구조체 자동 변환 |
| async/await | 기다리는 작업을 화면을 멈추지 않고 위에서 아래로 쓰는 문법 |
| 경쟁 상태 (race condition) | 비동기 작업이 끝나는 순서에 따라 결과가 달라지는 상황 |
