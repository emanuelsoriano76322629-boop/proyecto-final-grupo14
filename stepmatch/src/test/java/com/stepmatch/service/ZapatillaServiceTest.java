package com.stepmatch.service;

import com.stepmatch.PruebaIntegracionBase;
import com.stepmatch.model.Modalidad;
import com.stepmatch.model.Usuario;
import com.stepmatch.model.Zapatilla;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("ZapatillaService: CRUD, búsqueda de par, modalidades y garantías")
class ZapatillaServiceTest extends PruebaIntegracionBase {

    @Autowired
    private ZapatillaService zapatillaService;

    @Nested
    @DisplayName("buscarParCompatible(talla, pie) — regla del informe 5.3")
    class BuscarParCompatible {

        @Test
        @DisplayName("Pie DERECHO → devuelve solo IZQUIERDO de la misma talla y DISPONIBLE")
        void derechoDevuelveIzquierdo() {
            Zapatilla esperada = crearZapatilla(ana, "Adidas", "Gazelle Indoor", 42.0, "IZQUIERDO", 120);
            crearZapatilla(ana, "Reebok", "Club C 85", 42.0, "DERECHO", 65);
            crearZapatilla(ana, "Puma", "Suede Classic", 42.0, "IZQUIERDO", 105, "VENDIDO");
            crearZapatilla(ana, "Adidas", "Forum Low", 42.0, "IZQUIERDO", 110, "EN_ESPERA");
            crearZapatilla(ana, "Vans", "Old Skool", 42.5, "IZQUIERDO", 95);

            List<Zapatilla> resultados = zapatillaService.buscarParCompatible(42.0, "DERECHO");

            assertThat(resultados).extracting(Zapatilla::getId).containsExactly(esperada.getId());
        }

        @Test
        @DisplayName("Pie IZQUIERDO → devuelve solo DERECHO de la misma talla y DISPONIBLE")
        void izquierdoDevuelveDerecho() {
            Zapatilla d1 = crearZapatilla(ana, "Reebok", "Club C 85", 40.5, "DERECHO", 65);
            Zapatilla d2 = crearZapatilla(luis, "Vans", "Old Skool", 40.5, "DERECHO", 70);
            crearZapatilla(ana, "Adidas", "Gazelle Indoor", 40.5, "IZQUIERDO", 120);
            crearZapatilla(ana, "Puma", "Suede Classic", 40.0, "DERECHO", 105);

            List<Zapatilla> resultados = zapatillaService.buscarParCompatible(40.5, "IZQUIERDO");

            assertThat(resultados).extracting(Zapatilla::getId).containsExactlyInAnyOrder(d1.getId(), d2.getId());
            assertThat(resultados).allSatisfy(z -> {
                assertThat(z.getPie()).isEqualTo("DERECHO");
                assertThat(z.getTalla()).isEqualTo(40.5);
                assertThat(z.getEstado()).isEqualTo("DISPONIBLE");
            });
        }

        @Test
        @DisplayName("Sin publicaciones compatibles devuelve una lista vacía (no null)")
        void sinResultados() {
            crearZapatilla(ana, "Vans", "Old Skool", 38.0, "IZQUIERDO", 95);

            assertThat(zapatillaService.buscarParCompatible(38.0, "IZQUIERDO")).isNotNull().isEmpty();
        }
    }

    @Nested
    @DisplayName("CRUD (informe 5.2)")
    class Crud {

        @Test
        @DisplayName("guardar asigna id, fecha de publicación y estado DISPONIBLE por defecto")
        void guardar() {
            Zapatilla z = new Zapatilla();
            z.setMarca("Nike");
            z.setModelo("Pegasus 40");
            z.setTalla(41.0);
            z.setPie("DERECHO");
            z.setPrecio(90.0);
            z.setUsuario(ana);

            Zapatilla guardada = zapatillaService.guardar(z);

            assertThat(guardada.getId()).isNotNull();
            assertThat(guardada.getEstado()).isEqualTo("DISPONIBLE");
            assertThat(guardada.getFechaPublicacion()).isNotNull();
            assertThat(zapatillaService.buscarPorId(guardada.getId())).isPresent();
        }

