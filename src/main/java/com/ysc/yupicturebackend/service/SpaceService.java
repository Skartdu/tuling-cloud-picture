package com.ysc.yupicturebackend.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ysc.yupicturebackend.model.dto.space.SpaceAddRequest;
import com.ysc.yupicturebackend.model.dto.space.SpaceQueryRequest;
import com.ysc.yupicturebackend.model.entity.Space;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ysc.yupicturebackend.model.entity.User;
import com.ysc.yupicturebackend.model.vo.SpaceVO;

import javax.servlet.http.HttpServletRequest;

/**
* @author ZhuanZ
* @description 针对表【space(空间)】的数据库操作Service
* @createDate 2026-02-05 15:29:37
*/
public interface SpaceService extends IService<Space> {
    long addSpace(SpaceAddRequest spaceAddRequest, User loginUser);

    SpaceVO getSpaceVO(Space space, HttpServletRequest request);

    Page<SpaceVO> getSpaceVOPage(Page<Space> spacePage, HttpServletRequest request);

    QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest);

    void validSpace(Space space, boolean add);

    void fillSpaceBySpaceLevel(Space space);

    void checkSpaceAuth(User loginUser, Space space);

    void upgradeSpace(User loginUser);
}
