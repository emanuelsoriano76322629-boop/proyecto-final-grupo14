package com.stepmatch;

import com.stepmatch.model.Usuario;
import com.stepmatch.model.Zapatilla;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Pruebas funcionales del informe APF3 (sección 8, casos 1 al 10)")
class CasosPruebaInformeTest extends PruebaIntegracionBase {

    @Test
    @DisplayName("Caso 1: registro de usuario válido crea la cuenta y redirige al inicio de sesión")
    void caso01RegistroValido() throws Exception {
        mockMvc.perform(post("/registro").with(csrf())
                        .param("nombre", "Carla Mendoza")
                        .param("correo", "carla@stepmatch.pe")
                        .param("contrasena", "Segura2026")
                        .param("confirmacion", "Segura2026"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registrado"));

        Usuario carla = usuarioRepository.findByCorreo("carla@stepmatch.pe").orElseThrow();
        assertThat(carla.getNombre()).isEqualTo("Carla Mendoza");
        assertThat(carla.getContrasena()).startsWith("$2").isNotEqualTo("Segura2026");
        assertThat(carla.getFechaRegistro()).isNotNull();
        assertThat(usuarioRepository.count()).isEqualTo(3);
    }

    @Test
    @DisplayName("Caso 2: correo duplicado vuelve al formulario con el error en el campo correo (no error 500)")
    void caso02CorreoDuplicadoEnFormulario() throws Exception {
        mockMvc.perform(post("/registro").with(csrf())
                        .param("nombre", "Otra Ana")
                        .param("correo", "ana@stepmatch.pe")
                        .param("contrasena", "Segura2026")
                        .param("confirmacion", "Segura2026"))
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrorCode("registroForm", "correo", "duplicado"))
                .andExpect(content().string(containsString("Este correo ya está registrado")))
                .andExpect(content().string(containsString("Otra Ana")));

        assertThat(usuarioRepository.count()).isEqualTo(2);
    }

    @Test
    @DisplayName("Caso 2 (BD): la restricción UNIQUE de la columna correo rechaza la inserción duplicada")
    void caso02RestriccionUniqueEnBaseDeDatos() {
        Usuario copia = new Usuario();
        copia.setNombre("Ana Copia");
        copia.setCorreo("ana@stepmatch.pe");
        copia.setContrasena(hashClave());

        assertThatThrownBy(() -> usuarioRepository.saveAndFlush(copia))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Caso 3: publicación válida se guarda DISPONIBLE, redirige al listado y muestra el mensaje flash")
    void caso03PublicacionValida() throws Exception {
        MvcResult guardado = mockMvc.perform(post("/zapatillas/guardar").with(csrf()).session(sesionDe(ana))
                        .param("marca", "Nike")
                        .param("modelo", "Pegasus 40")
                        .param("talla", "42")
                        .param("pie", "IZQUIERDO")
                        .param("precio", "95")
                        .param("descripcion", "Usada dos veces, sin desgaste.")
                        .param("imagenUrl", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/zapatillas"))
                .andExpect(flash().attribute("mensaje", "Zapatilla publicada correctamente"))
                .andReturn();

        List<Zapatilla> todas = zapatillaRepository.findAll();
        assertThat(todas).hasSize(1);
        Zapatilla z = todas.get(0);
        assertThat(z.getMarca()).isEqualTo("Nike");
        assertThat(z.getModelo()).isEqualTo("Pegasus 40");
        assertThat(z.getTalla()).isEqualTo(42.0);
        assertThat(z.getPie()).isEqualTo("IZQUIERDO");
        assertThat(z.getPrecio()).isEqualTo(95.0);
        assertThat(z.getEstado()).isEqualTo("DISPONIBLE");
        assertThat(z.getUsuario().getId()).isEqualTo(ana.getId());
        assertThat(z.getImagenUrl()).isNull();
        assertThat(z.getFechaPublicacion()).isNotNull();

        mockMvc.perform(get("/zapatillas").session(sesionDe(ana)).flashAttrs(guardado.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Zapatilla publicada correctamente")))
                .andExpect(content().string(containsString("Pegasus 40")));
    }

    @Test
    @DisplayName("Caso 4: publicación sin marca muestra el error @NotBlank y resalta el campo con is-invalid")
    void caso04PublicacionSinMarca() throws Exception {
        mockMvc.perform(post("/zapatillas/guardar").with(csrf()).session(sesionDe(ana))
                        .param("marca", "")
                        .param("modelo", "Pegasus 40")
                        .param("talla", "42")
                        .param("pie", "DERECHO")
                        .param("precio", "95"))
                .andExpect(status().isOk())
                .andExpect(view().name("zapatillas/nueva"))
                .andExpect(model().attributeHasFieldErrorCode("zapatilla", "marca", "NotBlank"))
                .andExpect(content().string(containsString("La marca es obligatoria")))
                .andExpect(content().string(containsString("is-invalid")))
                .andExpect(content().string(containsString("Pegasus 40")));

        assertThat(zapatillaRepository.count()).isZero();
    }

    @ParameterizedTest(name = "talla {0} → {1}")
    @CsvSource({
            "60.0, DecimalMax, Talla máxima permitida: 50",
            "29.5, DecimalMin, Talla mínima permitida: 30"
    })
    @DisplayName("Caso 5: talla fuera de rango (60.0) es rechazada por @DecimalMax / @DecimalMin")
    void caso05TallaFueraDeRango(String talla, String codigo, String mensaje) throws Exception {
        mockMvc.perform(post("/zapatillas/guardar").with(csrf()).session(sesionDe(ana))
                        .param("marca", "Nike")
                        .param("modelo", "Pegasus 40")
                        .param("talla", talla)
                        .param("pie", "DERECHO")
                        .param("precio", "95"))
                .andExpect(status().isOk())
                .andExpect(view().name("zapatillas/nueva"))
                .andExpect(model().attributeHasFieldErrorCode("zapatilla", "talla", codigo))
                .andExpect(content().string(containsString(mensaje)));

        assertThat(zapatillaRepository.count()).isZero();
    }

    @Test
    @DisplayName("Caso 6: búsqueda talla 42 pie DERECHO devuelve solo zapatillas IZQUIERDO talla 42 DISPONIBLE")
    void caso06BusquedaParCompatible() throws Exception {
        Zapatilla compatible = crearZapatilla(ana, "Adidas", "Gazelle Indoor", 42.0, "IZQUIERDO", 120);
        crearZapatilla(ana, "Reebok", "Club C 85", 42.0, "DERECHO", 65);
        crearZapatilla(ana, "Puma", "Suede Classic", 42.0, "IZQUIERDO", 105, "VENDIDO");
        crearZapatilla(ana, "Adidas", "Forum Low", 42.0, "IZQUIERDO", 110, "EN_ESPERA");
        crearZapatilla(ana, "Vans", "Old Skool", 41.0, "IZQUIERDO", 95);

        MvcResult resultado = mockMvc.perform(get("/zapatillas/buscar").param("talla", "42").param("pie", "DERECHO"))
                .andExpect(status().isOk())
                .andExpect(view().name("zapatillas/buscar"))
                .andExpect(model().attribute("resultados", hasSize(1)))
                .andExpect(content().string(containsString("Gazelle Indoor")))
                .andExpect(content().string(not(containsString("Club C 85"))))
                .andExpect(content().string(not(containsString("Suede Classic"))))
                .andExpect(content().string(not(containsString("Forum Low"))))
                .andExpect(content().string(not(containsString("Old Skool"))))
                .andReturn();

        List<Zapatilla> resultados = modelo(resultado, "resultados");
        assertThat(resultados).extracting(Zapatilla::getId).containsExactly(compatible.getId());
        assertThat(resultados).allSatisfy(z -> {
            assertThat(z.getPie()).isEqualTo("IZQUIERDO");
            assertThat(z.getTalla()).isEqualTo(42.0);
            assertThat(z.getEstado()).isEqualTo("DISPONIBLE");
        });
    }

    @Test
    @DisplayName("Caso 7: búsqueda sin resultados (talla 38, pie IZQUIERDO) muestra el mensaje informativo")
    void caso07BusquedaSinResultados() throws Exception {
        crearZapatilla(ana, "Reebok", "Club C 85", 39.0, "DERECHO", 65);
        crearZapatilla(ana, "Vans", "Old Skool", 38.0, "IZQUIERDO", 95);
        crearZapatilla(ana, "Puma", "Suede Classic", 38.0, "DERECHO", 105, "VENDIDO");

        mockMvc.perform(get("/zapatillas/buscar").param("talla", "38").param("pie", "IZQUIERDO"))
                .andExpect(status().isOk())
                .andExpect(view().name("zapatillas/buscar"))
                .andExpect(model().attribute("resultados", hasSize(0)))
                .andExpect(content().string(containsString("Aún no hay una pareja para ti")))
                .andExpect(content().string(not(containsString("Old Skool"))));
    }

    @Test
    @DisplayName("Caso 8: listado general muestra todas las publicaciones, las más recientes primero")
    void caso08ListadoGeneral() throws Exception {
        Zapatilla antigua = nuevaZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80, "DISPONIBLE");
        antigua.setFechaPublicacion(LocalDateTime.of(2026, 10, 15, 10, 0));
        Zapatilla media = nuevaZapatilla(ana, "Reebok", "Club C 85", 41.0, "IZQUIERDO", 70, "EN_ESPERA");
        media.setFechaPublicacion(LocalDateTime.of(2026, 10, 18, 10, 0));
        Zapatilla reciente = nuevaZapatilla(luis, "Adidas", "Gazelle Indoor", 39.5, "DERECHO", 120, "VENDIDO");
        reciente.setFechaPublicacion(LocalDateTime.of(2026, 10, 22, 10, 0));
        zapatillaRepository.saveAll(List.of(antigua, media, reciente));

        MvcResult resultado = mockMvc.perform(get("/zapatillas"))
                .andExpect(status().isOk())
                .andExpect(view().name("zapatillas/lista"))
                .andExpect(model().attribute("zapatillas", hasSize(3)))
                .andExpect(content().string(containsString("Old Skool")))
                .andExpect(content().string(containsString("Club C 85")))
                .andExpect(content().string(containsString("Gazelle Indoor")))
                .andExpect(content().string(containsString("table-striped")))
                .andReturn();

        List<Zapatilla> zapatillas = modelo(resultado, "zapatillas");
        assertThat(zapatillas).extracting(Zapatilla::getModelo)
                .containsExactly("Gazelle Indoor", "Club C 85", "Old Skool");
    }

    @ParameterizedTest(name = "precio = {0}")
    @ValueSource(strings = {"-10", "0"})
    @DisplayName("Caso 9: precio negativo o cero es rechazado por @DecimalMin")
    void caso09PrecioNegativoOCero(String precio) throws Exception {
        mockMvc.perform(post("/zapatillas/guardar").with(csrf()).session(sesionDe(ana))
                        .param("marca", "Nike")
                        .param("modelo", "Pegasus 40")
                        .param("talla", "42")
                        .param("pie", "DERECHO")
                        .param("precio", precio))
                .andExpect(status().isOk())
                .andExpect(view().name("zapatillas/nueva"))
                .andExpect(model().attributeHasFieldErrorCode("zapatilla", "precio", "DecimalMin"))
                .andExpect(content().string(containsString("El precio debe ser mayor a cero")));

        assertThat(zapatillaRepository.count()).isZero();
    }

    @Test
    @DisplayName("Caso 10: el propietario elimina su publicación y desaparece de la BD y del listado")
    void caso10EliminarPublicacion() throws Exception {
        Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);
        Zapatilla otra = crearZapatilla(ana, "Reebok", "Club C 85", 41.0, "IZQUIERDO", 70);

        mockMvc.perform(post("/zapatillas/eliminar/{id}", z.getId()).with(csrf()).session(sesionDe(ana)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/zapatillas"))
                .andExpect(flash().attributeExists("mensaje"));

        assertThat(zapatillaRepository.findById(z.getId())).isEmpty();
        assertThat(zapatillaRepository.findById(otra.getId())).isPresent();

        mockMvc.perform(get("/zapatillas"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("zapatillas", hasSize(1)))
                .andExpect(content().string(not(containsString("Old Skool"))))
                .andExpect(content().string(containsString("Club C 85")));
    }
}
