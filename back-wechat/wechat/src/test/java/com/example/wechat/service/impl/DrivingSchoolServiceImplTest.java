package com.example.wechat.service.impl;

import com.example.wechat.entity.LicenseType;
import com.example.wechat.entity.SchoolLicense;
import com.example.wechat.mapper.LicenseTypeMapper;
import com.example.wechat.mapper.SchoolLicenseMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DrivingSchoolServiceImplTest {

    @Test
    void replacesOldTypesWithExactlyTheSelectedTypes() {
        DrivingSchoolServiceImpl service = new DrivingSchoolServiceImpl();
        LicenseTypeMapper licenseTypeMapper = mock(LicenseTypeMapper.class);
        SchoolLicenseMapper schoolLicenseMapper = mock(SchoolLicenseMapper.class);
        ReflectionTestUtils.setField(service, "licenseTypeMapper", licenseTypeMapper);
        ReflectionTestUtils.setField(service, "schoolLicenseMapper", schoolLicenseMapper);

        LicenseType a1 = new LicenseType();
        a1.setId("license-a1");
        a1.setTypeName("A1");
        when(licenseTypeMapper.selectOne(any())).thenReturn(a1);

        service.syncLicenses("school-1", List.of("A1"));

        InOrder order = inOrder(schoolLicenseMapper);
        order.verify(schoolLicenseMapper).delete(any());
        ArgumentCaptor<SchoolLicense> inserted = ArgumentCaptor.forClass(SchoolLicense.class);
        order.verify(schoolLicenseMapper).insert(inserted.capture());
        assertEquals("school-1", inserted.getValue().getSchoolId());
        assertEquals("license-a1", inserted.getValue().getLicenseTypeId());
    }
}
