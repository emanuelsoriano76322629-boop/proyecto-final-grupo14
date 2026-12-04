package com.stepmatch.api;

import com.stepmatch.PruebaIntegracionBase;
import com.stepmatch.model.Usuario;
import com.stepmatch.model.Zapatilla;
import com.stepmatch.security.JwtService;
import io.jsonwebtoken.Jwts;
import java.util.Date;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("API REST protegida con JWT (/api/**)")
class ApiJwtTest extends PruebaIntegracionBase {

    private static final String JSON_ZAPATILLA = """
            {"marca": "Nike", "modelo": "Pegasus 40", "talla": 42, "pie": "DERECHO",
             "precio": 95, "descripcion": "Como nueva"}
            """;

    @Value("${stepmatch.jwt.secret}")
    private String secreto;

    @Nested
    @DisplayName("Login y token")
    class Login {

        @Test
        @DisplayName("Login correcto devuelve un token Bearer que permite consultar el perfil")
        void loginDevuelveToken() throws Exception {
            MvcResult resultado = mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"correo\": \"ana@stepmatch.pe\", \"contrasena\": \"" + CLAVE + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.token").isNotEmpty())
                    .andExpect(jsonPath("$.tipo").value("Bearer"))
                    .andExpect(jsonPath("$.correo").value("ana@stepmatch.pe"))
                    .andExpect(jsonPath("$.rol").value("USUARIO"))
                    .andExpect(jsonPath("$.expiraEnSegundos").value(3600))
                    .andReturn();

            String token = com.jayway.jsonpath.JsonPath.read(resultado.getResponse().getContentAsString(), "$.token");
            assertThat(jwtService.obtenerCorreo(token)).isEqualTo("ana@stepmatch.pe");

            mockMvc.perform(get("/api/usuarios/perfil").header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.nombre").value("Ana Torres"))
                    .andExpect(jsonPath("$.rol").value("USUARIO"))
                    .andExpect(jsonPath("$.contrasena").doesNotExist());
        }

        @Test
        @DisplayName("Login con contraseña incorrecta responde 401")
        void loginIncorrecto() throws Exception {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"correo\": \"ana@stepmatch.pe\", \"contrasena\": \"Otra2026\"}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error").value("Correo o contraseña incorrectos"))
                    .andExpect(jsonPath("$.token").doesNotExist());
        }

        @Test
        @DisplayName("Login sin datos responde 401 y no 500")
        void loginVacio() throws Exception {
            mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("La API no crea sesión HTTP (STATELESS)")
        void sinSesion() throws Exception {
            MvcResult resultado = mockMvc.perform(get("/api/zapatillas").header("Authorization", tokenDe(ana)))
                    .andExpect(status().isOk())
                    .andReturn();

            assertThat(resultado.getRequest().getSession(false)).isNull();
        }
    }

    @Nested
    @DisplayName("Rutas protegidas")
    class RutasProtegidas {

