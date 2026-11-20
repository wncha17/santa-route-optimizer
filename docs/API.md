# 산타 네비 API 명세

> Day 4 변경: 알고리즘 `BITMASK_DP` 추가, AUTO 추천 3단계, 에러 코드 `BRUTE_FORCE_TOO_SLOW` → `TOO_SLOW`, 집 상한 16 → 19채, 알고리즘 비교 API 추가.
> Day 5 변경: 지도 문자 `*` 눈길(이동 비용 3) 추가, 눈길이 있으면 거리표를 다익스트라로 만든다. 응답에 `distanceAlgorithm`·`distanceComplexity`, 비교 응답에 `bfsCheck` 추가. 더미 지도 4번 "눈보라 마을".
> Day 6 변경: 저장하지 않고 검사만 하는 `POST /api/maps/check` 추가(DFS로 갈 수 없는 집 찾기). `POST /api/maps`는 갈 수 없는 집이 있으면 `UNREACHABLE_HOUSE`로 거절한다.

## 공통
- Base URL: `http://localhost:8080` (iOS 시뮬레이터에서도 같은 주소로 접근)
- 요청·응답: JSON (UTF-8)
- 저장소: 메모리(in-memory). 서버를 재시작하면 더미 지도 3개만 남는다.

### 에러 응답
```json
{ "code": "MAP_NOT_FOUND", "message": "id가 99인 지도가 없어요" }
```

| HTTP | code | 언제 |
|---|---|---|
| 400 | `INVALID_REQUEST` | 필수 값 누락, `algorithm` 값 오류 |
| 400 | `INVALID_MAP` | 지도 생성 검증 실패 (아래 규칙) |
| 400 | `UNREACHABLE_HOUSE` | 출발점에서 갈 수 없는 집이 있음 (지도 생성 시 거절) |
| 400 | `TOO_SLOW` | 직접 고른 알고리즘의 예상 연산이 1억 회 초과 (실행하지 않음) |
| 404 | `MAP_NOT_FOUND` | 없는 `mapId` |

## 지도 표기
| 문자 | 의미 |
|---|---|
| `S` | 산타 출발점 (정확히 1개) |
| `H` | 배달할 집 |
| `.` | 도로 |
| `#` | 건물 (통과 불가) |
| `*` | 눈길 (지나갈 수 있지만 이동 비용 3) |

- 좌표는 `row`, `col` 모두 0부터 센다.
- 상하좌우로만 움직인다. 대각선 이동은 없다.
- **이동 비용 = 들어가는 칸의 비용**: 도로 · 출발점 · 집은 1, 눈길은 3. "거리"는 이 비용의 합이다. 눈길이 없는 지도에서는 거리 = 칸 수.
- **집 번호**는 행 우선 순서(위→아래, 왼쪽→오른쪽)로 1번부터 매긴다.
- `grid`는 문자열 배열이다. 코테 입력처럼 `grid[r].charAt(c)`로 읽으면 된다.

### 지도 객체
```json
{
  "id": 1,
  "name": "작은 마을",
  "rows": 5,
  "cols": 7,
  "grid": [
    "S..#..H",
    ".#.#.#.",
    "H.....#",
    ".#.#...",
    "..H.#.H"
  ],
  "start": { "row": 0, "col": 0 },
  "houses": [
    { "id": 1, "row": 0, "col": 6 },
    { "id": 2, "row": 2, "col": 0 },
    { "id": 3, "row": 4, "col": 2 },
    { "id": 4, "row": 4, "col": 6 }
  ]
}
```
`start`와 `houses`는 서버가 `grid`에서 계산해서 넣는다.

---

## 1. 지도 전체 조회
`GET /api/maps`

**응답 200**: 지도 객체 배열 (`id` 오름차순)
```json
[
  { "id": 1, "name": "작은 마을", "rows": 5, "cols": 7, "grid": ["..."], "start": {}, "houses": [] },
  { "id": 2, "name": "눈 마을", "...": "..." },
  { "id": 3, "name": "큰 도시", "...": "..." }
]
```

