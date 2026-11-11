import SwiftUI

/// 핵심 화면: 경로 탐색.
/// 지도 선택 → 알고리즘 선택 → 경로 탐색 → 지도 위 경로 + 결과 카드
struct RouteSearchView: View {
    // 지도 목록 (GET /api/maps)
    @State private var maps: [GridMap] = []
    @State private var selectedMapId: Int = 0
    @State private var mapsError: APIError?

    // 경로 탐색 (POST /api/routes)
    @State private var algorithm: Algorithm = .auto
    @State private var outcome: Result<RouteResult, APIError>?
    @State private var isSearching = false

    private var selectedMap: GridMap? {
        maps.first { $0.id == selectedMapId }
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
            content
                .navigationTitle("🎅 산타 네비")
                .toolbar {
                    if !maps.isEmpty {
                        ToolbarItem(placement: .primaryAction) {
                            Picker("지도", selection: $selectedMapId) {
                                ForEach(maps) { map in
                                    Text(map.name).tag(map.id)
                                }
                            }
                            .pickerStyle(.menu)
                        }
                    }
                }
                // 지도나 알고리즘을 바꾸면 이전 결과는 지운다
                .onChange(of: selectedMapId) { outcome = nil }
                .onChange(of: algorithm) { outcome = nil }
        }
        .task { await loadMaps() }
    }

    @ViewBuilder
    private var content: some View {
        if let map = selectedMap {
            // 결과가 나와도 자동 스크롤하지 않는다: 경로가 그려진 지도가 가려지지 않게
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    MapSummaryView(map: map)
                    GridMapView(map: map, route: route)
                    LegendView(showsRoute: route != nil)
                    AlgorithmPickerView(selection: $algorithm)
                    searchButton
                    outcomeView
                }
                .padding()
            }
            .refreshable { await loadMaps() } // 아래로 당기면 지도 목록 새로고침
        } else if let mapsError {
            ContentUnavailableView {
                Label("지도를 불러오지 못했어요", systemImage: "wifi.exclamationmark")
            } description: {
                Text(mapsError.message)
            } actions: {
                Button("다시 시도") {
                    Task { await loadMaps() }
                }
                .buttonStyle(.borderedProminent)
            }
        } else {
            ProgressView("지도를 불러오는 중…")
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
        case .success(let result):
            ResultCardView(result: result)
        case .failure(let error):
            ErrorCardView(error: error)
        case nil:
            EmptyView()
        }
    }

    // MARK: - API

    private func loadMaps() async {
        do {
            let loaded = try await APIClient.shared.fetchMaps()
            maps = loaded
            mapsError = nil
            // 처음 불러왔거나, 고른 지도가 사라졌으면 첫 지도를 고른다
            if !loaded.contains(where: { $0.id == selectedMapId }) {
                selectedMapId = loaded.first?.id ?? 0
            }
        } catch {
            mapsError = error as? APIError
                ?? APIError(code: "UNKNOWN", message: error.localizedDescription)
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
}

/// [완전탐색] [그리디] [자동추천]
private struct AlgorithmPickerView: View {
    @Binding var selection: Algorithm

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("알고리즘")
                .font(.headline)
            Picker("알고리즘", selection: $selection) {
                ForEach(Algorithm.allCases) { algorithm in
                    Text(algorithm.label).tag(algorithm)
                }
            }
            .pickerStyle(.segmented)
        }
    }
}

/// 지도 이름 · 크기 · 집 수
private struct MapSummaryView: View {
    let map: GridMap

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(map.name)
                .font(.title2.bold())
            Text("\(map.rows)×\(map.cols) 격자 · 집 \(map.houses.count)채")
                .font(.subheadline)
                .foregroundStyle(.secondary)
        }
    }
}

/// 지도 기호 설명
private struct LegendView: View {
    let showsRoute: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack(spacing: 16) {
                Text("🎅 출발점")
                Text("🏠 집 (빨간 번호)")
                Text("🌲 건물 · 통과 불가")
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
            }
        }
        .font(.caption)
        .foregroundStyle(.secondary)
    }
}

#Preview {
    RouteSearchView()
}
