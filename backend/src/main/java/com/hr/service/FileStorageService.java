package com.hr.service;

import com.hr.config.MinioConfig;
import io.minio.CopyObjectArgs;
import io.minio.CopySource;
import io.minio.GetObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.ListObjectsArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.Result;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import io.minio.http.Method;
import io.minio.messages.Item;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class FileStorageService {

    @Autowired
    private MinioClient minioClient;

    @Autowired
    private MinioConfig minioConfig;

    @Value("${minio.files-path:fileshare}")
    private String filesPath;

    private static final String BUCKET = "zhongheng";

    public String upload(MultipartFile file, String userDir, String folderPath) throws Exception {
        String safeName = System.currentTimeMillis() + "_" + sanitize(file.getOriginalFilename());
        StringBuilder sb = new StringBuilder(filesPath);
        sb.append("/").append(userDir);
        if (folderPath != null && !folderPath.isEmpty()) {
            sb.append("/").append(folderPath);
        }
        sb.append("/").append(safeName);
        String objectName = sb.toString();
        minioClient.putObject(
            PutObjectArgs.builder()
                .bucket(getBucket())
                .object(objectName)
                .stream(file.getInputStream(), file.getSize(), -1)
                .contentType(file.getContentType())
                .build()
        );
        log.info("[FileStorage] 上传成功: {}", objectName);
        return objectName;
    }

    public String getPresignedUrl(String objectName) throws Exception {
        String url = minioClient.getPresignedObjectUrl(
            GetPresignedObjectUrlArgs.builder()
                .bucket(getBucket())
                .object(objectName)
                .method(Method.GET)
                .expiry(15, TimeUnit.MINUTES)
                .build()
        );
        return rewriteMinioUrl(url);
    }

    public String getPresignedDownloadUrl(String objectName, String fileName) throws Exception {
        java.util.Map<String, String> reqParams = new java.util.HashMap<>();
        String encodedFileName = java.net.URLEncoder.encode(fileName, java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20");
        reqParams.put("response-content-disposition", "attachment; filename*=UTF-8''" + encodedFileName);
        String url = minioClient.getPresignedObjectUrl(
            GetPresignedObjectUrlArgs.builder()
                .bucket(getBucket())
                .object(objectName)
                .method(Method.GET)
                .expiry(15, TimeUnit.MINUTES)
                .extraQueryParams(reqParams)
                .build()
        );
        return rewriteMinioUrl(url);
    }

    private String rewriteMinioUrl(String url) {
        try {
            javax.servlet.http.HttpServletRequest request =
                ((org.springframework.web.context.request.ServletRequestAttributes)
                    org.springframework.web.context.request.RequestContextHolder.getRequestAttributes()).getRequest();
            String host = request.getHeader("Host");
            if (host != null && !host.contains("192.168.") && !host.contains("localhost") && !host.contains("127.0.0.1")) {
                String scheme = request.getHeader("X-Forwarded-Proto");
                if (scheme == null) scheme = request.getScheme();
                String minioEndpoint = minioConfig.getEndpoint();
                String proxyBase = scheme + "://" + host + "/minio";
                url = url.replace(minioEndpoint, proxyBase);
                log.debug("[FileStorage] URL重写: {} -> {}", minioEndpoint, proxyBase);
            }
        } catch (Exception e) {
            log.warn("[FileStorage] URL重写失败，返回原始URL: {}", e.getMessage());
        }
        return url;
    }

    public InputStream getObject(String objectName) throws Exception {
        return minioClient.getObject(
            GetObjectArgs.builder()
                .bucket(getBucket())
                .object(objectName)
                .build()
        );
    }

    public void delete(String objectName) throws Exception {
        minioClient.removeObject(
            RemoveObjectArgs.builder()
                .bucket(getBucket())
                .object(objectName)
                .build()
        );
        log.info("[FileStorage] 删除成功: {}", objectName);
    }

    /**
     * 复制对象到新路径（自动构建目标路径）
     */
    public String copy(String srcObjectName, String newFolderPath) throws Exception {
        String originalName = srcObjectName.substring(srcObjectName.lastIndexOf('/') + 1);
        String destObjectName = filesPath + "/" + (newFolderPath != null ? newFolderPath + "/" : "") + originalName;
        minioClient.copyObject(
            CopyObjectArgs.builder()
                .bucket(getBucket())
                .object(destObjectName)
                .source(CopySource.builder().bucket(getBucket()).object(srcObjectName).build())
                .build()
        );
        log.info("[FileStorage] 复制成功: {} -> {}", srcObjectName, destObjectName);
        return destObjectName;
    }

    /**
     * 复制对象到指定的完整目标路径
     */
    public void copyTo(String srcObjectName, String destObjectName) throws Exception {
        minioClient.copyObject(
            CopyObjectArgs.builder()
                .bucket(getBucket())
                .object(destObjectName)
                .source(CopySource.builder().bucket(getBucket()).object(srcObjectName).build())
                .build()
        );
        log.info("[FileStorage] 复制成功: {} -> {}", srcObjectName, destObjectName);
    }

    public void createEmptyObject(String objectName) throws Exception {
        minioClient.putObject(
            PutObjectArgs.builder()
                .bucket(getBucket())
                .object(objectName)
                .stream(new java.io.ByteArrayInputStream(new byte[0]), 0, -1)
                .contentType("application/x-empty")
                .build()
        );
        log.info("[FileStorage] 创建空对象: {}", objectName);
    }

    public void move(String srcObjectName, String destObjectName) throws Exception {
        minioClient.copyObject(
            CopyObjectArgs.builder()
                .bucket(getBucket())
                .object(destObjectName)
                .source(CopySource.builder().bucket(getBucket()).object(srcObjectName).build())
                .build()
        );
        minioClient.removeObject(
            RemoveObjectArgs.builder()
                .bucket(getBucket())
                .object(srcObjectName)
                .build()
        );
        log.info("[FileStorage] 对象迁移成功: {} -> {}", srcObjectName, destObjectName);
    }

    public boolean exists(String objectName) {
        try {
            minioClient.statObject(
                StatObjectArgs.builder()
                    .bucket(getBucket())
                    .object(objectName)
                    .build()
            );
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public long getFileSize(String objectName) {
        try {
            StatObjectResponse stat = minioClient.statObject(
                StatObjectArgs.builder()
                    .bucket(getBucket())
                    .object(objectName)
                    .build()
            );
            return stat.size();
        } catch (Exception e) {
            return 0L;
        }
    }

    public List<String> listObjectNames(String prefix) {
        List<String> names = new ArrayList<>();
        try {
            Iterable<Result<Item>> objects = minioClient.listObjects(
                ListObjectsArgs.builder()
                    .bucket(getBucket())
                    .prefix(prefix)
                    .recursive(true)
                    .build()
            );
            for (Result<Item> result : objects) {
                Item item = result.get();
                if (item != null && item.objectName() != null) {
                    names.add(item.objectName());
                }
            }
        } catch (Exception e) {
            log.error("[FileStorage] listObjectNames failed: {}", e.getMessage());
        }
        return names;
    }

    public static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
    }

    public String sanitizeFileName(String filename) {
        return sanitize(filename);
    }

    private String getBucket() {
        return minioConfig.getBucket() != null ? minioConfig.getBucket() : BUCKET;
    }

    private String sanitize(String filename) {
        if (filename == null) return "unknown";
        return filename.replaceAll("[^a-zA-Z0-9.\\-_\\u4e00-\\u9fa5]", "_");
    }
}
