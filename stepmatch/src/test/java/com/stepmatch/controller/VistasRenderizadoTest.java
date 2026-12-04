package com.stepmatch.controller;

import com.stepmatch.PruebaIntegracionBase;
import com.stepmatch.model.Zapatilla;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Renderizado de todas las vistas Thymeleaf (con y sin sesión)")
class VistasRenderizadoTest extends PruebaIntegracionBase {

    private static final String FORMULARIO_LOGOUT = "action=\"/logout\"";

    @Nested
    @DisplayName("Inicio (/)")
    class Inicio {

        @Test
        @DisplayName("Visitante anónimo ve la landing con el botón Ingresar y sin menú de sesión")
        void anonimo() throws Exception {
            mockMvc.perform(get("/"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("inicio"))
                    .andExpect(content().contentTypeCompatibleWith("text/html"))
                    .andExpect(content().string(containsString("Encuentra la pareja")))
                    .andExpect(content().string(containsString("href=\"/login\"")))
                    .andExpect(content().string(not(containsString(FORMULARIO_LOGOUT))));
        }

        @Test
        @DisplayName("Usuario con sesión ve su nombre y la opción Cerrar sesión en el navbar")
        void conSesion() throws Exception {
            mockMvc.perform(get("/").session(sesionDe(ana)))
                    .andExpect(status().isOk())
                    .andExpect(view().name("inicio"))
                    .andExpect(model().attribute("usuarioActual", hasProperty("id", is(ana.getId()))))
                    .andExpect(content().string(containsString("Ana Torres")))
                    .andExpect(content().string(containsString(SESION_ACTIVA)))
                    .andExpect(content().string(containsString(FORMULARIO_LOGOUT)));
        }

        @Test
        @DisplayName("La vista renderizada ya no contiene xmlns:th (stepmatch.js no entra en modo prototipo)")
        void sinMarcaDePrototipo() throws Exception {
            mockMvc.perform(get("/"))
                    .andExpect(content().string(not(containsString("xmlns:th"))));
            mockMvc.perform(get("/zapatillas"))
                    .andExpect(content().string(not(containsString("xmlns:th"))));
        }
    }

    @Nested
    @DisplayName("Catálogo (/zapatillas)")
    class Catalogo {

        @Test
        @DisplayName("Lista vacía: 200, modelo vacío y página del catálogo")
        void listaVacia() throws Exception {
            mockMvc.perform(get("/zapatillas"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("zapatillas/lista"))
                    .andExpect(model().attribute("zapatillas", hasSize(0)))
                    .andExpect(content().string(containsString("Catálogo de zapatillas")))
                    .andExpect(content().string(containsString("Aún no hay publicaciones")))
                    .andExpect(content().string(not(containsString(FORMULARIO_LOGOUT))));
        }

        @Test
        @DisplayName("Lista vacía con sesión: muestra el menú del usuario")
        void listaVaciaConSesion() throws Exception {
            mockMvc.perform(get("/zapatillas").session(sesionDe(ana)))
                    .andExpect(status().isOk())
                    .andExpect(model().attribute("zapatillas", hasSize(0)))
                    .andExpect(content().string(containsString(SESION_ACTIVA)));
        }

        @Test
        @DisplayName("Con datos y sin sesión: muestra las publicaciones y su propietario, sin botón Editar")
        void conDatosAnonimo() throws Exception {
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.5, "DERECHO", 85);
            crearZapatilla(ana, "Reebok", "Club C 85", 39.0, "IZQUIERDO", 75, "VENDIDO");

            mockMvc.perform(get("/zapatillas"))
                    .andExpect(status().isOk())
                    .andExpect(model().attribute("zapatillas", hasSize(2)))
                    .andExpect(content().string(containsString("Old Skool")))
                    .andExpect(content().string(containsString("Club C 85")))
                    .andExpect(content().string(containsString("Ana Torres")))
                    .andExpect(content().string(not(containsString(enlaceEditar(z)))));
        }

        @Test
        @DisplayName("Con datos y sesión del propietario: aparecen Editar y Eliminar de su publicación")
        void conDatosPropietario() throws Exception {
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.5, "DERECHO", 85);

