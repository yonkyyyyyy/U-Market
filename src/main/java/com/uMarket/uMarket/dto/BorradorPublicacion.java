package com.uMarket.uMarket.dto;

import java.math.BigDecimal;

/**
 * Valores listos para precargar el formulario de publicación a partir de un
 * afiche. Los campos que no se pudieron extraer quedan en {@code null}; el
 * usuario los completa antes de publicar.
 */
public record BorradorPublicacion(
		String titulo,
		String descripcion,
		BigDecimal precio,
		String categoria,
		String campus
) {
}
