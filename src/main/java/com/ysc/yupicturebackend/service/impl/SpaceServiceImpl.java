package com.ysc.yupicturebackend.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ysc.yupicturebackend.constant.UserConstant;
import com.ysc.yupicturebackend.exception.BusinessException;
import com.ysc.yupicturebackend.exception.ErrorCode;
import com.ysc.yupicturebackend.exception.ThrowUtils;
import com.ysc.yupicturebackend.model.dto.space.SpaceAddRequest;
import com.ysc.yupicturebackend.model.dto.space.SpaceQueryRequest;
import com.ysc.yupicturebackend.model.entity.Space;
import com.ysc.yupicturebackend.model.entity.SpaceUser;
import com.ysc.yupicturebackend.model.entity.User;
import com.ysc.yupicturebackend.model.enums.SpaceLevelEnum;
import com.ysc.yupicturebackend.model.enums.SpaceRoleEnum;
import com.ysc.yupicturebackend.model.enums.SpaceTypeEnum;
import com.ysc.yupicturebackend.model.vo.SpaceVO;
import com.ysc.yupicturebackend.model.vo.UserVO;
import com.ysc.yupicturebackend.service.SpaceService;
import com.ysc.yupicturebackend.mapper.SpaceMapper;
import com.ysc.yupicturebackend.service.SpaceUserService;
import com.ysc.yupicturebackend.service.UserService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
* @author ZhuanZ
* @description 针对表【space(空间)】的数据库操作Service实现
* @createDate 2026-02-05 15:29:37
*/
@Service
public class SpaceServiceImpl extends ServiceImpl<SpaceMapper, Space>
    implements SpaceService{
    @Resource
    private UserService userService;
    @Resource
    private TransactionTemplate transactionTemplate;
    @Resource
    private SpaceUserService spaceUserService;
//    @Resource
//    @Lazy
//    private DynamicShardingManager dynamicShardingManager;

    @Override
    public long addSpace(SpaceAddRequest spaceAddRequest, User loginUser) {
        ThrowUtils.throwIf(spaceAddRequest==null,ErrorCode.PARAMS_ERROR);
        Space space = new Space();
        BeanUtils.copyProperties(spaceAddRequest, space);
        if(StrUtil.isBlank(space.getSpaceName())){
            space.setSpaceName("默认空间");
        }
        if(space.getSpaceLevel()==null){
            space.setSpaceLevel(SpaceLevelEnum.COMMON.getValue());
        }
        if(space.getSpaceType()==null){
            space.setSpaceType(SpaceTypeEnum.PRIVATE.getValue());
        }
        // 填充容量和大小
        this.fillSpaceBySpaceLevel(space);
        this.validSpace(space,true);
        // 校验权限
        Long userId = loginUser.getId();
        space.setUserId(userId);
        String userRole = loginUser.getUserRole();
        // 只有管理员能创建旗舰
        if(SpaceLevelEnum.FLAGSHIP.getValue()==space.getSpaceLevel()&&!userService.isAdmin(loginUser)){
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR,"无权限创建指定级别空间");
        }
        // vip才能创建专业版
        if (SpaceLevelEnum.PROFESSIONAL.getValue()==space.getSpaceLevel()&&!userRole.equals(UserConstant.VIP_ROLE)){
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR,"无权限创建指定级别空间");
        }
        // 同一用户只能创建一个私有空间以及一个团队空间
        String lock = String.valueOf(userId).intern();
        synchronized (lock) {
            // 事务提交了锁才释放
            Long newSpaceId = transactionTemplate.execute(status -> {
                // 判断是否已有空间
                boolean exists = this.lambdaQuery()
                        .eq(Space::getUserId, userId)
                        .eq(Space::getSpaceType,space.getSpaceType())
                        .exists();
                ThrowUtils.throwIf(exists, ErrorCode.OPERATION_ERROR, "每个用户每类空间只能创建一个");
                // 创建
                boolean result = this.save(space);
                ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "保存空间到数据库失败");
                // 如果是团队空间，关联新增团队成员记录
                if (SpaceTypeEnum.TEAM.getValue() == spaceAddRequest.getSpaceType()) {
                    SpaceUser spaceUser = new SpaceUser();
                    spaceUser.setSpaceId(space.getId());
                    spaceUser.setUserId(userId);
                    spaceUser.setSpaceRole(SpaceRoleEnum.ADMIN.getValue());
                    result = spaceUserService.save(spaceUser);
                    ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "创建团队成员记录失败");
                }
                // 创建分表（仅对团队空间生效）
                //dynamicShardingManager.createSpacePictureTable(space);
                // 返回新写入的数据 id
                return space.getId();

            });
            return Optional.ofNullable(newSpaceId).orElse(-1L);
        }
    }

    @Override
    public SpaceVO getSpaceVO(Space space, HttpServletRequest request) {
        // 对象转封装类
        SpaceVO spaceVO = SpaceVO.objToVo(space);
        // 关联查询用户信息
        Long userId = space.getUserId();
        if (userId != null && userId > 0) {
            User user = userService.getById(userId);
            UserVO userVO = userService.getUserVO(user);
            spaceVO.setUser(userVO);
        }
        return spaceVO;
    }

    /**
     * 分页获取空间封装
     */
    @Override
    public Page<SpaceVO> getSpaceVOPage(Page<Space> spacePage, HttpServletRequest request) {
        List<Space> spaceList = spacePage.getRecords();
        Page<SpaceVO> spaceVOPage = new Page<>(spacePage.getCurrent(), spacePage.getSize(), spacePage.getTotal());
        if (CollUtil.isEmpty(spaceList)) {
            return spaceVOPage;
        }
        // 对象列表 => 封装对象列表
        List<SpaceVO> spaceVOList = spaceList.stream()
                .map(SpaceVO::objToVo)
                .collect(Collectors.toList());
        // 1. 关联查询用户信息
        Set<Long> userIdSet = spaceList.stream().map(Space::getUserId).collect(Collectors.toSet());
        Map<Long, List<User>> userIdUserListMap = userService.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));
        // 2. 填充信息
        spaceVOList.forEach(spaceVO -> {
            Long userId = spaceVO.getUserId();
            User user = null;
            if (userIdUserListMap.containsKey(userId)) {
                user = userIdUserListMap.get(userId).get(0);
            }
            spaceVO.setUser(userService.getUserVO(user));
        });
        spaceVOPage.setRecords(spaceVOList);
        return spaceVOPage;
    }

    @Override
    public QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest) {
        QueryWrapper<Space> queryWrapper = new QueryWrapper<>();
        if (spaceQueryRequest == null) {
            return queryWrapper;
        }
        // 从对象中取值
        Long id = spaceQueryRequest.getId();
        Long userId = spaceQueryRequest.getUserId();
        String spaceName = spaceQueryRequest.getSpaceName();
        Integer spaceLevel = spaceQueryRequest.getSpaceLevel();
        Integer spaceType = spaceQueryRequest.getSpaceType();
        String sortField = spaceQueryRequest.getSortField();
        String sortOrder = spaceQueryRequest.getSortOrder();

        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotEmpty(userId), "userId", userId);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceType), "spaceType", spaceType);
        queryWrapper.like(StrUtil.isNotBlank(spaceName), "spaceName", spaceName);
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceLevel), "spaceLevel", spaceLevel);
        // 排序
        queryWrapper.orderBy(StrUtil.isNotEmpty(sortField), sortOrder.equals("ascend"), sortField);
        return queryWrapper;
    }

    @Override
    public void validSpace(Space space, boolean add) {
        ThrowUtils.throwIf(space==null, ErrorCode.PARAMS_ERROR);
        // 从对象中取值
        String spaceName = space.getSpaceName();
        Integer spaceLevel = space.getSpaceLevel();
        SpaceLevelEnum spaceLevelEnum = SpaceLevelEnum.getEnumByValue(spaceLevel);
        Integer spaceType = space.getSpaceType();
        SpaceTypeEnum spaceTypeEnum = SpaceTypeEnum.getEnumByValue(spaceType);
        // 要创建
        if (add){
            if (StrUtil.isEmpty(spaceName)){
                throw new BusinessException(ErrorCode.PARAMS_ERROR,"空间名称不能为空");
            }
            if (spaceLevel==null){
                throw new BusinessException(ErrorCode.PARAMS_ERROR,"空间级别不能为空");
            }
            if (spaceType==null){
                throw new BusinessException(ErrorCode.PARAMS_ERROR,"空间类别不能为空");
            }
        }
        // 修改数据时，如果要改空间级别
        if (spaceLevel!=null&&spaceLevelEnum==null){
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"空间级别不存在");
        }
        if(StrUtil.isNotBlank(spaceName)&&spaceName.length()>30){
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"空间名称过长");
        }
        if (spaceType!=null&&spaceTypeEnum==null){
            throw new BusinessException(ErrorCode.PARAMS_ERROR,"空间类别不存在");
        }
    }

    @Override
    public void fillSpaceBySpaceLevel(Space space){
        // 根据空间级别，自动填充限额
        SpaceLevelEnum spaceLevelEnum = SpaceLevelEnum.getEnumByValue(space.getSpaceLevel());
        if (spaceLevelEnum!=null){
            long maxSize = spaceLevelEnum.getMaxSize();
            if (space.getMaxSize()==null){
                space.setMaxSize(maxSize);
            }
            long maxCount = spaceLevelEnum.getMaxCount();
            if (space.getMaxCount()==null){
                space.setMaxCount(maxCount);
            }
        }
    }

    @Override
    public void checkSpaceAuth(User loginUser, Space space) {
        if (!space.getUserId().equals(loginUser.getId())&&!userService.isAdmin(loginUser)){
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
    }

    /**
     * 会员用户升级空间
     * @param loginUser
     */
    @Override
    public void upgradeSpace(User loginUser) {
        // 1. 基础参数校验
        ThrowUtils.throwIf(loginUser == null, ErrorCode.PARAMS_ERROR, "用户信息不能为空");
        Long userId = loginUser.getId();

        // 2. 校验用户身份：仅VIP会员以上可升级
        if (UserConstant.DEFAULT_ROLE.equals(loginUser.getUserRole())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "仅VIP会员可升级空间为专业版");
        }
        // ========== 步骤1：升级私有空间 ==========
        this.upgradeSingleSpace(userId, SpaceTypeEnum.PRIVATE);

        // ========== 步骤2：升级团队空间 ==========
        this.upgradeSingleSpace(userId, SpaceTypeEnum.TEAM);

    }

    /**
     * 升级单个类型的空间（私有/团队）为专业版
     * @param userId 用户ID
     * @param spaceTypeEnum 空间类型（0-私有，1-团队）
     */
    private void upgradeSingleSpace(Long userId, SpaceTypeEnum spaceTypeEnum) {
        // 1. 查询用户该类型的空间是否存在
        Space space = this.lambdaQuery()
                .eq(Space::getUserId, userId)
                .eq(Space::getSpaceType, spaceTypeEnum.getValue())
                .one();

        // 2. 空间不存在则跳过（无需创建，仅升级已有空间）
        if (space == null) {
            return;
        }

        // 3. 校验当前空间级别：已为专业版/旗舰版则无需升级
        Integer currentLevel = space.getSpaceLevel();
        if (currentLevel >= SpaceLevelEnum.PROFESSIONAL.getValue()) {
            return;
        }

        // 4. 构建升级条件：仅更新当前用户的该类型空间
        LambdaUpdateWrapper<Space> updateWrapper = new LambdaUpdateWrapper<Space>()
                .eq(Space::getId, space.getId())
                .eq(Space::getUserId, userId); // 双重校验，防止越权

        // 5. 设置新级别 + 自动填充专业版的容量/数量限额
        Space updateSpace = new Space();
        updateSpace.setSpaceLevel(SpaceLevelEnum.PROFESSIONAL.getValue());
        this.fillSpaceBySpaceLevel(updateSpace); // 复用已有方法填充maxSize/maxCount

        // 6. 执行更新
        boolean updateResult = this.update(updateSpace, updateWrapper);
        ThrowUtils.throwIf(!updateResult, ErrorCode.OPERATION_ERROR,"升级空间失败");

    }

}




