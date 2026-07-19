package com.example.hello.controller;

import com.example.hello.model.User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Arrays;
import java.util.List;


/**
 * http://localhost:8080/hello - 基础示例
 *
 * http://localhost:8080/user - 对象展示
 *
 * http://localhost:8080/users - 列表遍历 + 条件判断
 *
 * http://localhost:8080/greeting?name=张三 - 带参数的请求
 *
 * http://localhost:8080/greeting - 使用默认参数
 *
 */
@Controller
public class HelloController {

    // 基础示例：传递简单数据
    @GetMapping("/hello")
    public String hello(Model model) {
        model.addAttribute("message", "欢迎使用 Thymeleaf！");
        model.addAttribute("title", "Thymeleaf 入门示例");
        return "hello";
    }

    // 传递对象示例
    @GetMapping("/user")
    public String user(Model model) {
        User user = new User("张三", 25, "zhangsan@example.com");
        model.addAttribute("user", user);
        return "user";
    }

    // 传递集合示例 + 条件判断
    @GetMapping("/users")
    public String users(Model model) {
        List<User> userList = Arrays.asList(
            new User("张三", 25, "zhangsan@example.com"),
            new User("李四", 30, "lisi@example.com"),
            new User("王五", 18, "wangwu@example.com")
        );
        model.addAttribute("userList", userList);
        return "userList";
    }

    // 接收请求参数示例
    @GetMapping("/greeting")
    public String greeting(@RequestParam(name = "name", required = false, defaultValue = "访客") String name, Model model) {
        model.addAttribute("name", name);
        return "greeting";
    }
}