package com.example.wechat.controller;

import com.example.wechat.mapper.BluecardParkingAreaSnapshotMapper;
import com.example.wechat.mapper.BluecardParkingSnapshotMapper;
import org.apache.commons.codec.digest.DigestUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BluecardHeartbeatIntegrationTest {

    private static final String PARK_NUMBER = "p170818090938";
    private static final String SIGN = DigestUtils.md5Hex("vendor-secret-key" + PARK_NUMBER);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BluecardParkingSnapshotMapper snapshotMapper;

    @Autowired
    private BluecardParkingAreaSnapshotMapper areaMapper;

    @BeforeEach
    void clearSnapshots() {
        areaMapper.delete(null);
        snapshotMapper.delete(null);
    }

    @Test
    void validHeartbeatIsStoredAndReturnedByTaicangStationEndpoint() throws Exception {
        mockMvc.perform(post("/api/v1/public/integrations/bluecard/heartbeat")
                        .with(request -> {
                            request.setRemoteAddr("127.0.0.1");
                            return request;
                        })
                        .header("sign", SIGN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.datas.timeStamp").isString())
                .andExpect(jsonPath("$.errorCode").doesNotExist());

        assertEquals(1, snapshotMapper.selectCount(null));
        assertEquals(2, areaMapper.selectCount(null));

        mockMvc.perform(get("/api/v1/public/station/taicang"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.sourceMode").value("push"))
                .andExpect(jsonPath("$.data.parkingTotal").value(400))
                .andExpect(jsonPath("$.data.parkingUsed").value(300))
                .andExpect(jsonPath("$.data.parkingFree").value(100))
                .andExpect(jsonPath("$.data.garages.1.name").value("P1"));
    }

    @Test
    void invalidSignatureCannotWriteDatabase() throws Exception {
        mockMvc.perform(post("/api/v1/public/integrations/bluecard/heartbeat")
                        .with(request -> {
                            request.setRemoteAddr("127.0.0.1");
                            return request;
                        })
                        .header("sign", "00000000000000000000000000000000")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value("fail"))
                .andExpect(jsonPath("$.errorCode").value("签名校验失败"));

        assertEquals(0, snapshotMapper.selectCount(null));
        assertEquals(0, areaMapper.selectCount(null));
    }

    private String validBody() {
        return """
                {
                  "parkNumber": "p170818090938",
                  "parkName": "太仓站停车场",
                  "spaceCount": 400,
                  "freeSpaceCount": 100,
                  "bookSpaceCount": 100,
                  "bookInParkCount": 50,
                  "areaList": [
                    {
                      "areaName": "P1",
                      "spaceCount": 200,
                      "lastSpaceCount": 60,
                      "bookSpaceCount": 30,
                      "bookInParkCount": 10,
                      "areaId": 1
                    },
                    {
                      "areaName": "P2",
                      "spaceCount": 200,
                      "lastSpaceCount": 40,
                      "bookSpaceCount": 30,
                      "bookInParkCount": 10,
                      "areaId": 2
                    }
                  ]
                }
                """;
    }
}