## 2. 지도 생성
`POST /api/maps`

**요청**
```json
{
  "name": "우리 동네",
  "grid": [
    "S.H",
    ".#.",
    "H.."
  ]
}
```

**검증 규칙** (어기면 400 `INVALID_MAP`)
- `name`: 공백 불가, 최대 20자
- `grid`: 1~15행, 모든 행의 길이가 같고 1~15열
- 문자는 `S`, `H`, `.`, `#`, `*`만 쓸 수 있다.
- `S`는 정확히 1개다.
- `H`는 1~19개다. 19채는 비트마스크 DP도 1억 회를 넘어 그리디가 추천되는 첫 크기다. 20채부터는 완전탐색 예상 연산 20!·20이 Java `long` 범위를 넘는다.
- 출발점에서 모든 집에 갈 수 있어야 한다. 갈 수 없는 집이 있으면 400 `UNREACHABLE_HOUSE` (예: `"출발점에서 갈 수 없는 집이 있어요: 4번"`). 그래서 저장된 지도는 항상 모든 집에 갈 수 있다.
- 검증에 실패하면 id를 쓰지 않는다.

**응답 201**: 생성된 지도 객체 (`id`는 5부터 1씩 증가)

### 2-1. 지도 검사 (저장하지 않음)
`POST /api/maps/check`

지도 만들기 화면이 칸을 바꿀 때마다 부른다. 문제가 있어도 에러가 아니라 **200 + 검사 결과**로 돌려준다.

**요청**: `{ "grid": [...] }` (이름은 저장할 때 검사한다)

**응답 200**
```json
{ "valid": false, "houseCount": 5, "snowCount": 12, "problem": null, "unreachableHouses": [4] }
```

| 필드 | 설명 |
|---|---|
| `valid` | 저장해도 되는지 (`problem`이 없고 갈 수 없는 집도 없음) |
| `houseCount`, `snowCount` | 집 `H` 개수, 눈길 `*` 칸 수. 형식 문제가 있어도 센다 |
| `problem` | 형식 문제 하나 (지도 생성 검증 규칙과 같은 메시지). 없으면 `null` |
| `unreachableHouses` | 출발점에서 갈 수 없는 집 번호 (DFS flood fill, O(R·C)). `problem`이 있으면 검사하지 않아 `[]` |

## 3. 경로 탐색
`POST /api/routes`

**요청**
```json
{ "mapId": 1, "algorithm": "AUTO" }
```

| algorithm | 동작 | 방문 순서 시간복잡도 |
|---|---|---|
| `BRUTE_FORCE` | 모든 방문 순서를 백트래킹으로 전수조사 | O(K!·K) |
| `BITMASK_DP` | (지금 위치, 방문한 집 집합) 상태별 남은 최소 거리를 저장 | O(K²·2^K) |
| `GREEDY` | 지금 위치에서 가장 가까운 집부터 방문 | O(K²) |
| `AUTO` | 아래 추천 규칙대로 하나를 골라 실행 | - |

