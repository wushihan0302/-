package com.itheima.reggie.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Data;

import java.io.Serializable;

/**
 * 管理端统一响应结果
 * 与课程作业约定的结构保持一致：code / msg / data
 * code = 200 表示成功，401 表示未登录或令牌失效，其余数字为业务失败
 */
@Data
@JsonInclude(JsonInclude.Include.ALWAYS)
@JsonPropertyOrder({"code", "msg", "data"})
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int OK = 200;
    public static final int UNAUTHORIZED = 401;

    private Integer code;
    private String msg;
    private T data;

    public static <T> Result<T> success(T data) {
        return build(OK, "操作成功", data);
    }

    public static <T> Result<T> success(String msg, T data) {
        return build(OK, msg, data);
    }

    public static <T> Result<T> error(String msg) {
        return build(0, msg, null);
    }

    public static <T> Result<T> error(int code, String msg) {
        return build(code, msg, null);
    }

    public static <T> Result<T> unauthorized() {
        return build(UNAUTHORIZED, "登录已失效，请重新登录", null);
    }

    private static <T> Result<T> build(int code, String msg, T data) {
        Result<T> r = new Result<>();
        r.code = code;
        r.msg = msg;
        r.data = data;
        return r;
    }
}