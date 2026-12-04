package com.stepmatch.controller;

import com.stepmatch.PruebaIntegracionBase;
import com.stepmatch.model.Usuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Registro, inicio y cierre de sesión con Spring Security (CU-01)")
class AutenticacionTest extends PruebaIntegracionBase {

    @Test
    @DisplayName("Login correcto: autentica con rol USUARIO y redirige al catálogo")
    void loginCorrecto() throws Exception {
        mockMvc.perform(post("/login").with(csrf()).param("username", "ana@stepmatch.pe").param("password", CLAVE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/zapatillas"))
                .andExpect(authenticated().withUsername("ana@stepmatch.pe").withRoles("USUARIO"));
    }

    @Test
    @DisplayName("Login de un administrador: queda autenticado con rol ADMIN")
    void loginAdmin() throws Exception {
        crearAdmin("Admin StepMatch", "admin@stepmatch.pe");

        mockMvc.perform(post("/login").with(csrf()).param("username", "admin@stepmatch.pe").param("password", CLAVE))
                .andExpect(redirectedUrl("/zapatillas"))
                .andExpect(authenticated().withUsername("admin@stepmatch.pe").withRoles("ADMIN"));
    }

    @Test
    @DisplayName("El administrador ingresa con el usuario 'admin', sin formato de correo")
    void loginUsuarioAdmin() throws Exception {
        Usuario admin = new Usuario();
        admin.setNombre("admin");
        admin.setCorreo("admin");
        admin.setContrasena(passwordEncoder.encode("admin"));
        admin.setRol(Usuario.ROL_ADMIN);
        usuarioRepository.save(admin);

        mockMvc.perform(post("/login").with(csrf()).param("username", "admin").param("password", "admin"))
                .andExpect(redirectedUrl("/zapatillas"))
                .andExpect(authenticated().withUsername("admin").withRoles("ADMIN"));
    }

    @Test
    @DisplayName("Login ignora mayúsculas y espacios en el correo")
    void loginCorreoNormalizado() throws Exception {
        mockMvc.perform(post("/login").with(csrf()).param("username", "  ANA@StepMatch.pe ").param("password", CLAVE))
                .andExpect(redirectedUrl("/zapatillas"))
                .andExpect(authenticated().withUsername("ana@stepmatch.pe"));
    }

    @Test
    @DisplayName("Login con contraseña incorrecta redirige a /login?error")
    void loginContrasenaIncorrecta() throws Exception {
        mockMvc.perform(post("/login").with(csrf()).param("username", "ana@stepmatch.pe").param("password", "Incorrecta2026"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    @DisplayName("Login con correo inexistente redirige a /login?error")
    void loginCorreoInexistente() throws Exception {
        mockMvc.perform(post("/login").with(csrf()).param("username", "nadie@stepmatch.pe").param("password", CLAVE))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    @DisplayName("Login con campos vacíos redirige a /login?error (sin error 500)")
    void loginCamposVacios() throws Exception {
        mockMvc.perform(post("/login").with(csrf()).param("username", "").param("password", ""))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    @DisplayName("Login con una contraseña de más de 72 bytes no provoca error 500")
    void loginContrasenaMuyLarga() throws Exception {
        mockMvc.perform(post("/login").with(csrf()).param("username", "ana@stepmatch.pe").param("password", CLAVE + "x".repeat(80)))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    @DisplayName("Login sin token CSRF es rechazado con 403")
    void loginSinCsrf() throws Exception {
        mockMvc.perform(post("/login").param("username", "ana@stepmatch.pe").param("password", CLAVE))
                .andExpect(status().isForbidden())
                .andExpect(unauthenticated());
    }

    @Test
    @DisplayName("Mantener sesión iniciada crea la cookie remember-me")
    void recordarSesion() throws Exception {
        mockMvc.perform(post("/login").with(csrf())
                        .param("username", "ana@stepmatch.pe")
                        .param("password", CLAVE)
                        .param("remember-me", "on"))
                .andExpect(redirectedUrl("/zapatillas"))
                .andExpect(cookie().exists("remember-me"));
    }

    @Test
    @DisplayName("Logout invalida la sesión y redirige a /login?logout")
    void logout() throws Exception {
        MockHttpSession sesion = sesionDe(ana);

        mockMvc.perform(post("/logout").with(csrf()).session(sesion))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"));

        assertThat(sesion.isInvalid()).isTrue();
    }

    @Test
    @DisplayName("Flujo completo: login, publicar (acceso permitido), logout y acceso denegado")
    void flujoCompletoDeSesion() throws Exception {
        MvcResult login = mockMvc.perform(post("/login").with(csrf()).param("username", "luis@stepmatch.pe").param("password", CLAVE))
                .andExpect(redirectedUrl("/zapatillas"))
                .andReturn();
        MockHttpSession sesion = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(sesion).isNotNull();

        mockMvc.perform(get("/zapatillas/nueva").session(sesion))
                .andExpect(status().isOk())
                .andExpect(authenticated().withUsername("luis@stepmatch.pe"));

        mockMvc.perform(post("/logout").with(csrf()).session(sesion))
                .andExpect(redirectedUrl("/login?logout"));
        assertThat(sesion.isInvalid()).isTrue();

        mockMvc.perform(get("/zapatillas/nueva"))
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @DisplayName("El registro guarda la contraseña como hash BCrypt, el correo en minúsculas y el rol USUARIO")
    void registroGuardaHashBCrypt() throws Exception {
        mockMvc.perform(post("/registro").with(csrf())
                        .param("nombre", "Carla Mendoza")
                        .param("correo", "Carla@StepMatch.PE")
                        .param("contrasena", "Segura2026")
                        .param("confirmacion", "Segura2026"))
                .andExpect(redirectedUrl("/login?registrado"));

        Usuario carla = usuarioRepository.findByCorreo("carla@stepmatch.pe").orElseThrow();
        assertThat(carla.getContrasena())
                .startsWith("$2")
                .hasSize(60)
                .doesNotContain("Segura2026");
        assertThat(passwordEncoder.matches("Segura2026", carla.getContrasena())).isTrue();
        assertThat(carla.getRol()).isEqualTo(Usuario.ROL_USUARIO);
    }

    @Test
    @DisplayName("Un usuario recién registrado puede iniciar sesión con su contraseña")
    void registroYLogin() throws Exception {
        mockMvc.perform(post("/registro").with(csrf())
                        .param("nombre", "Carla Mendoza")
                        .param("correo", "carla@stepmatch.pe")
                        .param("contrasena", "Segura2026")
                        .param("confirmacion", "Segura2026"))
                .andExpect(redirectedUrl("/login?registrado"));

        mockMvc.perform(post("/login").with(csrf()).param("username", "carla@stepmatch.pe").param("password", "Segura2026"))
                .andExpect(redirectedUrl("/zapatillas"))
                .andExpect(authenticated().withUsername("carla@stepmatch.pe").withRoles("USUARIO"));
    }

    @Test
    @DisplayName("Correo duplicado sin distinguir mayúsculas: no crea un segundo usuario")
    void registroCorreoDuplicadoMayusculas() throws Exception {
        mockMvc.perform(post("/registro").with(csrf())
                        .param("nombre", "Ana Duplicada")
                        .param("correo", "ANA@stepmatch.pe")
                        .param("contrasena", "Segura2026")
                        .param("confirmacion", "Segura2026"))
                .andExpect(status().isOk())
                .andExpect(model()
                        .attributeHasFieldErrorCode("registroForm", "correo", "duplicado"));

        assertThat(usuarioRepository.count()).isEqualTo(2);
    }
}
