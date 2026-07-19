package com.freshmart.portal.controller;

import com.freshmart.portal.feign.OrderFeignClient;
import com.freshmart.portal.feign.PaymentFeignClient;
import com.freshmart.portal.feign.ProductFeignClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.*;

@Slf4j
@Controller
@RequiredArgsConstructor
public class PortalController {

    private final ProductFeignClient productFeignClient;
    private final OrderFeignClient orderFeignClient;
    private final PaymentFeignClient paymentFeignClient;

    /** 首页 — 商品列表 */
    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("title", "FreshMart 生鲜电商");

        // 模拟商品列表（product-service 不可用时展示本地数据）
        List<Map<String, Object>> products = getFallbackProducts();
        model.addAttribute("products", products);
        return "product-list";
    }

    /** 商品详情 */
    @GetMapping("/product/{id}")
    public String productDetail(@PathVariable Long id, Model model) {
        model.addAttribute("title", "商品详情");
        try {
            Map<String, Object> product = productFeignClient.getProduct(id);
            model.addAttribute("product", product);
        } catch (Exception e) {
            log.warn("获取商品详情失败, id={}, 使用本地数据", id);
            Map<String, Object> fallback = new HashMap<>();
            fallback.put("id", id);
            fallback.put("name", "新鲜有机蔬菜");
            fallback.put("price", 19.90);
            fallback.put("stock", 100);
            fallback.put("category", "蔬菜");
            model.addAttribute("product", fallback);
        }
        return "product-detail";
    }

    /** 下单页面 */
    @GetMapping("/order/confirm")
    public String orderConfirm(@RequestParam Long productId,
                               @RequestParam(defaultValue = "1") int quantity,
                               Model model) {
        model.addAttribute("title", "确认订单");
        try {
            Map<String, Object> product = productFeignClient.getProduct(productId);
            model.addAttribute("product", product);
        } catch (Exception e) {
            Map<String, Object> fallback = new HashMap<>();
            fallback.put("id", productId);
            fallback.put("name", "新鲜有机蔬菜");
            fallback.put("price", 19.90);
            model.addAttribute("product", fallback);
        }
        model.addAttribute("quantity", quantity);
        return "order-confirm";
    }

    /** 提交下单 */
    @PostMapping("/order/create")
    public String createOrder(@RequestParam Long productId,
                              @RequestParam String productName,
                              @RequestParam int quantity,
                              @RequestParam BigDecimal amount,
                              RedirectAttributes redirectAttrs) {
        Map<String, Object> orderDTO = new HashMap<>();
        orderDTO.put("userId", 1001L);
        orderDTO.put("productId", productId);
        orderDTO.put("productName", productName);
        orderDTO.put("quantity", quantity);
        orderDTO.put("amount", amount);

        try {
            Map<String, Object> result = orderFeignClient.createOrder(orderDTO);
            log.info("下单结果: {}", result);
            if (result != null && Integer.valueOf(200).equals(result.get("code"))) {
                Map<String, Object> data = (Map<String, Object>) result.get("data");
                redirectAttrs.addFlashAttribute("order", data);
                redirectAttrs.addFlashAttribute("success", true);
                return "redirect:/order/success";
            }
        } catch (Exception e) {
            log.error("下单失败", e);
        }
        redirectAttrs.addFlashAttribute("error", "下单失败，请重试");
        return "redirect:/";
    }

    /** 下单成功页 */
    @GetMapping("/order/success")
    public String orderSuccess(Model model) {
        model.addAttribute("title", "下单成功");
        return "order-success";
    }

    /** 支付页面 */
    @GetMapping("/pay")
    public String pay(@RequestParam Long orderId,
                      @RequestParam BigDecimal amount,
                      Model model) {
        model.addAttribute("title", "支付");
        model.addAttribute("orderId", orderId);
        model.addAttribute("amount", amount);
        return "pay";
    }

    /** 提交支付 */
    @PostMapping("/pay")
    public String doPay(@RequestParam Long orderId,
                        @RequestParam BigDecimal amount,
                        RedirectAttributes redirectAttrs) {
        try {
            Map<String, Object> result = paymentFeignClient.pay(orderId, amount);
            redirectAttrs.addFlashAttribute("payResult", result);
        } catch (Exception e) {
            log.error("支付失败", e);
            redirectAttrs.addFlashAttribute("payError", "支付服务暂时不可用");
        }
        return "redirect:/pay/result";
    }

    /** 支付结果页 */
    @GetMapping("/pay/result")
    public String payResult(Model model) {
        model.addAttribute("title", "支付结果");
        return "pay-result";
    }

    /** 购物车 */
    @GetMapping("/cart")
    public String cart(Model model) {
        model.addAttribute("title", "购物车");
        return "cart";
    }

    /** 本地兜底商品数据 */
    private List<Map<String, Object>> getFallbackProducts() {
        List<Map<String, Object>> products = new ArrayList<>();

        addProduct(products, 1L, "新鲜有机蔬菜", 19.90, 100, "蔬菜",
                "https://img.alicdn.com/imgextra/i2/O1CN01xyz_1.jpg");
        addProduct(products, 2L, "红富士苹果", 29.90, 80, "水果",
                "https://img.alicdn.com/imgextra/i3/O1CN01xyz_2.jpg");
        addProduct(products, 3L, "进口牛油果", 39.90, 50, "水果",
                "https://img.alicdn.com/imgextra/i4/O1CN01xyz_3.jpg");
        addProduct(products, 4L, "澳洲肥牛卷", 59.90, 30, "肉类",
                "https://img.alicdn.com/imgextra/i1/O1CN01xyz_4.jpg");
        addProduct(products, 5L, "鲜活大闸蟹", 89.90, 20, "海鲜",
                "https://img.alicdn.com/imgextra/i2/O1CN01xyz_5.jpg");
        addProduct(products, 6L, "有机纯牛奶", 49.90, 0, "乳品",
                "https://img.alicdn.com/imgextra/i3/O1CN01xyz_6.jpg");
        return products;
    }

    private void addProduct(List<Map<String, Object>> list, Long id, String name,
                            double price, int stock, String category, String imageUrl) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("id", id);
        p.put("name", name);
        p.put("price", price);
        p.put("stock", stock);
        p.put("category", category);
        p.put("imageUrl", imageUrl);
        list.add(p);
    }
}
