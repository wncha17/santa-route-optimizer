package com.example.santa_route_optimizer.route;

import java.util.List;

/**
 * 알고리즘 비교에서 알고리즘 하나의 결과.
 * status 가 TOO_SLOW 면 실행하지 않았으므로 operations · totalDistance · visitOrder · elapsedMs 는 null 이다.
 */
public record AlgorithmResult(
        Algorithm algorithm,
        Status status,
        String timeComplexity,
        long estimatedOperations,
        Long operations,
        Integer totalDistance,
        List<Integer> visitOrder,
        Double elapsedMs,
        boolean optimalGuaranteed,
        String message
) {
    public enum Status { DONE, TOO_SLOW }

    static AlgorithmResult done(Algorithm algorithm, long estimated, long operations, int totalDistance,
                                List<Integer> visitOrder, double elapsedMs) {
        return new AlgorithmResult(algorithm, Status.DONE, algorithm.getTimeComplexity(), estimated,
                operations, totalDistance, visitOrder, elapsedMs, algorithm.isOptimalGuaranteed(), null);
    }

    static AlgorithmResult tooSlow(Algorithm algorithm, long estimated, String message) {
        return new AlgorithmResult(algorithm, Status.TOO_SLOW, algorithm.getTimeComplexity(), estimated,
                null, null, null, null, algorithm.isOptimalGuaranteed(), message);
    }
}
