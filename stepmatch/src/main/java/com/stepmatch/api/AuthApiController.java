package com.stepmatch.api;

import com.stepmatch.dto.LoginRequest;
import com.stepmatch.dto.TokenResponse;
import com.stepmatch.security.JwtService;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthApiController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest datos) {
        Authentication auth;
        try {
            auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(datos.correo(), datos.contrasena()));
        } catch (AuthenticationException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Correo o contraseña incorrectos"));
        }

        UserDetails usuario = (UserDetails) auth.getPrincipal();
        String rol = usuario.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        String token = jwtService.generarToken(usuario);

        return ResponseEntity.ok(new TokenResponse(token, "Bearer", jwtService.getExpiracion() / 1000,
                usuario.getUsername(), rol));
    }
}
