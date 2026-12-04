package com.stepmatch.controller;

import com.stepmatch.model.Modalidad;
import com.stepmatch.model.Usuario;
import com.stepmatch.model.Zapatilla;
import com.stepmatch.service.ImagenStorageService;
import com.stepmatch.service.UsuarioService;
import com.stepmatch.service.ZapatillaService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.Principal;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/zapatillas")
@RequiredArgsConstructor
public class ZapatillaController {

    private static final String VISTA_FORMULARIO = "zapatillas/nueva";
    private static final String VISTA_BUSCAR = "zapatillas/buscar";
    private static final String REDIRECT_LISTA = "redirect:/zapatillas";

    private final ZapatillaService zapatillaService;
    private final UsuarioService usuarioService;
    private final ImagenStorageService imagenStorageService;

    @InitBinder("zapatilla")
    void configurarFormulario(WebDataBinder binder) {
        binder.setAllowedFields("id", "marca", "modelo", "talla", "pie", "precio", "descripcion");
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("zapatillas", zapatillaService.listarTodos());
        model.addAttribute("idsConPareja", zapatillaService.idsConPareja());
        model.addAttribute("parejasPosibles", zapatillaService.contarParejasPosibles());
        return "zapatillas/lista";
    }

    @GetMapping("/nueva")
    public String nueva(Model model) {
        model.addAttribute("zapatilla", new Zapatilla());
        return VISTA_FORMULARIO;
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Principal principal, Model model, RedirectAttributes attrs) {
        Optional<Usuario> usuario = usuarioActual(principal);
        if (usuario.isEmpty()) {
            return irALogin(attrs);
        }
        Optional<Zapatilla> zapatilla = buscarPropia(id, usuario.get(), attrs);
        if (zapatilla.isEmpty()) {
            return REDIRECT_LISTA;
        }
        model.addAttribute("zapatilla", zapatilla.get());
        return VISTA_FORMULARIO;
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("zapatilla") Zapatilla zapatilla, BindingResult result,
                          @RequestParam(name = "imagen", required = false) MultipartFile imagen,
                          Principal principal, RedirectAttributes attrs) {
        Optional<Usuario> usuario = usuarioActual(principal);
        if (usuario.isEmpty()) {
            return irALogin(attrs);
        }
        Zapatilla existente = null;
        if (zapatilla.getId() != null) {
            Optional<Zapatilla> propia = buscarPropia(zapatilla.getId(), usuario.get(), attrs);
            if (propia.isEmpty()) {
                return REDIRECT_LISTA;
            }
            existente = propia.get();
        }

        if (zapatilla.getTalla() != null && !result.hasFieldErrors("talla")
                && !esEnteraOMedia(zapatilla.getTalla())) {
            result.rejectValue("talla", "talla.media", "Usa tallas enteras o medias, por ejemplo 40.5");
        }
        if (existente != null) {
            zapatilla.setImagenUrl(existente.getImagenUrl());
        }
        if (result.hasErrors()) {
            return VISTA_FORMULARIO;
        }

        if (imagen != null && !imagen.isEmpty()) {
            try {
                zapatilla.setImagenUrl(imagenStorageService.guardar(imagen));
            } catch (IllegalArgumentException e) {
                result.reject("imagen", e.getMessage());
                return VISTA_FORMULARIO;
            } catch (IOException e) {
                throw new UncheckedIOException("No se pudo guardar la imagen de la publicación.", e);
            }
        }

        zapatilla.setPrecio(Zapatilla.redondear(zapatilla.getPrecio()));
        if (existente == null) {
            zapatilla.setUsuario(usuario.get());
            zapatilla.setEstado(Zapatilla.DISPONIBLE);
            zapatillaService.guardar(zapatilla);
            attrs.addFlashAttribute("mensaje", "Zapatilla publicada correctamente");
        } else {
            copiarCamposEditables(zapatilla, existente);
            zapatillaService.guardar(existente);
            attrs.addFlashAttribute("mensaje", "Publicación actualizada correctamente");
        }
        return REDIRECT_LISTA;
    }

