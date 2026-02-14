package com.ysc.yupicturebackend.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ysc.yupicturebackend.constant.UserConstant;
import com.ysc.yupicturebackend.exception.BusinessException;
import com.ysc.yupicturebackend.exception.ErrorCode;
import com.ysc.yupicturebackend.exception.ThrowUtils;
import com.ysc.yupicturebackend.manager.auth.StpKit;
import com.ysc.yupicturebackend.model.dto.user.UserInfoUpdateRequest;
import com.ysc.yupicturebackend.model.dto.user.UserQueryRequest;
import com.ysc.yupicturebackend.model.dto.user.VipCode;
import com.ysc.yupicturebackend.model.entity.User;
import com.ysc.yupicturebackend.model.enums.UserRoleEnum;
import com.ysc.yupicturebackend.model.vo.LoginUserVO;
import com.ysc.yupicturebackend.model.vo.UserVO;
import com.ysc.yupicturebackend.service.SpaceService;
import com.ysc.yupicturebackend.service.UserService;
import com.ysc.yupicturebackend.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author ZhuanZ
 * @description 针对表【user(用户)】的数据库操作Service实现
 * @createDate 2025-10-29 21:52:35
 */
@Service
@Slf4j
public class UserServiceImpl extends ServiceImpl<UserMapper, User>
        implements UserService {
    @Lazy
    @Resource
    private SpaceService spaceService;

    @Override
    public long userRegister(String userAccount, String userPassword, String checkPassword) {
        ThrowUtils.throwIf(StrUtil.hasBlank(userAccount, userPassword, checkPassword), ErrorCode.PARAMS_ERROR, "参数为空");
        ThrowUtils.throwIf(userAccount.length() < 4, ErrorCode.PARAMS_ERROR, "用户账号过短");
        ThrowUtils.throwIf(userPassword.length() < 8 || checkPassword.length() < 8, ErrorCode.PARAMS_ERROR, "用户密码过短");
        ThrowUtils.throwIf(!userPassword.equals(checkPassword), ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        //检查是否账号已存在
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userAccount", userAccount);
        long count = this.baseMapper.selectCount(queryWrapper);

        ThrowUtils.throwIf(count > 0, ErrorCode.PARAMS_ERROR, "账号重复");

        String encryptPassword = getEncryptPassword(userPassword);
        User user = new User();
        user.setUserAccount(userAccount);
        user.setUserPassword(encryptPassword);
        user.setUserName("无名");
        user.setUserRole(UserRoleEnum.USER.getValue());
        boolean saveResult = this.save(user);
        ThrowUtils.throwIf(!saveResult, ErrorCode.SYSTEM_ERROR, "注册失败，数据库错误");
        return user.getId();
    }

    @Override
    public String getEncryptPassword(String userPassword) {
        final String SALT = "ysc";
        return DigestUtils.md5DigestAsHex((SALT + userPassword).getBytes());
    }

    @Override
    public LoginUserVO userLogin(String userAccount, String userPassword, HttpServletRequest request) {
        //校验
        ThrowUtils.throwIf(StrUtil.hasBlank(userAccount, userPassword), ErrorCode.PARAMS_ERROR, "参数为空");
        ThrowUtils.throwIf(userAccount.length() < 4, ErrorCode.PARAMS_ERROR, "用户账号错误");
        ThrowUtils.throwIf(userPassword.length() < 8, ErrorCode.PARAMS_ERROR, "用户密码错误");
        //密码加密
        String encryptPassword = getEncryptPassword(userPassword);
        //是否存在
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userAccount", userAccount);
        queryWrapper.eq("userPassword", encryptPassword);
        User user = this.baseMapper.selectOne(queryWrapper);
        //不存在
        if (user == null) {
            log.info("user login failed,userAccount cannot match userPassword");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户不存在或密码错误");
        }

        //保存登录态
        request.getSession().setAttribute(UserConstant.USER_LOGIN_STATE, user);
        // 保存登录态到sa-token
        StpKit.SPACE.login(user.getId());
        StpKit.SPACE.getSession().set(UserConstant.USER_LOGIN_STATE, user);
        return this.getLoginUserVO(user);
    }

    @Override
    public User getLoginUser(HttpServletRequest request) {
        Object userObj = request.getSession().getAttribute(UserConstant.USER_LOGIN_STATE);
        User currentUser = (User) userObj;
        ThrowUtils.throwIf(userObj == null || currentUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        Long userId = currentUser.getId();
        currentUser = this.getById(userId);
        if (currentUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        return currentUser;
    }

    @Override
    public LoginUserVO getLoginUserVO(User user) {
        if (user == null) {
            return null;
        }
        LoginUserVO loginUserVO = new LoginUserVO();
        BeanUtil.copyProperties(user, loginUserVO);
        return loginUserVO;
    }

    @Override
    public UserVO getUserVO(User user) {
        if (user == null) {
            return null;
        }
        UserVO userVO = new UserVO();
        BeanUtil.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    public List<UserVO> getUserVOList(List<User> userList) {
        if (CollUtil.isEmpty(userList)) {
            return new ArrayList<>();
        }
        return userList.stream()
                .map(this::getUserVO)
                .collect(Collectors.toList());
    }

    @Override
    public boolean userLogout(HttpServletRequest request) {
        Object userObj = request.getSession().getAttribute(UserConstant.USER_LOGIN_STATE);
        ThrowUtils.throwIf(userObj == null, ErrorCode.OPERATION_ERROR, "未登录");
        request.getSession().removeAttribute(UserConstant.USER_LOGIN_STATE);
        return true;
    }

    @Override
    public boolean updateUserInfo(User loginUser, UserInfoUpdateRequest userInfoUpdateRequest){
        if (loginUser == null||userInfoUpdateRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Long loginUserId = loginUser.getId();
        if (loginUserId == null||loginUserId<=0) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        Long updateId = userInfoUpdateRequest.getId();
        if (updateId == null||updateId<=0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        if (!updateId.equals(loginUserId)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR,"无权修改别人的信息");
        }
        String userName = userInfoUpdateRequest.getUserName();
        String userProfile = userInfoUpdateRequest.getUserProfile();
        String userAvatar = userInfoUpdateRequest.getUserAvatar();
        String originalPassword = userInfoUpdateRequest.getOriginalPassword();
        String newUserPassword = userInfoUpdateRequest.getUserPassword();
        // 构建更新条件（仅更新当前用户，且只更新有值的字段）
        LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<User>()
                .eq(User::getId, loginUserId); // 锁定当前登录用户，防止越权
        // 非空字段才更新（避免把原有值覆盖为空）
        if (StrUtil.isNotBlank(userName)) {
            updateWrapper.set(User::getUserName, userName);
        }
        if (StrUtil.isNotBlank(userProfile)) {
            updateWrapper.set(User::getUserProfile, userProfile);
        }
        if (StrUtil.isNotBlank(userAvatar)) {
            updateWrapper.set(User::getUserAvatar, userAvatar);
        }
        // 密码修改核心逻辑
        if (StrUtil.isNotBlank(originalPassword) && StrUtil.isNotBlank(newUserPassword)) {
            // 验证原始密码是否正确（与数据库中加密后的密码对比）
            String encryptOriginalPwd = getEncryptPassword(originalPassword);
            if (!encryptOriginalPwd.equals(loginUser.getUserPassword())) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "原始密码错误");
            }
            // 验证新密码是否符合注册规则（复用注册时的校验逻辑）
            if (newUserPassword.length() < 8) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "新密码长度不能少于8位");
            }
            // 加密新密码并添加到更新条件中
            String encryptNewPwd = getEncryptPassword(newUserPassword);
            updateWrapper.set(User::getUserPassword, encryptNewPwd);
        }
        updateWrapper.set(User::getEditTime,new Date());
        // 执行数据库更新
        int update = this.baseMapper.update(updateWrapper);
        ThrowUtils.throwIf(update != 1,ErrorCode.OPERATION_ERROR,"更新用户信息失败");
        return true;
    }

    @Override
    public QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest) {
        ThrowUtils.throwIf(userQueryRequest == null, ErrorCode.PARAMS_ERROR, "请求参数为空");
        Long id = userQueryRequest.getId();
        String userName = userQueryRequest.getUserName();
        String userAccount = userQueryRequest.getUserAccount();
        String userProfile = userQueryRequest.getUserProfile();
        String userRole = userQueryRequest.getUserRole();
        String sortField = userQueryRequest.getSortField();
        String sortOrder = userQueryRequest.getSortOrder();
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(ObjUtil.isNotNull(id), "id", id);
        queryWrapper.eq(StrUtil.isNotBlank(userRole), "userRole", userRole);
        queryWrapper.like(StrUtil.isNotBlank(userAccount), "userAccount", userAccount);
        queryWrapper.like(StrUtil.isNotBlank(userName), "userName", userName);
        queryWrapper.like(StrUtil.isNotBlank(userProfile), "userProfile", userProfile);
        queryWrapper.orderBy(StrUtil.isNotEmpty(sortField), sortOrder.equals("ascend"), sortField);
        return queryWrapper;
    }

    @Override
    public boolean isAdmin(User user) {
        return user != null && UserRoleEnum.ADMIN.getValue().equals(user.getUserRole());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean exchangeVip(User user, String vipCode) {
        final String VIP_CODE_FILE_PATH = "classpath:biz/vipCode.json";
        if (user==null||StrUtil.isBlank(vipCode)){
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"用户和兑换码不能为空");
        }
        synchronized (this){
            File vipCodeFile = FileUtil.file(VIP_CODE_FILE_PATH);
            ThrowUtils.throwIf(!FileUtil.exist(vipCodeFile),ErrorCode.NOT_FOUND_ERROR,"会员码配置文件不存在");
            String jsonStr = FileUtil.readUtf8String(vipCodeFile);
            List<VipCode> vipCodeList = JSONUtil.toList(jsonStr, VipCode.class);

            // 校验兑换码是否存在且未被使用
            VipCode targetVipCode = vipCodeList.stream()
                    .filter(code -> StrUtil.equals(code.getCode(), vipCode))
                    .findFirst()
                    .orElse(null);
            ThrowUtils.throwIf(targetVipCode == null,ErrorCode.PARAMS_ERROR,"兑换码不存在");
            ThrowUtils.throwIf(targetVipCode.isHasUsed(),ErrorCode.PARAMS_ERROR,"兑换码无效");
            // 标记兑换码为已使用，并写回JSON文件
            targetVipCode.setHasUsed(true);
            String newJsonStr = JSONUtil.toJsonStr(vipCodeList);
            FileUtil.writeUtf8String(newJsonStr, vipCodeFile);
            // 生成递增会员编号（行锁+事务保证并发安全）
            Long nextVipNumber = generateNextVipNumber();
            // 更新用户会员信息（延长一年）
            Date vipExpireTime = user.getVipExpireTime();
            if (vipExpireTime == null || vipExpireTime.before(new Date())) {
                // 非会员/会员已过期，从当前时间延长365天
                vipExpireTime = DateUtil.offsetDay(new Date(),365);
            } else {
                // 会员未过期，在原有过期时间基础上延长365天
                vipExpireTime = DateUtil.offsetDay(vipExpireTime,365);
            }
            // 更新用户会员信息（使用LambdaUpdateWrapper，只更新必要字段）
            LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<User>()
                    .eq(User::getId, user.getId())
                    .set(User::getVipExpireTime, vipExpireTime)
                    .set(User::getVipCode, targetVipCode.getCode())
                    .set(User::getVipNumber, nextVipNumber);
            // 如果是管理员就不要修改角色
            if (!UserRoleEnum.ADMIN.getValue().equals(user.getUserRole())) {
                updateWrapper.set(User::getUserRole, UserRoleEnum.VIP.getValue());
            }
            // 操作数据库
            boolean result = this.update(updateWrapper);
            ThrowUtils.throwIf(!result,ErrorCode.OPERATION_ERROR,"更新会员信息失败");
            // 1. 构造升级后的用户对象（复制原有属性，手动设置VIP角色）
            User upgradedUser = new User();
            BeanUtils.copyProperties(user, upgradedUser);
            // 仅非管理员设置VIP角色
            if (!UserRoleEnum.ADMIN.getValue().equals(user.getUserRole())) {
                upgradedUser.setUserRole(UserRoleEnum.VIP.getValue());
            }
            spaceService.upgradeSpace(upgradedUser);
            return true;
        }
    }

    /**
     * 生成下一个递增的会员编号（从10000开始）
     * 加锁保证并发安全，避免重复编号
     */
    private Long generateNextVipNumber() {
        final Long VIP_NUMBER_START = 10000L;
        // 查询当前最大的会员编号（FOR UPDATE 加行锁，避免并发问题）
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<User>()
                .select(User::getVipNumber)
                .isNotNull(User::getVipNumber)
                .orderByDesc(User::getVipNumber)
                .last("LIMIT 1 FOR UPDATE"); // 数据库行锁，保证原子性

        User maxVipNumberUser = this.baseMapper.selectOne(queryWrapper);

        // 计算下一个编号
        if (maxVipNumberUser == null || maxVipNumberUser.getVipNumber() == null) {
            return VIP_NUMBER_START; // 首次生成，从10000开始
        } else {
            return maxVipNumberUser.getVipNumber() + 1; // 已有编号，+1递增
        }
    }
}




