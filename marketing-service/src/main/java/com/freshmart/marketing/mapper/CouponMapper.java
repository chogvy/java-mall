package com.freshmart.marketing.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.freshmart.marketing.entity.Coupon;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface CouponMapper extends BaseMapper<Coupon> {

    /** 分片禁用过期优惠券模板 */
    @Update("UPDATE coupon SET status = 0 WHERE end_time < NOW() AND status = 1 "
            + "AND id % #{shardTotal} = #{shardIndex}")
    int disableExpired(@Param("shardIndex") int shardIndex, @Param("shardTotal") int shardTotal);
}
