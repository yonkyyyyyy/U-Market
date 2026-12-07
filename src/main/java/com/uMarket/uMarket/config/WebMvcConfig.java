package com.uMarket.uMarket.config;

import com.uMarket.uMarket.service.LocalImageStorageService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Expone el directorio de imagenes locales bajo {@code /uploads/**} para poder
 * mostrarlas cuando Cloudinary no esta configurado (desarrollo).
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

	private final ObjectProvider<LocalImageStorageService> localImageStorageServiceProvider;

	public WebMvcConfig(ObjectProvider<LocalImageStorageService> localImageStorageServiceProvider) {
		this.localImageStorageServiceProvider = localImageStorageServiceProvider;
	}

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		localImageStorageServiceProvider.ifAvailable(storageService -> {
			String url = storageService.getPublicUrl() + "/**";
			String location = storageService.getPublicDir().toUri().toString();
			registry.addResourceHandler(url).addResourceLocations(location);
		});
	}
}