package com.example.santa_route_optimizer.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/** docs/API.md 의 에러 코드 표와 1:1로 맞춘다. */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    INVALID_REQUEST(HttpStatus.BAD_REQUEST),
    INVALID_MAP(HttpStatus.BAD_REQUEST),
    UNREACHABLE_HOUSE(HttpStatus.BAD_REQUEST),
    TOO_SLOW(HttpStatus.BAD_REQUEST), // 고른 알고리즘의 예상 연산이 1억 회 초과
    MAP_NOT_FOUND(HttpStatus.NOT_FOUND);

    private final HttpStatus status;
}
