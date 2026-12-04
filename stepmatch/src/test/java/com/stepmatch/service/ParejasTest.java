package com.stepmatch.service;

import com.stepmatch.PruebaIntegracionBase;
import com.stepmatch.model.Usuario;
import com.stepmatch.model.Zapatilla;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Parejas: dos personas de la misma talla con zapatillas de pies contrarios")
class ParejasTest extends PruebaIntegracionBase {

    @Autowired
    private ZapatillaService zapatillaService;

    @Test
    @DisplayName("Una derecha y una izquierda de la misma talla y de dueños distintos forman una pareja")
    void formanPareja() {
        Zapatilla derecha = crearZapatilla(ana, "Nike", "Pegasus", 41.0, "DERECHO", 90);
        Zapatilla izquierda = crearZapatilla(luis, "Adidas", "Samba", 41.0, "IZQUIERDO", 80);

        assertThat(zapatillaService.contarParejasPosibles()).isEqualTo(1);
        assertThat(zapatillaService.idsConPareja()).containsExactlyInAnyOrder(derecha.getId(), izquierda.getId());
    }

    @Test
    @DisplayName("Las dos zapatillas de una misma persona no forman pareja")
    void mismoDuenoNoEsPareja() {
        crearZapatilla(ana, "Nike", "Pegasus", 41.0, "DERECHO", 90);
        crearZapatilla(ana, "Nike", "Pegasus", 41.0, "IZQUIERDO", 90);

        assertThat(zapatillaService.contarParejasPosibles()).isZero();
        assertThat(zapatillaService.idsConPareja()).isEmpty();
    }

    @Test
    @DisplayName("Tallas distintas o el mismo pie no forman pareja")
    void tallaOPieDistintoNoEsPareja() {
        crearZapatilla(ana, "Nike", "Pegasus", 41.0, "DERECHO", 90);
        crearZapatilla(luis, "Adidas", "Samba", 41.5, "IZQUIERDO", 80);
        crearZapatilla(luis, "Puma", "Suede", 41.0, "DERECHO", 70);

        assertThat(zapatillaService.contarParejasPosibles()).isZero();
    }

    @Test
    @DisplayName("Solo cuentan las zapatillas disponibles")
    void soloDisponibles() {
        crearZapatilla(ana, "Nike", "Pegasus", 41.0, "DERECHO", 90, "VENDIDO");
        crearZapatilla(luis, "Adidas", "Samba", 41.0, "IZQUIERDO", 80, "EN_ESPERA");

        assertThat(zapatillaService.contarParejasPosibles()).isZero();
        assertThat(zapatillaService.idsConPareja()).isEmpty();
    }

    @Test
    @DisplayName("Una derecha con dos izquierdas compatibles cuenta como dos parejas posibles")
    void variasParejas() {
        Usuario carla = crearUsuario("Carla Mendoza", "carla@stepmatch.pe");
        crearZapatilla(ana, "Nike", "Pegasus", 41.0, "DERECHO", 90);
        crearZapatilla(luis, "Adidas", "Samba", 41.0, "IZQUIERDO", 80);
        crearZapatilla(carla, "Puma", "Suede", 41.0, "IZQUIERDO", 70);

        assertThat(zapatillaService.contarParejasPosibles()).isEqualTo(2);
        assertThat(zapatillaService.idsConPareja()).hasSize(3);
    }

    @Test
    @DisplayName("El inicio muestra cuántas parejas posibles hay en el catálogo")
    void inicioMuestraParejas() throws Exception {
        crearZapatilla(ana, "Nike", "Pegasus", 41.0, "DERECHO", 90);
        crearZapatilla(luis, "Adidas", "Samba", 41.0, "IZQUIERDO", 80);

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("parejasPosibles", 1L))
                .andExpect(model().attribute("totalDisponibles", 2L))
                .andExpect(content().string(containsString("1 pareja posible")))
                .andExpect(content().string(containsString("2 zapatillas disponibles buscan")));
    }

    @Test
    @DisplayName("El catálogo marca con 'Tiene pareja' solo las publicaciones que tienen una")
    void catalogoMarcaParejas() throws Exception {
        crearZapatilla(ana, "Nike", "Pegasus", 41.0, "DERECHO", 90);
        crearZapatilla(luis, "Adidas", "Samba", 41.0, "IZQUIERDO", 80);
        crearZapatilla(luis, "Vans", "Old Skool", 38.0, "IZQUIERDO", 60);

        mockMvc.perform(get("/zapatillas"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("parejasPosibles", 1L))
                .andExpect(content().string(containsString("1 pareja posible")))
                .andExpect(content().string(containsString("Tiene pareja")));

        zapatillaRepository.deleteAllInBatch();
        crearZapatilla(luis, "Vans", "Old Skool", 38.0, "IZQUIERDO", 60);

        mockMvc.perform(get("/zapatillas"))
                .andExpect(content().string(containsString("0 parejas posibles")))
                .andExpect(content().string(not(containsString("Tiene pareja"))));
    }

    @Test
    @DisplayName("El panel de administración muestra las parejas posibles")
    void panelAdmin() throws Exception {
        Usuario admin = crearAdmin("Admin StepMatch", "admin@stepmatch.pe");
        crearZapatilla(ana, "Nike", "Pegasus", 41.0, "DERECHO", 90);
        crearZapatilla(luis, "Adidas", "Samba", 41.0, "IZQUIERDO", 80);

        mockMvc.perform(get("/admin").session(sesionDe(admin)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("parejasPosibles", 1L))
                .andExpect(content().string(containsString("Parejas posibles")));
    }
}