**응답 200**
```jsonc
{
  "mapId": 1,
  "requestedAlgorithm": "AUTO",
  "usedAlgorithm": "BRUTE_FORCE",
  "recommendedAlgorithm": "BRUTE_FORCE",
  "recommendReason": "집 4채 → 완전탐색 예상 96회 ≤ 1억 회",
  "visitOrder": [2, 3, 1, 4],
  "totalDistance": 22,
  "path": [
    { "row": 0, "col": 0 },
    { "row": 1, "col": 0 },
    { "row": 2, "col": 0 }
    // ... 총 23칸 (일부만 표시)
  ],
  "cumulativeCosts": [0, 1, 2, 3, 4 /* ... */, 22],
  "schedule": {
    "departureTime": "12/24 22:00",
    "minutesPerCost": 5,
    "stops": [
      { "visit": 1, "house": 2, "pathIndex": 2, "legDistance": 2, "cumulativeDistance": 2, "arrivalMinutes": 10, "arrivalTime": "12/24 22:10" },
      { "visit": 2, "house": 3, "pathIndex": 6, "legDistance": 4, "cumulativeDistance": 6, "arrivalMinutes": 30, "arrivalTime": "12/24 22:30" },
      { "visit": 3, "house": 1, "pathIndex": 14, "legDistance": 8, "cumulativeDistance": 14, "arrivalMinutes": 70, "arrivalTime": "12/24 23:10" },
      { "visit": 4, "house": 4, "pathIndex": 22, "legDistance": 8, "cumulativeDistance": 22, "arrivalMinutes": 110, "arrivalTime": "12/24 23:50" }
    ]
  },
  "timeComplexity": "O(K!·K)",
  "estimatedOperations": 96,
  "operations": 54,
  "elapsedMs": 0.003,
  "optimalGuaranteed": true,
  "distanceAlgorithm": "BFS",
  "distanceComplexity": "O(K·R·C)"
}
```

| 필드 | 설명 |
|---|---|
| `requestedAlgorithm` | 요청한 값 |
| `usedAlgorithm` | 실제로 실행한 알고리즘 (`AUTO`면 추천 결과) |
| `recommendedAlgorithm`, `recommendReason` | 추천 결과. 어떤 알고리즘을 요청하든 항상 내려준다. |
| `visitOrder` | 방문한 집 번호 순서 (출발점 제외) |
| `totalDistance` | 총 이동 비용 (도로 1, 눈길 3). 눈길이 없으면 총 이동 칸 수와 같다 |
| `path` | 출발점부터 마지막 집까지 실제로 지나가는 칸 목록. 눈길이 없으면 길이 = `totalDistance + 1` |
| `cumulativeCosts` | (Day 7) `path` 칸마다 출발점에서의 누적 비용(누적합). 길이 = `path`, 첫 값 0, 마지막 값 = `totalDistance`. 칸 하나의 비용은 `cumulativeCosts[i] - cumulativeCosts[i-1]` (도로 1, 눈길 3). iOS 산타 이동 애니메이션이 칸마다 걸리는 시간을 여기서 읽는다 |
| `schedule` | (Day 7) 배달 일정. 산타는 `departureTime`(12/24 22:00)에 출발하고 이동 비용 1마다 `minutesPerCost`(5)분이 걸린다 (눈길 1칸 = 15분) |
| `schedule.stops[]` | 방문 순서대로 정류장 하나씩. `pathIndex` = 이 집에 도착하는 `path` 칸, `legDistance` = 앞 정류장(출발점 또는 앞 집)에서 이 집까지 비용 = `cumulativeCosts[pathIndex] - cumulativeCosts[앞 정류장 pathIndex]`, `cumulativeDistance` = 출발점에서 누적 비용, `arrivalMinutes` = 누적 × 5, `arrivalTime` = 도착 예정 시각 (자정을 넘기면 `12/25 00:35`처럼 날짜가 바뀐다) |
| `timeComplexity` | 실행한 방문 순서 알고리즘의 시간복잡도 |
| `estimatedOperations` | 공식으로 계산한 예상 연산 수 (완전탐색 K!·K, 비트마스크 DP K²·2^K, 그리디 K²) |
| `operations` | 실제로 센 연산 수. 거리표 `d[i][j]`를 한 번 읽을 때 1회 (구현과 가지치기에 따라 다름). 예: 집 4채 완전탐색은 공식 96회, 가지치기 없는 백트래킹 4+12+24+24 = 64회, 가지치기를 넣은 현재 구현 54회. 비트마스크 DP는 표를 채우며 읽은 횟수 + 순서 복원 때 읽은 횟수 (큰 도시 135,228회, 공식 589,824회). 그리디는 K+(K-1)+…+1 회 |
| `elapsedMs` | 방문 순서 알고리즘 실행 시간(ms). 실행 환경마다 다르다. |
| `optimalGuaranteed` | 최적 경로가 보장되는지 (완전탐색 · 비트마스크 DP `true`, 그리디 `false`) |
| `distanceAlgorithm`, `distanceComplexity` | 거리표를 만든 알고리즘. 눈길이 없으면 `BFS` O(K·R·C), 있으면 `DIJKSTRA` O(K·R·C·log(R·C)) |

