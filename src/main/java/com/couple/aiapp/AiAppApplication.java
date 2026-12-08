package com.couple.aiapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 应用程序启动入口类。
 *
 * @SpringBootApplication 是一个组合注解，等价于同时声明：
 *  - @Configuration：表明该类是一个配置类
 *  - @EnableAutoConfiguration：开启 Spring Boot 的自动配置
 *  - @ComponentScan：自动扫描当前包及其子包下的组件（如 Controller、Service 等）
 */
@SpringBootApplication
public class AiAppApplication { 
    

    /**
     * 程序主入口方法。
     *
     * @param args 命令行启动参数
     */
    public static void main(String[] args) {
        // 启动 Spring Boot 应用，加载 AiAppApplication 这个主配置类并初始化 Spring 容器
        SpringApplication.run(AiAppApplication.class, args);
    }

}
