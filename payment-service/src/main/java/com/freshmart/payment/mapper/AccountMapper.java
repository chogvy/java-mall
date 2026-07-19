package com.freshmart.payment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.freshmart.payment.entity.Account;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

@Mapper
public interface AccountMapper extends BaseMapper<Account> {

    /**
     * 扣款 — CAS 乐观锁更新，WHERE version = #{version}
     * 返回受影响行数，0 表示版本冲突需要重试
     */
    @Update("UPDATE account SET balance = balance - #{amount}, version = version + 1 " +
            "WHERE account_no = #{accountNo} AND balance >= #{amount} AND version = #{version}")
    int deduct(@Param("accountNo") String accountNo,
               @Param("amount") BigDecimal amount,
               @Param("version") Integer version);

    /**
     * 收款 — 同样用乐观锁防止并发问题
     */
    @Update("UPDATE account SET balance = balance + #{amount}, version = version + 1 " +
            "WHERE account_no = #{accountNo} AND version = #{version}")
    int deposit(@Param("accountNo") String accountNo,
                @Param("amount") BigDecimal amount,
                @Param("version") Integer version);
}
