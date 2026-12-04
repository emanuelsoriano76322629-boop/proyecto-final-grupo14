package com.stepmatch.controller;

import com.stepmatch.PruebaIntegracionBase;
import com.stepmatch.model.Modalidad;
import com.stepmatch.model.Zapatilla;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Elegir modalidad de adquisición — POST /zapatillas/adquirir (CU-04)")
class AdquisicionControllerTest extends PruebaIntegracionBase {

    private ResultActions adquirir(Zapatilla z, String modalidad, MockHttpSession sesion) throws Exception {
        return mockMvc.perform(post("/zapatillas/adquirir").with(csrf())
                .param("zapatillaId", z.getId().toString())
                .param("modalidad", modalidad)
                .session(sesion));
    }

    @Test
    @DisplayName("INMEDIATA: la zapatilla pasa a VENDIDO al precio estándar y registra al comprador")
    void compraInmediata() throws Exception {
        Zapatilla z = crearZapatilla(ana, "Adidas", "Gazelle Indoor", 39.0, "IZQUIERDO", 95);

        adquirir(z, "INMEDIATA", sesionDe(luis))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/zapatillas"))
                .andExpect(flash().attributeExists("mensaje"));

        Zapatilla comprada = recargar(z);
        assertThat(comprada.getEstado()).isEqualTo("VENDIDO");
        assertThat(comprada.getModalidad()).isEqualTo(Modalidad.INMEDIATA);
        assertThat(comprada.getPrecioFinal()).isEqualTo(95.0);
        assertThat(comprada.getComprador().getId()).isEqualTo(luis.getId());
        assertThat(comprada.getUsuario().getId()).isEqualTo(ana.getId());
    }

    @Test
    @DisplayName("ESPERA: la zapatilla pasa a EN_ESPERA con 15 % de descuento (95 → 80.75)")
    void esperaDePar() throws Exception {
        Zapatilla z = crearZapatilla(ana, "Adidas", "Gazelle Indoor", 39.0, "IZQUIERDO", 95);

        adquirir(z, "ESPERA", sesionDe(luis))
                .andExpect(redirectedUrl("/zapatillas"))
                .andExpect(flash().attributeExists("mensaje"));

        Zapatilla reservada = recargar(z);
        assertThat(reservada.getEstado()).isEqualTo("EN_ESPERA");
        assertThat(reservada.getModalidad()).isEqualTo(Modalidad.ESPERA);
        assertThat(reservada.getPrecioFinal()).isEqualTo(80.75);
        assertThat(reservada.getComprador().getId()).isEqualTo(luis.getId());
    }

    @Test
    @DisplayName("GARANTIA: la zapatilla pasa a EN_ESPERA al precio estándar e inicia el plazo de 4 días")
    void garantiaCuatroDias() throws Exception {
        Zapatilla z = crearZapatilla(ana, "Adidas", "Gazelle Indoor", 39.0, "IZQUIERDO", 95);

        adquirir(z, "GARANTIA", sesionDe(luis))
                .andExpect(redirectedUrl("/zapatillas"))
                .andExpect(flash().attributeExists("mensaje"));

        Zapatilla reservada = recargar(z);
        assertThat(reservada.getEstado()).isEqualTo("EN_ESPERA");
        assertThat(reservada.getModalidad()).isEqualTo(Modalidad.GARANTIA);
        assertThat(reservada.getPrecioFinal()).isEqualTo(95.0);
        assertThat(reservada.getComprador().getId()).isEqualTo(luis.getId());
        assertThat(reservada.getFechaReserva()).isNotNull()
                .isCloseTo(LocalDateTime.now(), within(1, ChronoUnit.DAYS));
    }

