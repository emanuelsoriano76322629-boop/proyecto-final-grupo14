package com.stepmatch.api;

import com.stepmatch.dto.ZapatillaDTO;
import com.stepmatch.dto.ZapatillaRequest;
import com.stepmatch.model.Modalidad;
import com.stepmatch.model.Usuario;
import com.stepmatch.model.Zapatilla;
import com.stepmatch.service.UsuarioService;
import com.stepmatch.service.ZapatillaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestController
@RequestMapping("/api/zapatillas")
@RequiredArgsConstructor
public class ZapatillaApiController {

    private final ZapatillaService zapatillaService;
    private final UsuarioService usuarioService;

    @GetMapping
    public List<ZapatillaDTO> listar() {
        return zapatillaService.listarTodos().stream()
                .map(ZapatillaDTO::desde)
                .toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtener(@PathVariable Long id) {
        Optional<Zapatilla> zapatilla = zapatillaService.buscarPorId(id);
        if (zapatilla.isEmpty()) {
            return noEncontrada();
        }
        return ResponseEntity.ok(ZapatillaDTO.desde(zapatilla.get()));
    }

    @GetMapping("/buscar")
    public ResponseEntity<?> buscar(@RequestParam Double talla, @RequestParam String pie) {
        if (!Zapatilla.DERECHO.equals(pie) && !Zapatilla.IZQUIERDO.equals(pie)) {
            return error(HttpStatus.BAD_REQUEST, "El pie debe ser DERECHO o IZQUIERDO");
        }
        if (talla < 30 || talla > 50 || !esEnteraOMedia(talla)) {
            return error(HttpStatus.BAD_REQUEST, "Ingresa una talla entre 30 y 50, entera o media");
        }
        List<ZapatillaDTO> resultados = zapatillaService.buscarParCompatible(talla, pie).stream()
                .map(ZapatillaDTO::desde)
                .toList();
        return ResponseEntity.ok(resultados);
    }

    @PostMapping
    public ResponseEntity<?> crear(@Valid @RequestBody ZapatillaRequest datos, Principal principal) {
        if (!esEnteraOMedia(datos.talla())) {
            return error(HttpStatus.BAD_REQUEST, "Usa tallas enteras o medias, por ejemplo 40.5");
        }
        Usuario usuario = usuarioActual(principal);

        Zapatilla zapatilla = new Zapatilla();
        copiarDatos(datos, zapatilla);
        zapatilla.setUsuario(usuario);
        zapatilla.setEstado(Zapatilla.DISPONIBLE);

        Zapatilla guardada = zapatillaService.guardar(zapatilla);
        return ResponseEntity.status(HttpStatus.CREATED).body(ZapatillaDTO.desde(guardada));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable Long id, @Valid @RequestBody ZapatillaRequest datos,
                                        Principal principal) {
        Optional<Zapatilla> zapatilla = zapatillaService.buscarPorId(id);
        if (zapatilla.isEmpty()) {
            return noEncontrada();
        }
        if (!zapatilla.get().perteneceA(usuarioActual(principal))) {
            return error(HttpStatus.FORBIDDEN, "Solo puedes modificar tus propias publicaciones");
        }
        if (!esEnteraOMedia(datos.talla())) {
            return error(HttpStatus.BAD_REQUEST, "Usa tallas enteras o medias, por ejemplo 40.5");
        }

        copiarDatos(datos, zapatilla.get());
        Zapatilla guardada = zapatillaService.guardar(zapatilla.get());
        return ResponseEntity.ok(ZapatillaDTO.desde(guardada));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id, Principal principal, HttpServletRequest request) {
        Optional<Zapatilla> zapatilla = zapatillaService.buscarPorId(id);
        if (zapatilla.isEmpty()) {
            return noEncontrada();
        }
        boolean esAdmin = request.isUserInRole("ADMIN");
        if (!esAdmin && !zapatilla.get().perteneceA(usuarioActual(principal))) {
            return error(HttpStatus.FORBIDDEN, "Solo puedes eliminar tus propias publicaciones");
        }
        zapatillaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/adquirir")
    public ResponseEntity<?> adquirir(@PathVariable Long id, @RequestParam Modalidad modalidad,
                                      Principal principal) {
        try {
            Zapatilla adquirida = zapatillaService.adquirir(id, modalidad, usuarioActual(principal));
            return ResponseEntity.ok(ZapatillaDTO.desde(adquirida));
        } catch (IllegalStateException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> datosInvalidos(MethodArgumentNotValidException e) {
        Map<String, String> errores = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(campo -> errores.putIfAbsent(campo.getField(), campo.getDefaultMessage()));
        return ResponseEntity.badRequest().body(errores);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<?> parametroInvalido(MethodArgumentTypeMismatchException e) {
        return error(HttpStatus.BAD_REQUEST, "El parámetro " + e.getName() + " no es válido");
    }

    private Usuario usuarioActual(Principal principal) {
        return usuarioService.buscarPorCorreo(principal.getName()).orElseThrow();
    }

    private static void copiarDatos(ZapatillaRequest datos, Zapatilla zapatilla) {
        zapatilla.setMarca(datos.marca().trim());
        zapatilla.setModelo(datos.modelo().trim());
        zapatilla.setTalla(datos.talla());
        zapatilla.setPie(datos.pie());
        zapatilla.setPrecio(Zapatilla.redondear(datos.precio()));
        zapatilla.setDescripcion(datos.descripcion() == null || datos.descripcion().isBlank()
                ? null : datos.descripcion().trim());
    }

    private static boolean esEnteraOMedia(double talla) {
        double doble = talla * 2;
        return doble == Math.rint(doble);
    }

    private static ResponseEntity<?> noEncontrada() {
        return error(HttpStatus.NOT_FOUND, "La publicación no existe");
    }

    private static ResponseEntity<?> error(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(Map.of("error", mensaje));
    }
}
