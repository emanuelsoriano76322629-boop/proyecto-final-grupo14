package com.stepmatch.security;

import com.stepmatch.model.Usuario;
import com.stepmatch.repository.UsuarioRepository;
import com.stepmatch.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String correo = UsuarioService.normalizarCorreo(username);
        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));

        String rol = usuario.getRol() == null ? Usuario.ROL_USUARIO : usuario.getRol();

        return User.withUsername(usuario.getCorreo())
                .password(usuario.getContrasena())
                .roles(rol)
                .build();
    }
}
