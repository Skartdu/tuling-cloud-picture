package com.ysc.yupicturebackend.model.dto.user;

import lombok.Data;

import java.io.Serializable;

@Data
public class UserInfoUpdateRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;

    /**
     * 用户昵称
     */
    private String userName;

    /**
     * 用户头像
     */
    private String userAvatar;

    /**
     * 用户简介
     */
    private String userProfile;

    /**
     * 原始密码
     */
    private String originalPassword;

    /**
     * 用户密码
     */
    private String userPassword;
}
