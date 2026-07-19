package com.freshmart.product.service;

import com.freshmart.product.entity.Product;
import com.freshmart.product.mapper.ProductMapper;
import com.freshmart.product.service.impl.ProductServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@DisplayName("商品服务集成测试")
class ProductServiceImplTest {

    @Autowired
    private ProductServiceImpl productService;  // 注入真实实现

    @Autowired
    private ProductMapper productMapper;  // 注入真实 Mapper

    private Product product;

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setName("新鲜有机蔬菜");
        product.setPrice(new BigDecimal("19.90"));
        product.setStock(100);
        product.setCategory("蔬菜");
        // 注意：这里不设置 ID，让数据库自动生成
    }

    @Test
    @DisplayName("save — 新增商品成功")
    void save_shouldInsertProduct() {
        // 保存前检查 ID 为 null
        assertNull(product.getId());

        boolean result = productService.save(product);

        // 验证保存成功
        assertTrue(result);
        assertNotNull(product.getId());  // ID 应该被自动生成

        // 从数据库查询验证是否真的插入成功
        Product saved = productMapper.selectById(product.getId());
        assertNotNull(saved);
        assertEquals("新鲜有机蔬菜", saved.getName());
        assertEquals(new BigDecimal("19.90"), saved.getPrice());
        assertEquals(100, saved.getStock());
        assertEquals("蔬菜", saved.getCategory());
    }

    @Test
    @DisplayName("save — 新增商品失败返回 false（名称为空）")
    void save_shouldReturnFalseWhenInsertFails() {
        product.setName(null);  // 假设数据库有 NOT NULL 约束

        // 如果数据库约束会抛异常，则捕获异常并处理
        // 但很多 MyBatis-Plus 实现会直接抛异常而不是返回 false
        // 根据实际情况调整
        boolean result = productService.save(product);
        assertFalse(result);
    }

    @Test
    @DisplayName("getById — 根据 ID 查询商品")
    void getById_shouldReturnProduct() {
        // 先插入一条数据
        productService.save(product);
        Long id = product.getId();

        // 查询
        Product result = productService.getById(id);

        // 验证
        assertNotNull(result);
        assertEquals("新鲜有机蔬菜", result.getName());
        assertEquals(new BigDecimal("19.90"), result.getPrice());
    }

    @Test
    @DisplayName("getById — 商品不存在返回 null")
    void getById_shouldReturnNull() {
        Long nonExistentId = 999999L;

        // 先确认这个 ID 确实不存在
        Product existing = productMapper.selectById(nonExistentId);
        assertNull(existing);

        Product result = productService.getById(nonExistentId);
        assertNull(result);
    }

    @Test
    @DisplayName("updateById — 更新商品成功")
    void updateById_shouldUpdateProduct() {
        // 先插入数据
        productService.save(product);
        Long id = product.getId();

        // 更新数据
        product.setPrice(new BigDecimal("25.00"));
        product.setName("有机蔬菜升级版");
        boolean result = productService.updateById(product);

        // 验证更新成功
        assertTrue(result);

        // 从数据库查询验证
        Product updated = productMapper.selectById(id);
        assertNotNull(updated);
        assertEquals("有机蔬菜升级版", updated.getName());
        assertEquals(new BigDecimal("25.00"), updated.getPrice());
    }

    @Test
    @DisplayName("updateById — 更新不存在的商品返回 false")
    void updateById_shouldReturnFalseWhenNotExists() {
        product.setId(999999L);  // 不存在的 ID

        boolean result = productService.updateById(product);
        assertFalse(result);
    }

    @Test
    @DisplayName("removeById — 删除商品成功")
    void removeById_shouldDeleteProduct() {
        // 先插入数据
        productService.save(product);
        Long id = product.getId();

        // 删除
        boolean result = productService.removeById(id);

        // 验证删除成功
        assertTrue(result);

        // 从数据库查询验证确实被删除了
        Product deleted = productMapper.selectById(id);
        assertNull(deleted);
    }

    @Test
    @DisplayName("removeById — 删除不存在的商品返回 false")
    void removeById_shouldReturnFalseWhenNotExists() {
        Long nonExistentId = 999999L;

        // 确认不存在
        Product existing = productMapper.selectById(nonExistentId);
        assertNull(existing);

        boolean result = productService.removeById(nonExistentId);
        assertFalse(result);
    }

    @Test
    @DisplayName("完整 CRUD 流程测试")
    void testFullCrudCycle() {
        // 1. 创建
        productService.save(product);
        Long id = product.getId();
        assertNotNull(id);

        // 2. 查询
        Product found = productService.getById(id);
        assertNotNull(found);
        assertEquals("新鲜有机蔬菜", found.getName());

        // 3. 更新
        found.setName("更新后的蔬菜");
        found.setPrice(new BigDecimal("29.90"));
        boolean updated = productService.updateById(found);
        assertTrue(updated);

        // 验证更新
        Product updatedProduct = productService.getById(id);
        assertEquals("更新后的蔬菜", updatedProduct.getName());
        assertEquals(new BigDecimal("29.90"), updatedProduct.getPrice());

        // 4. 删除
        boolean deleted = productService.removeById(id);
        assertTrue(deleted);

        // 验证删除
        Product deletedProduct = productService.getById(id);
        assertNull(deletedProduct);
    }
}