package com.youzi.afe.admin.web;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "接口错误响应")
public record ApiErrorResponse(
        @Schema(description = "错误编码", example = "BAD_REQUEST") String code,
        @Schema(description = "错误信息", example = "operator is required") String message,
        @Schema(description = "错误发生时间") Instant timestamp) {
    public static ApiErrorResponse of(String code, String message) {
        return new ApiErrorResponse(code, message, Instant.now());
    }
}
