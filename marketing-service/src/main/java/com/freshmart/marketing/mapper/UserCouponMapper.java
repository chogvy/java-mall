package com.freshmart.marketing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.freshmart.marketing.entity.UserCoupon;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserCouponMapper extends BaseMapper<UserCoupon> {

    /** 分页查询用户优惠券（用于批量预热到 Redis） */
    @Select("SELECT user_id, coupon_id FROM user_coupon WHERE status = 0 LIMIT #{offset}, #{limit}")
    List<UserCoupon> selectByPage(@Param("offset") long offset, @Param("limit") int limit);

    /** 统计未使用的用户优惠券总数 */
    @Select("SELECT COUNT(*) FROM user_coupon WHERE status = 0")
    long countUnused();
}
