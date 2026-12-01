package com.uMarket.uMarket.controller;

import com.uMarket.uMarket.dto.AficheAnalisisResponse;
import com.uMarket.uMarket.dto.AficheExtraido;
import com.uMarket.uMarket.dto.BorradorPublicacion;
import com.uMarket.uMarket.security.JwtService;
import com.uMarket.uMarket.service.AficheAnalisisService;
import com.uMarket.uMarket.service.CustomUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AficheController.class)
@AutoConfigureMockMvc(addFilters = false)
@TestPropertySource(properties = "openai.afiche-max-bytes=16")
class AficheControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AficheAnalisisService aficheAnalisisService;

	@MockitoBean
	private JwtService jwtService;

	@MockitoBean
	private CustomUserDetailsService customUserDetailsService;

	@Test
	void analizaUnAficheValido() throws Exception {
		when(aficheAnalisisService.analizar(any())).thenReturn(respuesta());

		mockMvc.perform(multipart("/api/afiches/analizar")
						.file(new MockMultipartFile("archivo", "afiche.jpg", "image/jpeg",
								new byte[]{1, 2, 3, 4})))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.resumen").value("Pizzas 2x1 por S/ 25."))
				.andExpect(jsonPath("$.datos.titulo").value("Combo 2x1"))
				.andExpect(jsonPath("$.borrador.precio").value(25))
				.andExpect(jsonPath("$.requiereRevision").value(false));
	}

	@Test
	void rechazaUnArchivoVacio() throws Exception {
		mockMvc.perform(multipart("/api/afiches/analizar")
						.file(new MockMultipartFile("archivo", "afiche.jpg", "image/jpeg", new byte[0])))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("El archivo del afiche está vacío o no se envió"));
		verifyNoInteractions(aficheAnalisisService);
	}

	@Test
	void rechazaUnTipoNoSoportado() throws Exception {
		mockMvc.perform(multipart("/api/afiches/analizar")
						.file(new MockMultipartFile("archivo", "afiche.pdf", "application/pdf",
								new byte[]{1, 2, 3, 4})))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("no soportado")));
		verifyNoInteractions(aficheAnalisisService);
	}

	@Test
	void rechazaUnArchivoDemasiadoGrande() throws Exception {
		mockMvc.perform(multipart("/api/afiches/analizar")
						.file(new MockMultipartFile("archivo", "afiche.jpg", "image/jpeg",
								new byte[32])))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("tamaño máximo")));
		verifyNoInteractions(aficheAnalisisService);
	}

	private AficheAnalisisResponse respuesta() {
		AficheExtraido datos = new AficheExtraido(
				true, "Combo 2x1", "Pizzas", "2x1", new BigDecimal("25"), "PEN",
				"Otros", "Lima Centro", "999888777", "2026-12-01",
				List.of("2x1"), 0.9, "Pizzas 2x1 por S/ 25.");
		return new AficheAnalisisResponse(
				datos,
				"Pizzas 2x1 por S/ 25.",
				new BorradorPublicacion("Combo 2x1", "Pizzas", new BigDecimal("25"),
						"Otros", "Lima Centro"),
				List.of(),
				List.of(),
				false);
	}
}