    @GetMapping("/buscar")
    public String buscar(@RequestParam(required = false) String talla,
                         @RequestParam(required = false) String pie,
                         Model model) {
        if (estaVacio(talla) && estaVacio(pie)) {
            return VISTA_BUSCAR;
        }
        Double tallaBuscada = leerTalla(talla);
        if (tallaBuscada == null) {
            model.addAttribute("error", "Ingresa una talla entre 30 y 50, entera o media (por ejemplo 40.5).");
        } else if (!Zapatilla.DERECHO.equals(pie) && !Zapatilla.IZQUIERDO.equals(pie)) {
            model.addAttribute("error", "Indica qué zapatilla tienes: DERECHO o IZQUIERDO.");
        } else {
            model.addAttribute("resultados", zapatillaService.buscarParCompatible(tallaBuscada, pie));
        }
        return VISTA_BUSCAR;
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Long id, Principal principal, RedirectAttributes attrs) {
        Optional<Usuario> usuario = usuarioActual(principal);
        if (usuario.isEmpty()) {
            return irALogin(attrs);
        }
        if (buscarPropia(id, usuario.get(), attrs).isEmpty()) {
            return REDIRECT_LISTA;
        }
        zapatillaService.eliminar(id);
        attrs.addFlashAttribute("mensaje", "Publicación eliminada correctamente");
        return REDIRECT_LISTA;
    }

    @PostMapping("/adquirir")
    public String adquirir(@RequestParam(required = false) Long zapatillaId,
                           @RequestParam(required = false) Modalidad modalidad,
                           Principal principal, RedirectAttributes attrs) {
        Optional<Usuario> usuario = usuarioActual(principal);
        if (usuario.isEmpty()) {
            return irALogin(attrs);
        }
        if (zapatillaId == null || modalidad == null) {
            return conError(attrs, "Elige una zapatilla y una modalidad de adquisición.");
        }
        try {
            Zapatilla adquirida = zapatillaService.adquirir(zapatillaId, modalidad, usuario.get());
            attrs.addFlashAttribute("mensaje", mensajeAdquisicion(adquirida));
        } catch (IllegalStateException e) {
            attrs.addFlashAttribute("error", e.getMessage());
        }
        return REDIRECT_LISTA;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String parametroInvalido(RedirectAttributes attrs) {
        return conError(attrs, "La solicitud no es válida. Revisa los datos e inténtalo de nuevo.");
    }

    private Optional<Usuario> usuarioActual(Principal principal) {
        if (principal == null) {
            return Optional.empty();
        }
        return usuarioService.buscarPorCorreo(principal.getName());
    }

    private Optional<Zapatilla> buscarPropia(Long id, Usuario usuario, RedirectAttributes attrs) {
        Optional<Zapatilla> zapatilla = zapatillaService.buscarPorId(id);
        if (zapatilla.isEmpty()) {
            attrs.addFlashAttribute("error", "La publicación ya no existe.");
        } else if (!zapatilla.get().perteneceA(usuario)) {
            attrs.addFlashAttribute("error", "Solo puedes modificar tus propias publicaciones.");
            return Optional.empty();
        }
        return zapatilla;
    }

    private static void copiarCamposEditables(Zapatilla origen, Zapatilla destino) {
        destino.setMarca(origen.getMarca());
        destino.setModelo(origen.getModelo());
        destino.setTalla(origen.getTalla());
        destino.setPie(origen.getPie());
        destino.setPrecio(origen.getPrecio());
        destino.setDescripcion(origen.getDescripcion());
        if (origen.getImagenUrl() != null) {
            destino.setImagenUrl(origen.getImagenUrl());
        }
    }

    private static Double leerTalla(String texto) {
        if (estaVacio(texto)) {
            return null;
        }
        try {
            double talla = Double.parseDouble(texto.trim().replace(',', '.'));
            return talla >= 30 && talla <= 50 && esEnteraOMedia(talla) ? talla : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean esEnteraOMedia(double talla) {
        double doble = talla * 2;
        return doble == Math.rint(doble);
    }

    private static boolean estaVacio(String texto) {
        return texto == null || texto.isBlank();
    }

    private static String mensajeAdquisicion(Zapatilla z) {
        String nombre = z.getMarca() + " " + z.getModelo();
        String precio = soles(z.getPrecioFinal());
        return switch (z.getModalidad()) {
            case INMEDIATA -> "Compra confirmada: " + nombre + " por " + precio + ".";
            case ESPERA -> "Reserva en espera de par confirmada: " + nombre + " por " + precio + ".";
            case GARANTIA -> "Reserva con garantía confirmada: " + nombre + " por " + precio
                    + ". Si no hay match en " + ZapatillaService.DIAS_GARANTIA + " días pagarás "
                    + soles(z.getPrecioEspera()) + ".";
        };
    }

    private static String soles(Double monto) {
        return String.format(Locale.ROOT, "S/ %.2f", monto);
    }

    private static String irALogin(RedirectAttributes attrs) {
        attrs.addFlashAttribute("error", "Inicia sesión para continuar.");
        return "redirect:/login";
    }

    private static String conError(RedirectAttributes attrs, String mensaje) {
        attrs.addFlashAttribute("error", mensaje);
        return REDIRECT_LISTA;
    }
}