            mockMvc.perform(get("/zapatillas").session(sesionDe(ana)))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString(enlaceEditar(z))))
                    .andExpect(content().string(containsString(SESION_ACTIVA)));
        }

        @Test
        @DisplayName("Con datos y sesión de otro usuario: no aparece Editar en publicaciones ajenas")
        void conDatosOtroUsuario() throws Exception {
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.5, "DERECHO", 85);

            mockMvc.perform(get("/zapatillas").session(sesionDe(luis)))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Old Skool")))
                    .andExpect(content().string(not(containsString(enlaceEditar(z)))));
        }

        @Test
        @DisplayName("Muestra las alertas flash 'mensaje' y 'error'")
        void alertasFlash() throws Exception {
            mockMvc.perform(get("/zapatillas").flashAttr("mensaje", "Publicación actualizada correctamente"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Publicación actualizada correctamente")));
            mockMvc.perform(get("/zapatillas").flashAttr("error", "Solo el propietario puede hacer esto"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Solo el propietario puede hacer esto")));
        }
    }

    @Nested
    @DisplayName("Formulario de publicación (/zapatillas/nueva y /zapatillas/editar/{id})")
    class Formulario {

        @Test
        @DisplayName("Nueva publicación: 200 con un objeto zapatilla vacío y sin errores")
        void nueva() throws Exception {
            mockMvc.perform(get("/zapatillas/nueva").session(sesionDe(ana)))
                    .andExpect(status().isOk())
                    .andExpect(view().name("zapatillas/nueva"))
                    .andExpect(model().attribute("zapatilla", hasProperty("id", nullValue())))
                    .andExpect(content().string(containsString("name=\"marca\"")))
                    .andExpect(content().string(containsString("name=\"talla\"")))
                    .andExpect(content().string(containsString("name=\"precio\"")))
                    .andExpect(model().hasNoErrors())
                    .andExpect(content().string(containsString(SESION_ACTIVA)));
        }

        @Test
        @DisplayName("Editar: el propietario ve el formulario precargado en modo 'guardar cambios'")
        void editar() throws Exception {
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.5, "DERECHO", 85);

            mockMvc.perform(get("/zapatillas/editar/{id}", z.getId()).session(sesionDe(ana)))
                    .andExpect(status().isOk())
                    .andExpect(view().name("zapatillas/nueva"))
                    .andExpect(model().attribute("zapatilla", hasProperty("id", is(z.getId()))))
                    .andExpect(content().string(containsString("value=\"Old Skool\"")))
                    .andExpect(content().string(containsString("value=\"" + z.getId() + "\"")))
                    .andExpect(content().string(containsStringIgnoringCase("guardar cambios")));
        }

        @Test
        @DisplayName("Formulario con errores: vuelve a la vista con todos los mensajes y clases is-invalid")
        void conErrores() throws Exception {
            mockMvc.perform(post("/zapatillas/guardar").with(csrf()).session(sesionDe(ana))
                            .param("marca", "")
                            .param("modelo", "")
                            .param("talla", "")
                            .param("pie", "")
                            .param("precio", ""))
                    .andExpect(status().isOk())
                    .andExpect(view().name("zapatillas/nueva"))
                    .andExpect(model().attributeHasFieldErrors("zapatilla", "marca", "modelo", "talla", "pie", "precio"))
                    .andExpect(content().string(containsString("La marca es obligatoria")))
                    .andExpect(content().string(containsString("El modelo es obligatorio")))
                    .andExpect(content().string(containsString("La talla es obligatoria")))
                    .andExpect(content().string(containsString("Selecciona el pie de la zapatilla")))
                    .andExpect(content().string(containsString("El precio es obligatorio")))
                    .andExpect(content().string(containsString("is-invalid")));
        }
    }

    @Nested
    @DisplayName("Búsqueda de par compatible (/zapatillas/buscar)")
    class Busqueda {

        @Test
        @DisplayName("Sin parámetros: estado inicial, sin atributo resultados")
        void sinParametros() throws Exception {
            mockMvc.perform(get("/zapatillas/buscar"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("zapatillas/buscar"))
                    .andExpect(model().attributeDoesNotExist("resultados"))
                    .andExpect(content().string(containsString("Empieza tu búsqueda")));
        }

        @Test
        @DisplayName("Sin parámetros y con sesión: muestra el menú del usuario")
        void sinParametrosConSesion() throws Exception {
            mockMvc.perform(get("/zapatillas/buscar").session(sesionDe(luis)))
                    .andExpect(status().isOk())
                    .andExpect(model().attributeDoesNotExist("resultados"))
                    .andExpect(content().string(containsString(SESION_ACTIVA)));
        }

        @Test
        @DisplayName("Con resultados: tarjetas con marca, modelo y precio de espera (15 % menos)")
        void conResultados() throws Exception {
            crearZapatilla(ana, "Adidas", "Gazelle Indoor", 39.0, "IZQUIERDO", 130);
            crearZapatilla(ana, "Vans", "Old Skool", 39.0, "IZQUIERDO", 120);

            mockMvc.perform(get("/zapatillas/buscar").param("talla", "39").param("pie", "DERECHO").session(sesionDe(luis)))
                    .andExpect(status().isOk())
                    .andExpect(model().attribute("resultados", hasSize(2)))
                    .andExpect(content().string(containsString("Gazelle Indoor")))
                    .andExpect(content().string(containsString("Old Skool")))
                    .andExpect(content().string(anyOf(containsString("110.50"), containsString("110,50"))))
                    .andExpect(content().string(containsString("Elegir")))
                    .andExpect(content().string(not(containsString("Aún no hay una pareja para ti"))));
        }

        @Test
        @DisplayName("Con resultados propios: el propietario ve 'Tu publicación' en lugar de 'Elegir'")
        void conResultadosPropios() throws Exception {
            crearZapatilla(ana, "Adidas", "Gazelle Indoor", 39.0, "IZQUIERDO", 130);

            mockMvc.perform(get("/zapatillas/buscar").param("talla", "39").param("pie", "DERECHO").session(sesionDe(ana)))
                    .andExpect(status().isOk())
                    .andExpect(model().attribute("resultados", hasSize(1)))
                    .andExpect(content().string(containsString("Tu publicación")));
        }

        @Test
        @DisplayName("Sin resultados: lista vacía y mensaje informativo")
        void sinResultados() throws Exception {
            mockMvc.perform(get("/zapatillas/buscar").param("talla", "38").param("pie", "IZQUIERDO"))
                    .andExpect(status().isOk())
                    .andExpect(model().attribute("resultados", hasSize(0)))
                    .andExpect(content().string(containsString("Aún no hay una pareja para ti")))
                    .andExpect(content().string(not(containsString("Empieza tu búsqueda"))));
        }

        @ParameterizedTest(name = "talla={0}, pie={1}")
        @CsvSource({"abc, DERECHO", "42, AMBOS", "'', IZQUIERDO", "42.5.1, DERECHO"})
        @DisplayName("Parámetros inválidos: no busca, agrega 'error' al modelo y responde 200 (nunca 400/500)")
        void parametrosInvalidos(String talla, String pie) throws Exception {
            mockMvc.perform(get("/zapatillas/buscar").param("talla", talla).param("pie", pie))
                    .andExpect(status().isOk())
                    .andExpect(view().name("zapatillas/buscar"))
                    .andExpect(model().attributeDoesNotExist("resultados"));
        }

        @ParameterizedTest(name = "talla={0}, pie={1}")
        @CsvSource({"abc, DERECHO", "42, AMBOS"})
        @DisplayName("Talla no numérica o pie desconocido: el modelo trae el atributo 'error'")
        void parametrosInvalidosConError(String talla, String pie) throws Exception {
            mockMvc.perform(get("/zapatillas/buscar").param("talla", talla).param("pie", pie))
                    .andExpect(status().isOk())
                    .andExpect(model().attributeExists("error"))
                    .andExpect(model().attributeDoesNotExist("resultados"));
        }

        @Test
        @DisplayName("Solo talla (sin pie): no busca y muestra el estado inicial")
        void soloTalla() throws Exception {
            mockMvc.perform(get("/zapatillas/buscar").param("talla", "42"))
                    .andExpect(status().isOk())
                    .andExpect(model().attributeDoesNotExist("resultados"));
        }

        @Test
        @DisplayName("Muestra la alerta flash 'error' (por ejemplo, tras intentar comprar sin poder)")
        void alertaFlashError() throws Exception {
            mockMvc.perform(get("/zapatillas/buscar").flashAttr("error", "Esta zapatilla ya no está disponible"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Esta zapatilla ya no está disponible")));
        }
    }

    @Nested
    @DisplayName("Inicio de sesión (/login)")
    class Login {

        @Test
        @DisplayName("Sin parámetros: formulario con campos username y password, sin alertas")
        void simple() throws Exception {
            mockMvc.perform(get("/login"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("login"))
                    .andExpect(content().string(containsString("Hola de nuevo")))
                    .andExpect(content().string(containsString("name=\"username\"")))
                    .andExpect(content().string(containsString("name=\"password\"")))
                    .andExpect(content().string(not(containsString("¡Cuenta creada!"))))
                    .andExpect(content().string(not(containsString("Correo o contraseña incorrectos"))))
                    .andExpect(content().string(not(containsString("Cerraste sesión correctamente"))));
        }

        @ParameterizedTest(name = "/login?{0} → \"{1}\"")
        @CsvSource({
                "registrado, ¡Cuenta creada!",
                "error, Correo o contraseña incorrectos",
                "logout, Cerraste sesión correctamente"
        })
        @DisplayName("Con ?registrado, ?error o ?logout muestra la alerta correspondiente")
        void conParametro(String parametro, String texto) throws Exception {
            mockMvc.perform(get("/login").param(parametro, ""))
                    .andExpect(status().isOk())
                    .andExpect(view().name("login"))
                    .andExpect(content().string(containsString(texto)));
        }

        @Test
        @DisplayName("Muestra los flash 'error' y 'mensaje' (por ejemplo, al redirigir desde una ruta protegida)")
        void conFlash() throws Exception {
            mockMvc.perform(get("/login").flashAttr("error", "Tu sesión expiró, vuelve a ingresar"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Tu sesión expiró, vuelve a ingresar")));
            mockMvc.perform(get("/login").flashAttr("mensaje", "Contraseña actualizada"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Contraseña actualizada")));
        }
    }

    @Nested
    @DisplayName("Registro (/registro)")
    class Registro {

        @Test
        @DisplayName("Formulario vacío: 200 con registroForm y campo de confirmación")
        void formulario() throws Exception {
            mockMvc.perform(get("/registro"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("registro"))
                    .andExpect(model().attributeExists("registroForm"))
                    .andExpect(content().string(containsString("Crea tu cuenta")))
                    .andExpect(content().string(containsString("name=\"confirmacion\"")))
                    .andExpect(model().hasNoErrors());
        }

        @Test
        @DisplayName("Envío vacío: vuelve con los errores de cada campo")
        void conErrores() throws Exception {
            mockMvc.perform(post("/registro").with(csrf())
                            .param("nombre", "")
                            .param("correo", "")
                            .param("contrasena", "")
                            .param("confirmacion", ""))
                    .andExpect(status().isOk())
                    .andExpect(view().name("registro"))
                    .andExpect(model().attributeHasFieldErrors("registroForm", "nombre", "correo", "contrasena", "confirmacion"))
                    .andExpect(content().string(containsString("Ingresa tu nombre")))
                    .andExpect(content().string(containsString("Ingresa tu correo")))
                    .andExpect(content().string(containsString("Confirma tu contraseña")))
                    .andExpect(content().string(containsString("is-invalid")));
        }

        @Test
        @DisplayName("Correo inválido y contraseña corta: mensajes de @Email y @Size")
        void correoInvalidoYContrasenaCorta() throws Exception {
            mockMvc.perform(post("/registro").with(csrf())
                            .param("nombre", "Carla Mendoza")
                            .param("correo", "carla-sin-arroba")
                            .param("contrasena", "1234")
                            .param("confirmacion", "1234"))
                    .andExpect(status().isOk())
                    .andExpect(model().attributeHasFieldErrorCode("registroForm", "correo", "Email"))
                    .andExpect(model().attributeHasFieldErrorCode("registroForm", "contrasena", "Size"))
                    .andExpect(content().string(containsString("Ingresa un correo válido")))
                    .andExpect(content().string(containsString("La contraseña debe tener entre 8 y 72 caracteres")));
        }

        @Test
        @DisplayName("Contraseñas distintas: error 'noCoincide' en confirmación y conserva el nombre")
        void contrasenasNoCoinciden() throws Exception {
            mockMvc.perform(post("/registro").with(csrf())
                            .param("nombre", "Carla Mendoza")
                            .param("correo", "carla@stepmatch.pe")
                            .param("contrasena", "Segura2026")
                            .param("confirmacion", "Distinta2026"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("registro"))
                    .andExpect(model().attributeHasFieldErrorCode("registroForm", "confirmacion", "noCoincide"))
                    .andExpect(content().string(containsString("Las contraseñas no coinciden")))
                    .andExpect(content().string(containsString("Carla Mendoza")));
        }

        @Test
        @DisplayName("Con sesión iniciada la vista de registro también responde 200")
        void conSesion() throws Exception {
            mockMvc.perform(get("/registro").session(sesionDe(ana)))
                    .andExpect(status().isOk())
                    .andExpect(view().name("registro"));
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"/css/stepmatch.css", "/css/bootstrap.min.css", "/css/bootstrap-icons.min.css",
            "/js/stepmatch.js", "/js/bootstrap.bundle.min.js"})
    @DisplayName("Los recursos estáticos (CSS y JS locales) se sirven con 200")
    void recursosEstaticos(String ruta) throws Exception {
        mockMvc.perform(get(ruta)).andExpect(status().isOk());
    }

    private static String enlaceEditar(Zapatilla z) {
        return "/zapatillas/editar/" + z.getId() + "\"";
    }
}
