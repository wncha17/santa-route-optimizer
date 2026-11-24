# 산타 네비 (santa-route-optimizer)

크리스마스 테마 10일 iOS 프로젝트(Day 1 = 2026-11-11, Day 1~9 개발, Day 10 발표). 산타가 격자 지도 위 여러 집에 선물을 배달하는 경로를 탐색하고, 알고리즘별 시간복잡도·연산량을 비교해 최적 알고리즘을 추천한다.
목적은 2027년 1월 말 코딩테스트(Java) 대비 알고리즘 학습이다. 부차적인 기능은 최소로 한다.

## 작업 규칙
- 대화와 문서는 한국어로 쓴다.
- `algorithm/` 패키지는 Spring 의존 없는 순수 Java로, 코테 풀이처럼 작성한다.
  - Claude가 작성한다 (Day 2에 사용자가 결정). 대신 공부용으로 핵심 아이디어·시간복잡도·코테 포인트를 주석과 설명으로 남긴다.
  - JUnit은 코테 예제 입출력처럼 더미 지도의 정답(거리·방문 순서·연산 수)을 검증한다.
- Controller, DTO, SwiftUI 화면 같은 반복 코드는 Claude가 작성한다.
- Java 17을 유지한다. 코테 환경과 맞추기 위해 최신 문법은 피한다.
- 저장소는 in-memory로 시작하고, DB는 필요해질 때 붙인다.
- iMac과 MacBook을 번갈아 쓴다. Claude 세션·메모리는 기기 간 공유되지 않으니, 세션 끝에 아래 "진행 상황"을 갱신하고 git으로 동기화한다.
- 커밋 메시지와 PR 설명에 `Co-Authored-By: Claude …` 같은 Claude 표기 줄을 넣지 않는다. GitHub에 사용자만 작성자로 보이게 한다(2026-11-17, 기존 커밋 24개에서도 지움).

## 구조 (Step 1 이후 목표)
```
santa-route-optimizer/
├── backend/        Spring Boot 4.1 + Java 17 (Gradle)
│   └── .../santa_route_optimizer/
│       ├── common/     에러 코드 · 예외 · 전역 예외 처리
│       ├── map/        지도 CRUD (Controller · Service · Repository)
│       ├── route/      경로 탐색 API
│       └── algorithm/  순수 Java 알고리즘
├── ios/SantaRoute/ SwiftUI
└── docs/           API.md(명세) · PLAN.md(일정) · STUDY-PHASE1.md(Phase 1 학습 노트, 이미지는 docs/images/)
```

## 도메인
격자 지도: `S` 산타 출발점, `H` 배달할 집, `.` 도로, `#` 건물(통과 불가), `*` 눈길(지나갈 수 있지만 비용 3). K = 집 수, R·C = 지도 행·열 수.
이동 비용 = 들어가는 칸의 비용(도로·S·H 1, 눈길 3). `totalDistance`는 이 비용의 합이고, 눈길이 없으면 칸 수와 같다.

| 단계 | 알고리즘 | 시간복잡도 |
|---|---|---|
| 거리표 준비 | 출발점과 집마다 BFS (눈길 없을 때) | O(K·R·C) |
| 거리표 준비 | 출발점과 집마다 다익스트라 (눈길 있을 때) | O(K·R·C·log(R·C)) |
| 방문 순서 | 완전탐색 (최적 보장) | O(K!·K) |
| 방문 순서 | 비트마스크 DP (최적 보장) | O(K²·2^K) |
| 방문 순서 | 그리디: 가장 가까운 집부터 (최적 보장 X) | O(K²) |
| 썰매 도로 | 크루스칼 MST + Union-Find (최적 경로의 하한) | O(K²·log K) |

추천 규칙(AUTO): 1억 연산 ≈ 1초. 1억 회 안에 끝나는 알고리즘 중 최적 보장을 먼저 고른다 → 완전탐색(집 10채까지) → 비트마스크 DP(11~18채) → 그리디(19채). 집은 1~19채. 직접 고른 알고리즘이 1억 회를 넘으면 `TOO_SLOW`.

