package com.gx.tour.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.gx.tour.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
