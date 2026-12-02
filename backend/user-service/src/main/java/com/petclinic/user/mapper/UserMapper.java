package com.petclinic.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.user.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户 Mapper。继承 BaseMapper 获得通用 CRUD，租户条件由拦截器自动追加。
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}
