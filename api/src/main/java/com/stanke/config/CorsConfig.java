package com.stanke.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * La interfaz se sirve desde la misma aplicación (http://localhost:8080/),
 * pero se permite CORS para poder abrir static/index.html desde otro
 * servidor (por ejemplo Live Server de VS Code) durante el desarrollo.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE");
    }
}
