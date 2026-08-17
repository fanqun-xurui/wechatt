package com.example.wechat.controller;

import com.example.wechat.exception.Resp;
import com.example.wechat.service.StationDataService;
import com.example.wechat.task.ParkingSpaceScheduleTask;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TrafficDashboardControllerTest {

    @Test
    void parkingPageRefreshesOnlyParking204Source() {
        ParkingSpaceScheduleTask parkingTask = mock(ParkingSpaceScheduleTask.class);
        StationDataService stationService = mock(StationDataService.class);
        Map<String, Object> source = healthySource("parking204");
        when(parkingTask.getMonitorSnapshot()).thenReturn(source);
        TrafficDashboardController controller = new TrafficDashboardController(parkingTask, stationService);

        ResponseEntity<?> response = controller.source("parking204", true);

        verify(parkingTask).refreshNow();
        verify(stationService, never()).refreshStation("taicangSouth");
        verify(stationService, never()).refreshStation("taicang");
        assertEquals(source, responseData(response).get("source"));
    }

    @Test
    void stationPageRefreshesOnlyRequestedStationSource() {
        ParkingSpaceScheduleTask parkingTask = mock(ParkingSpaceScheduleTask.class);
        StationDataService stationService = mock(StationDataService.class);
        Map<String, Object> source = healthySource("taicangSouth");
        when(stationService.getMonitorSnapshot("taicangSouth")).thenReturn(source);
        TrafficDashboardController controller = new TrafficDashboardController(parkingTask, stationService);

        ResponseEntity<?> response = controller.source("taicangSouth", true);

        verify(stationService).refreshStation("taicangSouth");
        verify(stationService, never()).refreshStation("taicang");
        verify(parkingTask, never()).refreshNow();
        assertEquals(source, responseData(response).get("source"));
    }

    @Test
    void unknownSourceIsRejectedWithoutRefreshingAnySource() {
        ParkingSpaceScheduleTask parkingTask = mock(ParkingSpaceScheduleTask.class);
        StationDataService stationService = mock(StationDataService.class);
        TrafficDashboardController controller = new TrafficDashboardController(parkingTask, stationService);

        ResponseEntity<?> response = controller.source("unknown", true);
        Resp<?> body = (Resp<?>) response.getBody();

        assertNotNull(body);
        assertEquals(400, body.getCode());
        verify(parkingTask, never()).refreshNow();
        verify(stationService, never()).refreshStation("unknown");
    }

    private Map<String, Object> healthySource(String key) {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("key", key);
        source.put("healthy", true);
        return source;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> responseData(ResponseEntity<?> response) {
        Resp<?> body = (Resp<?>) response.getBody();
        assertNotNull(body);
        return (Map<String, Object>) body.getData();
    }
}
