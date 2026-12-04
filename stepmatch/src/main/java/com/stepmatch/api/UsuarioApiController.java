package com.stepmatch.api;

import com.stepmatch.dto.UsuarioDTO;
import com.stepmatch.service.UsuarioService;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UsuarioApiController {

    private final UsuarioService usuarioService;

    @GetMapping("/usuarios/perfil")
    public ResponseEntity<UsuarioDTO> perfil(Principal principal) {
        return usuarioService.buscarPorCorreo(principal.getName())
                .map(usuario -> ResponseEntity.ok(UsuarioDTO.desde(usuario)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/admin/usuarios")
    public List<UsuarioDTO> listarUsuarios() {
        return usuarioService.listarTodos().stream()
                .map(UsuarioDTO::desde)
                .toList();
    }
}
