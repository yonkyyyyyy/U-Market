package com.uMarket.uMarket.service;

import com.uMarket.uMarket.dto.AficheAnalisisResponse;
import com.uMarket.uMarket.dto.AficheExtraido;
import com.uMarket.uMarket.dto.BorradorPublicacion;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Normaliza y valida los datos que el modelo extrae de un afiche antes de
 * devolverlos al cliente. Es la defensa contra alucinaciones y formatos raros:
 * el JSON del modelo nunca se usa tal cual.
 */
@Component
public class AficheValidador {

	private static final int TITULO_MAX = 150;
	private static final int DESCRIPCION_MAX = 2000;
	private static final int PROMOCION_MAX = 200;
	private static final int CONTACTO_MAX = 120;
	private static final int RESUMEN_MAX = 400;

	private static final BigDecimal PRECIO_MIN = new BigDecimal("0.01");
	private static final BigDecimal PRECIO_MAX = new BigDecimal("1000000");

	private static final List<String> CATEGORIAS = List.of(
			"Libros y apuntes",
			"Tecnología",
			"Accesorios",
			"Hogar y dormitorio",
			"Ropa y cuidado personal",
			"Otros");

	private static final List<String> CAMPUSES = List.of(
			"Lima Centro", "Lima Este", "Lima Norte", "Lima Sur", "Ate", "Callao",
			"Arequipa", "Chiclayo", "Chimbote", "Huancayo", "Ica", "Piura", "Trujillo");

	private final double confianzaMinima;
	private final ResumenAficheService resumenService;

	public AficheValidador(@Value("${openai.afiche-confianza-minima:0.6}") double confianzaMinima,
						   ResumenAficheService resumenService) {
		this.confianzaMinima = confianzaMinima;
		this.resumenService = resumenService;
	}

	/**
	 * Normaliza los datos crudos del modelo y construye la respuesta final.
	 *
	 * @param crudo datos tal como los devolvió el modelo
	 */
	public AficheAnalisisResponse construir(AficheExtraido crudo) {
		List<String> advertencias = new ArrayList<>();
		AficheExtraido datos = normalizar(crudo, advertencias);
		String resumen = resumenService.generar(datos);

		List<String> faltantes = camposFaltantes(datos);
		if (faltantes.contains("titulo")) {
			advertencias.add("No se detectó el nombre del producto; escríbelo antes de publicar.");
		}
		if (faltantes.contains("precio")) {
			advertencias.add("No se detectó un precio válido; ingrésalo antes de publicar.");
		}
		if (datos.categoria() == null) {
			advertencias.add("No se pudo determinar la categoría.");
		}
		if (datos.campus() == null) {
			advertencias.add("No se detectó el campus de entrega.");
		}
		if (datos.contacto() == null) {
			advertencias.add("No se detectó un contacto en el afiche.");
		}
		if (datos.vigencia() == null) {
			advertencias.add("No se detectó la vigencia de la promoción.");
		}

		double confianza = datos.confianza() == null ? 0.0 : datos.confianza();
		if (confianza < confianzaMinima) {
			advertencias.add("La confianza de la extracción es baja; revisa los datos antes de publicar.");
		}
		boolean requiereRevision = confianza < confianzaMinima || !faltantes.isEmpty();

		BorradorPublicacion borrador = new BorradorPublicacion(
				datos.titulo(),
				datos.descripcion() == null || datos.descripcion().isBlank()
						? resumen
						: datos.descripcion(),
				datos.precio(),
				datos.categoria(),
				datos.campus());

		return new AficheAnalisisResponse(
				datos,
				resumen,
				borrador,
				faltantes,
				advertencias,
				requiereRevision);
	}

