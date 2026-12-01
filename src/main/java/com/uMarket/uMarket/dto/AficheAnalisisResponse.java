package com.uMarket.uMarket.dto;

import java.util.List;

/**
 * Resultado de analizar un afiche promocional.
 *
 * @param datos           datos extraídos y normalizados
 * @param resumen         resumen legible construido solo con datos presentes
 * @param borrador        valores sugeridos para el formulario de publicación
 * @param camposFaltantes datos importantes que no aparecen en el afiche
 * @param advertencias    avisos para que el usuario revise antes de publicar
 * @param requiereRevision {@code true} si la confianza es baja o faltan datos clave
 */
public record AficheAnalisisResponse(
		AficheExtraido datos,
		String resumen,
		BorradorPublicacion borrador,
		List<String> camposFaltantes,
		List<String> advertencias,
		boolean requiereRevision
) {

	public AficheAnalisisResponse {
		camposFaltantes = camposFaltantes == null ? List.of() : List.copyOf(camposFaltantes);
		advertencias = advertencias == null ? List.of() : List.copyOf(advertencias);
	}
}
