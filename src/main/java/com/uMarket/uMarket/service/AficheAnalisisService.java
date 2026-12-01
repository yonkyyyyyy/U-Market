package com.uMarket.uMarket.service;

import com.uMarket.uMarket.dto.AficheAnalisisResponse;
import com.uMarket.uMarket.dto.AficheExtraido;
import com.uMarket.uMarket.dto.ModerationResultDTO;
import com.uMarket.uMarket.enums.ModerationStatus;
import com.uMarket.uMarket.exception.AficheAnalysisException;
import com.uMarket.uMarket.exception.ContenidoInapropiadoException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Orquesta el análisis de un afiche promocional:
 * <ol>
 *   <li>comprime/redimensiona la imagen,</li>
 *   <li>la modera con visión (fail-closed),</li>
 *   <li>extrae los datos estructurados con el modelo multimodal,</li>
 *   <li>modera el texto extraído (fail-open, igual que las publicaciones),</li>
 *   <li>normaliza los datos y construye el resumen + borrador.</li>
 * </ol>
 */
@Slf4j
@Service
public class AficheAnalisisService {

	private final ImageProcessingService imageProcessingService;
	private final VisionAnalisisService visionAnalisisService;
	private final AficheExtraccionService extraccionService;
	private final OpenAIModeracionService moderacionTexto;
	private final AficheValidador validador;
	private final boolean moderarImagen;
	private final int tamanoMax;

	public AficheAnalisisService(
			ImageProcessingService imageProcessingService,
			VisionAnalisisService visionAnalisisService,
			AficheExtraccionService extraccionService,
			OpenAIModeracionService moderacionTexto,
			AficheValidador validador,
			@Value("${openai.afiche-moderar-imagen:true}") boolean moderarImagen,
			@Value("${openai.afiche-tamano-max:1400}") int tamanoMax) {
		this.imageProcessingService = imageProcessingService;
		this.visionAnalisisService = visionAnalisisService;
		this.extraccionService = extraccionService;
		this.moderacionTexto = moderacionTexto;
		this.validador = validador;
		this.moderarImagen = moderarImagen;
		this.tamanoMax = tamanoMax;
	}

	/**
	 * Analiza la imagen de un afiche y devuelve sus datos, resumen y borrador.
	 *
	 * @param archivo imagen subida por el usuario
	 * @throws IllegalArgumentException  si el archivo está vacío o no es una imagen
	 * @throws ContenidoInapropiadoException si la imagen o el texto son inapropiados
	 * @throws AficheAnalysisException   si el proveedor de IA falla o no está configurado
	 */
	public AficheAnalisisResponse analizar(MultipartFile archivo) {
		if (archivo == null || archivo.isEmpty()) {
			throw new IllegalArgumentException("El archivo del afiche está vacío o no se envió");
		}

		File temporal = null;
		try {
			temporal = imageProcessingService.compressAndResizeImage(archivo, tamanoMax);

			moderarImagen(temporal);

			AficheExtraido crudo = extraccionService.extraer(temporal);
			if (Boolean.FALSE.equals(crudo.esAfichePromocional())) {
				throw new IllegalArgumentException(
						"La imagen no parece un afiche promocional. Sube una foto más clara del afiche.");
			}

			moderarTexto(crudo);

			AficheAnalisisResponse respuesta = validador.construir(crudo);
			log.info("Afiche analizado: conTitulo={}, conPrecio={}, confianza={}, faltantes={}",
					respuesta.datos().titulo() != null,
					respuesta.datos().precio() != null,
					respuesta.datos().confianza(),
					respuesta.camposFaltantes());
			return respuesta;
		} catch (IOException e) {
			log.warn("No se pudo procesar la imagen del afiche: {}", e.getMessage());
			throw new AficheAnalysisException("No se pudo procesar la imagen del afiche.", e);
		} finally {
			if (temporal != null) {
				try {
					Files.deleteIfExists(temporal.toPath());
				} catch (IOException e) {
					log.debug("No se pudo borrar el temporal del afiche {}: {}",
							temporal.getName(), e.getMessage());
				}
			}
		}
	}

	/** La imagen se modera antes de extraer datos: si es prohibida, no se procesa. */
	private void moderarImagen(File imagen) {
		if (!moderarImagen) {
			return;
		}
		ModerationResultDTO resultado = visionAnalisisService.analizar(imagen);
		if (resultado.getStatus() == ModerationStatus.REJECTED) {
			throw new ContenidoInapropiadoException(resultado);
		}
		if (resultado.getStatus() != ModerationStatus.APPROVED) {
			// Fail-closed: igual que el pipeline de imágenes de productos.
			throw new AficheAnalysisException(
					"No se pudo validar la imagen del afiche. Inténtalo de nuevo más tarde.");
		}
	}

	/**
	 * Modera el texto visible del afiche. Si OpenAI falla se permite continuar
	 * (fail-open), igual que en la moderación de publicaciones.
	 */
	private void moderarTexto(AficheExtraido datos) {
		String texto = textoParaModerar(datos);
		if (texto.isBlank()) {
			return;
		}
		ModerationResultDTO resultado = moderacionTexto.analizar(texto);
		if (resultado.getStatus() == ModerationStatus.REJECTED) {
			throw new ContenidoInapropiadoException(resultado);
		}
	}

	private String textoParaModerar(AficheExtraido datos) {
		String texto = Stream.of(
						datos.titulo(),
						datos.descripcion(),
						datos.promocion(),
						datos.contacto(),
						String.join(" ", Objects.requireNonNullElse(datos.textoVisible(), java.util.List.of())))
				.filter(Objects::nonNull)
				.collect(Collectors.joining("\n"));
		return texto.length() > 5000 ? texto.substring(0, 5000) : texto;
	}
}
