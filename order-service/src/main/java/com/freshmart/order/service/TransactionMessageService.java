package com.freshmart.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.freshmart.order.dto.OrderDTO;
import com.freshmart.order.entity.Inventory;
import com.freshmart.order.entity.Order;
import com.freshmart.order.entity.TransactionMessage;
import com.freshmart.order.mapper.InventoryMapper;
import com.freshmart.order.mapper.OrderMapper;
import com.freshmart.order.mapper.TransactionMessageMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionMessageService {
    private final OrderMapper orderMapper;
    private final InventoryMapper inventoryMapper;
    private final TransactionMessageMapper transactionMessageMapper;

    @Transactional(rollbackFor = Exception.class)
    public boolean processOrderCreation(com.freshmart.order.dto.TransactionMessageDTO messageDTO, OrderDTO orderDTO) {
        // 幂等性检查
        Long count = transactionMessageMapper.selectCount(
                new LambdaQueryWrapper<TransactionMessage>()
                        .eq(TransactionMessage::getTransactionId, messageDTO.getTransactionId()));
        if (count > 0) {
            log.info("事务消息已处理，跳过: {}", messageDTO.getTransactionId());
            return true;
        }

        // 查询库存
        Inventory inventory = inventoryMapper.selectOne(
                new LambdaQueryWrapper<Inventory>()
                        .eq(Inventory::getProductId, orderDTO.getProductId()));
        if (inventory == null || inventory.getStock() < orderDTO.getQuantity()) {
            log.warn("库存不足: productId={}, stock={}, need={}", orderDTO.getProductId(),
                    inventory != null ? inventory.getStock() : 0, orderDTO.getQuantity());
            return false;
        }

        // 乐观锁扣减库存
        int rows = inventoryMapper.deductStock(orderDTO.getProductId(), orderDTO.getQuantity(), inventory.getVersion());
        if (rows <= 0) {
            log.warn("库存扣减失败(乐观锁冲突): productId={}", orderDTO.getProductId());
            return false;
        }

        // 创建订单
        Order order = new Order();
        order.setOrderNo(messageDTO.getOrderNo());
        order.setUserId(orderDTO.getUserId());
        order.setProductId(orderDTO.getProductId());
        order.setProductName(orderDTO.getProductName());
        order.setQuantity(orderDTO.getQuantity());
        order.setAmount(orderDTO.getAmount());
        order.setStatus(0);
        orderMapper.insert(order);

        // 记录事务消息
        TransactionMessage tm = new TransactionMessage();
        tm.setTransactionId(messageDTO.getTransactionId());
        tm.setOrderNo(messageDTO.getOrderNo());
        tm.setBizType("ORDER_CREATION");
        tm.setStatus(1);
        tm.setRetryCount(0);
        transactionMessageMapper.insert(tm);

        log.info("下单成功: orderNo={}, productId={}, quantity={}", messageDTO.getOrderNo(),
                orderDTO.getProductId(), orderDTO.getQuantity());
        return true;
    }
}
