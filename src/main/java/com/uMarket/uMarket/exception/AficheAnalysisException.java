package com.uMarket.uMarket.exception;

/**
 * Fallo al analizar un afiche promocional (proveedor de IA no disponible,
 * respuesta vacía o configuración incompleta). El {@code GlobalExceptionHandler}
 * la traduce a HTTP 503.
 */
public class AficheAnalysisException extends RuntimeException {

	public AficheAnalysisException(String message) {
		super(message);
	}

	public AficheAnalysisException(String message, Throwable cause) {
		super(message, cause);
	}
}
