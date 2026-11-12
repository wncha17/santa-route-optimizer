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
격자 지도: `S` 산타 출발점, `H` 배달할 집, `.` 도로, `#` 건물(통과 불가). K = 집 수, R·C = 지도 행·열 수.

| 단계 | 알고리즘 | 시간복잡도 |
|---|---|---|
| 거리표 준비 | 출발점과 집마다 BFS | O(K·R·C) |
| 방문 순서 | 완전탐색 (최적 보장) | O(K!·K) |
| 방문 순서 | 그리디: 가장 가까운 집부터 (최적 보장 X) | O(K²) |

추천 규칙: 1억 연산 ≈ 1초. 완전탐색 예상 연산이 1억 이하면 완전탐색, 넘으면 그리디. (K=10 → 약 3,600만 회, K=12 → 약 57억 회)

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
| POST | /api/routes | 경로 탐색 `{ mapId, algorithm: BRUTE_FORCE / GREEDY / AUTO }` |

더미 지도: 작은 마을(집 4채), 눈 마을(7채, 그리디가 최적이 아닌 케이스), 큰 도시(12채, 그리디가 추천되는 케이스)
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
- 현재: **Day 3 완료 · CP2 준비 끝**(11/11에 앞당겨 진행) — iOS가 실제 API를 쓰고, 지도 위 경로·방문 순서·로딩·에러 표시. 시연 순서는 `docs/PLAN.md` Day 3.
- 원격 저장소: https://github.com/wncha17/santa-route-optimizer (비공개). 작업 단위마다 기능 브랜치에 커밋 → main에 합치기 → push.
- 다음: Day 4 — 비트마스크 DP(`BitmaskDpTsp`), AUTO 3단계(완전탐색 → DP → 그리디), `POST /api/routes/compare`, iOS 알고리즘 비교 탭(TabView 도입).

## 실행
- 백엔드: `cd backend && ./gradlew bootRun` (포트 8080). Claude는 `.claude/launch.json`의 `backend` 설정으로 띄운다.
- 테스트: `cd backend && ./gradlew test`
- iOS: Xcode에서 `ios/SantaRoute/SantaRoute.xcodeproj`를 열고 시뮬레이터에서 ⌘R.
  - Xcode 27 새 프로젝트 형식(`project.xcproj`)이고 `SantaRoute/` 폴더가 동기화 폴더라, 이 폴더에 `.swift` 파일을 넣으면 프로젝트에 자동으로 들어간다.
  - 화면 구성: `ContentView` → `Views/RouteSearchView`(핵심 화면) → `Views/GridMapView`(바닥 · 경로 선 · 기호 3겹), `Views/ResultCardView`(결과·에러 카드). 모델은 `Models/GridMap.swift`, `Models/RouteResult.swift`. API 호출은 `Network/APIClient.swift`(baseURL `http://localhost:8080`, 실제 기기는 배포 주소로 바꿔야 함).
  - `Models/DummyData*.swift`는 #Preview 전용 예시(실제 API 응답 저장본). 앱 실행 중에는 쓰지 않는다.
- 알고리즘 테스트 기대값: 작은 마을 최적 22칸 [2,3,1,4] · 눈 마을 최적 29칸 / 그리디 32칸 · 큰 도시 그리디 60칸(최적은 비트마스크 DP로 53칸, Day 4).

## 기기별 메모
- MacBook: 시스템 JDK는 26뿐이지만 Gradle toolchain이 JDK 17을 받아 `./gradlew test` 통과. Xcode 27.2, iOS 27.2 시뮬레이터. Xcode 업데이트 후 `xcode-select`가 Command Line Tools로 돌아가 있으면 `sudo xcode-select -s /Applications/Xcode.app/Contents/Developer`로 고친다(사용자가 직접 실행).
- iMac: Xcode 미설치. 홈 폴더(~)에 커밋 0개인 git 저장소가 잡혀 있으니 정리가 필요하다.
  - 이어가는 순서: Xcode 설치 → 홈 폴더 git 정리 → `gh` 설치·`gh auth login` → `gh repo clone wncha17/santa-route-optimizer` → IntelliJ로 `backend/`, Xcode로 `ios/SantaRoute/SantaRoute.xcodeproj` 열기.
