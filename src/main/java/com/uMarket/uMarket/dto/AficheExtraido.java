package com.uMarket.uMarket.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Datos que el modelo multimodal extrae de la foto de un afiche promocional.
 *
 * <p>Las claves del JSON que se piden en el prompt coinciden 1:1 con los
 * componentes de este record (camelCase), igual que en {@code InterpretacionLlm}.
 * Todos los campos de contenido son opcionales: si el afiche no muestra el dato,
 * el modelo debe devolver {@code null} (nunca inventarlo).</p>
 */
public record AficheExtraido(
		Boolean esAfichePromocional,
		String titulo,
		String descripcion,
		String promocion,
		BigDecimal precio,
		String moneda,
		String categoria,
		String campus,
		String contacto,
		String vigencia,
		List<String> textoVisible,
		Double confianza,
		String resumen
) {

	public AficheExtraido {
		if (textoVisible == null) {
			textoVisible = List.of();
		} else {
			textoVisible = textoVisible.stream()
					.filter(texto -> texto != null)
					.toList();
		}
	}
}
