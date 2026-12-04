package com.stepmatch.controller;

import com.stepmatch.PruebaIntegracionBase;
import com.stepmatch.model.Zapatilla;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Páginas públicas en un servidor real: se envían completas sin iniciar sesión")
class PaginasPublicasServidorTest extends PruebaIntegracionBase {

    @Autowired
    private TestRestTemplate rest;

    @BeforeEach
    void publicaciones() {
        crearZapatilla(ana, "Adidas", "Ultraboost 22", 39.0, Zapatilla.IZQUIERDO, 120.0);
        crearZapatilla(ana, "Asics", "Gel-Nimbus 25", 39.0, Zapatilla.IZQUIERDO, 105.0);
        crearZapatilla(ana, "New Balance", "990v5", 39.0, Zapatilla.IZQUIERDO, 95.0);
        crearZapatilla(luis, "Reebok", "Classic Leather", 39.0, Zapatilla.DERECHO, 90.0);
    }

    @Test
    @DisplayName("El catálogo se envía completo a un visitante sin sesión")
    void catalogoCompleto() {
        ResponseEntity<String> respuesta = rest.getForEntity("/zapatillas", String.class);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respuesta.getBody()).contains("Ultraboost 22").contains("</html>");
    }

    @Test
    @DisplayName("La búsqueda de pareja con resultados se envía completa a un visitante sin sesión")
    void busquedaCompleta() {
        ResponseEntity<String> respuesta = rest.getForEntity("/zapatillas/buscar?talla=39&pie=DERECHO", String.class);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respuesta.getBody()).contains("Gel-Nimbus 25").contains("modalModalidad").contains("</html>");
    }
}
