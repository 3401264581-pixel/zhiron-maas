package com.zhiron.maas.ai.chat.controller;

import com.zhiron.maas.ai.auth.utils.UserContext;
import com.zhiron.maas.ai.chat.dto.AttachmentInfo;
import com.zhiron.maas.ai.chat.entity.AiFileAttachment;
import com.zhiron.maas.ai.chat.mapper.AiFileAttachmentMapper;
import com.zhiron.maas.ai.common.Result;
import com.zhiron.maas.ai.rbac.annotation.RequiresPermission;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/ai/chat")
@RequiredArgsConstructor
@Api(tags = "文件上传接口")
public class FileUploadController {

    private final AiFileAttachmentMapper fileAttachmentMapper;

    @Value("${ai.upload.path:./uploads}")
    private String uploadPath;

    @Value("${ai.upload.allowed-types:image/png,image/jpeg,image/gif,image/webp}")
    private String allowedTypes;

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB

    @PostMapping("/upload")
    @RequiresPermission("ai:chat:use")
    @ApiOperation(value = "上传文件", notes = "上传图片或文件附件")
    public Result<AttachmentInfo> upload(@RequestParam("file") MultipartFile file) {
        // 校验文件
        if (file.isEmpty()) {
            return Result.fail("文件不能为空");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            return Result.fail("文件大小不能超过10MB");
        }

        String contentType = file.getContentType();
        Set<String> allowed = new HashSet<>(Arrays.asList(allowedTypes.split(",")));
        if (contentType == null || !allowed.contains(contentType)) {
            return Result.fail("不支持的文件类型: " + contentType);
        }

        try {
            // 生成唯一文件名
            String originalName = file.getOriginalFilename();
            String extension = "";
            if (originalName != null && originalName.contains(".")) {
                extension = originalName.substring(originalName.lastIndexOf("."));
            }
            String fileName = UUID.randomUUID().toString().replace("-", "") + extension;

            // 确保上传目录存在
            File dir = new File(uploadPath);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // 保存文件
            File dest = new File(dir, fileName);
            file.transferTo(dest);

            // 保存到数据库
            Long userId = UserContext.getUserId();
            AiFileAttachment attachment = new AiFileAttachment();
            attachment.setFileName(originalName);
            attachment.setFilePath(dest.getAbsolutePath());
            attachment.setFileType(contentType);
            attachment.setFileSize(file.getSize());
            attachment.setUserId(userId);
            attachment.setCreateTime(LocalDateTime.now());
            fileAttachmentMapper.insert(attachment);

            // 构建返回信息
            AttachmentInfo info = new AttachmentInfo();
            info.setFileName(originalName);
            info.setFilePath(dest.getAbsolutePath());
            info.setFileUrl("/api/uploads/" + fileName);
            info.setFileType(contentType);
            info.setFileSize(file.getSize());

            log.info("文件上传成功: userId={}, fileName={}, size={}", userId, originalName, file.getSize());
            return Result.success(info);

        } catch (IOException e) {
            log.error("文件上传失败: {}", e.getMessage(), e);
            return Result.fail("文件上传失败: " + e.getMessage());
        }
    }
}
