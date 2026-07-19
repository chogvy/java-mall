package com.freshmart.product.service;

import com.alibaba.fastjson.JSON;
import com.freshmart.product.entity.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("商品缓存查询服务单元测试")
class ProductQueryServiceTest {

    @Mock
    private ProductService productService;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private ProductQueryService productQueryService;

    private Product product;
    private String cacheKey;
    private String cacheJson;

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setId(1L);
        product.setName("新鲜有机蔬菜");
        product.setPrice(new BigDecimal("19.90"));
        product.setStock(100);
        product.setCategory("蔬菜");

        cacheKey = "product:1";
        cacheJson = JSON.toJSONString(product);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    @DisplayName("缓存命中 — 直接从 Redis 返回商品数据")
    void getProduct_cacheHit_shouldReturnFromCache() {
        when(valueOperations.get(cacheKey)).thenReturn(cacheJson);

        Product result = productQueryService.getProduct(1L);

        assertNotNull(result);
        assertEquals("新鲜有机蔬菜", result.getName());
        assertEquals(new BigDecimal("19.90"), result.getPrice());

        // 缓存命中时不应查询数据库
        verify(productService, never()).getById(anyLong());
        verify(valueOperations, never()).set(anyString(), anyString(), anyLong(), any(TimeUnit.class));
    }

    @Test
    @DisplayName("缓存未命中 — 从数据库查询并回填缓存")
    void getProduct_cacheMiss_shouldQueryDBAndFillCache() {
        when(valueOperations.get(cacheKey)).thenReturn(null);
        when(productService.getById(1L)).thenReturn(product);

        Product result = productQueryService.getProduct(1L);

        assertNotNull(result);
        assertEquals("新鲜有机蔬菜", result.getName());

        verify(productService, times(1)).getById(1L);
        verify(valueOperations, times(1))
                .set(eq(cacheKey), eq(cacheJson), eq(1800L), eq(TimeUnit.SECONDS));
    }

    @Test
    @DisplayName("数据库无数据 — 返回 null 且不回填缓存")
    void getProduct_notInDB_shouldReturnNull() {
        when(valueOperations.get(cacheKey)).thenReturn(null);
        when(productService.getById(999L)).thenReturn(null);

        Product result = productQueryService.getProduct(999L);

        assertNull(result);
        verify(productService, times(1)).getById(999L);
        verify(valueOperations, never()).set(anyString(), anyString(), anyLong(), any(TimeUnit.class));
    }

    @Test
    @DisplayName("多次查询 — 第二次应从缓存命中")
    void getProduct_multipleQueries_secondShouldHitCache() {
        // 第一次：cache miss
        when(valueOperations.get(cacheKey)).thenReturn(null);
        when(productService.getById(1L)).thenReturn(product);

        Product result1 = productQueryService.getProduct(1L);
        assertNotNull(result1);

        // 第二次：cache hit
        when(valueOperations.get(cacheKey)).thenReturn(cacheJson);
        Product result2 = productQueryService.getProduct(1L);
        assertNotNull(result2);

        // 总共只查了 1 次数据库
        verify(productService, times(1)).getById(anyLong());
        verify(valueOperations, times(2)).get(cacheKey);
    }
}
