# 🎅 산타 네비 — iOS

산타가 격자 지도 위 여러 집에 선물을 배달하는 경로를 찾고, 알고리즘별 정답(최적 여부)과 연산 수를 비교하는 SwiftUI 앱입니다. 경로 계산은 백엔드(Spring Boot) API가 하고, 앱은 결과를 지도 위에 그립니다.

## 실행
1. 백엔드 서버를 먼저 켭니다 (포트 8080, 백엔드 저장소 README 참고).
2. Xcode에서 `SantaRoute/SantaRoute.xcodeproj`를 열고 iOS 시뮬레이터로 ⌘R (Xcode 27.2, iOS 27.2 시뮬레이터에서 확인).
   - 앱은 `http://localhost:8080`에 연결합니다 (`Network/APIClient.swift`). 시뮬레이터에서는 Mac의 localhost에 그대로 닿습니다.

## 화면 (탭 3개)
1. 🛷 **경로 탐색**: 지도와 알고리즘(완전탐색 · DP · 그리디 · 자동추천)을 고르면 지도 위에 경로와 방문 순서를 그리고, 결과 카드에 추천 이유 · 총 거리 · 시간복잡도 · 예상/실제 연산 수 · 실행 시간 · 최적 보장을 보여 줍니다.
   - [🛷 산타 출발]: 산타가 경로를 한 칸씩 이동합니다 (눈길은 3배 느리게). 배달한 집에 🎁, 배달 일정 카드에 구간 · 누적 비용과 도착 시각.
2. 📊 **알고리즘 비교**: 세 알고리즘을 한 번에 돌려 연산 수를 로그 눈금 차트(1억 회 선)로 비교합니다. 눈길 지도는 "BFS로 풀면 얼마나 틀리는지", 모든 지도는 썰매 도로 최소 연결(MST, 최적 경로의 하한)을 지도에 그립니다.
3. ✏️ **지도 만들기**: 칸을 탭하거나 끌어서 🏠 🎅 🌲 ❄️ 를 칠하면 서버가 갈 수 없는 집을 검사하고(빨간 테두리), 저장하면 경로 탐색 탭에서 바로 열립니다.

## 구조
- `ContentView`: TabView 3개, 지도 목록(`MapStore`)을 한 번 불러와 세 탭이 함께 씁니다.
- `Views/`: `RouteSearchView` · `CompareView` · `MapEditorView`, 공통 `GridMapView`(바닥 · 경로 선 · 기호를 겹쳐 그림)
- `Models/`: API 응답 모델, `SantaSimulation`(산타 이동 시뮬레이션: 상태 + 한 칸 이동 규칙), `DummyData*`(#Preview 전용 실제 응답 저장본)
- `Network/APIClient.swift`: `URLSession` + async/await
