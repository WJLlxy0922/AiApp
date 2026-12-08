package com.couple.aiapp.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 开发期跨域配置。
 *
 * <p>前端页面（{@code web/} 目录）由独立的静态服务器托管，端口与后端不同，
 * 浏览器会按跨源请求处理，必须显式放行。</p>
 *
 * <p>这里只放行本机开发来源，故意不使用 {@code allowedOrigins("*")}：
 * <ul>
 *     <li>{@code file://} 直接打开页面时，浏览器发送的 Origin 是字符串 {@code "null"}，
 *         所以下面单独放行了 {@code "null"}；</li>
 *     <li>用 {@code localhost} / {@code 127.0.0.1} 起静态服务器时，端口是随机的，
 *         因此使用 {@code allowedOriginPatterns} 匹配端口通配。</li>
 * </ul>
 * 生产环境应当改为网关或具体域名白名单，不要保留 {@code null} 与通配端口。</p>
 */
@Configuration
public class WebCorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns(
                        "null",
                        "http://localhost:*",
                        "http://127.0.0.1:*")
                .allowedMethods("GET", "POST", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);
    }
}
