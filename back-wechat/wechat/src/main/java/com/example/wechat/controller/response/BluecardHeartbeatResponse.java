package com.example.wechat.controller.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder({"status", "errorCode", "datas"})
public record BluecardHeartbeatResponse(
        String status,
        String errorCode,
        Datas datas) {

    public static BluecardHeartbeatResponse success(long timestamp) {
        return new BluecardHeartbeatResponse(
                "success", null, new Datas(Long.toString(timestamp)));
    }

    public static BluecardHeartbeatResponse fail(String errorCode) {
        return new BluecardHeartbeatResponse("fail", errorCode, null);
    }

    public record Datas(String timeStamp) {
    }
}
