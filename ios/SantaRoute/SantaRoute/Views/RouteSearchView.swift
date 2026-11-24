import SwiftUI

/// 핵심 화면: 경로 탐색.
/// 지도 선택 → 알고리즘 선택 → 경로 탐색 → 지도 위 경로 + 결과 카드
struct RouteSearchView: View {
    @Environment(MapStore.self) private var store
    @State private var selectedMapId: Int = 0

    // 경로 탐색 (POST /api/routes)
    @State private var algorithm: Algorithm = .auto
    @State private var outcome: Result<RouteResult, APIError>?
    @State private var isSearching = false

    // 산타 이동 시뮬레이션 (Day 7)
    @State private var simulation: SantaSimulation?
    @State private var simulationTask: Task<Void, Never>?
    /// 비용 1을 움직이는 데 걸리는 화면 시간. 눈길 1칸은 3배 걸린다.
    private static let secondsPerCost = 0.15

    private var selectedMap: GridMap? {
        store.maps.first { $0.id == selectedMapId }
    }

    /// 지금 지도에 그릴 경로 (성공했을 때만)
    private var route: RouteResult? {
        if case .success(let result) = outcome, result.mapId == selectedMapId {
            return result
        }
        return nil
    }

    var body: some View {
        NavigationStack {
            MapsGate { content }
                .navigationTitle("🎅 산타 네비")
                .toolbar {
                    ToolbarItem(placement: .primaryAction) {
                        MapPicker(selection: $selectedMapId)
                    }
                }
                // 지도 목록이 바뀌면(처음 불러옴, 새로고침) 고른 지도가 남아 있는지 확인
                .onChange(of: store.maps, initial: true) { selectedMapId = store.validId(selectedMapId) }
                // 지도 만들기 탭에서 "경로 탐색에서 보기"를 누르면 그 지도를 고른다
                .onChange(of: store.requestedRouteMapId, initial: true) {
                    if let id = store.requestedRouteMapId {
                        selectedMapId = store.validId(id)
                        store.requestedRouteMapId = nil
                    }
                }
                // 지도나 알고리즘을 바꾸거나 다시 탐색하면 이전 결과와 시뮬레이션은 지운다
                .onChange(of: selectedMapId) { outcome = nil }
                .onChange(of: algorithm) { outcome = nil }
                .onChange(of: outcome) { stopSimulation() }
                .onDisappear { stopSimulation() } // 다른 탭으로 가면 멈춘다
        }
    }

    @ViewBuilder
    private var content: some View {
        if let map = selectedMap {
            // 결과가 나와도 자동 스크롤하지 않는다: 경로가 그려진 지도가 가려지지 않게
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    MapSummaryView(map: map)
                    GridMapView(map: map, route: route, simulation: route == nil ? nil : simulation)
                    if let route {
                        SantaPlayerBar(route: route, simulation: simulation,
                                       onStart: { startSimulation(route) },
                                       onStop: stopSimulation)
                    }
                    LegendView(showsRoute: route != nil, showsSnow: map.hasSnow)
                    AlgorithmPickerView(selection: $algorithm)
                    searchButton
                    outcomeView
                    if let route {
                        DeliveryScheduleCard(schedule: route.schedule, deliveredCount: simulation?.deliveredCount)
                    }
                }
                .padding()
            }
            .refreshable { await store.load() } // 아래로 당기면 지도 목록 새로고침
        } else {
            ProgressView()
        }
    }

    private var searchButton: some View {
        Button {
            guard !isSearching else { return } // 탐색 중에는 다시 누르지 않게 (disabled 는 버튼 색이 사라져서 안 씀)
            Task { await search() }
        } label: {
            HStack(spacing: 8) {
                if isSearching {
                    ProgressView()
                        .tint(.white)
                }
                Text(isSearching ? "탐색 중…" : "🛷 경로 탐색")
            }
            .font(.headline)
            .frame(maxWidth: .infinity)
        }
        .buttonStyle(.borderedProminent)
        .tint(.red)
        .controlSize(.large)
    }

    @ViewBuilder
    private var outcomeView: some View {
        switch outcome {
        case .success(let result) where result.mapId == selectedMapId:
            // 지도를 바꾼 직후 한 번은 이전 결과가 남아 있다. 다른 지도의 경로로 새 지도 칸을 읽으면 범위를 벗어난다
            ResultCardView(result: result, map: selectedMap)
        case .success:
            EmptyView()
        case .failure(let error):
            ErrorCardView(error: error)
        case nil:
            EmptyView()
        }
    }

    private func search() async {
        let mapId = selectedMapId
        let requested = algorithm
        isSearching = true
        defer { isSearching = false }

        let result: Result<RouteResult, APIError>
        do {
            result = .success(try await APIClient.shared.searchRoute(mapId: mapId, algorithm: requested))
        } catch {
            result = .failure(error as? APIError
                ?? APIError(code: "UNKNOWN", message: error.localizedDescription))
        }
        // 기다리는 동안 지도나 알고리즘을 바꿨으면 늦게 온 결과는 버린다
        guard mapId == selectedMapId, requested == algorithm else { return }
        withAnimation { outcome = result }
    }

    /// 시뮬레이션: 한 칸씩 앞으로. 칸에 들어가는 비용만큼 미끄러지는 시간을 늘린다 (눈길은 3배 느리다).
    private func startSimulation(_ route: RouteResult) {
        stopSimulation()
        simulation = SantaSimulation(route: route)
        simulationTask = Task {
            while let cost = simulation?.nextStepCost {
                let seconds = Double(cost) * Self.secondsPerCost
                withAnimation(.linear(duration: seconds)) {
                    simulation?.step()
                }
                try? await Task.sleep(for: .seconds(seconds))
                if Task.isCancelled { return }
            }
            simulationTask = nil
        }
    }

    private func stopSimulation() {
        simulationTask?.cancel()
        simulationTask = nil
        simulation = nil
    }
}

/// [완전탐색] [DP] [그리디] [자동추천]
private struct AlgorithmPickerView: View {
    @Binding var selection: Algorithm

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("알고리즘")
                .font(.headline)
            Picker("알고리즘", selection: $selection) {
                ForEach(Algorithm.allCases) { algorithm in
                    Text(algorithm.shortLabel).tag(algorithm)
                }
            }
            .pickerStyle(.segmented)
        }
    }
}

/// 지도 기호 설명
private struct LegendView: View {
    let showsRoute: Bool
    let showsSnow: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack(spacing: 16) {
                Text("🎅 출발점")
                Text("🏠 집 (빨간 번호)")
                Text("🌲 건물 · 통과 불가")
            }
            if showsSnow {
                HStack(spacing: 4) {
                    RoundedRectangle(cornerRadius: 2)
                        .fill(MapColor.snow)
                        .frame(width: 12, height: 12)
                    Text("❄️ 눈길 · 지나갈 수 있지만 1칸 비용 3 (도로는 1)")
                }
            }
            if showsRoute {
                HStack(spacing: 4) {
                    Text("1")
                        .font(.system(size: 9, weight: .bold))
                        .foregroundStyle(.white)
                        .padding(.horizontal, 4)
                        .background(Capsule().fill(MapColor.stepBadge))
                    Text("방문 순서 · 빨간 선은 산타가 지나가는 길")
                }
                Text("🎁 배달 완료 · 산타 출발 후 진한 선은 지나온 길")
            }
        }
        .font(.caption)
        .foregroundStyle(.secondary)
    }
}

#Preview {
    RouteSearchView()
        .environment(MapStore())
}