## Phase 1 MVP (Day 3까지)
핵심 화면 1개: 경로 탐색 화면
- 상단: 지도 선택 (작은 마을 ▾)
- 격자 지도 (경로는 색으로 강조, 방문 순서 번호 표시)
- 알고리즘 선택: [완전탐색] [그리디] [자동추천] + [🛷 경로 탐색] 버튼
- 결과 카드: 추천 알고리즘, 방문 순서, 총 거리, 시간복잡도, 연산 횟수, 실행 시간, 최적 여부

API
| Method | URL | 설명 |
|---|---|---|
| GET | /api/maps | 지도 전체 조회 |
| POST | /api/maps | 지도 생성 |
| POST | /api/routes | 경로 탐색 `{ mapId, algorithm: BRUTE_FORCE / BITMASK_DP / GREEDY / AUTO }` |
| POST | /api/routes/compare | 알고리즘 비교 `{ mapId }` (Day 4) + MST `mst` (Day 8) |
| POST | /api/maps/check | 저장 없이 검사 `{ grid }` → 형식 문제 · DFS로 갈 수 없는 집 (Day 6). `POST /api/maps`는 갈 수 없는 집이 있으면 거절 |

더미 지도: 작은 마을(집 4채), 눈 마을(7채, 그리디가 최적이 아닌 케이스), 큰 도시(12채, 완전탐색이 1억 회를 넘어 비트마스크 DP가 추천되는 케이스), 눈보라 마을(6채 + 눈 호수, BFS로 풀면 틀리는 케이스)
요청·응답 형식, 에러 코드, 탐색 규칙(복귀 없음, 동률 처리), 더미 지도 격자는 `docs/API.md`가 기준이다.

## 일정
일별 계획·체크리스트·버릴 순서는 `docs/PLAN.md`가 기준이다. 진행하면서 그 파일의 체크박스를 갱신한다.

| 페이즈 | Day | 체크포인트 | 내용 |
|---|---|---|---|
| P1 핵심 화면 | 1~3 | CP1(Day 1), **CP2 핵심 화면 작동(Day 3)** | BFS · 완전탐색 · 그리디, 경로 탐색 화면 |
| P2 핵심+부가 | 4~6 | CP3 화면 설계(Day 5), 1st 멘토링(Day 6) | 비트마스크 DP · 알고리즘 비교 탭, 다익스트라(눈길), DFS · 지도 만들기 탭 |
| P3 마무리 | 7~9 | CP4 회고(Day 7), CP5 발표 준비(Day 9) | 시뮬레이션 · 누적합, 선택 알고리즘, 배포 시도 |
| - | 10 | 2nd 멘토링 · 발표 · 출시 시도 | |

