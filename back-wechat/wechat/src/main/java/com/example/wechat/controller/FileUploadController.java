package com.example.wechat.controller;

import com.example.wechat.exception.Resp;
import com.example.wechat.service.MinioService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/files")
public class FileUploadController {

    private final MinioService minioService;

    public FileUploadController(MinioService minioService) {
        this.minioService = minioService;
    }

    /**
     * 单文件上传接口
     */
    @PostMapping("/upload")
    public ResponseEntity<?> uploadSingleFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String bucketName,
            @RequestParam(required = false) String folder,
            HttpServletRequest request) {

        try {
            request.setAttribute("operationLogImageFolder", folder);
            String fileUrl = minioService.uploadFile(file,
                    bucketName != null && !bucketName.isEmpty() ? bucketName : null,
                    folder != null && !folder.isEmpty() ? folder : null);

            Map<String, Object> data = new HashMap<>();
            data.put("url", fileUrl);
            data.put("fileName", file.getOriginalFilename());
            data.put("fileSize", file.getSize());

            return Resp.ok(data);
        } catch (Exception e) {
            return Resp.fail("文件上传失败：" + e.getMessage());
        }
    }

    /**
     * 多文件上传接口
     */
    @PostMapping("/upload-multiple")
    public ResponseEntity<?> uploadMultipleFiles(
            @RequestParam("files") MultipartFile[] files,
            @RequestParam(required = false) String bucketName,
            @RequestParam(required = false) String folder,
            HttpServletRequest request) {

        Map<String, Object> result = new HashMap<>();
        try {
            request.setAttribute("operationLogImageFolder", folder);
            for (MultipartFile file : files) {
                if (!file.isEmpty()) {
                    String fileUrl = minioService.uploadFile(file, bucketName, folder);
                    result.put(file.getOriginalFilename(), fileUrl);
                }
            }
            return Resp.ok(Map.of("files", result));
        } catch (Exception e) {
            return Resp.fail("文件上传失败：" + e.getMessage());
        }
    }
}
