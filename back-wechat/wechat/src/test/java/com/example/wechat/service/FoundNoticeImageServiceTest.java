package com.example.wechat.service;

import com.example.wechat.entity.FoundNotice;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FoundNoticeImageServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final FoundNoticeImageService service = new FoundNoticeImageService(objectMapper);

    @Test
    void savesAllSelectedImagesAndUsesFirstAsCover() throws Exception {
        FoundNotice notice = new FoundNotice();
        notice.setImageUrls(List.of("a.jpg", "b.jpg", "c.jpg"));

        service.normalizeForSave(notice);

        assertEquals("a.jpg", notice.getPhoto());
        assertEquals(List.of("a.jpg", "b.jpg", "c.jpg"),
                objectMapper.readValue(notice.getImages(), List.class));
        assertEquals(List.of("a.jpg", "b.jpg", "c.jpg"), notice.getImageUrls());
    }

    @Test
    void emptyArrayExplicitlyRemovesLegacyPhoto() {
        FoundNotice notice = new FoundNotice();
        notice.setPhoto("old.jpg");
        notice.setImages("[\"old.jpg\"]");
        notice.setImageUrls(List.of());

        service.normalizeForSave(notice);

        assertEquals("", notice.getPhoto());
        assertEquals("[]", notice.getImages());
        assertEquals(List.of(), notice.getImageUrls());
    }

    @Test
    void hydratesLegacyPhotoWhenImagesJsonIsEmpty() {
        FoundNotice notice = new FoundNotice();
        notice.setPhoto("legacy.jpg");

        service.hydrateForResponse(notice);

        assertEquals(List.of("legacy.jpg"), notice.getImageUrls());
    }

    @Test
    void keepsLegacyCoverBeforeSecondaryImages() {
        FoundNotice notice = new FoundNotice();
        notice.setPhoto("cover.jpg");
        notice.setImages("[\"second.jpg\",\"third.jpg\"]");

        service.hydrateForResponse(notice);

        assertEquals(List.of("cover.jpg", "second.jpg", "third.jpg"), notice.getImageUrls());
    }
}
