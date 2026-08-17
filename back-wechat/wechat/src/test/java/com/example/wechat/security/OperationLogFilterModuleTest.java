package com.example.wechat.security;

import com.example.wechat.service.OperationLogService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class OperationLogFilterModuleTest {

    private final OperationLogFilter filter =
            new OperationLogFilter(mock(OperationLogService.class), new ObjectMapper());

    @Test
    void mapsImageFolderToBusinessModule() {
        assertModule("失物招领", "失物招领-后台图片管理");
        assertModule("驾校", "我要学车-后台图片管理");
        assertModule("修车店", "我要修车-后台图片管理");
        assertModule("租车店", "我要租车-后台图片管理");
    }

    private void assertModule(String folder, String expected) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute("operationLogImageFolder", folder);
        assertEquals(expected, filter.imageUploadModule(request));
    }
}
