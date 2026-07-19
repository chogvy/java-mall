package com.example.demo.controller;

import com.example.demo.entity.User;
import com.example.demo.service.UserQueryService;
import com.example.demo.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserQueryService userQueryService;

    @PostMapping
    public String addUser(@RequestBody User user) {
        userService.save(user);
        return "添加成功 id="+ user.getId();
    }

    @PutMapping
    public String updateUser(@RequestBody User user) {
        userService.updateById(user);
        return "更新成功";
    }

    @DeleteMapping("/{id}")
    public String deleteUser(@PathVariable Long id) {
        userService.removeById(id);
        return "删除成功";
    }

    @GetMapping("/{id}")
    public User getUser(@PathVariable Long id) {
        return userQueryService.getUser(id);
    }
}