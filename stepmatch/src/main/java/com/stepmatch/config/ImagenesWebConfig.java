package com.stepmatch.config;

import com.stepmatch.service.ImagenStorageService;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class ImagenesWebConfig implements WebMvcConfigurer {

    private final ImagenStorageService imagenStorageService;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        URI ubicacion = imagenStorageService.getDirectorio().toUri();
        String recurso = ubicacion.toString();
        if (!recurso.endsWith("/")) {
            recurso += "/";
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations(recurso);
    }
}
