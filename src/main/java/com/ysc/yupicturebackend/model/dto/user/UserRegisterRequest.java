package com.ysc.yupicturebackend.model.dto.user;

import lombok.Data;

import java.io.Serializable;

@Data
public class UserRegisterRequest implements Serializable {
    private static final long serialVersionUID = -8403498372218994363L;
    private String userAccount;
    private String userPassword;
    private String checkPassword;

}
