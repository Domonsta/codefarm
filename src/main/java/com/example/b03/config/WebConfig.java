package com.example.b03.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // '/uploads/**' URL 패턴으로 들어오는 요청을 'C:/upload/' 디렉토리에서 찾도록 매핑
        // 예를 들어, '/uploads/abc.jpg' 요청은 'C:/upload/abc.jpg' 파일을 찾게 됨
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:///C:/upload/"); // Windows 경로
    }
}