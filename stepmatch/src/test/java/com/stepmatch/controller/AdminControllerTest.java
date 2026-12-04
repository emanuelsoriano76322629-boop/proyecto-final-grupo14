package com.stepmatch.controller;

import com.stepmatch.PruebaIntegracionBase;
import com.stepmatch.model.Usuario;
import com.stepmatch.model.Zapatilla;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Autorización por roles y panel de administración (/admin)")
class AdminControllerTest extends PruebaIntegracionBase {

    private Usuario admin;

    @BeforeEach
    void crearAdministrador() {
        admin = crearAdmin("Admin StepMatch", "admin@stepmatch.pe");
    }

    @Test
    @DisplayName("Sin sesión, /admin redirige al login")
    void anonimoVaAlLogin() throws Exception {
        mockMvc.perform(get("/admin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @DisplayName("Un USUARIO no puede entrar a /admin (403)")
    void usuarioRecibe403() throws Exception {
        mockMvc.perform(get("/admin").session(sesionDe(ana)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("La página de error 403 se muestra con el diseño de StepMatch")
    void paginaError403() throws Exception {
        mockMvc.perform(get("/error").accept(MediaType.TEXT_HTML).requestAttr("jakarta.servlet.error.status_code", 403))
                .andExpect(content().string(containsString("No tienes permiso para ver esta página")));
    }

    @Test
    @DisplayName("Un ADMIN ve el panel con usuarios, publicaciones y totales")
    void adminVePanel() throws Exception {
        crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);
        crearZapatilla(luis, "Puma", "Suede", 41.0, "IZQUIERDO", 70, "VENDIDO");

        mockMvc.perform(get("/admin").session(sesionDe(admin)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/panel"))
                .andExpect(model().attribute("usuarios", hasSize(3)))
                .andExpect(model().attribute("zapatillas", hasSize(2)))
                .andExpect(model().attribute("totalDisponibles", 1L))
                .andExpect(model().attribute("totalVendidas", 1L))
                .andExpect(content().string(containsString("Panel de administración")))
                .andExpect(content().string(containsString("ana@stepmatch.pe")))
                .andExpect(content().string(containsString("Old Skool")));
    }

    @Test
    @DisplayName("El enlace de Administración del navbar solo aparece para ADMIN")
    void enlaceSoloParaAdmin() throws Exception {
        mockMvc.perform(get("/zapatillas").session(sesionDe(admin)))
                .andExpect(content().string(containsString("href=\"/admin\"")));
        mockMvc.perform(get("/zapatillas").session(sesionDe(ana)))
                .andExpect(content().string(not(containsString("href=\"/admin\""))));
        mockMvc.perform(get("/zapatillas"))
                .andExpect(content().string(not(containsString("href=\"/admin\""))));
    }

    @Test
    @DisplayName("El ADMIN puede dar el rol ADMIN a otro usuario y quitárselo")
    void cambiarRolDeOtroUsuario() throws Exception {
        mockMvc.perform(post("/admin/usuarios/{id}/rol", luis.getId()).with(csrf())
                        .param("rol", "ADMIN")
                        .session(sesionDe(admin)))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attributeExists("mensaje"));
        assertThat(usuarioRepository.findById(luis.getId()).orElseThrow().getRol()).isEqualTo("ADMIN");

        mockMvc.perform(get("/admin").session(sesionDe(luis)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/admin/usuarios/{id}/rol", luis.getId()).with(csrf())
                        .param("rol", "USUARIO")
                        .session(sesionDe(admin)))
                .andExpect(redirectedUrl("/admin"));
        assertThat(usuarioRepository.findById(luis.getId()).orElseThrow().getRol()).isEqualTo("USUARIO");
    }

    @Test
    @DisplayName("El ADMIN no puede cambiar su propio rol")
    void noCambiaSuPropioRol() throws Exception {
        mockMvc.perform(post("/admin/usuarios/{id}/rol", admin.getId()).with(csrf())
                        .param("rol", "USUARIO")
                        .session(sesionDe(admin)))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attribute("error", "No puedes cambiar tu propio rol."));

        assertThat(usuarioRepository.findById(admin.getId()).orElseThrow().getRol()).isEqualTo("ADMIN");
    }

    @Test
    @DisplayName("Un rol desconocido se rechaza")
    void rolDesconocido() throws Exception {
        mockMvc.perform(post("/admin/usuarios/{id}/rol", luis.getId()).with(csrf())
                        .param("rol", "SUPERUSUARIO")
                        .session(sesionDe(admin)))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attributeExists("error"));

        assertThat(usuarioRepository.findById(luis.getId()).orElseThrow().getRol()).isEqualTo("USUARIO");
    }

    @Test
    @DisplayName("Un USUARIO no puede cambiar roles aunque envíe el formulario")
    void usuarioNoCambiaRoles() throws Exception {
        mockMvc.perform(post("/admin/usuarios/{id}/rol", ana.getId()).with(csrf())
                        .param("rol", "ADMIN")
                        .session(sesionDe(ana)))
                .andExpect(status().isForbidden());

        assertThat(usuarioRepository.findById(ana.getId()).orElseThrow().getRol()).isEqualTo("USUARIO");
    }

    @Test
    @DisplayName("El ADMIN puede eliminar la publicación de cualquier usuario")
    void adminEliminaPublicacion() throws Exception {
        Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);

        mockMvc.perform(post("/admin/zapatillas/{id}/eliminar", z.getId()).with(csrf()).session(sesionDe(admin)))
                .andExpect(redirectedUrl("/admin"))
                .andExpect(flash().attributeExists("mensaje"));

        assertThat(zapatillaRepository.existsById(z.getId())).isFalse();
    }

    @Test
    @DisplayName("Un USUARIO no puede usar la ruta de eliminación del administrador")
    void usuarioNoEliminaComoAdmin() throws Exception {
        Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);

        mockMvc.perform(post("/admin/zapatillas/{id}/eliminar", z.getId()).with(csrf()).session(sesionDe(luis)))
                .andExpect(status().isForbidden());

        assertThat(zapatillaRepository.existsById(z.getId())).isTrue();
    }

    @Test
    @DisplayName("Un formulario enviado sin token CSRF es rechazado (403)")
    void sinCsrf() throws Exception {
        Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);

        mockMvc.perform(post("/zapatillas/eliminar/{id}", z.getId()).session(sesionDe(ana)))
                .andExpect(status().isForbidden());

        assertThat(zapatillaRepository.existsById(z.getId())).isTrue();
    }
}
