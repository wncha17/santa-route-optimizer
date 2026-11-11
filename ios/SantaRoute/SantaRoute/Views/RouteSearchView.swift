import SwiftUI

/// 핵심 화면: 경로 탐색.
/// Day 1: 지도 선택 + 격자 지도 (더미 데이터)
/// Day 2: 알고리즘 선택 + 경로 탐색 버튼 + 결과 카드
/// Day 3: API 연동 + 경로 강조
struct RouteSearchView: View {
    @State private var maps: [GridMap] = DummyData.maps
    @State private var selectedMapId: Int = DummyData.maps[0].id

    private var selectedMap: GridMap? {
        maps.first { $0.id == selectedMapId }
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                if let map = selectedMap {
                    VStack(alignment: .leading, spacing: 16) {
                        MapSummaryView(map: map)
                        GridMapView(map: map)
                        LegendView()
                    }
                    .padding()
                }
            }
            .navigationTitle("🎅 산타 네비")
            .toolbar {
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
    var body: some View {
        HStack(spacing: 16) {
            Text("🎅 출발점")
            Text("🏠 집(번호)")
            Text("🌲 건물 · 통과 불가")
        }
        .font(.caption)
        .foregroundStyle(.secondary)
    }
}

#Preview {
    RouteSearchView()
}
