package com.uMarket.uMarket.service;

import com.uMarket.uMarket.dto.AficheExtraido;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Construye el resumen legible de un afiche a partir de los datos ya
 * normalizados. Si el modelo devolvió un resumen, se usa ese texto (siempre que
 * respete el límite); si no, se arma una plantilla determinística.
 *
 * <p>La plantilla nunca agrega datos que no estén presentes: es la red de
 * seguridad contra resúmenes inventados.</p>
 */
@Service
public class ResumenAficheService {

	private static final int RESUMEN_MAX = 400;
	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	public String generar(AficheExtraido datos) {
		String delModelo = limpiar(datos.resumen());
		if (delModelo != null && !delModelo.isBlank()) {
			return recortar(delModelo);
		}
		return plantilla(datos);
	}

	private String plantilla(AficheExtraido datos) {
		List<String> partes = new ArrayList<>();
		if (datos.titulo() != null) {
			partes.add(datos.titulo());
		}
		if (datos.promocion() != null) {
			partes.add(datos.promocion());
		}
		if (datos.precio() != null) {
			partes.add("Precio " + moneda(datos.moneda()) + " " + numero(datos.precio()));
		}
		if (datos.vigencia() != null) {
			partes.add("Válido hasta " + fecha(datos.vigencia()));
		}
		if (datos.campus() != null) {
			partes.add("Campus " + datos.campus());
		}
		if (datos.contacto() != null) {
			partes.add("Contacto " + datos.contacto());
		}
		if (partes.isEmpty()) {
			return "Afiche promocional sin datos legibles suficientes.";
		}
		return recortar(String.join(". ", partes) + ".");
	}

	private String moneda(String moneda) {
		if (moneda == null) {
			return "S/";
		}
		return "USD".equalsIgnoreCase(moneda) ? "US$" : "S/";
	}

	private String numero(BigDecimal valor) {
		return valor.stripTrailingZeros().toPlainString();
	}

	private String fecha(String vigencia) {
		try {
			return LocalDate.parse(vigencia).format(FECHA);
		} catch (DateTimeParseException e) {
			return vigencia;
		}
	}

	private String limpiar(String texto) {
		if (texto == null) {
			return null;
		}
		return texto.replaceAll("\\s+", " ").trim();
	}

	private String recortar(String texto) {
		return texto.length() <= RESUMEN_MAX ? texto : texto.substring(0, RESUMEN_MAX);
	}
}
