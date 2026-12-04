package com.stepmatch.service;

import com.stepmatch.dto.RegistroForm;
import com.stepmatch.model.Usuario;
import com.stepmatch.repository.UsuarioRepository;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Usuario registrar(RegistroForm form) {
        String correo = normalizarCorreo(form.getCorreo());
        if (usuarioRepository.existsByCorreo(correo)) {
            throw new CorreoDuplicadoException(correo);
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(form.getNombre().trim());
        usuario.setCorreo(correo);
        usuario.setContrasena(passwordEncoder.encode(form.getContrasena()));
        usuario.setRol(Usuario.ROL_USUARIO);
        try {
            return usuarioRepository.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException e) {
            throw new CorreoDuplicadoException(correo);
        }
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> buscarPorId(Long id) {
        return id == null ? Optional.empty() : usuarioRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> buscarPorCorreo(String correo) {
        if (correo == null) {
            return Optional.empty();
        }
        return usuarioRepository.findByCorreo(normalizarCorreo(correo));
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarTodos() {
        return usuarioRepository.findAllByOrderByFechaRegistroDesc();
    }

    @Transactional
    public Usuario cambiarRol(Usuario usuario, String rol) {
        if (!Usuario.ROL_ADMIN.equals(rol) && !Usuario.ROL_USUARIO.equals(rol)) {
            throw new IllegalArgumentException("Rol no válido");
        }
        usuario.setRol(rol);
        return usuarioRepository.save(usuario);
    }

    public static String normalizarCorreo(String correo) {
        return correo == null ? null : correo.trim().toLowerCase(Locale.ROOT);
    }
}