## 진행 상황
- 현재: **Day 9 발표 준비**(11/20) — 발표 슬라이드 19장(아래 문서 링크, 발표자 노트에 구간별 시간). 권장 목차(개요 → 기획 · 설계 → 스택 · 아키텍처 → 구현 · 시연 → 차별점 · 회고 → 소감)로 본 발표 13장 약 7분 45초 + 학습 발표(비트마스크 DP) 4장 약 2분 30초, 앱-서버 연동 코드 슬라이드 4장, CP5 시연 시나리오 6단계를 `docs/PLAN.md` Day 9에 적고 시뮬레이터로 값 점검. 코드 동결(앱 · 서버 코드 변경 없음). Phase 3 학습 노트 완성. 11/22: 발표 대본 문서, 시연은 발표 중 시뮬레이터로 직접(슬라이드는 영상 없는 버전 유지), 코드 지도 구조도를 슬라이드 5 · 6에 넣음, 예비용 시연 영상(64초, `presentation/산타네비_시연.mp4`, git 제외), 녹화 중 찾은 크래시 수정(경로 탐색 후 지도 변경 시 이전 경로로 새 지도 칸을 읽음). 남은 일: 말로 하는 리허설 2회(사용자).
- 이전: Day 8(11/20) 선택 알고리즘은 MST: `KruskalMst`(크루스칼 + Union-Find) + 비교 API `mst` + iOS 비교 탭 MST 카드(금색 도로). 출시 범위는 **시뮬레이터 시연**으로 결정(배포 · TestFlight 안 함). README 3개(루트 전체 · `backend/` · `ios/` 과정 저장소용). 액센트 색 크리스마스 빨강. 시뮬레이터에서 탭 3개를 확인하고 UI 4곳 수정(마지막 집 🎁 가림, 시각 숫자 겹침, 범례 밀림, 도로 목록 표기).
- 그 전: Day 7(11/19) 누적합 `RoutePrefixSum` + 배달 일정, iOS 산타 이동 시뮬레이션. 1st 멘토링은 피드백 없음.
- 문서: CP3 화면 설계 + 진척은 Claude 문서 https://claude.ai/artifact/UhzYj4tJn4eSkr2A2KgYNK , Phase 1 학습 노트는 https://claude.ai/artifact/Nr1ScriJCnu6VdhPS9WKRu (저장소 `docs/STUDY-PHASE1.md`와 따로 관리), Phase 2 학습 노트(DP · 다익스트라 · DFS, Day 4~6)는 https://claude.ai/artifact/VLxKNg5w3dLCaRDG1zRR6j (Claude 문서로만 관리). Phase 3 학습 노트(누적합 · 시뮬레이션 · MST, Day 7~8)는 https://claude.ai/artifact/XysAQ7ZuydZFVGdSDDxdTJ (Claude 문서로만 관리). 발표 슬라이드(CP5, 19장)는 https://claude.ai/artifact/11d93XnyKjjKQQjgwJhRyg (비공개, 공유는 Share 메뉴), 발표 대본은 https://claude.ai/artifact/49g4wEK6PKj4SejRX6cfeb . 코드 구조 설명(서버 · 앱 파일 역할, 요청 흐름, 계약)은 https://claude.ai/artifact/JiW7AJwGJjiW2JsEeLsvk1 .
- 원격 저장소: https://github.com/wncha17/santa-route-optimizer (비공개). 작업 단위마다 기능 브랜치에 커밋 → main에 합치기 → push.
- 다음: Day 10 — 2nd 멘토링 · 발표. 그 전에 리허설 2회.
- git 원격: `origin` = 개인 GitHub(wncha17/santa-route-optimizer, 전체 저장소, `main`의 upstream). 과정 저장소는 폴더 하나씩만 올린다(2026-11-17부터).
  - `origin2` = project-3-backend-wncha17 ← `backend/` 내용만(저장소 루트에 build.gradle). `git push origin2 $(git subtree split --prefix=backend main):main`
  - `origin3` = project-3-mobile-wncha17 ← `ios/` 내용만(저장소 루트에 SantaRoute/). `git push origin3 $(git subtree split --prefix=ios main):main`
  - main 그대로 origin2·origin3에 push하지 않는다. push 대상은 사용자에게 확인한다.

