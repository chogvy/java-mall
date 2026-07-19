package com.freshmart.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.freshmart.order.entity.Inventory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface InventoryMapper extends BaseMapper<Inventory> {

    @Update("UPDATE inventory SET stock = stock - #{quantity}, version = version + 1 WHERE product_id = #{productId} AND stock >= #{quantity} AND version = #{version}")
    int deductStock(@Param("productId") Long productId, @Param("quantity") Integer quantity, @Param("version") Integer version);
}
