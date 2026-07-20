package com.freshmart.marketing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.freshmart.marketing.entity.UserCoupon;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface UserCouponMapper extends BaseMapper<UserCoupon> {

    /** 分页查询用户优惠券（用于批量预热到 Redis） */
    @Select("SELECT user_id, coupon_id FROM user_coupon WHERE status = 0 LIMIT #{offset}, #{limit}")
    List<UserCoupon> selectByPage(@Param("offset") long offset, @Param("limit") int limit);

    /** 统计未使用的用户优惠券总数 */
    @Select("SELECT COUNT(*) FROM user_coupon WHERE status = 0")
    long countUnused();

    /** 分片标记过期用户优惠券（关联 coupon 表的 end_time 或 status） */
    @Update("UPDATE user_coupon uc "
            + "INNER JOIN coupon c ON uc.coupon_id = c.id "
            + "SET uc.status = 2 "
            + "WHERE uc.status = 0 "
            + "AND (c.end_time < NOW() OR c.status = 0) "
            + "AND uc.id % #{shardTotal} = #{shardIndex}")
    int markExpired(@Param("shardIndex") int shardIndex, @Param("shardTotal") int shardTotal);
}
