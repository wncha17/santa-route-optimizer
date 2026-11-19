import Foundation

/// #Preview 전용 지도 예시. 앱 실행 중에는 APIClient 가 서버에서 받아 온다.
/// mapsJSON 은 실제 서버의 GET /api/maps 응답을 그대로 붙여넣은 것이다.
/// (Day 1~2에는 서버 없이 화면을 그리는 더미로 썼다.)
enum DummyData {

    static let maps: [GridMap] = {
        do {
            return try JSONDecoder().decode([GridMap].self, from: Data(mapsJSON.utf8))
        } catch {
            fatalError("더미 지도 JSON 디코딩 실패: \(error)")
        }
    }()

    private static let mapsJSON = """
    [
      {
        "id": 1, "name": "작은 마을", "rows": 5, "cols": 7,
        "grid": [
          "S..#..H",
          ".#.#.#.",
          "H.....#",
          ".#.#...",
          "..H.#.H"
        ],
        "start": {"row": 0, "col": 0},
        "houses": [
          {"id": 1, "row": 0, "col": 6},
          {"id": 2, "row": 2, "col": 0},
          {"id": 3, "row": 4, "col": 2},
          {"id": 4, "row": 4, "col": 6}
        ]
      },
      {
        "id": 2, "name": "눈 마을", "rows": 7, "cols": 9,
        "grid": [
          "..H.#..H.",
          ".#..#.#..",
          ".#.....#H",
          "H..S.#...",
          ".#.#.H.#.",
          "...#.#.H.",
          ".H...#..."
        ],
        "start": {"row": 3, "col": 3},
        "houses": [
          {"id": 1, "row": 0, "col": 2},
          {"id": 2, "row": 0, "col": 7},
          {"id": 3, "row": 2, "col": 8},
          {"id": 4, "row": 3, "col": 0},
          {"id": 5, "row": 4, "col": 5},
          {"id": 6, "row": 5, "col": 7},
          {"id": 7, "row": 6, "col": 1}
        ]
      },
      {
        "id": 3, "name": "큰 도시", "rows": 10, "cols": 12,
        "grid": [
          "S...#....H..",
          ".##.#.##.##H",
          ".H#......#H.",
          ".##.###.##..",
          "H...#H......",
          "##.##.####.#",
          "H..#....H#..",
          ".#.#.##.##.H",
          ".#...#H.....",
          "H..#...#.H#."
        ],
        "start": {"row": 0, "col": 0},
        "houses": [
          {"id": 1, "row": 0, "col": 9},
          {"id": 2, "row": 1, "col": 11},
          {"id": 3, "row": 2, "col": 1},
          {"id": 4, "row": 2, "col": 10},
          {"id": 5, "row": 4, "col": 0},
          {"id": 6, "row": 4, "col": 5},
          {"id": 7, "row": 6, "col": 0},
          {"id": 8, "row": 6, "col": 8},
          {"id": 9, "row": 7, "col": 11},
          {"id": 10, "row": 8, "col": 6},
          {"id": 11, "row": 9, "col": 0},
          {"id": 12, "row": 9, "col": 9}
        ]
      },
      {
        "id": 4, "name": "눈보라 마을", "rows": 7, "cols": 9,
        "grid": [
          "S.......H",
          ".#*****#.",
          ".*******.",
          "H***H***H",
          ".*******.",
          ".#*****#.",
          "H.......H"
        ],
        "start": {"row": 0, "col": 0},
        "houses": [
          {"id": 1, "row": 0, "col": 8},
          {"id": 2, "row": 3, "col": 0},
          {"id": 3, "row": 3, "col": 4},
          {"id": 4, "row": 3, "col": 8},
          {"id": 5, "row": 6, "col": 0},
          {"id": 6, "row": 6, "col": 8}
        ]
      }
    ]
    """
}
