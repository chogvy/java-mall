package com.example.demo.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class OrderDTO {
    private Long userId;
    private Long productId;
    private Integer quantity;
    private BigDecimal amount;
}