# 산타 네비 (santa-route-optimizer)

크리스마스 테마 10일 iOS 프로젝트(2026-11-11 ~ 11-20). 산타가 격자 지도 위 여러 집에 선물을 배달하는 경로를 탐색하고, 알고리즘별 시간복잡도·연산량을 비교해 최적 알고리즘을 추천한다.
목적은 2027년 1월 말 코딩테스트(Java) 대비 알고리즘 학습이다. 부차적인 기능은 최소로 한다.

## 작업 규칙
- 대화와 문서는 한국어로 쓴다.
- `algorithm/` 패키지는 Spring 의존 없는 순수 Java로, 코테 풀이처럼 작성한다.
  - 사용자가 직접 구현하고, Claude는 클래스 틀·JUnit 테스트(코테 예제 입출력 형식)·리뷰·힌트를 준다. (Day 2 시작 때 확정)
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
└── docs/API.md     API 명세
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
- Day 1 (11/11): Step 0 Xcode 설치 · Step 1 폴더 정리 + git · Step 2 docs/API.md + 더미 지도 3개 · Step 3 GET/POST /api/maps + curl 확인 · Step 4 SwiftUI 프로젝트 + 더미 격자 지도 화면
- Day 2 (11/12): Step 5 GridBfs → BruteForceTsp → GreedyTsp + JUnit · Step 6 POST /api/routes (연산 횟수·실행 시간·AUTO 추천) · Step 7 iOS 알고리즘 선택 버튼 + 결과 카드 (더미)
- Day 3 (11/13): Step 8 URLSession(async/await) 연동 · Step 9 경로 강조 + 방문 순서 번호 · Step 10 체크포인트 시연
- 이후 (Day 4~10): 다익스트라 + 힙(눈길 가중치), 비트마스크 DP O(K²·2^K)(집 11~16채), DFS flood fill(도달 불가 집), 크루스칼 MST(썰매 도로), 파라메트릭 서치(최소 연료), 누적합/투포인터(구간 누적 거리·도착 예정 시간), 시뮬레이션(이동 애니메이션)

## 진행 상황
- [x] Step 0: MacBook은 Xcode 27.1 + iOS 27 시뮬레이터 확인 / iMac은 아직 미설치
- [x] Step 1: 폴더 정리(backend/, ios/, docs/) + git 저장소 생성
- [ ] Step 1-추가: 기기 간 동기화용 GitHub 비공개 저장소 연결
- [x] Step 2: docs/API.md 명세 + 더미 지도 3개 설계 (도달 가능 여부, 그리디 vs 최적 차이 검증 완료)
- [x] Step 3: GET/POST /api/maps + 더미 지도 자동 등록 + GridMap 파싱 테스트, curl 확인 완료
- [ ] Step 4: SwiftUI 프로젝트 + 더미 격자 지도 화면

## 실행
- 백엔드: `cd backend && ./gradlew bootRun` (포트 8080). Claude는 `.claude/launch.json`의 `backend` 설정으로 띄운다.
- 테스트: `cd backend && ./gradlew test`

## 기기별 메모
- MacBook: 시스템 JDK는 26뿐이지만 Gradle toolchain이 JDK 17을 받아 `./gradlew test` 통과.
- iMac: Xcode 미설치. 홈 폴더(~)에 커밋 0개인 git 저장소가 잡혀 있으니 정리가 필요하다.
