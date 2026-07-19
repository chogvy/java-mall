package com.freshmart.marketing.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_coupon")
public class UserCoupon {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户ID */
    private Long userId;

    /** 优惠券ID */
    private Long couponId;

    /** 优惠券名称（冗余，方便查询） */
    private String couponName;

    /** 状态: 0=未使用 1=已使用 2=已过期 */
    private Integer status;

    /** 领取时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime obtainTime;

    /** 使用时间 */
    private LocalDateTime useTime;
}
