package com.example.demo.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.demo.entity.TransactionMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface TransactionMessageMapper extends BaseMapper<TransactionMessage> {

    /**
     * 根据事务ID查询事务消息
     * @param transactionId 事务ID
     * @return 事务消息实体
     */
    TransactionMessage selectByTransactionId(@Param("transactionId") String transactionId);

    /**
     * 根据订单号查询事务消息
     * @param orderNo 订单号
     * @return 事务消息实体
     */
    TransactionMessage selectByOrderNo(@Param("orderNo") String orderNo);

    /**
     * 插入事务消息
     * @param transactionMessage 事务消息实体
     * @return 影响行数
     */
    int insert(TransactionMessage transactionMessage);

    /**
     * 更新事务状态
     * @param transactionId 事务ID
     * @param status 状态：0-处理中，1-已提交，2-已回滚
     * @return 影响行数
     */
    int updateStatus(@Param("transactionId") String transactionId, @Param("status") Integer status);

    /**
     * 增加重试次数
     * @param transactionId 事务ID
     * @return 影响行数
     */
    int incrementRetryCount(@Param("transactionId") String transactionId);

    /**
     * 标记为需要人工审核
     * @param transactionId 事务ID
     * @return 影响行数
     */
    int markForManualReview(@Param("transactionId") String transactionId);
}