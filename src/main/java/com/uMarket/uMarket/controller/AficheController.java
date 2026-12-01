package com.uMarket.uMarket.controller;

import com.uMarket.uMarket.dto.AficheAnalisisResponse;
import com.uMarket.uMarket.service.AficheAnalisisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;
import java.util.Set;

/**
 * Análisis de afiches promocionales: recibe la foto de un afiche y devuelve los
 * datos estructurados, un resumen y un borrador para precargar la publicación.
 *
 * <p>Requiere JWT (la regla general de {@code SecurityConfig}: cualquier ruta
 * distinta de las públicas exige autenticación).</p>
 */
@RestController
@RequestMapping("/api/afiches")
@Tag(name = "Afiches", description = "Extracción de datos y resumen de afiches promocionales")
public class AficheController {

	private static final Set<String> MIMES_PERMITIDOS =
			Set.of("image/jpeg", "image/png", "image/webp");

	private final AficheAnalisisService aficheAnalisisService;
	private final long maxBytes;

	public AficheController(AficheAnalisisService aficheAnalisisService,
							@Value("${openai.afiche-max-bytes:8388608}") long maxBytes) {
		this.aficheAnalisisService = aficheAnalisisService;
		this.maxBytes = maxBytes;
	}

	/**
	 * Analiza un afiche enviado como {@code multipart/form-data} en el campo
	 * {@code archivo}.
	 *
	 * @return 200 con datos, resumen y borrador · 400 si falta el archivo o el
	 *         tipo/tamaño no es válido · 422 si el contenido es inapropiado ·
	 *         503 si la IA no está disponible
	 */
	@Operation(summary = "Analizar un afiche promocional",
			description = "Extrae título, precio, promoción, vigencia, contacto y otros "
					+ "datos visibles; devuelve un resumen y un borrador de publicación.")
	@PostMapping(value = "/analizar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public AficheAnalisisResponse analizar(@RequestParam("archivo") MultipartFile archivo) {
		if (archivo == null || archivo.isEmpty()) {
			throw new IllegalArgumentException("El archivo del afiche está vacío o no se envió");
		}
		if (archivo.getSize() > maxBytes) {
			throw new IllegalArgumentException(
					"El afiche supera el tamaño máximo permitido de " + maxBytes + " bytes");
		}
		String tipoMime = archivo.getContentType() == null
				? ""
				: archivo.getContentType().toLowerCase(Locale.ROOT);
		if (!MIMES_PERMITIDOS.contains(tipoMime)) {
			throw new IllegalArgumentException(
					"Tipo de imagen no soportado: '" + tipoMime
							+ "'. Soportados: " + String.join(", ", MIMES_PERMITIDOS));
		}
		return aficheAnalisisService.analizar(archivo);
	}
}