    @Test
    @DisplayName("Tras reservarla, la zapatilla deja de aparecer en la búsqueda de par compatible")
    void reservadaNoApareceEnBusqueda() throws Exception {
        Zapatilla z = crearZapatilla(ana, "Adidas", "Gazelle Indoor", 39.0, "IZQUIERDO", 95);
        mockMvc.perform(get("/zapatillas/buscar").param("talla", "39").param("pie", "DERECHO"))
                .andExpect(model().attribute("resultados", hasSize(1)));

        adquirir(z, "ESPERA", sesionDe(luis)).andExpect(redirectedUrl("/zapatillas"));

        mockMvc.perform(get("/zapatillas/buscar").param("talla", "39").param("pie", "DERECHO"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("resultados", hasSize(0)));
    }

    @Test
    @DisplayName("El propietario no puede comprar su propia zapatilla")
    void noComprarPropia() throws Exception {
        Zapatilla z = crearZapatilla(ana, "Adidas", "Gazelle Indoor", 39.0, "IZQUIERDO", 95);

        adquirir(z, "INMEDIATA", sesionDe(ana))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/zapatillas"))
                .andExpect(flash().attributeExists("error"));

        Zapatilla actual = recargar(z);
        assertThat(actual.getEstado()).isEqualTo("DISPONIBLE");
        assertThat(actual.getComprador()).isNull();
        assertThat(actual.getModalidad()).isNull();
        assertThat(actual.getPrecioFinal()).isNull();
    }

    @ParameterizedTest(name = "estado {0}")
    @ValueSource(strings = {"VENDIDO", "EN_ESPERA"})
    @DisplayName("No se puede adquirir una zapatilla que no está DISPONIBLE")
    void noComprarNoDisponible(String estado) throws Exception {
        Zapatilla z = crearZapatilla(ana, "Adidas", "Gazelle Indoor", 39.0, "IZQUIERDO", 95, estado);

        adquirir(z, "INMEDIATA", sesionDe(luis))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/zapatillas"))
                .andExpect(flash().attributeExists("error"));

        Zapatilla actual = recargar(z);
        assertThat(actual.getEstado()).isEqualTo(estado);
        assertThat(actual.getComprador()).isNull();
        assertThat(actual.getPrecioFinal()).isNull();
    }

    @Test
    @DisplayName("Un segundo comprador no puede adquirir una zapatilla ya vendida")
    void segundoCompradorRechazado() throws Exception {
        Zapatilla z = crearZapatilla(ana, "Adidas", "Gazelle Indoor", 39.0, "IZQUIERDO", 95);
        var carla = crearUsuario("Carla Mendoza", "carla@stepmatch.pe");

        adquirir(z, "INMEDIATA", sesionDe(luis)).andExpect(flash().attributeExists("mensaje"));
        adquirir(z, "ESPERA", sesionDe(carla)).andExpect(flash().attributeExists("error"));

        Zapatilla actual = recargar(z);
        assertThat(actual.getEstado()).isEqualTo("VENDIDO");
        assertThat(actual.getComprador().getId()).isEqualTo(luis.getId());
        assertThat(actual.getModalidad()).isEqualTo(Modalidad.INMEDIATA);
    }

    @Test
    @DisplayName("Modalidad desconocida o ausente: redirige con flash 'error' y no modifica la publicación (sin 400)")
    void modalidadInvalida() throws Exception {
        Zapatilla z = crearZapatilla(ana, "Adidas", "Gazelle Indoor", 39.0, "IZQUIERDO", 95);

        adquirir(z, "REGALO", sesionDe(luis))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/zapatillas"))
                .andExpect(flash().attributeExists("error"));
        mockMvc.perform(post("/zapatillas/adquirir").with(csrf()).param("zapatillaId", z.getId().toString()).session(sesionDe(luis)))
                .andExpect(redirectedUrl("/zapatillas"))
                .andExpect(flash().attributeExists("error"));

        assertThat(recargar(z).getEstado()).isEqualTo("DISPONIBLE");
    }

    @Test
    @DisplayName("Adquirir una publicación inexistente redirige con flash 'error' (sin 500)")
    void publicacionInexistente() throws Exception {
        mockMvc.perform(post("/zapatillas/adquirir").with(csrf())
                        .param("zapatillaId", "999999")
                        .param("modalidad", "INMEDIATA")
                        .session(sesionDe(luis)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/zapatillas"))
                .andExpect(flash().attributeExists("error"));
    }
}
