package com.example.demo.controller;

import com.example.demo.domain.User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;

import java.util.Arrays;
import java.util.List;

@Controller
@RequestMapping("/page")
public class PageController {

    /**
     * 示例1：返回简单字符串页面，使用Model传参
     * @param model Spring MVC提供的模型对象
     * @return 模板名称（hello.ftl）
     */
    @GetMapping("/hello")
    public String sayHello(Model model) {
        // 向模板传递变量
        model.addAttribute("username", "FreeMarker新手");
        model.addAttribute("score", 85);
        return "hello";
    }

    /**
     * 示例2：返回列表数据，演示循环与条件判断
     * @return ModelAndView 包含视图名和数据
     */
    @GetMapping("/list")
    public ModelAndView showList() {
        ModelAndView mv = new ModelAndView("user_list");
        
        // 模拟从数据库查询的用户列表
        List<User> users = Arrays.asList(
            new User("张三", 25, "admin"),
            new User("李四", 17, "vip"),
            new User("王五", 30, "normal")
        );
        
        mv.addObject("userList", users);
        mv.addObject("pageTitle", "用户信息看板");
        return mv;
    }

}