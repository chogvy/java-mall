package com.freshmart.product.controller;

import com.freshmart.common.Result;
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

    @PostMapping
    public Result<Void> addProduct(@RequestBody Product product) {
        productService.save(product);
        return Result.ok("商品上架成功 id=" + product.getId(), null);
    }

    @PutMapping
    public Result<Void> updateProduct(@RequestBody Product product) {
        productService.updateById(product);
        return Result.ok("商品更新成功", null);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteProduct(@PathVariable Long id) {
        productService.removeById(id);
        return Result.ok("商品下架成功", null);
    }

    @GetMapping("/{id}")
    public Result<Product> getProduct(@PathVariable Long id) {
        Product product = productQueryService.getProduct(id);
        return product != null ? Result.ok(product) : Result.notFound("商品不存在");
    }
}
