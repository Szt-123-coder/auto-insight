package com.autoinsight.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ErrorCode {
    PARAM_INVALID(40000, "参数错误"),
    UNAUTHORIZED(40100, "未登录"),
    FORBIDDEN(40300, "无权访问该资源"),
    NOT_FOUND(40400, "资源不存在"),
    TOO_MANY_REQUESTS(42900, "请求过于频繁，请稍后再试"),
    SQL_UNSAFE(42200, "生成的 SQL 未通过安全校验"),
    SQL_EXEC_FAILED(42201, "SQL 执行失败"),
    AI_SERVICE_ERROR(50200, "AI 服务调用失败"),
    SYSTEM_ERROR(50000, "系统繁忙，请稍后再试");

    private final int code;
    private final String message;
}
