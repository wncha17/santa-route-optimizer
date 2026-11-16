package com.example.santa_route_optimizer.route;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 거리표(점 사이 최단거리)를 만드는 알고리즘. 눈길이 없으면 BFS, 있으면 다익스트라. */
@Getter
@RequiredArgsConstructor
public enum DistanceAlgorithm {
    BFS("BFS", "O(K·R·C)"),
    DIJKSTRA("다익스트라", "O(K·R·C·log(R·C))");

    private final String label;
    private final String timeComplexity;
}
