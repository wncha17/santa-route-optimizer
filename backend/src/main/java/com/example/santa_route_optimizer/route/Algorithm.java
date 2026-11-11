package com.example.santa_route_optimizer.route;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 방문 순서 알고리즘. AUTO 는 요청에서만 쓰고, 실제 실행은 추천된 알고리즘으로 한다. */
@Getter
@RequiredArgsConstructor
public enum Algorithm {
    BRUTE_FORCE("완전탐색", "O(K!·K)", true),
    GREEDY("그리디", "O(K²)", false),
    AUTO("자동추천", "-", false);

    private final String label;
    private final String timeComplexity;
    private final boolean optimalGuaranteed;
}
