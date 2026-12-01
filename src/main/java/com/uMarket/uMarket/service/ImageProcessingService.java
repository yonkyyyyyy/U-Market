package com.uMarket.uMarket.service;

import net.coobird.thumbnailator.Thumbnails;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

@Service
public class ImageProcessingService {

    public File compressAndResizeImage(MultipartFile file) throws IOException {
        return compressAndResizeImage(file, 800);
    }

    /**
     * Comprime y redimensiona la imagen dentro de un cuadrado de {@code maxSize}
     * píxeles. Para afiches conviene un tamaño mayor que el de las fotos de
     * producto (p. ej. 1400) para no perder el texto pequeño.
     */
    public File compressAndResizeImage(MultipartFile file, int maxSize) throws IOException {
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename != null && originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf(".") + 1)
                : "jpg";

        File tempFile = File.createTempFile("img_" + UUID.randomUUID(), "." + extension);

        Thumbnails.of(file.getInputStream())
                .size(maxSize, maxSize)
                .outputQuality(0.8)
                .toFile(tempFile);

        return tempFile;
    }
}
