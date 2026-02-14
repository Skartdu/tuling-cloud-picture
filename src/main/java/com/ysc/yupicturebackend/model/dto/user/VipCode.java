package com.ysc.yupicturebackend.model.dto.user;
import lombok.Data;

/**
 * 会员码实体类（对应JSON中的结构）
 */
@Data
public class VipCode {
    /**
     * 会员兑换码
     */
    private String code;
    /**
     * 是否已使用
     */
    private boolean hasUsed;
}