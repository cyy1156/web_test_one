package edu.course.controller;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * 本层专用的极简 JSON 输出工具。
 * 实验不允许引入 JSON 库，因此由 Controller 自行完成转义与拼接。
 */
final class JsonResponse {

    private JsonResponse() {
    }

    /**
     * 输出统一结构：{"code":"...","message":"...","data":...}
     *
     * @param dataJson 已序列化好的 JSON 片段，无数据时传 "null"
     */
    static void write(HttpServletResponse response, int status,
                      String code, String message, String dataJson) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json; charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");

        StringBuilder body = new StringBuilder(128);
        body.append("{\"code\":").append(quote(code))
                .append(",\"message\":").append(quote(message))
                .append(",\"data\":").append(dataJson == null ? "null" : dataJson)
                .append('}');

        response.getWriter().write(body.toString());
        response.getWriter().flush();
    }

    /**
     * 把任意字符串编码为合法的 JSON 字符串字面量（含首尾双引号）。
     */
    static String quote(String raw) {
        if (raw == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(raw.length() + 16);
        sb.append('"');
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }
}