	private AficheExtraido normalizar(AficheExtraido crudo, List<String> advertencias) {
		String titulo = recortar(limpiar(crudo.titulo()), TITULO_MAX, "El título", advertencias);
		String descripcion = recortar(limpiar(crudo.descripcion()), DESCRIPCION_MAX,
				"La descripción", advertencias);
		String promocion = recortar(limpiar(crudo.promocion()), PROMOCION_MAX,
				"La promoción", advertencias);
		String contacto = recortar(limpiar(crudo.contacto()), CONTACTO_MAX,
				"El contacto", advertencias);
		String resumen = recortar(limpiar(crudo.resumen()), RESUMEN_MAX,
				"El resumen", advertencias);

		BigDecimal precio = normalizarPrecio(crudo.precio(), advertencias);
		String moneda = normalizarMoneda(crudo.moneda(), advertencias);
		if (precio != null && moneda == null) {
			moneda = "PEN";
			advertencias.add("No se indicó la moneda; se asumió S/ (PEN).");
		}

		String categoria = normalizarCategoria(crudo.categoria());
		String campus = normalizarCampus(crudo.campus());
		String vigencia = normalizarVigencia(crudo.vigencia(), advertencias);

		List<String> textoVisible = crudo.textoVisible().stream()
				.map(this::limpiar)
				.filter(texto -> texto != null && !texto.isBlank())
				.map(texto -> recortar(texto, 200, "Un fragmento visible", advertencias))
				.limit(20)
				.toList();

		double confianza = crudo.confianza() == null ? 0.0 : crudo.confianza();
		if (crudo.confianza() == null) {
			advertencias.add("El modelo no informó su confianza en la extracción.");
		} else if (confianza < 0 || confianza > 1) {
			advertencias.add("La confianza devuelta estaba fuera de rango y se ajustó.");
		}
		confianza = Math.max(0.0, Math.min(1.0, confianza));

		return new AficheExtraido(
				crudo.esAfichePromocional(),
				titulo,
				descripcion,
				promocion,
				precio,
				moneda,
				categoria,
				campus,
				contacto,
				vigencia,
				textoVisible,
				confianza,
				resumen);
	}

	private List<String> camposFaltantes(AficheExtraido datos) {
		Set<String> faltantes = new LinkedHashSet<>();
		if (datos.titulo() == null) {
			faltantes.add("titulo");
		}
		if (datos.precio() == null) {
			faltantes.add("precio");
		}
		return List.copyOf(faltantes);
	}

	private BigDecimal normalizarPrecio(BigDecimal precio, List<String> advertencias) {
		if (precio == null) {
			return null;
		}
		if (precio.compareTo(PRECIO_MIN) < 0 || precio.compareTo(PRECIO_MAX) > 0) {
			advertencias.add("El precio detectado no es válido y se descartó.");
			return null;
		}
		return precio;
	}

	private String normalizarMoneda(String moneda, List<String> advertencias) {
		String limpia = limpiar(moneda);
		if (limpia == null) {
			return null;
		}
		String normalizada = sinAcentos(limpia).toUpperCase(Locale.ROOT);
		if (normalizada.contains("S/") || normalizada.contains("SOL") || normalizada.contains("PEN")) {
			return "PEN";
		}
		if (normalizada.contains("$") || normalizada.contains("USD")
				|| normalizada.contains("DOLAR")) {
			return "USD";
		}
		advertencias.add("La moneda detectada no se reconoció y se descartó.");
		return null;
	}

	private String normalizarCategoria(String categoria) {
		String limpia = limpiar(categoria);
		if (limpia == null) {
			return null;
		}
		return CATEGORIAS.stream()
				.filter(opcion -> sinAcentos(opcion).equalsIgnoreCase(sinAcentos(limpia)))
				.findFirst()
				.orElse(null);
	}

	private String normalizarCampus(String campus) {
		String limpia = limpiar(campus);
		if (limpia == null) {
			return null;
		}
		String normalizado = sinAcentos(limpia);
		return CAMPUSES.stream()
				.filter(opcion -> sinAcentos(opcion).equalsIgnoreCase(normalizado))
				.findFirst()
				.or(() -> CAMPUSES.stream()
						.filter(opcion -> normalizado.contains(sinAcentos(opcion)))
						.findFirst())
				.orElse(null);
	}

	private String normalizarVigencia(String vigencia, List<String> advertencias) {
		String limpia = limpiar(vigencia);
		if (limpia == null) {
			return null;
		}
		try {
			LocalDate fecha = LocalDate.parse(limpia);
			if (fecha.isBefore(LocalDate.now())) {
				advertencias.add("La vigencia del afiche ya venció; revísala antes de publicar.");
			}
			return fecha.toString();
		} catch (DateTimeParseException e) {
			advertencias.add("La fecha de vigencia no se pudo interpretar y se descartó.");
			return null;
		}
	}

	private String recortar(String valor, int max, String etiqueta, List<String> advertencias) {
		if (valor == null || valor.length() <= max) {
			return valor;
		}
		advertencias.add(etiqueta + " era demasiado largo y se recortó.");
		return valor.substring(0, max);
	}

	private String limpiar(String valor) {
		if (valor == null) {
			return null;
		}
		String limpio = valor.replaceAll("\\p{Cntrl}", " ")
				.replaceAll("\\s+", " ")
				.trim();
		return limpio.isEmpty() ? null : limpio;
	}

	private String sinAcentos(String valor) {
		String nfd = Normalizer.normalize(valor, Normalizer.Form.NFD);
		return nfd.replaceAll("\\p{M}", "");
	}
}