**탐색 규칙**
1. 거리표 준비: 출발점과 집마다 한 번씩 돌려 (K+1)×(K+1) 거리표를 만든다.
   - 눈길이 없으면 BFS O(K·R·C): 모든 비용이 1이라 "먼저 도착 = 가장 쌈"이 성립한다.
   - 눈길이 있으면 다익스트라 O(K·R·C·log(R·C)): BFS는 칸 수가 가장 적은 길을 찾을 뿐, 가장 싼 길을 찾지 못한다.
   - 모든 방문 순서 알고리즘에 공통이라 `estimatedOperations`, `operations`, `elapsedMs`에는 넣지 않는다.
2. 산타는 출발점에서 시작해 모든 집을 한 번씩 방문하면 끝난다. 출발점으로 돌아오지 않는다.
3. 완전탐색 · 비트마스크 DP에서 최적 순서가 여러 개면, 사전순으로 가장 앞선 순서를 고른다. 그래서 두 알고리즘의 답은 항상 같다.
4. 그리디에서 가장 가까운 집이 여러 개면, 번호가 작은 집을 고른다.

**AUTO 추천 규칙** (1억 연산 ≈ 1초): 1억 회 안에 끝나는 알고리즘 중 최적을 보장하는 것을 먼저 고른다.
1. 완전탐색 예상 연산 K!·K ≤ 1억 → `BRUTE_FORCE` (집 10채까지: K=10은 36,288,000회)
2. 아니면 비트마스크 DP 예상 연산 K²·2^K ≤ 1억 → `BITMASK_DP` (11~18채: K=18은 84,934,656회)
3. 둘 다 넘으면 → `GREEDY` (19채: DP 189,267,968회)

| recommendReason 예 | |
|---|---|
| 완전탐색 | `집 4채 → 완전탐색 예상 96회 ≤ 1억 회` |
| 비트마스크 DP | `집 12채 → 완전탐색 예상 5,748,019,200회는 너무 많고, 비트마스크 DP 예상 589,824회 ≤ 1억 회` |
| 그리디 | `집 19채 → 비트마스크 DP 예상 189,267,968회도 1억 회를 넘어 그리디(예상 361회)` |

**에러**
- 직접 고른 알고리즘(`BRUTE_FORCE` 또는 `BITMASK_DP`)의 예상 연산이 1억 회를 넘으면 400 `TOO_SLOW`. 실행하지 않는다.
  - 예: `"집 12채 → 완전탐색 예상 5,748,019,200회 > 1억 회 (약 57초). 자동추천을 쓰면 알맞은 알고리즘을 골라줘요"`
- 출발점에서 갈 수 없는 집이 있으면 400 `UNREACHABLE_HOUSE`. 메시지에 집 번호를 넣는다. (지도 생성에서 이미 거절하므로 정상적으로는 나오지 않는 방어 검사다.)

## 4. 알고리즘 비교
`POST /api/routes/compare`

같은 지도에서 완전탐색 → 비트마스크 DP → 그리디를 차례로 실행해 한 번에 돌려준다. 예상 연산이 1억 회를 넘는 알고리즘은 실행하지 않고 `TOO_SLOW`로 표시한다. (에러가 아니라 결과의 한 줄이다.)

