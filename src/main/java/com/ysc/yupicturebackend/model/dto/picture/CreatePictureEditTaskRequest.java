package com.ysc.yupicturebackend.model.dto.picture;

import lombok.Data;
import java.io.Serializable;

/**
 * 图片编辑任务创建请求（前端传参用）
 * 仅保留核心字段：图片URL + 编辑提示词，尺寸可选（默认1024*1536）
 */
@Data
public class CreatePictureEditTaskRequest implements Serializable {

    /**
     * 待编辑的单张图片URL（必填）
     */
    private String imageUrl;

    /**
     * 编辑提示词（必填）
     */
    private String editText;

    /**
     * 输出图片尺寸（可选，默认1024*1536）
     */
    private String imageSize;

}