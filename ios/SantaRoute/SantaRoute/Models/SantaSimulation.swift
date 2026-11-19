import Foundation

/// 산타 이동 시뮬레이션 (Day 7)
///
/// 코테의 "시뮬레이션" 문제처럼 상태를 두고 규칙대로 한 단계씩 바꾼다.
/// - 상태: 산타가 있는 칸(index), 배달을 마친 집 수(deliveredCount)
/// - 한 단계: 다음 칸으로 한 칸 이동. 그 칸에 들어가는 비용만큼 시간이 흐른다 (도로 1, 눈길 3).
/// - 정류장 칸(stop.pathIndex)에 들어서면 그 집에 배달한다. 차례가 아닌 집 위를 지나가는 건 배달이 아니다.
/// - 마지막 칸에 도착하면 끝.
///
/// 칸 하나에 드는 비용은 서버가 준 누적합의 차이 cumulativeCosts[i+1] - cumulativeCosts[i] 로 O(1)에 읽는다.
/// 경로가 L칸이면 시뮬레이션 전체는 O(L).
struct SantaSimulation: Equatable {
    let path: [Point]
    let cumulativeCosts: [Int]
    let stops: [DeliverySchedule.Stop]

    private(set) var index = 0           // 산타가 있는 path 칸
    private(set) var deliveredCount = 0  // 배달을 마친 정류장 수 (stops 앞에서부터)

    init(route: RouteResult) {
        path = route.path
        cumulativeCosts = route.cumulativeCosts
        stops = route.schedule.stops
    }

    var position: Point { path[index] }
    var isFinished: Bool { index == path.count - 1 }

    /// 출발점에서 지금 칸까지 쓴 비용
    var elapsedCost: Int { cumulativeCosts[index] }

    /// 다음 칸에 들어가는 비용. 끝났으면 nil
    var nextStepCost: Int? {
        isFinished ? nil : cumulativeCosts[index + 1] - cumulativeCosts[index]
    }

    var deliveredHouses: Set<Int> {
        Set(stops.prefix(deliveredCount).map(\.house))
    }

    /// 한 칸 앞으로
    mutating func step() {
        guard !isFinished else { return }
        index += 1
        // 정류장은 방문 순서대로 pathIndex 가 커진다. 그래서 "다음 정류장" 하나만 보면 된다.
        if deliveredCount < stops.count && stops[deliveredCount].pathIndex == index {
            deliveredCount += 1
        }
    }
}

extension DeliverySchedule {
    /// 출발 후 minutes 분의 시각. "12/24 22:00" + 155분 → "12/25 00:35"
    func clockText(afterMinutes minutes: Int) -> String {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.timeZone = TimeZone(identifier: "UTC") // 서머타임 없이 분만 더한다
        formatter.dateFormat = "M/d HH:mm"
        guard let departure = formatter.date(from: departureTime) else {
            return "출발 후 \(minutes)분"
        }
        return formatter.string(from: departure.addingTimeInterval(TimeInterval(minutes * 60)))
    }
}
