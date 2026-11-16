import Foundation
import Observation

/// 지도 목록(GET /api/maps)을 탭끼리 함께 쓰려고 한 곳에 둔다.
/// ContentView 가 만들어 .environment 로 내려주고, 각 탭은 @Environment(MapStore.self) 로 읽는다.
@Observable
final class MapStore {
    private(set) var maps: [GridMap] = []
    private(set) var error: APIError?

    func load() async {
        do {
            maps = try await APIClient.shared.fetchMaps()
            error = nil
        } catch {
            self.error = error as? APIError
                ?? APIError(code: "UNKNOWN", message: error.localizedDescription)
        }
    }

    /// 고른 지도가 목록에 없으면(처음 실행, 서버 재시작) 첫 지도 id 를 돌려준다.
    func validId(_ id: Int) -> Int {
        maps.contains { $0.id == id } ? id : (maps.first?.id ?? 0)
    }
}
