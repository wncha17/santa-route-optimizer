package com.example.santa_route_optimizer.map;

/** 배달할 집. id 는 행 우선 순서(위→아래, 왼쪽→오른쪽)로 1번부터. */
public record House(int id, int row, int col) {
}
