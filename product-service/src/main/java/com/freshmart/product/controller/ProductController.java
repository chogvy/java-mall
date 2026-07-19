package com.freshmart.product.controller;

import com.freshmart.product.entity.Product;
import com.freshmart.product.service.ProductQueryService;
import com.freshmart.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final ProductQueryService productQueryService;

    /** 新增商品 → Canal 监听 binlog → Kafka → 消费者刷新缓存 */
    @PostMapping
    public String addProduct(@RequestBody Product product) {
        productService.save(product);
        return "商品上架成功 id=" + product.getId();
    }

    /** 更新商品 → Canal 监听 binlog → 删除缓存 */
    @PutMapping
    public String updateProduct(@RequestBody Product product) {
        productService.updateById(product);
        return "商品更新成功";
    }

    /** 删除商品 → Canal 监听 binlog → 删除缓存 */
    @DeleteMapping("/{id}")
    public String deleteProduct(@PathVariable Long id) {
        productService.removeById(id);
        return "商品下架成功";
    }

    /** 查询商品（Read-through 缓存） */
    @GetMapping("/{id}")
    public Product getProduct(@PathVariable Long id) {
        return productQueryService.getProduct(id);
    }
}
