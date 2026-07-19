package com.freshmart.marketing.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("coupon")
public class Coupon {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 优惠券名称 */
    private String name;

    /** 类型: FULL_REDUCE=满减, DISCOUNT=折扣 */
    private String type;

    /** 满减金额/折扣值（如满100减20，存20；8折存0.8） */
    private BigDecimal value;

    /** 最低消费金额（满减门槛） */
    private BigDecimal minAmount;

    /** 发行总量 */
    private Integer totalCount;

    /** 剩余数量 */
    private Integer remainingCount;

    /** 每人限领数量 */
    private Integer perUserLimit;

    /** 生效时间 */
    private LocalDateTime startTime;

    /** 失效时间 */
    private LocalDateTime endTime;

    /** 状态: 1=启用 0=禁用 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
