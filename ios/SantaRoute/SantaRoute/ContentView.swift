import SwiftUI

/// 앱의 첫 화면: 탭 3개. 지도 목록(MapStore)은 여기서 한 번 불러와 세 탭이 함께 쓴다.
struct ContentView: View {
    enum AppTab: Hashable {
        case route, compare, editor
    }

    @State private var store = MapStore()
    @State private var tab: AppTab = .route

    var body: some View {
        TabView(selection: $tab) {
            Tab("경로 탐색", systemImage: "map", value: AppTab.route) {
                RouteSearchView()
            }
            Tab("알고리즘 비교", systemImage: "chart.bar.xaxis", value: AppTab.compare) {
                CompareView()
            }
            Tab("지도 만들기", systemImage: "square.and.pencil", value: AppTab.editor) {
                MapEditorView { mapId in
                    // 저장한 지도를 경로 탐색 탭에서 바로 보여준다
                    store.requestedRouteMapId = mapId
                    tab = .route
                }
            }
        }
        .environment(store)
        .task { await store.load() }
    }
}

#Preview {
    ContentView()
}