        @Test
        @DisplayName("listarTodos devuelve las publicaciones de la más reciente a la más antigua")
        void listarTodosOrdenado() {
            Zapatilla a = nuevaZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80, "DISPONIBLE");
            a.setFechaPublicacion(LocalDateTime.of(2026, 10, 15, 10, 0));
            Zapatilla b = nuevaZapatilla(ana, "Reebok", "Club C 85", 41.0, "IZQUIERDO", 70, "DISPONIBLE");
            b.setFechaPublicacion(LocalDateTime.of(2026, 10, 22, 10, 0));
            Zapatilla c = nuevaZapatilla(ana, "Puma", "Suede Classic", 39.0, "DERECHO", 60, "DISPONIBLE");
            c.setFechaPublicacion(LocalDateTime.of(2026, 10, 18, 10, 0));
            zapatillaRepository.saveAll(List.of(a, b, c));

            assertThat(zapatillaService.listarTodos()).extracting(Zapatilla::getModelo)
                    .containsExactly("Club C 85", "Suede Classic", "Old Skool");
        }

        @Test
        @DisplayName("buscarPorId de un id inexistente devuelve Optional vacío")
        void buscarPorIdInexistente() {
            assertThat(zapatillaService.buscarPorId(999_999L)).isEmpty();
        }

