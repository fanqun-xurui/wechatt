package com.example.wechat.service;

import io.minio.*;
import io.minio.errors.ErrorResponseException;
import io.minio.http.Method;
import io.minio.messages.Item;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class MinioService {

    private static final long MAX_REMOTE_IMAGE_SIZE = 10L * 1024 * 1024;
    private static final int MAX_REMOTE_REDIRECTS = 5;
    private static final Map<String, String> IMAGE_EXTENSIONS = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/gif", ".gif",
            "image/webp", ".webp",
            "image/bmp", ".bmp"
    );

    private final MinioClient minioClient;
    private final HttpClient httpClient;

    @Value("${minio.default-bucket}")
    private String defaultBucket;

    @Value("${minio.endpoint}")
    private String endpoint;

    public MinioService(MinioClient minioClient) {
        this.minioClient = minioClient;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    /**
     * 检查存储桶是否存在，不存在则创建
     */
    private void checkAndCreateBucket(String bucketName) throws Exception {
        boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
        if (!exists) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
        }
    }

    /**
     * 生成唯一的文件名（避免重复）
     * @param folder 功能文件夹名称（如 驾校/修车店/租车店/失物招领），为空则使用日期
     */
    private String generateFileName(String originalFilename, String folder) {
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String extension = safeExtension(originalFilename);
        String normalizedFolder = normalizeFolder(folder);
        return normalizedFolder + "/" + uuid + extension;
    }

    /**
     * 上传单文件到 MinIO
     * @param file 上传的文件
     * @return 上传后的文件访问路径
     */
    public String uploadFile(MultipartFile file) throws Exception {
        return uploadFile(file, defaultBucket, null);
    }

    /**
     * 上传单文件到指定存储桶
     * @param file 上传的文件
     * @param bucketName 存储桶名称
     * @return 上传后的文件访问路径
     */
    public String uploadFile(MultipartFile file, String bucketName) throws Exception {
        return uploadFile(file, bucketName, null);
    }

    /**
     * 上传单文件到指定存储桶，按功能文件夹组织
     * @param file 上传的文件
     * @param bucketName 存储桶名称
     * @param folder 功能文件夹（如 驾校/修车店/租车店/失物招领）
     * @return 上传后的文件访问路径
     */
    public String uploadFile(MultipartFile file, String bucketName, String folder) throws Exception {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }

        String bucket = (bucketName != null && !bucketName.isEmpty()) ? bucketName : defaultBucket;

        // 检查并创建存储桶
        checkAndCreateBucket(bucket);

        // 生成文件名
        String originalFilename = file.getOriginalFilename();
        String objectName = generateFileName(originalFilename, folder);
        String contentType = file.getContentType();
        if (contentType == null || contentType.isBlank()) {
            contentType = "application/octet-stream";
        }

        // 上传文件
        try (InputStream inputStream = file.getInputStream()) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectName)
                            .stream(inputStream, file.getSize(), -1)
                            .contentType(contentType)
                            .build()
            );
        }

        // 返回完整的文件访问路径（MinIO 访问地址 + 存储桶 + 文件名）
        return buildFileUrl(bucket, objectName);
    }

    public String generatePresignedUrl(String objectName, int expiry) throws Exception {
        return generatePresignedUrl(defaultBucket, objectName, expiry);
    }

    public String generatePresignedUrl(String bucketName, String objectName, int expiry) throws Exception {
        // 检查存储桶是否存在
        boolean bucketExists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
        if (!bucketExists) {
            throw new RuntimeException("Bucket " + bucketName + " does not exist");
        }

        // 检查对象是否存在
        boolean objectExists = false;
        try {
            minioClient.statObject(StatObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .build());
            objectExists = true;
        } catch (ErrorResponseException e) {
            if (e.errorResponse().code().equals("NoSuchKey")) {
                objectExists = false;
            } else {
                throw e;
            }
        }

        if (!objectExists) {
            throw new RuntimeException("Object " + objectName + " does not exist in bucket " + bucketName);
        }

        // 生成预签名URL，用于GET请求（下载/访问）
        return minioClient.getPresignedObjectUrl(
                GetPresignedObjectUrlArgs.builder()
                        .method(Method.GET)
                        .bucket(bucketName)
                        .object(objectName)
                        .expiry(expiry)
                        .build()
        );
    }

    /**
     * 从URL下载图片并上传到MinIO，返回新URL
     */
    public String uploadFileFromUrl(String imageUrl) throws Exception {
        return uploadFileFromUrl(imageUrl, defaultBucket, null);
    }

    public String uploadFileFromUrl(String imageUrl, String bucketName) throws Exception {
        return uploadFileFromUrl(imageUrl, bucketName, null);
    }

    /**
     * 从远程 URL 导入图片并存入指定业务文件夹。
     * 会校验响应状态、大小和真实图片格式，避免把错误页或空响应误存成“白图”。
     */
    public String uploadFileFromUrl(String imageUrl, String bucketName, String folder) throws Exception {
        String bucket = (bucketName != null && !bucketName.isBlank()) ? bucketName : defaultBucket;
        RemoteImage remoteImage = downloadRemoteImage(imageUrl);
        String extension = IMAGE_EXTENSIONS.get(remoteImage.contentType());
        String objectName = generateFileName("remote-image" + extension, folder);

        checkAndCreateBucket(bucket);

        try (InputStream inputStream = new ByteArrayInputStream(remoteImage.bytes())) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectName)
                            .stream(inputStream, remoteImage.bytes().length, -1)
                            .contentType(remoteImage.contentType())
                            .build()
            );
        }

        return buildFileUrl(bucket, objectName);
    }

    public boolean isManagedFileUrl(String fileUrl) {
        if (fileUrl == null || fileUrl.isBlank()) return false;
        return fileUrl.startsWith(normalizedEndpoint() + "/");
    }

    /**
     * 从 MinIO 删除文件
     * @param fileUrl 文件的完整 URL
     */
    public void deleteObject(String fileUrl) {
        if (fileUrl == null || fileUrl.isBlank()) return;
        try {
            String prefix = normalizedEndpoint() + "/";
            if (fileUrl.startsWith(prefix)) {
                String remaining = fileUrl.substring(prefix.length());
                int slash = remaining.indexOf('/');
                if (slash > 0) {
                    String bucketName = remaining.substring(0, slash);
                    String objectName = remaining.substring(slash + 1);
                    minioClient.removeObject(RemoveObjectArgs.builder()
                            .bucket(bucketName).object(objectName).build());
                }
            }
        } catch (Exception e) {
            log.warn("MinIO 删除失败: {}", fileUrl, e);
        }
    }

    /** Lists objects from the configured default bucket under the requested business folders. */
    public List<StoredObject> listDefaultBucketObjects(Collection<String> folders) throws Exception {
        List<StoredObject> objects = new ArrayList<>();
        for (String folder : folders) {
            String prefix = normalizeFolder(folder) + "/";
            Iterable<Result<Item>> results = minioClient.listObjects(ListObjectsArgs.builder()
                    .bucket(defaultBucket)
                    .prefix(prefix)
                    .recursive(true)
                    .build());
            for (Result<Item> result : results) {
                Item item = result.get();
                if (!item.isDir()) {
                    objects.add(new StoredObject(item.objectName(), item.size(), item.lastModified().toInstant()));
                }
            }
        }
        return objects;
    }

    /** Deletes one object by key from the configured default bucket. */
    public void deleteDefaultBucketObject(String objectName) throws Exception {
        minioClient.removeObject(RemoveObjectArgs.builder()
                .bucket(defaultBucket)
                .object(objectName)
                .build());
    }

    public String getDefaultBucket() {
        return defaultBucket;
    }

    private RemoteImage downloadRemoteImage(String imageUrl) throws Exception {
        URI current = URI.create(imageUrl);

        for (int redirectCount = 0; redirectCount <= MAX_REMOTE_REDIRECTS; redirectCount++) {
            validateRemoteUri(current);
            HttpRequest request = HttpRequest.newBuilder(current)
                    .header("User-Agent", "Mozilla/5.0 (compatible; TaicangTraffic/1.0)")
                    .header("Referer", "https://map.qq.com/")
                    .header("Accept", "image/avif,image/webp,image/png,image/jpeg,image/gif,*/*;q=0.8")
                    .timeout(Duration.ofSeconds(20))
                    .GET()
                    .build();
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            int status = response.statusCode();

            if (status >= 300 && status < 400) {
                try (InputStream ignored = response.body()) {
                    String location = response.headers().firstValue("Location")
                            .orElseThrow(() -> new IllegalArgumentException("远程图片重定向缺少 Location"));
                    current = current.resolve(location);
                    continue;
                }
            }
            if (status < 200 || status >= 300) {
                try (InputStream ignored = response.body()) {
                    throw new IllegalArgumentException("远程图片下载失败，HTTP " + status);
                }
            }

            long contentLength = response.headers().firstValueAsLong("Content-Length").orElse(-1);
            if (contentLength > MAX_REMOTE_IMAGE_SIZE) {
                try (InputStream ignored = response.body()) {
                    throw new IllegalArgumentException("远程图片不能超过 10MB");
                }
            }

            byte[] bytes;
            try (InputStream inputStream = response.body()) {
                bytes = readLimited(inputStream, MAX_REMOTE_IMAGE_SIZE);
            }
            String detectedType = detectImageType(bytes);
            if (detectedType == null) {
                throw new IllegalArgumentException("远程地址返回的内容不是受支持的图片");
            }
            if (isNearlyBlankImage(bytes, detectedType)) {
                throw new IllegalArgumentException("远程地址返回的是空白图片");
            }

            return new RemoteImage(bytes, detectedType);
        }

        throw new IllegalArgumentException("远程图片重定向次数过多");
    }

    private void validateRemoteUri(URI uri) throws Exception {
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            throw new IllegalArgumentException("远程图片仅支持 HTTP 或 HTTPS 地址");
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new IllegalArgumentException("远程图片地址无效");
        }
        for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
            if (address.isAnyLocalAddress() || address.isLoopbackAddress()
                    || address.isLinkLocalAddress() || address.isSiteLocalAddress()
                    || address.isMulticastAddress()) {
                throw new IllegalArgumentException("不允许从内网地址导入图片");
            }
        }
    }

    private byte[] readLimited(InputStream inputStream, long maxBytes) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        long total = 0;
        int read;
        while ((read = inputStream.read(buffer)) != -1) {
            total += read;
            if (total > maxBytes) {
                throw new IllegalArgumentException("远程图片不能超过 10MB");
            }
            output.write(buffer, 0, read);
        }
        if (total == 0) {
            throw new IllegalArgumentException("远程图片内容为空");
        }
        return output.toByteArray();
    }

    private String detectImageType(byte[] bytes) {
        if (bytes.length >= 3
                && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xd8 && (bytes[2] & 0xff) == 0xff) {
            return "image/jpeg";
        }
        if (bytes.length >= 8
                && (bytes[0] & 0xff) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4e
                && bytes[3] == 0x47 && bytes[4] == 0x0d && bytes[5] == 0x0a
                && bytes[6] == 0x1a && bytes[7] == 0x0a) {
            return "image/png";
        }
        if (bytes.length >= 6) {
            String signature = new String(bytes, 0, 6, java.nio.charset.StandardCharsets.US_ASCII);
            if ("GIF87a".equals(signature) || "GIF89a".equals(signature)) return "image/gif";
        }
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "image/webp";
        }
        if (bytes.length >= 2 && bytes[0] == 'B' && bytes[1] == 'M') {
            return "image/bmp";
        }
        return null;
    }

    private boolean isNearlyBlankImage(byte[] bytes, String contentType) {
        // JDK 默认不解码 WebP；格式有效性已由文件头校验，交给浏览器显示。
        if ("image/webp".equals(contentType)) return false;
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null || image.getWidth() == 0 || image.getHeight() == 0) return false;

            int xStep = Math.max(1, image.getWidth() / 100);
            int yStep = Math.max(1, image.getHeight() / 100);
            int sampled = 0;
            int nearWhite = 0;
            for (int y = 0; y < image.getHeight(); y += yStep) {
                for (int x = 0; x < image.getWidth(); x += xStep) {
                    int argb = image.getRGB(x, y);
                    int alpha = (argb >>> 24) & 0xff;
                    int red = (argb >>> 16) & 0xff;
                    int green = (argb >>> 8) & 0xff;
                    int blue = argb & 0xff;
                    sampled++;
                    if (alpha < 8 || (red >= 248 && green >= 248 && blue >= 248)) {
                        nearWhite++;
                    }
                }
            }
            return sampled > 0 && nearWhite >= sampled * 0.995;
        } catch (Exception ignored) {
            return false;
        }
    }

    private String normalizeFolder(String folder) {
        if (folder == null || folder.isBlank()) return "未分类";
        String normalized = folder.trim().replace('\\', '/');
        StringBuilder result = new StringBuilder();
        for (String segment : normalized.split("/")) {
            if (segment.isBlank() || ".".equals(segment) || "..".equals(segment)) continue;
            String safeSegment = segment.replaceAll("[^\\p{L}\\p{N}_-]", "_");
            if (safeSegment.isBlank()) continue;
            if (!result.isEmpty()) result.append('/');
            result.append(safeSegment);
        }
        return result.isEmpty() ? "未分类" : result.toString();
    }

    private String safeExtension(String originalFilename) {
        if (originalFilename == null) return ".bin";
        String name = originalFilename.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) return ".bin";
        String extension = name.substring(dot).toLowerCase(Locale.ROOT);
        return extension.matches("\\.[a-z0-9]{1,10}") ? extension : ".bin";
    }

    private String normalizedEndpoint() {
        return endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint;
    }

    private String buildFileUrl(String bucket, String objectName) {
        return normalizedEndpoint() + "/" + bucket + "/" + objectName;
    }

    private record RemoteImage(byte[] bytes, String contentType) {
    }

    public record StoredObject(String objectName, long size, Instant lastModified) {
    }
}


