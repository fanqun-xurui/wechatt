package com.example.wechat.controller;

import com.example.wechat.service.StationDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/public/station")
public class StationController {

    @Autowired
    private StationDataService stationDataService;

    /** Get station data for frontend */
    @GetMapping("/{station}")
    public ResponseEntity<Map<String, Object>> getStationData(@PathVariable String station) {
        Map<String, Object> data = stationDataService.getStationData(station);
        return ResponseEntity.ok(Map.of("code", 200, "data", data));
    }
}