        @Test
        @DisplayName("Sin token responde 401")
        void sinToken() throws Exception {
            mockMvc.perform(get("/api/zapatillas")).andExpect(status().isUnauthorized());
            mockMvc.perform(get("/api/usuarios/perfil")).andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("Un token mal formado responde 401")
        void tokenMalFormado() throws Exception {
            mockMvc.perform(get("/api/zapatillas").header("Authorization", "Bearer abc.def.ghi"))
                    .andExpect(status().isUnauthorized());
            mockMvc.perform(get("/api/zapatillas").header("Authorization", "Bearer "))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("Un token firmado con otra clave responde 401")
        void tokenConOtraClave() throws Exception {
            String falso = Jwts.builder()
                    .subject("ana@stepmatch.pe")
                    .expiration(new Date(System.currentTimeMillis() + 60_000))
                    .signWith(Jwts.SIG.HS256.key().build())
                    .compact();

            mockMvc.perform(get("/api/zapatillas").header("Authorization", "Bearer " + falso))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("Un token vencido responde 401")
        void tokenVencido() throws Exception {
            JwtService servicioVencido = new JwtService(secreto, -1000);
            String vencido = servicioVencido.generarToken(usuarioDetailsService.loadUserByUsername("ana@stepmatch.pe"));

            mockMvc.perform(get("/api/zapatillas").header("Authorization", "Bearer " + vencido))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("El token de un usuario que ya no existe responde 401")
        void usuarioEliminado() throws Exception {
            Usuario carla = crearUsuario("Carla Mendoza", "carla@stepmatch.pe");
            String token = tokenDe(carla);
            usuarioRepository.delete(carla);

            mockMvc.perform(get("/api/zapatillas").header("Authorization", token))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("La sesión web no sirve para la API: sin token responde 401")
        void sesionWebNoSirve() throws Exception {
            mockMvc.perform(get("/api/zapatillas").session(sesionDe(ana)))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("CRUD de zapatillas")
    class Crud {

        @Test
        @DisplayName("GET /api/zapatillas lista las publicaciones sin exponer datos privados del vendedor")
        void listar() throws Exception {
            crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);
            crearZapatilla(luis, "Puma", "Suede", 41.0, "IZQUIERDO", 70);

            mockMvc.perform(get("/api/zapatillas").header("Authorization", tokenDe(ana)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[*].vendedor").isArray())
                    .andExpect(content().string(containsString("Old Skool")))
                    .andExpect(content().string(not(containsString("contrasena"))))
                    .andExpect(content().string(not(containsString("$2"))))
                    .andExpect(content().string(not(containsString("ana@stepmatch.pe"))));
        }

        @Test
        @DisplayName("GET /api/zapatillas/{id} devuelve la publicación o 404")
        void obtener() throws Exception {
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);

            mockMvc.perform(get("/api/zapatillas/{id}", z.getId()).header("Authorization", tokenDe(luis)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.modelo").value("Old Skool"))
                    .andExpect(jsonPath("$.precioEspera").value(68.0))
                    .andExpect(jsonPath("$.vendedor").value("Ana Torres"));

            mockMvc.perform(get("/api/zapatillas/{id}", 999_999L).header("Authorization", tokenDe(luis)))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("GET /api/zapatillas/buscar devuelve el pie contrario disponible")
        void buscar() throws Exception {
            crearZapatilla(ana, "Adidas", "Gazelle", 42.0, "IZQUIERDO", 120);
            crearZapatilla(ana, "Reebok", "Club C", 42.0, "DERECHO", 65);

            mockMvc.perform(get("/api/zapatillas/buscar").param("talla", "42").param("pie", "DERECHO")
                            .header("Authorization", tokenDe(luis)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].modelo").value("Gazelle"));

            mockMvc.perform(get("/api/zapatillas/buscar").param("talla", "42").param("pie", "AMBOS")
                            .header("Authorization", tokenDe(luis)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("POST crea la publicación a nombre del dueño del token e ignora campos no permitidos")
        void crear() throws Exception {
            String json = """
                    {"marca": "Nike", "modelo": "Pegasus 40", "talla": 42, "pie": "DERECHO",
                     "precio": 95, "estado": "VENDIDO", "usuario": {"id": %d}}
                    """.formatted(luis.getId());

            mockMvc.perform(post("/api/zapatillas").header("Authorization", tokenDe(ana))
                            .contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").isNumber())
                    .andExpect(jsonPath("$.estado").value("DISPONIBLE"))
                    .andExpect(jsonPath("$.vendedor").value("Ana Torres"));

            Zapatilla guardada = zapatillaRepository.findAll().get(0);
            assertThat(guardada.getUsuario().getId()).isEqualTo(ana.getId());
            assertThat(guardada.getEstado()).isEqualTo("DISPONIBLE");
        }

        @Test
        @DisplayName("POST sin token no crea nada (401)")
        void crearSinToken() throws Exception {
            mockMvc.perform(post("/api/zapatillas").contentType(MediaType.APPLICATION_JSON).content(JSON_ZAPATILLA))
                    .andExpect(status().isUnauthorized());

            assertThat(zapatillaRepository.count()).isZero();
        }

        @Test
        @DisplayName("POST con datos inválidos responde 400 con el mensaje de cada campo")
        void crearInvalido() throws Exception {
            mockMvc.perform(post("/api/zapatillas").header("Authorization", tokenDe(ana))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"marca\": \"\", \"modelo\": \"X\", \"talla\": 60, \"pie\": \"AMBOS\", \"precio\": 0}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.marca").value("La marca es obligatoria"))
                    .andExpect(jsonPath("$.talla").value("Talla máxima permitida: 50"))
                    .andExpect(jsonPath("$.pie").value("El valor debe ser DERECHO o IZQUIERDO"))
                    .andExpect(jsonPath("$.precio").value("El precio debe ser mayor a cero"));

            assertThat(zapatillaRepository.count()).isZero();
        }

        @Test
        @DisplayName("POST con talla que no es entera ni media responde 400")
        void crearTallaNoMedia() throws Exception {
            mockMvc.perform(post("/api/zapatillas").header("Authorization", tokenDe(ana))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(JSON_ZAPATILLA.replace("\"talla\": 42", "\"talla\": 40.3")))
                    .andExpect(status().isBadRequest());

            assertThat(zapatillaRepository.count()).isZero();
        }

        @Test
        @DisplayName("PUT: el dueño actualiza su publicación; otro usuario recibe 403")
        void actualizar() throws Exception {
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);

            mockMvc.perform(put("/api/zapatillas/{id}", z.getId()).header("Authorization", tokenDe(luis))
                            .contentType(MediaType.APPLICATION_JSON).content(JSON_ZAPATILLA))
                    .andExpect(status().isForbidden());
            assertThat(recargar(z).getMarca()).isEqualTo("Vans");

            mockMvc.perform(put("/api/zapatillas/{id}", z.getId()).header("Authorization", tokenDe(ana))
                            .contentType(MediaType.APPLICATION_JSON).content(JSON_ZAPATILLA))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.marca").value("Nike"));
            assertThat(recargar(z).getModelo()).isEqualTo("Pegasus 40");
            assertThat(recargar(z).getUsuario().getId()).isEqualTo(ana.getId());
        }

        @Test
        @DisplayName("DELETE: otro usuario recibe 403, el dueño elimina (204)")
        void eliminar() throws Exception {
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);

            mockMvc.perform(delete("/api/zapatillas/{id}", z.getId()).header("Authorization", tokenDe(luis)))
                    .andExpect(status().isForbidden());
            assertThat(zapatillaRepository.existsById(z.getId())).isTrue();

            mockMvc.perform(delete("/api/zapatillas/{id}", z.getId()).header("Authorization", tokenDe(ana)))
                    .andExpect(status().isNoContent());
            assertThat(zapatillaRepository.existsById(z.getId())).isFalse();
        }

        @Test
        @DisplayName("DELETE: un ADMIN puede eliminar publicaciones de otros")
        void adminElimina() throws Exception {
            Usuario admin = crearAdmin("Admin StepMatch", "admin@stepmatch.pe");
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);

            mockMvc.perform(delete("/api/zapatillas/{id}", z.getId()).header("Authorization", tokenDe(admin)))
                    .andExpect(status().isNoContent());
            assertThat(zapatillaRepository.existsById(z.getId())).isFalse();
        }

        @Test
        @DisplayName("POST /{id}/adquirir aplica la modalidad; no se puede adquirir la propia")
        void adquirir() throws Exception {
            Zapatilla z = crearZapatilla(ana, "Adidas", "Gazelle", 39.0, "IZQUIERDO", 95);

            mockMvc.perform(post("/api/zapatillas/{id}/adquirir", z.getId()).param("modalidad", "ESPERA")
                            .header("Authorization", tokenDe(ana)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("No puedes adquirir tu propia publicación."));

            mockMvc.perform(post("/api/zapatillas/{id}/adquirir", z.getId()).param("modalidad", "ESPERA")
                            .header("Authorization", tokenDe(luis)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.estado").value("EN_ESPERA"))
                    .andExpect(jsonPath("$.modalidad").value("ESPERA"))
                    .andExpect(jsonPath("$.precioFinal").value(80.75));

            mockMvc.perform(post("/api/zapatillas/{id}/adquirir", z.getId()).param("modalidad", "REGALO")
                            .header("Authorization", tokenDe(luis)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("Rutas de administrador")
    class Admin {

        @Test
        @DisplayName("/api/admin/usuarios: USUARIO recibe 403 y ADMIN recibe la lista sin contraseñas")
        void listarUsuarios() throws Exception {
            Usuario admin = crearAdmin("Admin StepMatch", "admin@stepmatch.pe");

            mockMvc.perform(get("/api/admin/usuarios").header("Authorization", tokenDe(ana)))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/admin/usuarios").header("Authorization", tokenDe(admin)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(3)))
                    .andExpect(jsonPath("$[*].rol").isArray())
                    .andExpect(content().string(not(containsString("contrasena"))))
                    .andExpect(content().string(not(containsString("$2"))));
        }

        @Test
        @DisplayName("Si el ADMIN pierde su rol, su token deja de servir para /api/admin")
        void rolRevocado() throws Exception {
            Usuario admin = crearAdmin("Admin StepMatch", "admin@stepmatch.pe");
            String token = tokenDe(admin);
            admin.setRol(Usuario.ROL_USUARIO);
            usuarioRepository.save(admin);

            mockMvc.perform(get("/api/admin/usuarios").header("Authorization", token))
                    .andExpect(status().isForbidden());
        }
    }
}