**요청**
```json
{ "mapId": 3 }
```

**응답 200** (큰 도시)
```jsonc
{
  "mapId": 3,
  "houseCount": 12,
  "recommendedAlgorithm": "BITMASK_DP",
  "recommendReason": "집 12채 → 완전탐색 예상 5,748,019,200회는 너무 많고, 비트마스크 DP 예상 589,824회 ≤ 1억 회",
  "optimalDistance": 53,
  "results": [
    {
      "algorithm": "BRUTE_FORCE", "status": "TOO_SLOW", "timeComplexity": "O(K!·K)",
      "estimatedOperations": 5748019200, "operations": null, "totalDistance": null,
      "visitOrder": null, "elapsedMs": null, "optimalGuaranteed": true,
      "message": "집 12채 → 완전탐색 예상 5,748,019,200회 > 1억 회 (약 57초). 자동추천을 쓰면 알맞은 알고리즘을 골라줘요"
    },
    {
      "algorithm": "BITMASK_DP", "status": "DONE", "timeComplexity": "O(K²·2^K)",
      "estimatedOperations": 589824, "operations": 135228, "totalDistance": 53,
      "visitOrder": [3, 5, 7, 11, 6, 8, 10, 12, 9, 4, 2, 1], "elapsedMs": 4.77, "optimalGuaranteed": true,
      "message": null
    },
    {
      "algorithm": "GREEDY", "status": "DONE", "timeComplexity": "O(K²)",
      "estimatedOperations": 144, "operations": 78, "totalDistance": 60,
      "visitOrder": [3, 5, 7, 11, 10, 8, 6, 4, 2, 1, 9, 12], "elapsedMs": 0.004, "optimalGuaranteed": false,
      "message": null
    }
  ],
  "distanceAlgorithm": "BFS",
  "distanceComplexity": "O(K·R·C)",
  "bfsCheck": null,
  "mst": {
    "totalCost": 52,
    "roads": [
      { "from": 2, "to": 4, "cost": 2, "path": [{ "row": 1, "col": 11 }, { "row": 2, "col": 11 }, { "row": 2, "col": 10 }] }
      // ... 도로 12개 (비용 오름차순)
    ],
    "timeComplexity": "O(K²·log K)",
    "candidateEdges": 78,
    "examinedEdges": 27,
    "elapsedMs": 0.066
  }
}
```

**눈길 지도의 `bfsCheck`** (눈보라 마을)
```json
"bfsCheck": {
  "algorithm": "BRUTE_FORCE",
  "bfsVisitOrder": [2, 5, 3, 1, 4, 6], "bfsCellCount": 26, "bfsTotalDistance": 36,
  "dijkstraVisitOrder": [2, 5, 6, 4, 1, 3], "dijkstraTotalDistance": 31
}
```

