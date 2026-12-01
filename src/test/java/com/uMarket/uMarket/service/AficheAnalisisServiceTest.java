package com.uMarket.uMarket.service;

import com.uMarket.uMarket.dto.AficheAnalisisResponse;
import com.uMarket.uMarket.dto.AficheExtraido;
import com.uMarket.uMarket.dto.ModerationResultDTO;
import com.uMarket.uMarket.enums.ModerationStatus;
import com.uMarket.uMarket.exception.AficheAnalysisException;
import com.uMarket.uMarket.exception.ContenidoInapropiadoException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests de la orquestación del análisis de afiches. Se mockean la compresión, la
 * visión, la extracción y la moderación de texto; no se llama a OpenAI.
 */
class AficheAnalisisServiceTest {

	private final ImageProcessingService imageProcessingService = mock(ImageProcessingService.class);
	private final VisionAnalisisService visionAnalisisService = mock(VisionAnalisisService.class);
	private final AficheExtraccionService extraccionService = mock(AficheExtraccionService.class);
	private final OpenAIModeracionService moderacionTexto = mock(OpenAIModeracionService.class);
	private final AficheValidador validador = new AficheValidador(0.6, new ResumenAficheService());

	private final AficheAnalisisService servicio = new AficheAnalisisService(
			imageProcessingService, visionAnalisisService, extraccionService,
			moderacionTexto, validador, true, 1400);

	@Test
	void analizaUnAficheAprobadoYDevuelveResumenYBorrador() throws Exception {
		File temporal = imagenTemp();
		when(imageProcessingService.compressAndResizeImage(any(MultipartFile.class), eq(1400)))
				.thenReturn(temporal);
		when(visionAnalisisService.analizar(temporal)).thenReturn(moderacion(ModerationStatus.APPROVED));
		when(extraccionService.extraer(temporal)).thenReturn(datosCompletos());
		when(moderacionTexto.analizar(anyString())).thenReturn(moderacion(ModerationStatus.APPROVED));

		AficheAnalisisResponse respuesta = servicio.analizar(afiche());

		assertThat(respuesta.datos().titulo()).isEqualTo("Combo 2x1 de pizzas");
		assertThat(respuesta.datos().precio()).isEqualByComparingTo("25");
		assertThat(respuesta.resumen()).isNotBlank();
		assertThat(respuesta.borrador().titulo()).isEqualTo("Combo 2x1 de pizzas");
		assertThat(respuesta.camposFaltantes()).isEmpty();
		assertThat(temporal).doesNotExist();
	}

	@Test
	void rechazaLaImagenSiVisionLaMarcaComoProhibida() throws Exception {
		File temporal = imagenTemp();
		when(imageProcessingService.compressAndResizeImage(any(MultipartFile.class), eq(1400)))
				.thenReturn(temporal);
		when(visionAnalisisService.analizar(temporal)).thenReturn(moderacion(ModerationStatus.REJECTED));

		assertThatThrownBy(() -> servicio.analizar(afiche()))
				.isInstanceOf(ContenidoInapropiadoException.class);
		assertThat(temporal).doesNotExist();
	}

	@Test
	void fallaCerradoSiLaModeracionDeImagenNoResponde() throws Exception {
		File temporal = imagenTemp();
		when(imageProcessingService.compressAndResizeImage(any(MultipartFile.class), eq(1400)))
				.thenReturn(temporal);
		when(visionAnalisisService.analizar(temporal)).thenReturn(moderacion(ModerationStatus.FAILED));

		assertThatThrownBy(() -> servicio.analizar(afiche()))
				.isInstanceOf(AficheAnalysisException.class)
				.hasMessageContaining("No se pudo validar");
		assertThat(temporal).doesNotExist();
	}

	@Test
	void rechazaElTextoExtraidoSiEsInapropiado() throws Exception {
		File temporal = imagenTemp();
		when(imageProcessingService.compressAndResizeImage(any(MultipartFile.class), eq(1400)))
				.thenReturn(temporal);
		when(visionAnalisisService.analizar(temporal)).thenReturn(moderacion(ModerationStatus.APPROVED));
		when(extraccionService.extraer(temporal)).thenReturn(datosCompletos());
		when(moderacionTexto.analizar(anyString())).thenReturn(moderacion(ModerationStatus.REJECTED));

		assertThatThrownBy(() -> servicio.analizar(afiche()))
				.isInstanceOf(ContenidoInapropiadoException.class);
	}

	@Test
	void indicaSiLaImagenNoPareceUnAfiche() throws Exception {
		File temporal = imagenTemp();
		when(imageProcessingService.compressAndResizeImage(any(MultipartFile.class), eq(1400)))
				.thenReturn(temporal);
		when(visionAnalisisService.analizar(temporal)).thenReturn(moderacion(ModerationStatus.APPROVED));
		when(extraccionService.extraer(temporal)).thenReturn(new AficheExtraido(
				false, null, null, null, null, null, null, null, null, null,
				List.of(), 0.9, null));

		assertThatThrownBy(() -> servicio.analizar(afiche()))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("no parece un afiche");
	}

	@Test
	void rechazaUnArchivoVacioSinLlamarAOtrosServicios() {
		MockMultipartFile vacio = new MockMultipartFile(
				"archivo", "afiche.jpg", "image/jpeg", new byte[0]);

		assertThatThrownBy(() -> servicio.analizar(vacio))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("vacío");
		verifyNoInteractions(imageProcessingService, visionAnalisisService, extraccionService);
	}

	private MockMultipartFile afiche() {
		return new MockMultipartFile("archivo", "afiche.jpg", "image/jpeg",
				new byte[]{1, 2, 3, 4});
	}

	private File imagenTemp() throws Exception {
		File temp = File.createTempFile("afiche_analisis_", ".jpg");
		Files.write(temp.toPath(), new byte[]{1, 2, 3, 4});
		return temp;
	}

	private ModerationResultDTO moderacion(ModerationStatus status) {
		ModerationResultDTO resultado = new ModerationResultDTO();
		resultado.setStatus(status);
		resultado.setConfidenceScore(status == ModerationStatus.APPROVED ? 0.1 : 0.95);
		return resultado;
	}

	private AficheExtraido datosCompletos() {
		return new AficheExtraido(
				true,
				"Combo 2x1 de pizzas",
				"Pizzas artesanales",
				"2x1",
				new BigDecimal("25.00"),
				"PEN",
				"Otros",
				"Lima Centro",
				"999888777",
				"2026-12-01",
				List.of("2x1", "S/ 25"),
				0.9,
				"Pizzas 2x1 por S/ 25.");
	}
}
