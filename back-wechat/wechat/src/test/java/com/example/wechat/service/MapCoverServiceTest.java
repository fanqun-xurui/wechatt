package com.example.wechat.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MapCoverServiceTest {

    private MinioService minioService;
    private MapCoverService mapCoverService;

    @BeforeEach
    void setUp() {
        minioService = mock(MinioService.class);
        mapCoverService = new MapCoverService(minioService, new ObjectMapper());
        ReflectionTestUtils.setField(mapCoverService, "tencentMapKey", "test-key");
    }

    @Test
    void createsAndStoresMapCoverWhenNoImageWasProvided() throws Exception {
        when(minioService.uploadFileFromUrl(anyString(), isNull(), anyString()))
                .thenReturn("http://minio/public/修车店/map.png");

        MapCoverService.CoverData result = mapCoverService.ensureStoredCover(
                "",
                "[]",
                new BigDecimal("31.45"),
                new BigDecimal("121.10"),
                "修车店"
        );

        assertEquals("http://minio/public/修车店/map.png", result.coverImage());
        assertEquals(
                List.of("http://minio/public/修车店/map.png"),
                new ObjectMapper().readValue(result.imagesJson(), List.class)
        );
        verify(minioService).uploadFileFromUrl(anyString(), isNull(), anyString());
    }

    @Test
    void keepsExistingManagedImagesWithoutUploadingAgain() throws Exception {
        String managedUrl = "http://minio/public/租车店/cover.jpg";
        when(minioService.isManagedFileUrl(managedUrl)).thenReturn(true);

        MapCoverService.CoverData result = mapCoverService.ensureStoredCover(
                managedUrl,
                "[\"" + managedUrl + "\"]",
                null,
                null,
                "租车店"
        );

        assertEquals(managedUrl, result.coverImage());
        assertTrue(result.imagesJson().contains(managedUrl));
        verify(minioService, never()).uploadFileFromUrl(anyString(), isNull(), anyString());
    }
}
