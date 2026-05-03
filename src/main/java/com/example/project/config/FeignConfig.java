package com.example.project.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;


@Configuration
public class FeignConfig {

    @Bean
    public RequestInterceptor requestInterceptor() {
        return template -> {

            String token = TokenContext.getToken();
            if (token == null) {
                ServletRequestAttributes attrs =
                        (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

                if (attrs != null) {
                    token = attrs.getRequest().getHeader("Authorization");
                }
            }

            if (token != null && token.startsWith("Bearer ")) {
                template.header("Authorization", token);
            }
        };
    }
}