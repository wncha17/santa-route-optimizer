import SwiftUI

/// 지도 목록이 준비됐을 때만 content 를 보여준다.
/// 불러오는 중이면 스피너, 실패하면 "다시 시도" 화면. 두 탭이 함께 쓴다.
struct MapsGate<Content: View>: View {
    @Environment(MapStore.self) private var store
    @ViewBuilder let content: () -> Content

    var body: some View {
        if !store.maps.isEmpty {
            content()
        } else if let error = store.error {
            ContentUnavailableView {
                Label("지도를 불러오지 못했어요", systemImage: "wifi.exclamationmark")
            } description: {
                Text(error.message)
            } actions: {
                Button("다시 시도") {
                    Task { await store.load() }
                }
                .buttonStyle(.borderedProminent)
            }
        } else {
            ProgressView("지도를 불러오는 중…")
        }
    }
}

/// 툴바의 지도 선택 메뉴
struct MapPicker: View {
    @Environment(MapStore.self) private var store
    @Binding var selection: Int

    var body: some View {
        if !store.maps.isEmpty {
            Picker("지도", selection: $selection) {
                ForEach(store.maps) { map in
                    Text(map.name).tag(map.id)
                }
            }
            .pickerStyle(.menu)
        }
    }
}

/// 지도 이름 · 크기 · 집 수
struct MapSummaryView: View {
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
