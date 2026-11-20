import SwiftUI

/// 지도 바로 아래: [🛷 산타 출발] 버튼과 시뮬레이션 상태 (시각 · 배달한 집 수 · 누적 비용)
struct SantaPlayerBar: View {
    let route: RouteResult
    let simulation: SantaSimulation?
    let onStart: () -> Void
    let onStop: () -> Void

    private var schedule: DeliverySchedule { route.schedule }

    var body: some View {
        HStack(spacing: 12) {
            status
            Spacer(minLength: 0)
            button
        }
        .padding(12)
        .background(RoundedRectangle(cornerRadius: 12).fill(.background.secondary))
    }

    @ViewBuilder
    private var status: some View {
        if let simulation {
            let minutes = simulation.elapsedCost * schedule.minutesPerCost
            VStack(alignment: .leading, spacing: 2) {
                Text(simulation.isFinished
                     ? "🎉 \(schedule.clockText(afterMinutes: minutes)) 배달 완료"
                     : "🕙 \(schedule.clockText(afterMinutes: minutes))")
                    .font(.headline.monospacedDigit())
                    .contentTransition(.numericText()) // 칸마다 바뀌는 숫자가 겹쳐 보이지 않게
                Text("🎁 \(simulation.deliveredCount)/\(schedule.stops.count)채 · 누적 비용 \(simulation.elapsedCost)")
                    .font(.caption.monospacedDigit())
                    .foregroundStyle(.secondary)
                    .contentTransition(.numericText())
            }
        } else {
            VStack(alignment: .leading, spacing: 2) {
                Text("\(schedule.departureTime) 출발")
                    .font(.headline.monospacedDigit())
                Text("비용 1 = \(schedule.minutesPerCost)분 · 눈길 1칸 = \(schedule.minutesPerCost * 3)분")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
    }

    private var button: some View {
        let running = simulation.map { !$0.isFinished } ?? false
        return Button {
            running ? onStop() : onStart()
        } label: {
            Text(running ? "⏹ 멈춤" : (simulation == nil ? "🛷 산타 출발" : "↺ 다시"))
                .font(.subheadline.bold())
        }
        .buttonStyle(.borderedProminent)
        .tint(running ? .gray : .green)
    }
}

/// 배달 일정 카드: 정류장마다 구간 비용 · 누적 비용 · 도착 예정 시각. 시뮬레이션에서 배달을 마친 줄은 ✅
struct DeliveryScheduleCard: View {
    let schedule: DeliverySchedule
    var deliveredCount: Int? = nil   // 시뮬레이션 중이 아니면 nil

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            VStack(alignment: .leading, spacing: 4) {
                Text("🎁 배달 일정")
                    .font(.title3.bold())
                Text("\(schedule.departureTime) 출발 · 비용 1 = \(schedule.minutesPerCost)분 (눈길 1칸 = \(schedule.minutesPerCost * 3)분)")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }

            Grid(alignment: .leading, horizontalSpacing: 14, verticalSpacing: 8) {
                GridRow {
                    Text("순서")
                    Text("집")
                    Text("구간").gridColumnAlignment(.trailing)
                    Text("누적").gridColumnAlignment(.trailing)
                    Text("도착")
                }
                .font(.caption)
                .foregroundStyle(.secondary)
                Divider()
                ForEach(schedule.stops) { stop in
                    let done = deliveredCount.map { stop.visit <= $0 } ?? false
                    GridRow {
                        Text(done ? "✅" : "\(stop.visit)")
                        Text("🏠 \(stop.house)번")
                        Text("+\(stop.legDistance)")
                        Text("\(stop.cumulativeDistance)").bold()
                        Text(stop.arrivalTime)
                    }
                    .font(.subheadline.monospacedDigit())
                    .foregroundStyle(done ? .green : .primary)
                }
            }

            Text("구간 = 누적[이번 집] − 누적[앞 정류장]. 경로 칸마다 누적 비용(누적합)을 한 번 만들어 두면 어느 구간이든 뺄셈 한 번이에요.")
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 16).fill(.background.secondary))
    }
}

#Preview("배달 일정 (눈보라 마을)") {
    if case .success(let route) = DummyData.routeOutcome(mapId: 4, algorithm: .auto) {
        ScrollView {
            VStack(spacing: 16) {
                SantaPlayerBar(route: route, simulation: nil, onStart: {}, onStop: {})
                DeliveryScheduleCard(schedule: route.schedule, deliveredCount: 3)
            }
            .padding()
        }
    }
}
