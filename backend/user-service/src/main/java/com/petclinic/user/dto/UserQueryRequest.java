package com.petclinic.user.dto;

import lombok.Data;

/**
 * 用户分页查询请求。关键字按登录名/姓名模糊匹配。
 */
@Data
public class UserQueryRequest {

    /** 当前页，从 1 开始 */
    private long pageNum = 1;

    /** 每页条数 */
    private long pageSize = 10;

    /** 关键字：登录名或姓名模糊匹配 */
    private String keyword;

    /** 角色过滤，可为空 */
    private String role;
}
