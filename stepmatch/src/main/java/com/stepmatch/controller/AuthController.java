package com.stepmatch.controller;

import com.stepmatch.dto.RegistroForm;
import com.stepmatch.service.CorreoDuplicadoException;
import com.stepmatch.service.UsuarioService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private static final int MAX_BYTES_CONTRASENA = 72;

    private final UsuarioService usuarioService;

    @InitBinder("registroForm")
    void configurarRegistro(WebDataBinder binder) {
        binder.setAllowedFields("nombre", "correo", "contrasena", "confirmacion");
        binder.registerCustomEditor(String.class, "nombre", new StringTrimmerEditor(true));
        binder.registerCustomEditor(String.class, "correo", new StringTrimmerEditor(true));
    }

    @GetMapping("/registro")
    public String registro(Model model) {
        model.addAttribute("registroForm", new RegistroForm());
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("registroForm") RegistroForm form, BindingResult result) {
        String contrasena = form.getContrasena();
        if (contrasena != null && !result.hasFieldErrors("contrasena")
                && contrasena.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES_CONTRASENA) {
            result.rejectValue("contrasena", "demasiadoLarga",
                    "La contraseña es demasiado larga; usa menos tildes o símbolos especiales");
        }
        if (!result.hasFieldErrors("confirmacion") && !Objects.equals(contrasena, form.getConfirmacion())) {
            result.rejectValue("confirmacion", "noCoincide", "Las contraseñas no coinciden");
        }
        if (result.hasErrors()) {
            return "registro";
        }
        try {
            usuarioService.registrar(form);
        } catch (CorreoDuplicadoException e) {
            result.rejectValue("correo", "duplicado", "Este correo ya está registrado");
            return "registro";
        }
        return "redirect:/login?registrado";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }
}
