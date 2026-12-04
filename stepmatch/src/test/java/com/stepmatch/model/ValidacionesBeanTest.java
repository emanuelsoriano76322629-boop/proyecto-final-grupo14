package com.stepmatch.model;

import com.stepmatch.dto.RegistroForm;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Pruebas unitarias de Bean Validation (JSR-380), sin levantar Spring. */
@DisplayName("Bean Validation de Zapatilla y RegistroForm (informe 5.4)")
class ValidacionesBeanTest {

    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void iniciar() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void cerrar() {
        fabrica.close();
    }

    private static Set<String> mensajes(Object objeto, String campo) {
        return validador.validateProperty(objeto, campo).stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.toSet());
    }

    @Nested
    @DisplayName("Zapatilla")
    class ZapatillaValidaciones {

        private Zapatilla valida() {
            Zapatilla z = new Zapatilla();
            z.setMarca("Nike");
            z.setModelo("Air Max 270");
            z.setTalla(40.5);
            z.setPie("DERECHO");
            z.setPrecio(85.0);
            z.setDescripcion("Usada dos veces");
            return z;
        }

        @Test
        @DisplayName("Una zapatilla completa no tiene errores y nace con estado DISPONIBLE")
        void valida_sinErrores() {
            Zapatilla z = valida();
            assertThat(z.getEstado()).isEqualTo("DISPONIBLE");
            assertThat(validador.validate(z)).isEmpty();
        }

        @ParameterizedTest(name = "marca = \"{0}\"")
        @ValueSource(strings = {"", "   "})
        @DisplayName("@NotBlank en marca: vacía o solo espacios")
        void marcaVacia(String marca) {
            Zapatilla z = valida();
            z.setMarca(marca);
            assertThat(mensajes(z, "marca")).containsExactly("La marca es obligatoria");
        }

        @Test
        @DisplayName("@NotBlank en modelo")
        void modeloVacio() {
            Zapatilla z = valida();
            z.setModelo("");
            assertThat(mensajes(z, "modelo")).containsExactly("El modelo es obligatorio");
        }

        @Test
        @DisplayName("@DecimalMax en talla: 60.0 supera el máximo")
        void tallaMaxima() {
            Zapatilla z = valida();
            z.setTalla(60.0);
            assertThat(mensajes(z, "talla")).containsExactly("Talla máxima permitida: 50");
        }

        @Test
        @DisplayName("@DecimalMin en talla: 29.9 es menor al mínimo")
        void tallaMinima() {
            Zapatilla z = valida();
            z.setTalla(29.9);
            assertThat(mensajes(z, "talla")).containsExactly("Talla mínima permitida: 30");
        }

        @Test
        @DisplayName("@NotNull en talla")
        void tallaNula() {
            Zapatilla z = valida();
            z.setTalla(null);
            assertThat(mensajes(z, "talla")).containsExactly("La talla es obligatoria");
        }

        @ParameterizedTest(name = "talla {0}")
        @ValueSource(doubles = {30.0, 50.0, 40.5})
        @DisplayName("Los límites 30 y 50 del rango son válidos")
        void tallaEnLimites(double talla) {
            Zapatilla z = valida();
            z.setTalla(talla);
            assertThat(mensajes(z, "talla")).isEmpty();
        }

        @ParameterizedTest(name = "pie = {0}")
        @ValueSource(strings = {"AMBOS", "derecho", "IZQ"})
        @DisplayName("@Pattern en pie: solo DERECHO o IZQUIERDO")
        void pieInvalido(String pie) {
            Zapatilla z = valida();
            z.setPie(pie);
            assertThat(mensajes(z, "pie")).containsExactly("El valor debe ser DERECHO o IZQUIERDO");
        }

        @Test
        @DisplayName("@NotBlank en pie")
        void pieNulo() {
            Zapatilla z = valida();
            z.setPie(null);
            assertThat(mensajes(z, "pie")).containsExactly("Selecciona el pie de la zapatilla");
        }

        @ParameterizedTest(name = "precio = {0}")
        @ValueSource(doubles = {0.0, -10.0, 0.001})
        @DisplayName("@DecimalMin en precio: debe ser mayor a cero")
        void precioNoPositivo(double precio) {
            Zapatilla z = valida();
            z.setPrecio(precio);
            assertThat(mensajes(z, "precio")).containsExactly("El precio debe ser mayor a cero");
        }

        @Test
        @DisplayName("@NotNull en precio")
        void precioNulo() {
            Zapatilla z = valida();
            z.setPrecio(null);
            assertThat(mensajes(z, "precio")).containsExactly("El precio es obligatorio");
        }

        @Test
        @DisplayName("Estado fuera de DISPONIBLE / EN_ESPERA / VENDIDO o nulo es inválido")
        void estadoInvalido() {
            Zapatilla z = valida();
            z.setEstado("PERDIDO");
            assertThat(mensajes(z, "estado")).isNotEmpty();
            z.setEstado(null);
            assertThat(mensajes(z, "estado")).isNotEmpty();
            z.setEstado("EN_ESPERA");
            assertThat(mensajes(z, "estado")).isEmpty();
        }
    }

    @Nested
    @DisplayName("RegistroForm")
    class RegistroValidaciones {

        private RegistroForm valido() {
            RegistroForm f = new RegistroForm();
            f.setNombre("Ana Torres");
            f.setCorreo("ana@stepmatch.pe");
            f.setContrasena("StepMatch2026");
            f.setConfirmacion("StepMatch2026");
            return f;
        }

        @Test
        @DisplayName("Un formulario completo no tiene errores")
        void valido_sinErrores() {
            assertThat(validador.validate(valido())).isEmpty();
        }

        @Test
        @DisplayName("Nombre, correo y confirmación vacíos muestran sus mensajes")
        void camposVacios() {
            RegistroForm f = valido();
            f.setNombre(" ");
            f.setCorreo("");
            f.setConfirmacion("");
            assertThat(mensajes(f, "nombre")).containsExactly("Ingresa tu nombre");
            assertThat(mensajes(f, "correo")).contains("Ingresa tu correo");
            assertThat(mensajes(f, "confirmacion")).containsExactly("Confirma tu contraseña");
        }

        @Test
        @DisplayName("@Email en correo")
        void correoInvalido() {
            RegistroForm f = valido();
            f.setCorreo("ana-sin-arroba");
            assertThat(mensajes(f, "correo")).containsExactly("Ingresa un correo válido");
        }

        @Test
        @DisplayName("@Size en contraseña: entre 8 y 72 caracteres (límite de BCrypt)")
        void contrasenaLongitud() {
            RegistroForm f = valido();
            f.setContrasena("1234567");
            assertThat(mensajes(f, "contrasena")).containsExactly("La contraseña debe tener entre 8 y 72 caracteres");
            f.setContrasena("x".repeat(73));
            assertThat(mensajes(f, "contrasena")).containsExactly("La contraseña debe tener entre 8 y 72 caracteres");
            f.setContrasena("12345678");
            assertThat(mensajes(f, "contrasena")).isEmpty();
        }
    }
}
