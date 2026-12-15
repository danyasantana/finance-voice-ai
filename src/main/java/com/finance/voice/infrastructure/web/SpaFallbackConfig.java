package com.finance.voice.infrastructure.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * SPA fallback for Angular routes served by Spring Boot.
 *
 * <p>Only known frontend routes are forwarded to index.html so API/actuator/docs
 * 404s keep their JSON/error behavior.</p>
 */
@Configuration
public class SpaFallbackConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
        registry.addViewController("/dashboard").setViewName("forward:/index.html");
        registry.addViewController("/assistant").setViewName("forward:/index.html");
        registry.addViewController("/transactions").setViewName("forward:/index.html");
        registry.addViewController("/categories").setViewName("forward:/index.html");
        registry.addViewController("/reports").setViewName("forward:/index.html");
        registry.addViewController("/settings").setViewName("forward:/index.html");
    }
}
