package com.example.wechat.service;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StationDataServiceMonitorTest {

    @Test
    void taicangReadsBluecardPushSnapshotInsteadOfPullingYibo() {
        BluecardParkingService bluecard = mock(BluecardParkingService.class);
        StationDataService service = new StationDataService(bluecard);
        Map<String, Object> stationData = Map.of("parkingTotal", 400);
        Map<String, Object> monitor = new LinkedHashMap<>();
        monitor.put("key", "taicang");
        monitor.put("status", "healthy");
        when(bluecard.getStationData()).thenReturn(stationData);
        when(bluecard.getMonitorSnapshot()).thenReturn(monitor);

        assertSame(stationData, service.getStationData("taicang"));
        assertSame(monitor, service.getMonitorSnapshot("taicang"));
    }

    @Test
    void taicangManualRefreshOnlyReloadsDatabaseSnapshot() {
        BluecardParkingService bluecard = mock(BluecardParkingService.class);
        when(bluecard.reloadLatestFromDatabase()).thenReturn(true);
        StationDataService service = new StationDataService(bluecard);

        assertTrue(service.refreshStation("taicang"));
        verify(bluecard).reloadLatestFromDatabase();
    }

    @Test
    void unknownStationIsRejected() {
        StationDataService service = new StationDataService(mock(BluecardParkingService.class));
        assertEquals(false, service.refreshStation("unknown"));
    }
}
