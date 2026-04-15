package com.hr.controller;

import com.hr.common.Result;
import com.hr.config.MinioConfig;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/file")
public class FileController {

    @Autowired
    private MinioClient minioClient;
    
    @Autowired
    private MinioConfig minioConfig;

    @PostMapping("/upload")
    public Result<?> upload(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.error("文件不能为空");
        }
        
        try {
            String originalFilename = file.getOriginalFilename();
            
            // 按日期组织目录
            String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            String objectName = minioConfig.getBasePath() + "/" + datePath + "/" 
                    + System.currentTimeMillis() + "_" + originalFilename;
            
            // 上传到MinIO
            minioClient.putObject(
                PutObjectArgs.builder()
                    .bucket(minioConfig.getBucket())
                    .object(objectName)
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build()
            );
            
            // 返回可访问的URL（通过OA的minio代理）
            String fileUrl = "/minio/" + minioConfig.getBucket() + "/" + objectName;
            
            Map<String, String> result = new HashMap<>();
            result.put("url", fileUrl);
            result.put("fileName", originalFilename);
            
            System.out.println("[FileController] 文件上传成功: " + fileUrl);
            return Result.success(fileUrl);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("文件上传失败: " + e.getMessage());
        }
    }
    
    @DeleteMapping("/delete")
    public Result<?> delete(@RequestParam("url") String fileUrl) {
        return deleteFile(fileUrl);
    }
    
    // 支持POST方式删除（用于navigator.sendBeacon）
    @PostMapping("/delete")
    public Result<?> deleteByPost(@RequestParam("url") String fileUrl) {
        return deleteFile(fileUrl);
    }
    
    private Result<?> deleteFile(String fileUrl) {
        if (fileUrl == null || fileUrl.isEmpty()) {
            return Result.error("文件路径不能为空");
        }
        
        try {
            // 从URL中提取对象名
            // URL格式: /minio/zhongheng/hr/2026/01/27/timestamp_filename
            String prefix = "/minio/" + minioConfig.getBucket() + "/";
            if (!fileUrl.startsWith(prefix)) {
                return Result.error("无效的文件路径");
            }
            String objectName = fileUrl.substring(prefix.length());
            
            // 从MinIO删除文件
            minioClient.removeObject(
                RemoveObjectArgs.builder()
                    .bucket(minioConfig.getBucket())
                    .object(objectName)
                    .build()
            );
            
            System.out.println("[FileController] 文件删除成功: " + fileUrl);
            return Result.success("文件删除成功");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("文件删除失败: " + e.getMessage());
        }
    }
}
