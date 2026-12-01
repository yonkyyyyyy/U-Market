package com.uMarket.uMarket.service;

import com.uMarket.uMarket.dto.AficheExtraido;
import com.uMarket.uMarket.dto.VisionAnalisisResponse;
import com.uMarket.uMarket.exception.AficheAnalysisException;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.ObjectMapper;

import java.io.File;
import java.nio.file.Files;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Tests unitarios de la extracción de afiches: no tocan la red (el RestClient se
 * mockea). Verifican el parseo del JSON, los campos opcionales y el manejo de fallos.
 */
class AficheExtraccionServiceTest {

	private final ObjectMapper objectMapper = new ObjectMapper();

	private record ApiMock(RestClient restClient, RestClient.ResponseSpec responseSpec) {
	}

	private ApiMock apiMock() {
		RestClient restClient = mock(RestClient.class);
		RestClient.RequestBodyUriSpec chain = mock(RestClient.RequestBodyUriSpec.class);
		RestClient.RequestBodySpec bodySpec = mock(RestClient.RequestBodySpec.class);
		RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);

		when(restClient.post()).thenReturn(chain);
		when(chain.uri(anyString())).thenReturn(chain);
		when(chain.body(any(Object.class))).thenReturn(bodySpec);
		when(bodySpec.retrieve()).thenReturn(responseSpec);
		return new ApiMock(restClient, responseSpec);
	}

	private AficheExtraccionService servicio(ApiMock api) {
		return new AficheExtraccionService(api.restClient(), objectMapper,
				"gpt-4o-mini", true, "sk-test");
	}

	@Test
	void extraeLosDatosEstructuradosDelAfiche() throws Exception {
		ApiMock api = apiMock();
		String json = """
				{
				  "esAfichePromocional": true,
				  "titulo": "Combo 2x1 de pizzas",
				  "descripcion": "Pizzas artesanales",
				  "promocion": "2x1",
				  "precio": 25.0,
				  "moneda": "PEN",
				  "categoria": "Otros",
				  "campus": "Lima Centro",
				  "contacto": "999888777",
				  "vigencia": "2026-12-01",
				  "textoVisible": ["2x1", "S/ 25"],
				  "confianza": 0.9,
				  "resumen": "Pizzas 2x1 por S/ 25."
				}
				""";
		when(api.responseSpec().body(VisionAnalisisResponse.class)).thenReturn(respuesta(json));

		AficheExtraido datos = servicio(api).extraer(imagenTemp());

		assertThat(datos.esAfichePromocional()).isTrue();
		assertThat(datos.titulo()).isEqualTo("Combo 2x1 de pizzas");
		assertThat(datos.precio()).isEqualByComparingTo("25");
		assertThat(datos.moneda()).isEqualTo("PEN");
		assertThat(datos.contacto()).isEqualTo("999888777");
		assertThat(datos.textoVisible()).containsExactly("2x1", "S/ 25");
		assertThat(datos.confianza()).isEqualTo(0.9);
	}

	@Test
	void aceptaCamposAusentesComoNull() throws Exception {
		ApiMock api = apiMock();
		String json = """
				{
				  "esAfichePromocional": true,
				  "titulo": "Afiche incompleto",
				  "precio": null,
				  "textoVisible": null,
				  "confianza": 0.4
				}
				""";
		when(api.responseSpec().body(VisionAnalisisResponse.class)).thenReturn(respuesta(json));

		AficheExtraido datos = servicio(api).extraer(imagenTemp());

		assertThat(datos.titulo()).isEqualTo("Afiche incompleto");
		assertThat(datos.precio()).isNull();
		assertThat(datos.textoVisible()).isEmpty();
		assertThat(datos.resumen()).isNull();
	}

	@Test
	void fallaSiLaRespuestaVieneVacia() throws Exception {
		ApiMock api = apiMock();
		when(api.responseSpec().body(VisionAnalisisResponse.class)).thenReturn(null);

		assertThatThrownBy(() -> servicio(api).extraer(imagenTemp()))
				.isInstanceOf(AficheAnalysisException.class)
				.hasMessageContaining("No se pudieron extraer");
	}

	@Test
	void fallaSiElProveedorNoResponde() throws Exception {
		ApiMock api = apiMock();
		when(api.responseSpec().body(VisionAnalisisResponse.class))
				.thenThrow(new RestClientException("timeout"));

		assertThatThrownBy(() -> servicio(api).extraer(imagenTemp()))
				.isInstanceOf(AficheAnalysisException.class)
				.hasMessageContaining("Inténtalo de nuevo");
	}

	@Test
	void fallaSiLaIntegracionNoEstaConfiguradaSinLlamarAlProveedor() {
		RestClient restClient = mock(RestClient.class);
		AficheExtraccionService service = new AficheExtraccionService(restClient, objectMapper,
				"gpt-4o-mini", true, "");

		assertThatThrownBy(() -> service.extraer(new File("no-existe.jpg")))
				.isInstanceOf(AficheAnalysisException.class)
				.hasMessageContaining("no está configurado");
		verifyNoInteractions(restClient);
	}

	private VisionAnalisisResponse respuesta(String contenido) {
		return new VisionAnalisisResponse("id", "gpt-4o-mini",
				List.of(new VisionAnalisisResponse.Choice(0,
						new VisionAnalisisResponse.Message("assistant", contenido),
						"stop")));
	}

	private File imagenTemp() throws Exception {
		File temp = File.createTempFile("afiche_test", ".jpg");
		Files.write(temp.toPath(), new byte[]{1, 2, 3, 4});
		temp.deleteOnExit();
		return temp;
	}
}
