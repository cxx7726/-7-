package com.example.demo.mapper;

import com.example.demo.entity.UserInfo;
import com.example.demo.vo.UserDetailVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper // 必须有这个注解，代表这是一个MyBatis Mapper
public interface UserInfoMapper extends BaseMapper<UserInfo> {

    @Select("SELECT u.id AS userId, u.username, i.real_name AS realName, i.phone, i.address " +
            "FROM sys_user u LEFT JOIN user_info i ON u.id = i.user_id " +
            "WHERE u.id = #{userId}")
    UserDetailVO getUserDetail(Long userId);
}