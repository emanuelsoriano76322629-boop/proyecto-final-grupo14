package com.stepmatch;

import com.stepmatch.controller.UsuarioActualAdvice;
import com.stepmatch.security.JwtService;
import com.stepmatch.service.UsuarioService;
import com.stepmatch.service.ZapatillaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Contexto de la aplicación StepMatch")
class StepMatchApplicationTests {

    @Autowired
    private ApplicationContext contexto;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("El contexto levanta con los servicios y el @ControllerAdvice de sesión")
    void contextoCarga() {
        assertThat(contexto.getBean(ZapatillaService.class)).isNotNull();
        assertThat(contexto.getBean(UsuarioService.class)).isNotNull();
        assertThat(contexto.getBean(UsuarioActualAdvice.class)).isNotNull();
    }

    @Test
    @DisplayName("El PasswordEncoder configurado es BCrypt")
    void passwordEncoderEsBCrypt() {
        assertThat(passwordEncoder).isInstanceOf(BCryptPasswordEncoder.class);
        assertThat(passwordEncoder.encode("StepMatch2026")).startsWith("$2");
    }

    @Test
    @DisplayName("Spring Security registra dos cadenas de filtros: API con JWT y web con formulario")
    void cadenasDeSeguridad() {
        assertThat(contexto.getBeansOfType(SecurityFilterChain.class)).hasSize(2);
        assertThat(contexto.getBean(JwtService.class)).isNotNull();
    }

    @Test
    @DisplayName("La aplicación no registra cargadores automáticos de datos")
    void noRegistraCargadoresAutomaticos() {
        assertThat(contexto.getBeansOfType(CommandLineRunner.class)).isEmpty();
    }
}
