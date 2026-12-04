package com.stepmatch.service;

import com.stepmatch.PruebaIntegracionBase;
import com.stepmatch.dto.RegistroForm;
import com.stepmatch.model.Usuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("UsuarioService: registro con BCrypt, roles y carga de usuarios")
class UsuarioServiceTest extends PruebaIntegracionBase {

    @Autowired
    private UsuarioService usuarioService;

    private static RegistroForm formulario(String nombre, String correo, String contrasena) {
        RegistroForm f = new RegistroForm();
        f.setNombre(nombre);
        f.setCorreo(correo);
        f.setContrasena(contrasena);
        f.setConfirmacion(contrasena);
        return f;
    }

    @Test
    @DisplayName("registrar guarda el hash BCrypt (no la contraseña plana) y normaliza el correo")
    void registrar() {
        Usuario carla = usuarioService.registrar(formulario("Carla Mendoza", "  Carla@StepMatch.PE ", "Segura2026"));

        assertThat(carla.getId()).isNotNull();
        assertThat(carla.getCorreo()).isEqualTo("carla@stepmatch.pe");
        assertThat(carla.getFechaRegistro()).isNotNull();
        assertThat(carla.getContrasena()).startsWith("$2").isNotEqualTo("Segura2026");
        assertThat(passwordEncoder.matches("Segura2026", carla.getContrasena())).isTrue();
    }

    @Test
    @DisplayName("Dos registros con la misma contraseña producen hashes distintos (sal aleatoria)")
    void hashConSal() {
        Usuario u1 = usuarioService.registrar(formulario("Carla Mendoza", "carla@stepmatch.pe", "Segura2026"));
        Usuario u2 = usuarioService.registrar(formulario("Diego Paredes", "diego@stepmatch.pe", "Segura2026"));

        assertThat(u1.getContrasena()).isNotEqualTo(u2.getContrasena());
    }

    @Test
    @DisplayName("registrar con un correo existente lanza CorreoDuplicadoException")
    void registrarDuplicado() {
        assertThatThrownBy(() -> usuarioService.registrar(formulario("Ana Bis", "ana@stepmatch.pe", "Segura2026")))
                .isInstanceOf(CorreoDuplicadoException.class);
        assertThat(usuarioRepository.count()).isEqualTo(2);
    }

    @Test
    @DisplayName("El duplicado se detecta sin distinguir mayúsculas ni espacios")
    void registrarDuplicadoNormalizado() {
        assertThatThrownBy(() -> usuarioService.registrar(formulario("Ana Bis", " ANA@StepMatch.pe ", "Segura2026")))
                .isInstanceOf(CorreoDuplicadoException.class);
    }

    @Test
    @DisplayName("Un usuario nuevo se registra con el rol USUARIO")
    void registrarConRolUsuario() {
        Usuario carla = usuarioService.registrar(formulario("Carla Mendoza", "carla@stepmatch.pe", "Segura2026"));

        assertThat(carla.getRol()).isEqualTo(Usuario.ROL_USUARIO);
        assertThat(carla.esAdmin()).isFalse();
    }

    @Test
    @DisplayName("buscarPorCorreo normaliza el correo (mayúsculas y espacios)")
    void buscarPorCorreoNormalizado() {
        assertThat(usuarioService.buscarPorCorreo("  LUIS@stepmatch.PE "))
                .hasValueSatisfying(u -> assertThat(u.getId()).isEqualTo(luis.getId()));
        assertThat(usuarioService.buscarPorCorreo("nadie@stepmatch.pe")).isEmpty();
        assertThat(usuarioService.buscarPorCorreo(null)).isEmpty();
    }

    @Test
    @DisplayName("cambiarRol asigna ADMIN y rechaza roles desconocidos")
    void cambiarRol() {
        usuarioService.cambiarRol(luis, Usuario.ROL_ADMIN);
        assertThat(usuarioRepository.findById(luis.getId()).orElseThrow().getRol()).isEqualTo(Usuario.ROL_ADMIN);

        assertThatThrownBy(() -> usuarioService.cambiarRol(luis, "SUPERUSUARIO"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("UsuarioDetailsService carga el usuario con su rol para Spring Security")
    void cargarUsuarioParaSpringSecurity() {
        var detalles = usuarioDetailsService.loadUserByUsername(" ANA@stepmatch.pe");

        assertThat(detalles.getUsername()).isEqualTo("ana@stepmatch.pe");
        assertThat(detalles.getPassword()).startsWith("$2");
        assertThat(detalles.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_USUARIO");
        assertThatThrownBy(() -> usuarioDetailsService.loadUserByUsername("nadie@stepmatch.pe"))
                .isInstanceOf(org.springframework.security.core.userdetails.UsernameNotFoundException.class);
    }

    @Test
    @DisplayName("buscarPorId devuelve el usuario o vacío si no existe")
    void buscarPorId() {
        assertThat(usuarioService.buscarPorId(ana.getId()))
                .hasValueSatisfying(u -> assertThat(u.getNombre()).isEqualTo("Ana Torres"));
        assertThat(usuarioService.buscarPorId(999_999L)).isEmpty();
    }
}
