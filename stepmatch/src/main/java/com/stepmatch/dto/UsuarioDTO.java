package com.stepmatch.dto;

import com.stepmatch.model.Usuario;
import java.time.LocalDateTime;

public record UsuarioDTO(Long id, String nombre, String correo, String rol, LocalDateTime fechaRegistro) {

    public static UsuarioDTO desde(Usuario u) {
        return new UsuarioDTO(u.getId(), u.getNombre(), u.getCorreo(), u.getRol(), u.getFechaRegistro());
    }
}
