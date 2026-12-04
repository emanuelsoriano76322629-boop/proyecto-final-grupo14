package com.stepmatch.controller;

import com.stepmatch.PruebaIntegracionBase;
import com.stepmatch.model.Modalidad;
import com.stepmatch.model.Zapatilla;
import com.stepmatch.service.ImagenStorageService;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Publicaciones: rutas protegidas, propietario, validaciones extra y asignación masiva (CU-02, CU-05)")
class ZapatillaControllerTest extends PruebaIntegracionBase {

    @Autowired
    private ImagenStorageService imagenStorageService;

    private static byte[] imagenPng() throws IOException {
        BufferedImage imagen = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        ImageIO.write(imagen, "png", salida);
        return salida.toByteArray();
    }

    private MockHttpServletRequestBuilder publicar(String talla) {
        return post("/zapatillas/guardar").with(csrf())
                .param("marca", "Nike")
                .param("modelo", "Pegasus 40")
                .param("talla", talla)
                .param("pie", "DERECHO")
                .param("precio", "95")
                .param("descripcion", "Como nueva");
    }

    @Nested
    @DisplayName("Rutas protegidas sin sesión: Spring Security redirige a /login")
    class RutasProtegidas {

        private void esperarLogin(MockHttpServletRequestBuilder peticion) throws Exception {
            mockMvc.perform(peticion)
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrlPattern("**/login"))
                    .andExpect(unauthenticated());
        }

        @Test
        @DisplayName("GET /zapatillas/nueva")
        void nueva() throws Exception {
            esperarLogin(get("/zapatillas/nueva"));
        }

