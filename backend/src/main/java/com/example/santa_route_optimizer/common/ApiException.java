package com.example.santa_route_optimizer.common;

import lombok.Getter;

/** 클라이언트에게 { code, message } 로 내려줄 예외. */
@Getter
public class ApiException extends RuntimeException {

    private final ErrorCode errorCode;

    public ApiException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
