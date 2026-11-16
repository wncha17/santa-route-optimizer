import SwiftUI

/// 경로 탐색 결과 카드: 추천 · 방문 순서 · 거리 · 복잡도 · 연산 수 · 실행 시간 · 최적 여부
struct ResultCardView: View {
    let result: RouteResult
    var map: GridMap? = nil

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            header
            recommendation
            visitOrder
            Divider()
            stats
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 16).fill(.background.secondary))
    }

    /// 실행한 알고리즘 + 최적 여부
    private var header: some View {
        HStack {
            Text(result.usedAlgorithm.label)
                .font(.title3.bold())
            if result.requestedAlgorithm == .auto {
                Text("자동추천")
                    .font(.caption.bold())
                    .padding(.horizontal, 8)
                    .padding(.vertical, 3)
                    .background(Capsule().fill(.green.opacity(0.15)))
                    .foregroundStyle(.green)
            }
            Spacer()
            Text(result.optimalGuaranteed ? "✅ 최적 보장" : "⚠️ 최적 보장 X")
                .font(.subheadline.bold())
                .foregroundStyle(result.optimalGuaranteed ? .green : .orange)
        }
    }

    /// 추천 알고리즘과 이유. 직접 고른 알고리즘이 추천과 다르면 알려 준다.
    private var recommendation: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text("💡 추천: \(result.recommendedAlgorithm.label)")
                .font(.subheadline.bold())
            Text(result.recommendReason)
                .font(.caption)
                .foregroundStyle(.secondary)
            if result.usedAlgorithm != result.recommendedAlgorithm {
                Text("지금 결과는 추천이 아닌 \(result.usedAlgorithm.label)로 찾았어요")
                    .font(.caption)
                    .foregroundStyle(.orange)
            }
        }
    }

    /// 🎅 → 2 → 3 → 1 → 4
    private var visitOrder: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text("방문 순서")
                .font(.caption)
                .foregroundStyle(.secondary)
            Text((["🎅"] + result.visitOrder.map(String.init)).joined(separator: " → "))
                .font(.body.monospacedDigit().bold())
        }
    }

    private var stats: some View {
        Grid(alignment: .leading, horizontalSpacing: 16, verticalSpacing: 8) {
            statRow("총 거리", distanceText)
            statRow("거리표", "\(result.distanceAlgorithm.label) · \(result.distanceComplexity)")
            statRow("시간복잡도", result.timeComplexity)
            statRow("연산 수", "예상 \(result.estimatedOperations.formatted())회 · 실제 \(result.operations.formatted())회")
            statRow("실행 시간", String(format: "%.3fms", result.elapsedMs))
        }
        .font(.subheadline)
    }

    /// 눈길이 없으면 "22칸", 있으면 "비용 31 (27칸 · 눈길 2칸)"
    private var distanceText: String {
        guard let map, map.hasSnow else {
            return "\(result.totalDistance)칸"
        }
        let moves = result.path.dropFirst()
        let snowCells = moves.filter { map.symbol(at: $0) == "*" }.count
        return "비용 \(result.totalDistance) (\(moves.count)칸 · 눈길 \(snowCells)칸)"
    }

    private func statRow(_ title: String, _ value: String) -> some View {
        GridRow {
            Text(title)
                .foregroundStyle(.secondary)
            Text(value)
                .monospacedDigit()
        }
    }
}

/// 에러 카드: 시간 초과 · 도달 불가 · 기타
struct ErrorCardView: View {
    let error: APIError

    private var title: String {
        switch error.code {
        case "TOO_SLOW": "⏱️ 시간 초과 예상"
        case "UNREACHABLE_HOUSE": "🚧 갈 수 없는 집"
        default: "⚠️ 오류"
        }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(title)
                .font(.headline)
            Text(error.message)
                .font(.subheadline)
        }
        .padding()
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 16).fill(.red.opacity(0.1)))
        .foregroundStyle(.red)
    }
}

#Preview("결과") {
    if case .success(let result) = DummyData.routeOutcome(mapId: 2, algorithm: .greedy) {
        ResultCardView(result: result).padding()
    }
}

#Preview("에러") {
    if case .failure(let error) = DummyData.routeOutcome(mapId: 3, algorithm: .bruteForce) {
        ErrorCardView(error: error).padding()
    }
}
