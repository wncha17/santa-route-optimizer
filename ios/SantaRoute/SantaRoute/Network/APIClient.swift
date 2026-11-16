import Foundation

/// 백엔드 API 호출.
/// 시뮬레이터는 Mac 의 localhost 에 그대로 접근한다. 실제 기기에서 쓰려면 baseURL 을
/// Mac 의 IP 나 배포한 서버 주소로 바꿔야 한다 (Day 8 배포 시도).
struct APIClient {
    static let shared = APIClient()

    var baseURL = URL(string: "http://localhost:8080")!

    /// GET /api/maps
    func fetchMaps() async throws -> [GridMap] {
        try await send(URLRequest(url: baseURL.appending(path: "api/maps")))
    }

    /// POST /api/routes
    func searchRoute(mapId: Int, algorithm: Algorithm) async throws -> RouteResult {
        var request = URLRequest(url: baseURL.appending(path: "api/routes"))
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = try JSONEncoder().encode(RouteRequest(mapId: mapId, algorithm: algorithm))
        return try await send(request)
    }

    /// POST /api/maps/check — 저장하지 않고 검사만
    func checkMap(grid: [String]) async throws -> MapCheck {
        try await send(postRequest(path: "api/maps/check", body: ["grid": grid]))
    }

    /// POST /api/maps — 저장. 갈 수 없는 집이 있으면 서버가 UNREACHABLE_HOUSE 로 거절한다.
    func createMap(name: String, grid: [String]) async throws -> GridMap {
        try await send(postRequest(path: "api/maps", body: CreateMapRequest(name: name, grid: grid)))
    }

    private func postRequest<Body: Encodable>(path: String, body: Body) throws -> URLRequest {
        var request = URLRequest(url: baseURL.appending(path: path))
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = try JSONEncoder().encode(body)
        return request
    }

    /// POST /api/routes/compare
    func compare(mapId: Int) async throws -> CompareResult {
        var request = URLRequest(url: baseURL.appending(path: "api/routes/compare"))
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = try JSONEncoder().encode(["mapId": mapId])
        return try await send(request)
    }

    /// 요청을 보내고, 성공이면 T 로 디코딩, 실패면 서버의 { code, message } 를 APIError 로 던진다.
    private func send<T: Decodable>(_ request: URLRequest) async throws -> T {
        let data: Data
        let response: URLResponse
        do {
            (data, response) = try await URLSession.shared.data(for: request)
        } catch {
            print("[APIClient] 연결 실패: \(error)")
            throw APIError(code: "NETWORK", message: "서버에 연결할 수 없어요. 백엔드가 켜져 있는지 확인해 주세요.")
        }

        guard let http = response as? HTTPURLResponse else {
            throw APIError(code: "NETWORK", message: "서버 응답이 올바르지 않아요.")
        }
        guard (200..<300).contains(http.statusCode) else {
            // 400·404 는 서버가 { code, message } 를 내려준다
            throw (try? JSONDecoder().decode(APIError.self, from: data))
                ?? APIError(code: "HTTP_\(http.statusCode)", message: "서버 오류가 났어요 (HTTP \(http.statusCode)).")
        }

        do {
            return try JSONDecoder().decode(T.self, from: data)
        } catch {
            print("[APIClient] 디코딩 실패: \(error)")
            throw APIError(code: "DECODING", message: "서버 응답을 읽을 수 없어요.")
        }
    }
}

private struct CreateMapRequest: Encodable {
    let name: String
    let grid: [String]
}

private struct RouteRequest: Encodable {
    let mapId: Int
    let algorithm: Algorithm
}
