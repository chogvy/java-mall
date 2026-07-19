package com.example.demo.service;

import com.example.demo.dto.OrderDTO;
import com.example.demo.dto.TransactionMessageDTO;
import com.example.demo.entity.Inventory;
import com.example.demo.entity.Order;
import com.example.demo.entity.TransactionMessage;
import com.example.demo.mapper.OrderMapper;
import com.example.demo.mapper.TransactionMessageMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionMessageService {

    private final OrderMapper orderMapper;
    private final TransactionMessageMapper transactionMessageMapper;
    private final InventoryService inventoryService;

    /**
     * 核心本地事务：扣减库存 + 创建订单 + 记录事务消息，三者在同一数据库事务中。
     * 任一环节失败则整体回滚，保证数据一致性。
     *
     * @return true 事务提交成功，false 需要回滚
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean processOrderCreation(TransactionMessageDTO messageDTO, OrderDTO orderDTO) {
        String transactionId = messageDTO.getTransactionId();
        String orderNo = messageDTO.getOrderNo();

        // 1. 幂等性检查：同一 transactionId 只能处理一次
        TransactionMessage existing = transactionMessageMapper.selectByTransactionId(transactionId);
        if (existing != null) {
            log.info("事务消息已处理，跳过，transactionId：{}", transactionId);
            return true;
        }

        // 2. 查询商品信息（用于订单冗余存储）
        Inventory inventory = inventoryService.getByProductId(orderDTO.getProductId());
        if (inventory == null) {
            log.error("商品不存在，productId：{}", orderDTO.getProductId());
            return false;
        }

        // 3. 扣减库存（乐观锁防超卖）
        boolean deducted = inventoryService.deductStock(orderDTO.getProductId(), orderDTO.getQuantity());
        if (!deducted) {
            log.error("库存扣减失败，productId：{}，quantity：{}", orderDTO.getProductId(), orderDTO.getQuantity());
            return false;
        }

        // 4. 创建订单
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setUserId(orderDTO.getUserId());
        order.setProductId(orderDTO.getProductId());
        order.setProductName(inventory.getProductName());
        order.setQuantity(orderDTO.getQuantity());
        order.setAmount(orderDTO.getAmount());
        order.setStatus(0);
        order.setCreateTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());

        int rows = orderMapper.insert(order);
        if (rows <= 0) {
            log.error("订单创建失败，orderNo：{}", orderNo);
            throw new RuntimeException("订单创建失败");
        }
        log.info("订单创建成功，orderNo：{}，productId：{}，amount：{}", orderNo, orderDTO.getProductId(), orderDTO.getAmount());

        // 5. 记录事务消息（标记为已提交）
        TransactionMessage tm = new TransactionMessage();
        tm.setTransactionId(transactionId);
        tm.setOrderNo(orderNo);
        tm.setStatus(1);
        tm.setRetryCount(0);
        tm.setCreateTime(LocalDateTime.now());
        tm.setUpdateTime(LocalDateTime.now());

        rows = transactionMessageMapper.insert(tm);
        if (rows <= 0) {
            throw new RuntimeException("事务消息记录失败");
        }

        log.info("本地事务执行成功，transactionId：{}，orderNo：{}", transactionId, orderNo);
        return true;
    }

    public TransactionMessage getByTransactionId(String transactionId) {
        return transactionMessageMapper.selectByTransactionId(transactionId);
    }

    public void incrementRetryCount(String transactionId) {
        transactionMessageMapper.incrementRetryCount(transactionId);
    }

    public void markForManualReview(String transactionId) {
        transactionMessageMapper.markForManualReview(transactionId);
    }

    public void updateStatus(String transactionId, Integer status) {
        transactionMessageMapper.updateStatus(transactionId, status);
    }
}