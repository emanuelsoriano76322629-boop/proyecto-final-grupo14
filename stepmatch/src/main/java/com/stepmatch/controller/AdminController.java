package com.stepmatch.controller;

import com.stepmatch.model.Usuario;
import com.stepmatch.model.Zapatilla;
import com.stepmatch.service.UsuarioService;
import com.stepmatch.service.ZapatillaService;
import java.security.Principal;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private static final String REDIRECT_PANEL = "redirect:/admin";

    private final UsuarioService usuarioService;
    private final ZapatillaService zapatillaService;

    @GetMapping
    public String panel(Model model) {
        model.addAttribute("usuarios", usuarioService.listarTodos());
        model.addAttribute("zapatillas", zapatillaService.listarTodos());
        model.addAttribute("totalDisponibles", zapatillaService.contarPorEstado(Zapatilla.DISPONIBLE));
        model.addAttribute("totalEnEspera", zapatillaService.contarPorEstado(Zapatilla.EN_ESPERA));
        model.addAttribute("totalVendidas", zapatillaService.contarPorEstado(Zapatilla.VENDIDO));
        model.addAttribute("parejasPosibles", zapatillaService.contarParejasPosibles());
        return "admin/panel";
    }

    @PostMapping("/usuarios/{id}/rol")
    public String cambiarRol(@PathVariable Long id, @RequestParam String rol,
                             Principal principal, RedirectAttributes attrs) {
        Optional<Usuario> usuario = usuarioService.buscarPorId(id);
        if (usuario.isEmpty()) {
            attrs.addFlashAttribute("error", "El usuario ya no existe.");
            return REDIRECT_PANEL;
        }
        if (usuario.get().getCorreo().equals(principal.getName())) {
            attrs.addFlashAttribute("error", "No puedes cambiar tu propio rol.");
            return REDIRECT_PANEL;
        }
        if (!Usuario.ROL_ADMIN.equals(rol) && !Usuario.ROL_USUARIO.equals(rol)) {
            attrs.addFlashAttribute("error", "El rol seleccionado no es válido.");
            return REDIRECT_PANEL;
        }
        usuarioService.cambiarRol(usuario.get(), rol);
        attrs.addFlashAttribute("mensaje", "Ahora " + usuario.get().getNombre() + " tiene el rol " + rol + ".");
        return REDIRECT_PANEL;
    }

    @PostMapping("/zapatillas/{id}/eliminar")
    public String eliminarZapatilla(@PathVariable Long id, RedirectAttributes attrs) {
        Optional<Zapatilla> zapatilla = zapatillaService.buscarPorId(id);
        if (zapatilla.isEmpty()) {
            attrs.addFlashAttribute("error", "La publicación ya no existe.");
            return REDIRECT_PANEL;
        }
        zapatillaService.eliminar(id);
        attrs.addFlashAttribute("mensaje", "Se eliminó la publicación " + zapatilla.get().getMarca() + " "
                + zapatilla.get().getModelo() + ".");
        return REDIRECT_PANEL;
    }
}
