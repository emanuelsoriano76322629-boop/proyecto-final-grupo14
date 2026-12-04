package com.stepmatch.dto;

public record TokenResponse(String token, String tipo, long expiraEnSegundos, String correo, String rol) {
}
