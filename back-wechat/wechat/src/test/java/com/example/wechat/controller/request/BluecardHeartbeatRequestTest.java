package com.example.wechat.controller.request;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BluecardHeartbeatRequestTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void areaListIsParsedAsJsonArray() throws Exception {
        BluecardHeartbeatRequest request = objectMapper.readValue(validJson(), BluecardHeartbeatRequest.class);
        assertEquals(1, request.getAreaList().size());
        assertEquals(1, request.getAreaList().get(0).getAreaId());
    }

    @Test
    void unknownTopLevelFieldsAreRejected() {
        String json = validJson().replace("\"areaList\"", "\"unexpected\":true,\"areaList\"");
        assertThrows(JsonMappingException.class,
                () -> objectMapper.readValue(json, BluecardHeartbeatRequest.class));
    }

    private String validJson() {
        return "{\"parkNumber\":\"p170818090938\",\"parkName\":\"太仓站\"," +
                "\"spaceCount\":400,\"freeSpaceCount\":100," +
                "\"bookSpaceCount\":100,\"bookInParkCount\":50," +
                "\"areaList\":[{\"areaName\":\"P1\",\"spaceCount\":200," +
                "\"lastSpaceCount\":50,\"bookSpaceCount\":30," +
                "\"bookInParkCount\":10,\"areaId\":1}]}";
    }
}
