package com.ysc.yupicturebackend.common;

import lombok.Data;

@Data
public class PageRequest {
    /**
     * 当前页号
     */
    private int current=1;

    private int pageSize=10;

    /**
     * 排序字段
     */
    private String sortField;

    private String sortOrder="descend";
}
