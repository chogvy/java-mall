package com.example.demo.domain;

public class User {
    private String name;
    private int age;
    private String role;

    // 构造器、Getter、Setter（FreeMarker通过getter访问属性）
    public User(String name, int age, String role) {
        this.name = name;
        this.age = age;
        this.role = role;
    }
    public String getName() { return name; }
    public int getAge() { return age; }
    public String getRole() { return role; }
}