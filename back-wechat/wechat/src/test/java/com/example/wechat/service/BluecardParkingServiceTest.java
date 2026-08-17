package com.example.wechat.service;

import com.example.wechat.config.BluecardIntegrationProperties;
import com.example.wechat.controller.request.BluecardHeartbeatArea;
import com.example.wechat.controller.request.BluecardHeartbeatRequest;
import com.example.wechat.entity.BluecardParkingAreaSnapshot;
import com.example.wechat.entity.BluecardParkingSnapshot;
import com.example.wechat.exception.BluecardRequestException;
import com.example.wechat.mapper.BluecardParkingAreaSnapshotMapper;
import com.example.wechat.mapper.BluecardParkingSnapshotMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BluecardParkingServiceTest {

    private BluecardParkingSnapshotMapper snapshotMapper;
    private BluecardParkingAreaSnapshotMapper areaMapper;
    private BluecardParkingService service;

    @BeforeEach
    void setUp() {
        snapshotMapper = mock(BluecardParkingSnapshotMapper.class);
        areaMapper = mock(BluecardParkingAreaSnapshotMapper.class);
        BluecardIntegrationProperties properties = new BluecardIntegrationProperties();
        properties.setParkNumber("p170818090938");
        properties.setSignKey("vendor-secret-key");
        properties.setDuplicateSuppressionSeconds(5);
        service = new BluecardParkingService(snapshotMapper, areaMapper, properties, new ObjectMapper());
    }

    @Test
    void storesLatestLotAndAreaSnapshotsAndExposesDashboardShape() {
        BluecardHeartbeatRequest request = validRequest();
        when(snapshotMapper.selectById(request.getParkNumber())).thenReturn(null);

        service.acceptHeartbeat(request, "203.0.113.10");

        verify(snapshotMapper).insert(any(BluecardParkingSnapshot.class));
        verify(areaMapper).insert(any(BluecardParkingAreaSnapshot.class));
        Map<String, Object> data = service.getStationData();
        assertEquals(400, data.get("parkingTotal"));
        assertEquals(100, data.get("parkingFree"));
        assertEquals(300, data.get("parkingUsed"));
        assertEquals("push", data.get("sourceMode"));
    }

    @Test
    void suppressesImmediateIdenticalReplayWithoutAnotherDatabaseWrite() {
        BluecardHeartbeatRequest request = validRequest();
        when(snapshotMapper.selectById(request.getParkNumber())).thenReturn(null);

        service.acceptHeartbeat(request, "203.0.113.10");
        service.acceptHeartbeat(request, "203.0.113.10");

        verify(snapshotMapper).insert(any(BluecardParkingSnapshot.class));
        verify(snapshotMapper, never()).updateById(any(BluecardParkingSnapshot.class));
    }

    @Test
    void rejectsImpossibleCountsBeforeWriting() {
        BluecardHeartbeatRequest request = validRequest();
        request.setFreeSpaceCount(401);

        assertThrows(BluecardRequestException.class,
                () -> service.acceptHeartbeat(request, "203.0.113.10"));
        verify(snapshotMapper, never()).insert(any());
        verify(snapshotMapper, never()).updateById(any());
    }

    @Test
    void rejectsDuplicateAreaIds() {
        BluecardHeartbeatRequest request = validRequest();
        request.setAreaList(List.of(validArea(1), validArea(1)));

        assertThrows(BluecardRequestException.class,
                () -> service.acceptHeartbeat(request, "203.0.113.10"));
        verify(snapshotMapper, never()).insert(any());
    }

    private BluecardHeartbeatRequest validRequest() {
        BluecardHeartbeatRequest request = new BluecardHeartbeatRequest();
        request.setParkNumber("p170818090938");
        request.setParkName("太仓站停车场");
        request.setSpaceCount(400);
        request.setFreeSpaceCount(100);
        request.setBookSpaceCount(100);
        request.setBookInParkCount(50);
        request.setAreaList(List.of(validArea(1)));
        return request;
    }

    private BluecardHeartbeatArea validArea(int id) {
        BluecardHeartbeatArea area = new BluecardHeartbeatArea();
        area.setAreaId(id);
        area.setAreaName("P" + id);
        area.setSpaceCount(200);
        area.setLastSpaceCount(50);
        area.setBookSpaceCount(30);
        area.setBookInParkCount(10);
        return area;
    }
}
