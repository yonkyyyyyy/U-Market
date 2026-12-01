package com.uMarket.uMarket.service;

import com.uMarket.uMarket.dto.AficheAnalisisResponse;
import com.uMarket.uMarket.dto.AficheExtraido;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests del validador: normalización, campos faltantes y advertencias. No usan
 * Spring ni red; son la primera línea contra datos inventados o mal formados.
 */
class AficheValidadorTest {

	private final AficheValidador validador =
			new AficheValidador(0.6, new ResumenAficheService());

	@Test
	void normalizaDatosCompletosYConstruyeBorrador() {
		AficheAnalisisResponse respuesta = validador.construir(datosCompletos());

		assertThat(respuesta.datos().titulo()).isEqualTo("Combo 2x1 de pizzas");
		assertThat(respuesta.datos().precio()).isEqualByComparingTo("25");
		assertThat(respuesta.datos().moneda()).isEqualTo("PEN");
		assertThat(respuesta.datos().categoria()).isEqualTo("Otros");
		assertThat(respuesta.datos().campus()).isEqualTo("Lima Centro");
		assertThat(respuesta.resumen()).isEqualTo("Pizzas 2x1 por S/ 25.");
		assertThat(respuesta.borrador().titulo()).isEqualTo("Combo 2x1 de pizzas");
		assertThat(respuesta.borrador().descripcion()).isEqualTo("Pizzas artesanales");
		assertThat(respuesta.borrador().precio()).isEqualByComparingTo("25");
		assertThat(respuesta.camposFaltantes()).isEmpty();
		assertThat(respuesta.requiereRevision()).isFalse();
	}

	@Test
	void marcaTituloYPrecioFaltantesYRequiereRevision() {
		AficheExtraido sinClave = new AficheExtraido(
				true, "  ", null, null, null, null, null, null, null, null,
				List.of(), 0.9, null);

		AficheAnalisisResponse respuesta = validador.construir(sinClave);

		assertThat(respuesta.camposFaltantes()).containsExactly("titulo", "precio");
		assertThat(respuesta.requiereRevision()).isTrue();
		assertThat(respuesta.advertencias())
				.anyMatch(aviso -> aviso.contains("nombre del producto"))
				.anyMatch(aviso -> aviso.contains("precio"));
	}

	@Test
	void descartaPreciosFueraDeRango() {
		AficheExtraido negativo = new AficheExtraido(
				true, "Producto", null, null, new BigDecimal("-5"), "PEN", "Otros",
				"Lima Centro", "999", "2026-12-01", List.of(), 0.9, null);

		AficheAnalisisResponse respuesta = validador.construir(negativo);

		assertThat(respuesta.datos().precio()).isNull();
		assertThat(respuesta.camposFaltantes()).contains("precio");
		assertThat(respuesta.advertencias()).anyMatch(aviso -> aviso.contains("no es válido"));
	}

	@Test
	void normalizaCampusYCategoriaSinAcentos() {
		AficheExtraido datos = new AficheExtraido(
				true, "Laptop", null, null, new BigDecimal("1500"), "soles",
				"tecnologia", "lima centro", "999", "2026-12-01",
				List.of("  Laptop  "), 0.9, null);

		AficheAnalisisResponse respuesta = validador.construir(datos);

		assertThat(respuesta.datos().categoria()).isEqualTo("Tecnología");
		assertThat(respuesta.datos().campus()).isEqualTo("Lima Centro");
		assertThat(respuesta.datos().moneda()).isEqualTo("PEN");
		assertThat(respuesta.datos().textoVisible()).containsExactly("Laptop");
	}

	@Test
	void advierteVigenciaVencida() {
		AficheExtraido vencido = new AficheExtraido(
				true, "Producto", null, null, new BigDecimal("10"), "PEN", "Otros",
				"Lima Centro", "999", "2020-01-01", List.of(), 0.9, null);

		AficheAnalisisResponse respuesta = validador.construir(vencido);

		assertThat(respuesta.datos().vigencia()).isEqualTo("2020-01-01");
		assertThat(respuesta.advertencias()).anyMatch(aviso -> aviso.contains("venció"));
	}

	@Test
	void usaResumenPlantillaSiElModeloNoDevuelveUno() {
		AficheExtraido sinResumen = new AficheExtraido(
				true, "Combo 2x1", null, null, new BigDecimal("25"), "PEN", "Otros",
				"Lima Centro", "999888777", "2026-12-01", List.of(), 0.9, null);

		AficheAnalisisResponse respuesta = validador.construir(sinResumen);

		assertThat(respuesta.resumen())
				.contains("Combo 2x1")
				.contains("Precio S/ 25")
				.contains("Válido hasta 01/12/2026")
				.contains("Campus Lima Centro")
				.contains("Contacto 999888777");
	}

	@Test
	void advierteSiLaConfianzaEsBaja() {
		AficheExtraido dudoso = new AficheExtraido(
				true, "Producto", null, null, new BigDecimal("10"), "PEN", "Otros",
				"Lima Centro", "999", "2026-12-01", List.of(), 0.2, null);

		AficheAnalisisResponse respuesta = validador.construir(dudoso);

		assertThat(respuesta.requiereRevision()).isTrue();
		assertThat(respuesta.advertencias())
				.anyMatch(aviso -> aviso.contains("confianza de la extracción es baja"));
	}

	private AficheExtraido datosCompletos() {
		return new AficheExtraido(
				true,
				"  Combo 2x1 de pizzas  ",
				"Pizzas artesanales",
				"2x1",
				new BigDecimal("25.00"),
				"S/",
				"Otros",
				"Lima Centro",
				"999888777",
				"2026-12-01",
				List.of("2x1", "S/ 25"),
				0.9,
				"Pizzas 2x1 por S/ 25.");
	}
}
