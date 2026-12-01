package com.zhuoxue;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 琢学错题本后端启动类。
 *
 * <p>@SpringBootApplication 是 Spring Boot 的核心注解，组合了 @Configuration、
 * @EnableAutoConfiguration、@ComponentScan：它会开启自动配置，并扫描本包（com.zhuoxue）
 * 及其子包下的所有组件（Controller、Service、配置类等）。</p>
 */
@SpringBootApplication
public class ZhuoxueApiApplication {

    /**
     * 程序入口：启动 Spring Boot 应用，加载 Spring 容器并启动内嵌的 Tomcat 服务。
     *
     * @param args 启动参数，一般无需传入
     */
    public static void main(String[] args) {
        SpringApplication.run(ZhuoxueApiApplication.class, args);
    }

}