        @Test
        @DisplayName("GET /zapatillas/editar/{id}")
        void editar() throws Exception {
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);
            esperarLogin(get("/zapatillas/editar/{id}", z.getId()));
        }

        @Test
        @DisplayName("POST /zapatillas/guardar no guarda nada")
        void guardar() throws Exception {
            esperarLogin(publicar("42"));
            assertThat(zapatillaRepository.count()).isZero();
        }

        @Test
        @DisplayName("POST /zapatillas/eliminar/{id} no elimina")
        void eliminar() throws Exception {
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);
            esperarLogin(post("/zapatillas/eliminar/{id}", z.getId()).with(csrf()));
            assertThat(zapatillaRepository.existsById(z.getId())).isTrue();
        }

        @Test
        @DisplayName("POST /zapatillas/adquirir no modifica la publicación")
        void adquirir() throws Exception {
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);
            esperarLogin(post("/zapatillas/adquirir").with(csrf())
                    .param("zapatillaId", z.getId().toString())
                    .param("modalidad", "INMEDIATA"));
            assertThat(recargar(z).getEstado()).isEqualTo("DISPONIBLE");
            assertThat(recargar(z).getComprador()).isNull();
        }

        @Test
        @DisplayName("Las rutas públicas (/, /zapatillas, /zapatillas/buscar, /login, /registro) no exigen sesión")
        void rutasPublicas() throws Exception {
            for (String ruta : List.of("/", "/zapatillas", "/zapatillas/buscar", "/login", "/registro")) {
                mockMvc.perform(get(ruta)).andExpect(status().isOk());
            }
        }
    }

    @Nested
    @DisplayName("Solo el propietario edita o elimina (CU-05)")
    class Propietario {

        @Test
        @DisplayName("Otro usuario no puede abrir el formulario de edición")
        void noPropietarioNoAbreEdicion() throws Exception {
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);

            mockMvc.perform(get("/zapatillas/editar/{id}", z.getId()).session(sesionDe(luis)))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/zapatillas"))
                    .andExpect(flash().attributeExists("error"));
        }

        @Test
        @DisplayName("Editar una publicación inexistente redirige al catálogo con error (sin 404/500)")
        void edicionInexistente() throws Exception {
            mockMvc.perform(get("/zapatillas/editar/{id}", 999_999L).session(sesionDe(ana)))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/zapatillas"))
                    .andExpect(flash().attributeExists("error"));
        }

        @Test
        @DisplayName("Otro usuario no puede sobrescribir la publicación enviando su id al guardar")
        void noPropietarioNoGuardaCambios() throws Exception {
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);

            mockMvc.perform(publicar("42").param("id", z.getId().toString()).session(sesionDe(luis)))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/zapatillas"))
                    .andExpect(flash().attributeExists("error"));

            Zapatilla actual = recargar(z);
            assertThat(actual.getMarca()).isEqualTo("Vans");
            assertThat(actual.getModelo()).isEqualTo("Old Skool");
            assertThat(actual.getPrecio()).isEqualTo(80.0);
            assertThat(actual.getUsuario().getId()).isEqualTo(ana.getId());
            assertThat(zapatillaRepository.count()).isEqualTo(1);
        }

        @Test
        @DisplayName("Otro usuario no puede eliminar la publicación")
        void noPropietarioNoElimina() throws Exception {
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);

            mockMvc.perform(post("/zapatillas/eliminar/{id}", z.getId()).with(csrf()).session(sesionDe(luis)))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/zapatillas"))
                    .andExpect(flash().attributeExists("error"));

            assertThat(zapatillaRepository.existsById(z.getId())).isTrue();
        }

        @Test
        @DisplayName("Eliminar una publicación inexistente redirige con error (sin 500)")
        void eliminarInexistente() throws Exception {
            mockMvc.perform(post("/zapatillas/eliminar/{id}", 999_999L).with(csrf()).session(sesionDe(ana)))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/zapatillas"))
                    .andExpect(flash().attributeExists("error"));
        }

        @Test
        @DisplayName("El propietario edita: cambia solo los campos editables y conserva estado, comprador y fecha")
        void propietarioEdita() throws Exception {
            Zapatilla original = nuevaZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80, "EN_ESPERA");
            original.setModalidad(Modalidad.ESPERA);
            original.setComprador(luis);
            original.setPrecioFinal(68.0);
            original.setImagenUrl("/uploads/anterior.png");
            original.setFechaPublicacion(LocalDateTime.of(2026, 10, 15, 10, 0));
            Zapatilla z = zapatillaRepository.save(original);

            mockMvc.perform(post("/zapatillas/guardar").with(csrf()).session(sesionDe(ana))
                            .param("id", z.getId().toString())
                            .param("marca", "Vans")
                            .param("modelo", "Old Skool Pro")
                            .param("talla", "40.5")
                            .param("pie", "DERECHO")
                            .param("precio", "90")
                            .param("descripcion", "Precio actualizado"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/zapatillas"))
                    .andExpect(flash().attribute("mensaje", "Publicación actualizada correctamente"));

            assertThat(zapatillaRepository.count()).isEqualTo(1);
            Zapatilla editada = recargar(z);
            assertThat(editada.getModelo()).isEqualTo("Old Skool Pro");
            assertThat(editada.getTalla()).isEqualTo(40.5);
            assertThat(editada.getPrecio()).isEqualTo(90.0);
            assertThat(editada.getDescripcion()).isEqualTo("Precio actualizado");
            assertThat(editada.getImagenUrl()).isEqualTo("/uploads/anterior.png");
            assertThat(editada.getEstado()).isEqualTo("EN_ESPERA");
            assertThat(editada.getModalidad()).isEqualTo(Modalidad.ESPERA);
            assertThat(editada.getComprador().getId()).isEqualTo(luis.getId());
            assertThat(editada.getPrecioFinal()).isEqualTo(68.0);
            assertThat(editada.getUsuario().getId()).isEqualTo(ana.getId());
            assertThat(editada.getFechaPublicacion()).isEqualTo(LocalDateTime.of(2026, 10, 15, 10, 0));
        }

        @Test
        @DisplayName("Editar con errores vuelve al formulario conservando el id de la publicación")
        void edicionConErrores() throws Exception {
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);

            mockMvc.perform(post("/zapatillas/guardar").with(csrf()).session(sesionDe(ana))
                            .param("id", z.getId().toString())
                            .param("marca", "Vans")
                            .param("modelo", "")
                            .param("talla", "40")
                            .param("pie", "DERECHO")
                            .param("precio", "80"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("zapatillas/nueva"))
                    .andExpect(model().attributeHasFieldErrorCode("zapatilla", "modelo", "NotBlank"))
                    .andExpect(model().attribute("zapatilla", hasProperty("id", is(z.getId()))));

            assertThat(recargar(z).getModelo()).isEqualTo("Old Skool");
        }
    }

    @Nested
    @DisplayName("Validaciones adicionales del formulario")
    class Validaciones {

        @ParameterizedTest(name = "talla {0}")
        @ValueSource(strings = {"40.3", "41.25", "39.9"})
        @DisplayName("Tallas que no son enteras ni medias se rechazan con 'talla.media'")
        void tallaNoMedia(String talla) throws Exception {
            mockMvc.perform(publicar(talla).session(sesionDe(ana)))
                    .andExpect(status().isOk())
                    .andExpect(view().name("zapatillas/nueva"))
                    .andExpect(model().attributeHasFieldErrorCode("zapatilla", "talla", "talla.media"))
                    .andExpect(content().string(containsString("Usa tallas enteras o medias")));

            assertThat(zapatillaRepository.count()).isZero();
        }

        @ParameterizedTest(name = "talla {0}")
        @ValueSource(strings = {"40.5", "41", "30", "50"})
        @DisplayName("Tallas enteras o medias dentro del rango [30, 50] se aceptan")
        void tallaValida(String talla) throws Exception {
            mockMvc.perform(publicar(talla).session(sesionDe(ana)))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/zapatillas"));

            assertThat(zapatillaRepository.findAll()).singleElement()
                    .satisfies(z -> assertThat(z.getTalla()).isEqualTo(Double.valueOf(talla)));
        }

        @Test
        @DisplayName("Talla que no es número: vuelve al formulario con error de conversión (sin 400/500)")
        void tallaNoNumerica() throws Exception {
            mockMvc.perform(publicar("cuarenta").session(sesionDe(ana)))
                    .andExpect(status().isOk())
                    .andExpect(view().name("zapatillas/nueva"))
                    .andExpect(model().attributeHasFieldErrorCode("zapatilla", "talla", "typeMismatch"));
        }

        @Test
        @DisplayName("Pie distinto de DERECHO/IZQUIERDO se rechaza con @Pattern")
        void pieInvalido() throws Exception {
            mockMvc.perform(publicar("42").param("pie", "AMBOS").session(sesionDe(ana)))
                    .andExpect(status().isOk())
                    .andExpect(model().attributeHasFieldErrorCode("zapatilla", "pie", "Pattern"))
                    .andExpect(content().string(containsString("El valor debe ser DERECHO o IZQUIERDO")));

            assertThat(zapatillaRepository.count()).isZero();
        }

        @Test
        @DisplayName("Se sube una foto JPG/PNG válida y se guarda su ruta en la publicación")
        void subirImagen() throws Exception {
            MockMultipartFile imagen = new MockMultipartFile("imagen", "zapatilla.png", "image/png", imagenPng());
            mockMvc.perform(multipart("/zapatillas/guardar")
                            .file(imagen)
                            .with(csrf())
                            .param("marca", "Nike")
                            .param("modelo", "Pegasus")
                            .param("talla", "42")
                            .param("pie", "DERECHO")
                            .param("precio", "95")
                            .session(sesionDe(ana)))
                    .andExpect(redirectedUrl("/zapatillas"));

            Zapatilla guardada = zapatillaRepository.findAll().get(0);
            assertThat(guardada.getImagenUrl()).startsWith("/uploads/");
            String nombre = guardada.getImagenUrl().substring("/uploads/".length());
            assertThat(Files.exists(imagenStorageService.getDirectorio().resolve(nombre))).isTrue();
            mockMvc.perform(get(guardada.getImagenUrl()))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.IMAGE_PNG));
        }

        @Test
        @DisplayName("Se rechaza un archivo que no contiene una imagen válida")
        void rechazarArchivoQueNoEsImagen() throws Exception {
            MockMultipartFile imagen = new MockMultipartFile("imagen", "foto.png", "image/png", "texto".getBytes());
            mockMvc.perform(multipart("/zapatillas/guardar")
                            .file(imagen)
                            .with(csrf())
                            .param("marca", "Nike")
                            .param("modelo", "Pegasus")
                            .param("talla", "42")
                            .param("pie", "DERECHO")
                            .param("precio", "95")
                            .session(sesionDe(ana)))
                    .andExpect(status().isOk())
                    .andExpect(view().name("zapatillas/nueva"))
                    .andExpect(model().attributeHasErrors("zapatilla"));

            assertThat(zapatillaRepository.count()).isZero();
        }

        @Test
        @DisplayName("La imagen es opcional cuando se publica")
        void imagenOpcional() throws Exception {
            mockMvc.perform(publicar("42").session(sesionDe(ana)))
                    .andExpect(redirectedUrl("/zapatillas"));

            assertThat(zapatillaRepository.findAll())
                    .extracting(Zapatilla::getImagenUrl)
                    .containsOnlyNulls();
        }
    }

    @Nested
    @DisplayName("Protección contra asignación masiva (@InitBinder setAllowedFields)")
    class AsignacionMasiva {

        @Test
        @DisplayName("Al crear se ignoran estado=VENDIDO, usuario, comprador, modalidad y precioFinal enviados en el formulario")
        void alCrear() throws Exception {
            mockMvc.perform(publicar("42").session(sesionDe(ana))
                            .param("estado", "VENDIDO")
                            .param("usuario.id", luis.getId().toString())
                            .param("comprador.id", luis.getId().toString())
                            .param("modalidad", "INMEDIATA")
                            .param("precioFinal", "1")
                            .param("fechaReserva", "2026-01-01T00:00"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/zapatillas"));

            Zapatilla z = zapatillaRepository.findAll().get(0);
            assertThat(z.getEstado()).isEqualTo("DISPONIBLE");
            assertThat(z.getUsuario().getId()).isEqualTo(ana.getId());
            assertThat(z.getComprador()).isNull();
            assertThat(z.getModalidad()).isNull();
            assertThat(z.getPrecioFinal()).isNull();
            assertThat(z.getFechaReserva()).isNull();
        }

        @Test
        @DisplayName("Al editar, el propietario no puede cambiar el estado a VENDIDO desde el formulario")
        void alEditar() throws Exception {
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);

            mockMvc.perform(post("/zapatillas/guardar").with(csrf()).session(sesionDe(ana))
                            .param("id", z.getId().toString())
                            .param("marca", "Vans")
                            .param("modelo", "Old Skool")
                            .param("talla", "40")
                            .param("pie", "DERECHO")
                            .param("precio", "80")
                            .param("estado", "VENDIDO")
                            .param("comprador.id", luis.getId().toString()))
                    .andExpect(redirectedUrl("/zapatillas"));

            Zapatilla actual = recargar(z);
            assertThat(actual.getEstado()).isEqualTo("DISPONIBLE");
            assertThat(actual.getComprador()).isNull();
        }
    }
}
