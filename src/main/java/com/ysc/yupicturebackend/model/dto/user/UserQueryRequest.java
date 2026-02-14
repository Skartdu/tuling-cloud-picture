package com.ysc.yupicturebackend.model.dto.user;

import com.ysc.yupicturebackend.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

@EqualsAndHashCode(callSuper = true)
@Data
public class UserQueryRequest extends PageRequest implements Serializable {

    private static final long serialVersionUID = 6282373718442222036L;

    private Long id;

    private String userAccount;

    private String userName;

    private String userProfile;


    private String userRole;

}