        @Test
        @DisplayName("eliminar borra la publicación de la BD")
        void eliminar() {
            Zapatilla z = crearZapatilla(ana, "Vans", "Old Skool", 40.0, "DERECHO", 80);

            zapatillaService.eliminar(z.getId());

            assertThat(zapatillaRepository.existsById(z.getId())).isFalse();
        }
    }

    @Nested
    @DisplayName("adquirir(id, modalidad, comprador) — CU-04")
    class Adquirir {

        @ParameterizedTest(name = "{0} → estado {1}, precio final {2}")
        @CsvSource({
                "INMEDIATA, VENDIDO,   110.0",
                "ESPERA,    EN_ESPERA, 93.5",
                "GARANTIA,  EN_ESPERA, 110.0"
        })
        @DisplayName("Cada modalidad fija el estado y el precio final correspondientes")
        void modalidades(Modalidad modalidad, String estado, double precioFinal) {
            Zapatilla z = crearZapatilla(ana, "Nike", "React Infinity Run", 40.5, "IZQUIERDO", 110);

            zapatillaService.adquirir(z.getId(), modalidad, luis);

            Zapatilla actual = recargar(z);
            assertThat(actual.getEstado()).isEqualTo(estado);
            assertThat(actual.getPrecioFinal()).isEqualTo(precioFinal);
            assertThat(actual.getModalidad()).isEqualTo(modalidad);
            assertThat(actual.getComprador().getId()).isEqualTo(luis.getId());
            if (modalidad == Modalidad.GARANTIA) {
                assertThat(actual.getFechaReserva()).isNotNull();
            }
        }

        @Test
        @DisplayName("El propietario no puede adquirir su propia publicación → IllegalStateException")
        void propiaLanzaExcepcion() {
            Zapatilla z = crearZapatilla(ana, "Nike", "React Infinity Run", 40.5, "IZQUIERDO", 110);

            assertThatThrownBy(() -> zapatillaService.adquirir(z.getId(), Modalidad.INMEDIATA, ana))
                    .isInstanceOf(IllegalStateException.class)
                    .satisfies(e -> assertThat(e.getMessage()).isNotBlank());
            assertThat(recargar(z).getEstado()).isEqualTo("DISPONIBLE");
        }

        @ParameterizedTest(name = "estado {0}")
        @ValueSource(strings = {"VENDIDO", "EN_ESPERA"})
        @DisplayName("Una publicación no DISPONIBLE no se puede adquirir → IllegalStateException")
        void noDisponibleLanzaExcepcion(String estado) {
            Zapatilla z = crearZapatilla(ana, "Nike", "React Infinity Run", 40.5, "IZQUIERDO", 110, estado);

            assertThatThrownBy(() -> zapatillaService.adquirir(z.getId(), Modalidad.ESPERA, luis))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(recargar(z).getComprador()).isNull();
        }

        @Test
        @DisplayName("Una publicación inexistente → IllegalStateException")
        void inexistenteLanzaExcepcion() {
            assertThatThrownBy(() -> zapatillaService.adquirir(999_999L, Modalidad.INMEDIATA, luis))
                    .isInstanceOf(IllegalStateException.class);
        }
    }

    @Nested
    @DisplayName("aplicarGarantiasVencidas() — descuento automático a los 4 días")
    class GarantiasVencidas {

        private Zapatilla reservada(Usuario comprador, Modalidad modalidad, double precio,
                                    double precioFinal, int diasDesdeReserva) {
            Zapatilla z = nuevaZapatilla(ana, "Nike", "React Infinity Run", 40.5, "IZQUIERDO", precio, "EN_ESPERA");
            z.setModalidad(modalidad);
            z.setComprador(comprador);
            z.setPrecioFinal(precioFinal);
            z.setFechaReserva(LocalDateTime.now().minusDays(diasDesdeReserva));
            return zapatillaRepository.save(z);
        }

        @Test
        @DisplayName("Solo las garantías con más de 4 días y sin descuento pasan al precio de espera")
        void aplicaSoloALasVencidas() {
            Zapatilla vencida = reservada(luis, Modalidad.GARANTIA, 100.0, 100.0, 6);
            Zapatilla vigente = reservada(luis, Modalidad.GARANTIA, 100.0, 100.0, 2);
            Zapatilla yaDescontada = reservada(luis, Modalidad.GARANTIA, 100.0, 85.0, 8);
            Zapatilla otraModalidad = reservada(luis, Modalidad.ESPERA, 100.0, 100.0, 10);

            int aplicadas = zapatillaService.aplicarGarantiasVencidas();

            assertThat(aplicadas).isEqualTo(1);
            assertThat(recargar(vencida).getPrecioFinal()).isEqualTo(85.0);
            assertThat(recargar(vencida).getEstado()).isEqualTo("EN_ESPERA");
            assertThat(recargar(vigente).getPrecioFinal()).isEqualTo(100.0);
            assertThat(recargar(yaDescontada).getPrecioFinal()).isEqualTo(85.0);
            assertThat(recargar(otraModalidad).getPrecioFinal()).isEqualTo(100.0);
        }

        @Test
        @DisplayName("Es idempotente: una segunda ejecución no vuelve a descontar")
        void idempotente() {
            Zapatilla vencida = reservada(luis, Modalidad.GARANTIA, 95.0, 95.0, 5);

            assertThat(zapatillaService.aplicarGarantiasVencidas()).isEqualTo(1);
            assertThat(zapatillaService.aplicarGarantiasVencidas()).isZero();
            assertThat(recargar(vencida).getPrecioFinal()).isEqualTo(80.75);
        }

        @ParameterizedTest(name = "ahora = {0} → aplicadas {1}")
        @CsvSource({
                "2026-10-24T09:59, 0",
                "2026-10-24T10:00, 0",
                "2026-10-24T10:01, 1",
                "2026-10-30T10:00, 1"
        })
        @DisplayName("Con una fecha fija: el descuento aplica solo pasadas exactamente 4 días desde la reserva")
        void limiteDeCuatroDiasConFechaFija(LocalDateTime ahora, int esperadas) {
            Zapatilla z = reservada(luis, Modalidad.GARANTIA, 100.0, 100.0, 0);
            z.setFechaReserva(LocalDateTime.of(2026, 10, 20, 10, 0));
            zapatillaRepository.save(z);

            assertThat(zapatillaService.aplicarGarantiasVencidas(ahora)).isEqualTo(esperadas);
            assertThat(recargar(z).getPrecioFinal()).isEqualTo(esperadas == 1 ? 85.0 : 100.0);
        }

        @Test
        @DisplayName("Una garantía recién adquirida no se descuenta todavía")
        void garantiaRecienAdquirida() {
            Zapatilla z = crearZapatilla(ana, "Nike", "React Infinity Run", 40.5, "IZQUIERDO", 110);
            zapatillaService.adquirir(z.getId(), Modalidad.GARANTIA, luis);

            assertThat(zapatillaService.aplicarGarantiasVencidas()).isZero();
            assertThat(recargar(z).getPrecioFinal()).isEqualTo(110.0);
        }
    }

    @Nested
    @DisplayName("Precio de espera (descuento del 15 %)")
    class PrecioEspera {

        @ParameterizedTest(name = "S/ {0} → S/ {1}")
        @CsvSource({"95, 80.75", "110, 93.5", "100, 85.0", "75, 63.75"})
        @DisplayName("getPrecioEspera aplica DESCUENTO_ESPERA y redondea a 2 decimales")
        void calculo(double precio, double esperado) {
            Zapatilla z = new Zapatilla();
            z.setPrecio(precio);

            assertThat(Zapatilla.DESCUENTO_ESPERA).isEqualTo(0.15);
            assertThat(z.getPrecioEspera()).isEqualTo(esperado);
        }

        @Test
        @DisplayName("Sin precio, el precio de espera es null")
        void sinPrecio() {
            assertThat(new Zapatilla().getPrecioEspera()).isNull();
        }
    }
}
