package com.ysc.yupicturebackend.model.dto.user;

import lombok.Data;

import java.io.Serializable;

@Data
public class UserLoginRequest implements Serializable {
    private static final long serialVersionUID = -5107111712058928268L;
    private String userAccount;
    private String userPassword;
}
