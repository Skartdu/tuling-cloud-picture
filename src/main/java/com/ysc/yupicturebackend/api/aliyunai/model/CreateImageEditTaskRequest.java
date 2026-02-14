package com.ysc.yupicturebackend.api.aliyunai.model;

import cn.hutool.core.annotation.Alias;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * AI图片编辑同步请求类（严格对齐阿里云官方示例）
 */
@Data
public class CreateImageEditTaskRequest implements Serializable {

    /**
     * 模型名称
     */
    private String model = "qwen-image-edit-plus";

    /**
     * 核心修正：新增input根节点（官方示例要求messages嵌套在input中）
     */
    private Input input;

    /**
     * 编辑参数（和官方示例字段完全对齐）
     */
    private ImageEditParameters parameters;

    // ===================== 内部类：Input（新增核心节点） =====================
    @Data
    public static class Input implements Serializable {
        /**
         * 用户消息列表（官方示例中messages在input内）
         */
        private List<MultiModalMessage> messages;
    }

    // ===================== 内部类：MultiModalMessage =====================
    @Data
    public static class MultiModalMessage implements Serializable {
        /**
         * 角色，固定为user（官方示例要求）
         */
        private String role = "user";

        /**
         * 内容列表（图片+文本，顺序和官方示例一致）
         */
        private List<ContentItem> content;
    }

    // ===================== 内部类：ContentItem =====================
    @Data
    public static class ContentItem implements Serializable {
        /**
         * 图片URL（key固定为image，仅图片对象有该字段）
         */
        @Alias("image")
        private String imageUrl;

        /**
         * 编辑指令文本（key固定为text，仅文本对象有该字段）
         */
        @Alias("text")
        private String text;
    }

    // ===================== 内部类：ImageEditParameters =====================
    @Data
    public static class ImageEditParameters implements Serializable {
        /**
         * 输出图片数量
         */
        private Integer n = 1;

        /**
         * 反向提示词，官方示例值为" "（空格）
         */
        @Alias("negative_prompt")
        private String negativePrompt = " ";

        /**
         * 是否扩展提示词，官方示例为true
         */
        @Alias("prompt_extend")
        private Boolean promptExtend = true;

        /**
         * 是否加水印，官方示例为false
         */
        private Boolean watermark = false;

        /**
         * 输出图片尺寸，官方示例为1536*1024（默认值可保留常用尺寸）
         */
        private String size = "1024*1536";
    }
}