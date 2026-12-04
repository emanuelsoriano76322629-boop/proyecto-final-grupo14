package com.stepmatch.controller;

import com.stepmatch.model.Usuario;
import com.stepmatch.service.UsuarioService;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(basePackages = "com.stepmatch.controller")
@RequiredArgsConstructor
public class UsuarioActualAdvice {

    private final UsuarioService usuarioService;

    @ModelAttribute("usuarioActual")
    public Usuario usuarioActual(Principal principal) {
        if (principal == null) {
            return null;
        }
        return usuarioService.buscarPorCorreo(principal.getName()).orElse(null);
    }
}
