package com.antdigital.todoapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * 待办事项应用启动类
 *
 * @author AiWork
 * @date 2026/12/15
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class TodoAppApplication {

    public static void main(String[] args) {
        SpringApplication.run(TodoAppApplication.class, args);
    }
}
