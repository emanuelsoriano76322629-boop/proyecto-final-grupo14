package com.stepmatch.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Datos del formulario de registro (CU-01); la confirmación no se persiste
@Getter
@Setter
@NoArgsConstructor
public class RegistroForm {

    @NotBlank(message = "Ingresa tu nombre")
    @Size(max = 100, message = "El nombre admite hasta 100 caracteres")
    private String nombre;

    @NotBlank(message = "Ingresa tu correo")
    @Email(message = "Ingresa un correo válido")
    @Size(max = 150, message = "El correo admite hasta 150 caracteres")
    private String correo;

    @NotBlank(message = "Ingresa una contraseña")
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    private String contrasena;

    @NotBlank(message = "Confirma tu contraseña")
    private String confirmacion;
}
