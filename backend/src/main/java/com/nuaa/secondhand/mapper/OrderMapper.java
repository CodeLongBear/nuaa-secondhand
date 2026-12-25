package com.nuaa.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.nuaa.secondhand.entity.Order;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface OrderMapper extends BaseMapper<Order> {
    @Update("UPDATE tb_order SET status = #{next}, update_time = CURRENT_TIMESTAMP " +
            "WHERE id = #{id} AND status = #{previous}")
    int transition(@Param("id") Long id, @Param("previous") int previous, @Param("next") int next);
}
