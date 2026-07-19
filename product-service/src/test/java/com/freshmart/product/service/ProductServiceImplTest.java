package com.freshmart.product.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.freshmart.product.entity.Product;
import com.freshmart.product.mapper.ProductMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("商品服务实现单元测试")
class ProductServiceImplTest {

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private com.freshmart.product.service.impl.ProductServiceImpl productService;

    private Product product;

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setId(1L);
        product.setName("新鲜有机蔬菜");
        product.setPrice(new BigDecimal("19.90"));
        product.setStock(100);
        product.setCategory("蔬菜");
    }

    @Test
    @DisplayName("save — 新增商品成功")
    void save_shouldInsertProduct() {
        when(productMapper.insert(any(Product.class))).thenReturn(1);

        boolean result = productService.save(product);

        assertTrue(result);
        verify(productMapper, times(1)).insert(any(Product.class));
    }

    @Test
    @DisplayName("save — 新增商品失败返回 false")
    void save_shouldReturnFalseWhenInsertFails() {
        when(productMapper.insert(any(Product.class))).thenReturn(0);

        boolean result = productService.save(product);

        assertFalse(result);
    }

    @Test
    @DisplayName("getById — 根据 ID 查询商品")
    void getById_shouldReturnProduct() {
        when(productMapper.selectById(1L)).thenReturn(product);

        Product result = productService.getById(1L);

        assertNotNull(result);
        assertEquals("新鲜有机蔬菜", result.getName());
        verify(productMapper, times(1)).selectById(1L);
    }

    @Test
    @DisplayName("getById — 商品不存在返回 null")
    void getById_shouldReturnNull() {
        when(productMapper.selectById(999L)).thenReturn(null);

        Product result = productService.getById(999L);

        assertNull(result);
    }

    @Test
    @DisplayName("updateById — 更新商品成功")
    void updateById_shouldUpdateProduct() {
        when(productMapper.updateById(any(Product.class))).thenReturn(1);

        product.setPrice(new BigDecimal("25.00"));
        boolean result = productService.updateById(product);

        assertTrue(result);
        verify(productMapper, times(1)).updateById(any(Product.class));
    }

    @Test
    @DisplayName("removeById — 删除商品成功")
    void removeById_shouldDeleteProduct() {
        when(productMapper.deleteById(1L)).thenReturn(1);

        boolean result = productService.removeById(1L);

        assertTrue(result);
        verify(productMapper, times(1)).deleteById(1L);
    }
}