| 필드 | 설명 |
|---|---|
| `houseCount` | 집 수 K |
| `recommendedAlgorithm`, `recommendReason` | `POST /api/routes`의 AUTO 추천과 같다 |
| `optimalDistance` | 최적 거리. 최적을 보장하는 알고리즘이 하나도 실행되지 않으면 `null` (예: 집 19채) |
| `results[]` | 완전탐색 → 비트마스크 DP → 그리디 순서. 경로(`path`)는 넣지 않는다 |
| `results[].status` | `DONE` = 실행함, `TOO_SLOW` = 예상 연산이 1억 회를 넘어 실행하지 않음 |
| `results[].message` | `TOO_SLOW`일 때 이유. `DONE`이면 `null` |
| `bfsCheck` | 눈길 지도에서만 채운다(없으면 `null`). "거리표를 BFS로 만들었다면?"을 추천 알고리즘(`algorithm`)으로 비교한다 |
| `bfsCheck.bfsVisitOrder`, `bfsCellCount` | BFS 칸 수표로 정한 방문 순서와 그 총 칸 수 (BFS가 보기에 가장 짧음) |
| `bfsCheck.bfsTotalDistance` | 그 순서대로 BFS가 찾은 길을 실제로 걸었을 때의 비용 (눈길 = 3) |
| `bfsCheck.dijkstraVisitOrder`, `dijkstraTotalDistance` | 다익스트라 비용표로 정한 순서와 비용 (정답) |
| `mst` | (Day 8) 썰매 도로 최소 연결: 출발점과 모든 집을 잇는 도로 비용의 최소 합. 거리표를 정점 K+1개 완전 그래프로 보고 크루스칼(간선 정렬 + Union-Find)로 구한다. 비용이 같으면 (from, to)가 작은 간선을 먼저 본다 |
| `mst.totalCost` | 도로 비용 합. 산타 경로도 모든 지점을 잇는 신장 트리라서 항상 `totalCost ≤ 최적 경로`. 최적을 계산하지 못한 지도(`optimalDistance = null`)에서 그리디를 평가하는 하한으로 쓴다 (집 19채 거대 마을: 그리디 19 = MST 19 → 그리디가 최적) |
| `mst.roads[]` | 채택한 도로 K개 (비용 오름차순). `from` · `to`: 0 = 출발점, 1..K = 집 번호. `path` = 실제로 지나가는 칸 (양 끝 포함, 거리표와 같은 BFS/다익스트라로 찾음). 도로끼리 겹치는 칸은 따로 센다 |
| `mst.candidateEdges`, `examinedEdges` | 후보 간선 수 (K+1)·K/2, 트리가 완성될 때까지 실제로 살펴본 간선 수 |
| 나머지 | `POST /api/routes` 응답의 같은 이름 필드와 뜻이 같다. `TOO_SLOW`면 실행 결과 필드(`operations`, `totalDistance`, `visitOrder`, `elapsedMs`)는 `null` |

**에러**: `INVALID_REQUEST`(mapId 누락), `MAP_NOT_FOUND`, `UNREACHABLE_HOUSE`

---

## 더미 지도 (서버 시작 시 등록)

| id | 이름 | 크기 | 집 | 완전탐색 예상 연산 | AUTO 추천 | 설계 의도 |
|---|---|---|---|---|---|---|
| 1 | 작은 마을 | 5×7 | 4 | 96 | 완전탐색 | 손으로 따라가 볼 수 있는 크기. 그리디도 최적과 같다. |
| 2 | 눈 마을 | 7×9 | 7 | 35,280 | 완전탐색 | 그리디가 최적보다 긴 경로를 내는 지도 |
| 3 | 큰 도시 | 10×12 | 12 | 5,748,019,200 | 비트마스크 DP | 완전탐색이 1억 회를 넘는 지도. DP로 최적 53칸 (그리디 60칸) |
| 4 | 눈보라 마을 | 7×9 | 6 | 4,320 | 완전탐색 (거리표는 다익스트라) | BFS로 풀면 틀리는 지도. BFS 순서는 26칸이지만 비용 36, 다익스트라는 비용 31 |

### 1. 작은 마을
```
S..#..H
.#.#.#.
H.....#
.#.#...
..H.#.H
```

### 2. 눈 마을
```
..H.#..H.
.#..#.#..
.#.....#H
H..S.#...
.#.#.H.#.
...#.#.H.
.H...#...
```

### 3. 큰 도시
```
S...#....H..
.##.#.##.##H
.H#......#H.
.##.###.##..
H...#H......
##.##.####.#
H..#....H#..
.#.#.##.##.H
.#...#H.....
H..#...#.H#.
```

### 4. 눈보라 마을
가운데 집(3번)이 눈 호수에 둘러싸여 있다. 호수를 가로지르면 칸 수는 줄지만 비용이 커진다.
```
S.......H
.#*****#.
.*******.
H***H***H
.*******.
.#*****#.
H.......H
```
