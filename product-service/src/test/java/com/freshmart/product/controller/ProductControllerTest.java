package com.freshmart.product.controller;

import com.alibaba.fastjson.JSON;
import com.freshmart.product.entity.Product;
import com.freshmart.product.service.ProductQueryService;
import com.freshmart.product.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
@DisplayName("商品控制器单元测试")
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService productService;

    @MockBean
    private ProductQueryService productQueryService;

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
    @DisplayName("POST /api/products — 新增商品成功")
    void addProduct_shouldReturnSuccess() throws Exception {
        when(productService.save(any(Product.class))).thenReturn(true);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.toJSONString(product)))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("商品上架成功")));

        verify(productService, times(1)).save(any(Product.class));
    }

    @Test
    @DisplayName("PUT /api/products — 更新商品成功")
    void updateProduct_shouldReturnSuccess() throws Exception {
        when(productService.updateById(any(Product.class))).thenReturn(true);

        mockMvc.perform(put("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.toJSONString(product)))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("商品更新成功")));

        verify(productService, times(1)).updateById(any(Product.class));
    }

    @Test
    @DisplayName("DELETE /api/products/{id} — 删除商品成功")
    void deleteProduct_shouldReturnSuccess() throws Exception {
        when(productService.removeById(1L)).thenReturn(true);

        mockMvc.perform(delete("/api/products/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("商品下架成功")));

        verify(productService, times(1)).removeById(1L);
    }

    @Test
    @DisplayName("GET /api/products/{id} — 查询商品成功")
    void getProduct_shouldReturnProduct() throws Exception {
        when(productQueryService.getProduct(1L)).thenReturn(product);

        mockMvc.perform(get("/api/products/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("新鲜有机蔬菜"))
                .andExpect(jsonPath("$.price").value(19.90));

        verify(productQueryService, times(1)).getProduct(1L);
    }

    @Test
    @DisplayName("GET /api/products/{id} — 查询不存在的商品返回 null")
    void getProduct_notFound_shouldReturnEmptyBody() throws Exception {
        when(productQueryService.getProduct(999L)).thenReturn(null);

        mockMvc.perform(get("/api/products/{id}", 999L))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        verify(productQueryService, times(1)).getProduct(999L);
    }
}
