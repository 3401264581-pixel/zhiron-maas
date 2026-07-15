package com.zhiron.maas.ai.service.strategy;

import com.zhiron.maas.ai.chat.dto.AttachmentInfo;
import com.zhiron.maas.ai.dto.ChatRequest;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.*;

/**
 * 多模态消息构建器
 * 将文本+附件转换为各模型API要求的消息格式
 */
@Slf4j
public class MessageBuilder {

    private static final Set<String> IMAGE_TYPES = new HashSet<>(
            Arrays.asList("image/png", "image/jpeg", "image/gif", "image/webp"));

    /**
     * 构建OpenAI兼容格式的用户消息内容
     * 无附件时返回String，有附件时返回List<Map>
     */
    public static Object buildOpenAiUserContent(ChatRequest request) {
        List<AttachmentInfo> attachments = request.getAttachments();
        if (attachments == null || attachments.isEmpty()) {
            return request.getPrompt();
        }

        // 检查是否有图片附件
        boolean hasImage = false;
        for (AttachmentInfo att : attachments) {
            if (att.getFileType() != null && IMAGE_TYPES.contains(att.getFileType())) {
                hasImage = true;
                break;
            }
        }

        if (!hasImage) {
            // 没有图片，只返回文本
            return request.getPrompt();
        }

        // 构建content数组格式
        List<Map<String, Object>> contentParts = new ArrayList<>();

        // 添加文本部分
        if (request.getPrompt() != null && !request.getPrompt().isEmpty()) {
            Map<String, Object> textPart = new HashMap<>();
            textPart.put("type", "text");
            textPart.put("text", request.getPrompt());
            contentParts.add(textPart);
        }

        // 添加图片部分
        for (AttachmentInfo att : attachments) {
            if (att.getFileType() != null && IMAGE_TYPES.contains(att.getFileType())) {
                try {
                    File file = new File(att.getFilePath());
                    if (file.exists()) {
                        byte[] imageBytes = Files.readAllBytes(file.toPath());
                        String base64 = Base64.getEncoder().encodeToString(imageBytes);
                        String dataUrl = "data:" + att.getFileType() + ";base64," + base64;

                        Map<String, Object> imageUrl = new HashMap<>();
                        imageUrl.put("url", dataUrl);

                        Map<String, Object> imagePart = new HashMap<>();
                        imagePart.put("type", "image_url");
                        imagePart.put("image_url", imageUrl);
                        contentParts.add(imagePart);
                    }
                } catch (IOException e) {
                    log.warn("读取图片文件失败: {}", att.getFilePath(), e);
                }
            }
        }

        return contentParts;
    }

    /**
     * 构建Anthropic格式的用户消息内容
     */
    public static Object buildAnthropicUserContent(ChatRequest request) {
        List<AttachmentInfo> attachments = request.getAttachments();
        if (attachments == null || attachments.isEmpty()) {
            return request.getPrompt();
        }

        boolean hasImage = false;
        for (AttachmentInfo att : attachments) {
            if (att.getFileType() != null && IMAGE_TYPES.contains(att.getFileType())) {
                hasImage = true;
                break;
            }
        }

        if (!hasImage) {
            return request.getPrompt();
        }

        List<Map<String, Object>> contentParts = new ArrayList<>();

        // 文本部分
        if (request.getPrompt() != null && !request.getPrompt().isEmpty()) {
            Map<String, Object> textPart = new HashMap<>();
            textPart.put("type", "text");
            textPart.put("text", request.getPrompt());
            contentParts.add(textPart);
        }

        // 图片部分 (Anthropic格式)
        for (AttachmentInfo att : attachments) {
            if (att.getFileType() != null && IMAGE_TYPES.contains(att.getFileType())) {
                try {
                    File file = new File(att.getFilePath());
                    if (file.exists()) {
                        byte[] imageBytes = Files.readAllBytes(file.toPath());
                        String base64 = Base64.getEncoder().encodeToString(imageBytes);

                        Map<String, Object> source = new HashMap<>();
                        source.put("type", "base64");
                        source.put("media_type", att.getFileType());
                        source.put("data", base64);

                        Map<String, Object> imagePart = new HashMap<>();
                        imagePart.put("type", "image");
                        imagePart.put("source", source);
                        contentParts.add(imagePart);
                    }
                } catch (IOException e) {
                    log.warn("读取图片文件失败: {}", att.getFilePath(), e);
                }
            }
        }

        return contentParts;
    }

    /**
     * 判断是否有图片附件
     */
    public static boolean hasImageAttachment(ChatRequest request) {
        if (request.getAttachments() == null) return false;
        for (AttachmentInfo att : request.getAttachments()) {
            if (att.getFileType() != null && IMAGE_TYPES.contains(att.getFileType())) {
                return true;
            }
        }
        return false;
    }
}
