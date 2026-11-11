import SwiftUI

/// 앱의 첫 화면. Day 4 이후 탭(경로 탐색 · 알고리즘 비교 · 지도 만들기)이 생기면 TabView 로 바꾼다.
struct ContentView: View {
    var body: some View {
        RouteSearchView()
    }
}

#Preview {
    ContentView()
}
