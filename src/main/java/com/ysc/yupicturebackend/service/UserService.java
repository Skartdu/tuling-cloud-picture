package com.ysc.yupicturebackend.service;

import cn.hutool.http.server.HttpServerRequest;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ysc.yupicturebackend.model.dto.user.UserInfoUpdateRequest;
import com.ysc.yupicturebackend.model.dto.user.UserQueryRequest;
import com.ysc.yupicturebackend.model.entity.User;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ysc.yupicturebackend.model.vo.LoginUserVO;
import com.ysc.yupicturebackend.model.vo.UserVO;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
* @author ZhuanZ
* @description 针对表【user(用户)】的数据库操作Service
* @createDate 2025-10-29 21:52:35
*/
public interface UserService extends IService<User> {

    long userRegister(String userAccount, String userPassword,String checkPassword);

    String getEncryptPassword(String userPassword);

    LoginUserVO userLogin(String userAccount, String userPassword , HttpServletRequest request);

    User getLoginUser(HttpServletRequest request);

    LoginUserVO getLoginUserVO(User user);

    UserVO getUserVO(User user);

    List<UserVO> getUserVOList(List<User> userList);

    /**
     * 用户注销
     * @param request
     * @return
     */
    boolean userLogout(HttpServletRequest request);

    boolean updateUserInfo(User loginUser, UserInfoUpdateRequest userInfoUpdateRequest);

    QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest);

    boolean isAdmin(User user);

    /**
     * 用户兑换会员
     */
    boolean exchangeVip(User user,String vipCode);
}
