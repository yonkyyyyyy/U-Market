package com.uMarket.uMarket.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Almacenamiento local de imagenes para entornos sin Cloudinary configurado
 * (desarrollo). Guarda el archivo en un directorio publico servido por la app y
 * devuelve la URL relativa con la que se puede mostrar.
 */
@Service
public class LocalImageStorageService {

	private final Path publicDir;
	private final String publicUrl;

	public LocalImageStorageService(
			@Value("${uploads.public-path:uploads/public}") String publicPath,
			@Value("${uploads.public-url:/uploads}") String publicUrl) {
		this.publicDir = Path.of(publicPath).toAbsolutePath().normalize();
		this.publicUrl = publicUrl.endsWith("/") ? publicUrl.substring(0, publicUrl.length() - 1) : publicUrl;
	}

	public Path getPublicDir() {
		return publicDir;
	}

	public String getPublicUrl() {
		return publicUrl;
	}

	/**
	 * Copia el archivo al directorio publico y devuelve la URL accesible
	 * (p. ej. {@code /uploads/abc.jpg}).
	 */
	public String guardar(File archivo) throws IOException {
		Files.createDirectories(publicDir);
		String extension = extension(archivo.getName());
		String nombre = UUID.randomUUID() + extension;
		Path destino = publicDir.resolve(nombre);
		Files.copy(archivo.toPath(), destino, StandardCopyOption.REPLACE_EXISTING);
		return publicUrl + "/" + nombre;
	}

	private String extension(String nombre) {
		int punto = nombre.lastIndexOf('.');
		return punto >= 0 ? nombre.substring(punto) : ".jpg";
	}
}