## 실행
- 백엔드: `cd backend && ./gradlew bootRun` (포트 8080). Claude는 `.claude/launch.json`의 `backend` 설정으로 띄운다.
- 테스트: `cd backend && ./gradlew test`
- iOS: Xcode에서 `ios/SantaRoute/SantaRoute.xcodeproj`를 열고 시뮬레이터에서 ⌘R.
  - Xcode 27 새 프로젝트 형식(`project.xcproj`)이고 `SantaRoute/` 폴더가 동기화 폴더라, 이 폴더에 `.swift` 파일을 넣으면 프로젝트에 자동으로 들어간다.
  - 지도 만들기 탭 `Views/MapEditorView`: 도구 5개(🏠🎅🌲❄️⬜), DragGesture로 탭·끌어서 칠하기, `.task(id: grid)`로 250ms 뒤 `POST /api/maps/check`, 저장 후 `MapStore.requestedRouteMapId`로 경로 탐색 탭에서 열기.
  - 화면 구성: `ContentView`(TabView 3개 + `MapStore` 한 번 로드) → 탭 `Views/RouteSearchView`(핵심 화면: `GridMapView` 바닥·경로 선·기호 3겹, `ResultCardView` 결과·에러 카드) · 탭 `Views/CompareView`(눈길 지도면 BfsCheckCard + Swift Charts 로그 눈금 연산 수 차트 + 알고리즘별 카드). 눈길 표기는 `GridMap.hasSnow` · `distanceText`(눈길 있으면 "비용 31", 없으면 "22칸"). 공통 조각은 `Views/MapSelection.swift`(MapsGate · MapPicker · MapSummaryView). 모델은 `Models/GridMap.swift`, `Models/RouteResult.swift`(RouteResult · CompareResult), `Models/MapStore.swift`(@Observable 지도 목록). API 호출은 `Network/APIClient.swift`(baseURL `http://localhost:8080`, 실제 기기는 배포 주소로 바꿔야 함).
  - 산타 이동(Day 7): `Models/SantaSimulation.swift`(상태 index · deliveredCount, `step()` 한 칸 이동, 칸 비용 = 누적합 차이), `RouteSearchView`가 Task로 칸마다 비용 × 0.15초씩 `withAnimation(.linear)` 진행. `Views/DeliveryScheduleView.swift`(SantaPlayerBar · DeliveryScheduleCard). `GridMapView(simulation:)`이 지나온 길 · 움직이는 🎅 · 배달한 집 🎁를 그린다.
  - `Models/DummyData*.swift`는 #Preview 전용 예시(실제 API 응답 저장본, 지도 4개 · 경로 3개). 앱 실행 중에는 쓰지 않는다. API 응답 필드가 바뀌면 다시 저장해야 Preview가 디코딩된다.
- 알고리즘 테스트 기대값(거리표 읽기 수): 작은 마을 최적 22칸 [2,3,1,4] (완전탐색 54 · DP 58 · 그리디 10) · 눈 마을 최적 29칸 (완전탐색 3,365 · DP 1,369) / 그리디 32칸 · 큰 도시 DP 53칸 [3,5,7,11,6,8,10,12,9,4,2,1] (135,228) / 그리디 60칸 · 눈보라 마을 다익스트라 비용 31 [2,5,6,4,1,3] (완전탐색 684 · DP 501 · 그리디 21), BFS 칸 수표로 정하면 [2,5,3,1,4,6] 26칸 → 실제 비용 36 · DFS: CP3 "우리 동네"(벽에 갇힌 4번 집) 갈 수 없는 집 [4] · 누적합 배달 일정(22:00 출발, 비용 1 = 5분): 작은 마을 구간 2·4·8·8 → 22:10 · 22:30 · 23:10 · 23:50, 눈보라 마을 구간 3·3·8·3·3·11 → 마지막 3번 집 12/25 00:35 · MST(거리표 위 크루스칼, 동률은 from·to 작은 순): 작은 마을 22 · 눈 마을 24 · 큰 도시 52(후보 78개 중 27개 보고 완성) · 눈보라 마을 30 · 거대 마을(19채) 19 = 그리디 19. 백엔드 테스트 73개.

## 기기별 메모
- MacBook: 시스템 JDK는 26뿐이지만 Gradle toolchain이 JDK 17을 받아 `./gradlew test` 통과. Xcode 27.2, iOS 27.2 시뮬레이터. Xcode 업데이트 후 `xcode-select`가 Command Line Tools로 돌아가 있으면 `sudo xcode-select -s /Applications/Xcode.app/Contents/Developer`로 고친다(사용자가 직접 실행).
- iMac: Xcode 미설치. 홈 폴더(~)에 커밋 0개인 git 저장소가 잡혀 있으니 정리가 필요하다.
  - 이어가는 순서: Xcode 설치 → 홈 폴더 git 정리 → `gh` 설치·`gh auth login` → `gh repo clone wncha17/santa-route-optimizer` → IntelliJ로 `backend/`, Xcode로 `ios/SantaRoute/SantaRoute.xcodeproj` 열기.
