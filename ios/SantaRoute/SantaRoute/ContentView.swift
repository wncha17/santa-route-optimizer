import SwiftUI

/// 앱의 첫 화면: 탭 2개. 지도 목록(MapStore)은 여기서 한 번 불러와 두 탭이 함께 쓴다.
/// Day 6에 "지도 만들기" 탭이 추가될 예정.
struct ContentView: View {
    @State private var store = MapStore()

    var body: some View {
        TabView {
            Tab("경로 탐색", systemImage: "map") {
                RouteSearchView()
            }
            Tab("알고리즘 비교", systemImage: "chart.bar.xaxis") {
                CompareView()
            }
        }
        .environment(store)
        .task { await store.load() }
    }
}

#Preview {
    ContentView()
}
