package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 文件上传Controller
 *
 * @author system
 * @since 2026-02-27
 */
@Slf4j
@RestController
@RequestMapping("/file")
@RequiredArgsConstructor
public class FileController {

    @Value("${system.upload-path:D:/upload}")
    private String uploadPath;

    @Value("${system.upload-allowed-types:jpg,jpeg,png,webp,gif,bmp,pdf,doc,docx,xls,xlsx}")
    private String allowedTypes;

    @Value("${system.upload-max-size:10}")
    private int maxFileSizeMB;

    /** 允许的文件扩展名（小写），危险类型一律拒绝 */
    private static final java.util.Set<String> BLOCKED_EXTENSIONS = new java.util.HashSet<>(
            java.util.Arrays.asList(
                    "jsp", "jspx", "php", "asp", "aspx", "exe", "bat", "cmd", "sh",
                    "jar", "class", "war", "sql", "html", "js", "vbs", "ps1"
            )
    );

    @PostMapping("/upload")
    @Log(module = "文件管理", function = "上传文件", description = "上传文件", businessType = Log.BusinessType.UPLOAD, operationType = "UPLOAD")
    public Result<Map<String, String>> upload(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.error("请选择要上传的文件");
        }

        // 文件大小校验
        if (file.getSize() > maxFileSizeMB * 1024 * 1024L) {
            return Result.error("文件大小超过限制（最大" + maxFileSizeMB + "MB）");
        }

        try {
            // 获取原始文件名
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null || originalFilename.isEmpty()) {
                originalFilename = "unknown";
            }

            // 获取文件扩展名（小写）
            String extension = "";
            int dotIndex = originalFilename.lastIndexOf('.');
            if (dotIndex > 0) {
                extension = originalFilename.substring(dotIndex + 1).toLowerCase();
            }

            // 危险扩展名拦截
            if (BLOCKED_EXTENSIONS.contains(extension)) {
                log.warn("拒绝上传危险类型文件: {}, 原始文件名: {}", extension, originalFilename);
                return Result.error("不支持该文件类型");
            }

            // 白名单校验（配置允许的类型）
            java.util.Set<String> allowedSet = java.util.Arrays.stream(allowedTypes.split(","))
                    .map(String::trim).collect(java.util.stream.Collectors.toSet());
            if (!allowedSet.contains(extension)) {
                log.warn("拒绝上传非白名单文件: {}, 原始文件名: {}", extension, originalFilename);
                return Result.error("不支持该文件类型，允许的类型: " + allowedTypes);
            }

            // 生成新文件名（UUID + 扩展名，防止路径穿越和文件名冲突）
            String safeExtension = extension.isEmpty() ? "" : "." + extension;
            String newFilename = UUID.randomUUID().toString().replace("-", "") + safeExtension;

            // 按日期分目录存储
            String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            String dirPath = uploadPath + "/" + datePath;

            // 创建目录
            File dir = new File(dirPath);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // 保存文件
            String filePath = dirPath + "/" + newFilename;
            file.transferTo(new File(filePath));

            // 返回访问URL
            String url = "/uploads/" + datePath + "/" + newFilename;

            Map<String, String> result = new HashMap<>();
            result.put("url", url);
            result.put("name", originalFilename);
            result.put("size", String.valueOf(file.getSize()));

            log.info("文件上传成功: {}", url);
            return Result.success(result);
        } catch (IOException e) {
            log.error("文件上传失败", e);
            return Result.error("文件上传失败: " + e.getMessage());
        }
    }
}
