package com.example.wechat.service;

import com.example.wechat.entity.DrivingSchool;
import com.example.wechat.mapper.SchoolImageMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrphanImageCleanupServiceTest {

    private MinioService minioService;
    private DrivingSchoolService drivingSchoolService;
    private RepairCarService repairCarService;
    private RentCarService rentCarService;
    private FoundNoticeService foundNoticeService;
    private SchoolImageMapper schoolImageMapper;
    private OrphanImageCleanupService service;

    @BeforeEach
    void setUp() {
        minioService = mock(MinioService.class);
        drivingSchoolService = mock(DrivingSchoolService.class);
        repairCarService = mock(RepairCarService.class);
        rentCarService = mock(RentCarService.class);
        foundNoticeService = mock(FoundNoticeService.class);
        schoolImageMapper = mock(SchoolImageMapper.class);
        service = new OrphanImageCleanupService(
                minioService, drivingSchoolService, repairCarService, rentCarService,
                foundNoticeService, schoolImageMapper, new ObjectMapper());

        when(minioService.getDefaultBucket()).thenReturn("public");
        when(repairCarService.list()).thenReturn(List.of());
        when(rentCarService.list()).thenReturn(List.of());
        when(foundNoticeService.list()).thenReturn(List.of());
        when(schoolImageMapper.selectList(null)).thenReturn(List.of());
    }

    @Test
    void deletesOnlyUnreferencedObjectsOlderThanGracePeriod() throws Exception {
        DrivingSchool school = new DrivingSchool();
        school.setCoverImage("http://old-minio.example/public/驾校/referenced.jpg");
        when(drivingSchoolService.list()).thenReturn(List.of(school));

        MinioService.StoredObject referenced = new MinioService.StoredObject(
                "驾校/referenced.jpg", 100, OffsetDateTime.now().minusMinutes(30).toInstant());
        MinioService.StoredObject orphan = new MinioService.StoredObject(
                "驾校/orphan.jpg", 200, OffsetDateTime.now().minusMinutes(30).toInstant());
        MinioService.StoredObject recent = new MinioService.StoredObject(
                "驾校/recent.jpg", 300, OffsetDateTime.now().minusMinutes(5).toInstant());
        when(minioService.listDefaultBucketObjects(anyCollection()))
                .thenReturn(List.of(referenced, orphan, recent));

        OrphanImageCleanupService.CleanupResult result = service.cleanup();

        verify(minioService).deleteDefaultBucketObject("驾校/orphan.jpg");
        assertEquals(3, result.scannedCount());
        assertEquals(1, result.referencedCount());
        assertEquals(1, result.skippedRecentCount());
        assertEquals(1, result.deletedCount());
        assertEquals(0, result.failedCount());
        assertEquals(200, result.deletedBytes());
    }
}
