package com.ysc.yupicturebackend.model.dto.user;

import lombok.Data;

import java.io.Serializable;

@Data
public class VipExchangeRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private String vipCode;

}
