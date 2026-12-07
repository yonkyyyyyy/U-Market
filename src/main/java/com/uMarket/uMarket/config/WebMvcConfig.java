package com.uMarket.uMarket.config;

import com.uMarket.uMarket.service.LocalImageStorageService;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Expone el directorio de imagenes locales bajo {@code /uploads/**} para poder
 * mostrarlas cuando Cloudinary no esta configurado (desarrollo).
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

	private final LocalImageStorageService localImageStorageService;

	public WebMvcConfig(LocalImageStorageService localImageStorageService) {
		this.localImageStorageService = localImageStorageService;
	}

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		String url = localImageStorageService.getPublicUrl() + "/**";
		String location = localImageStorageService.getPublicDir().toUri().toString();
		registry.addResourceHandler(url).addResourceLocations(location);
	}
}
