package com.stepmatch.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ZapatillaRequest(

        @NotBlank(message = "La marca es obligatoria")
        @Size(max = 100, message = "La marca admite hasta 100 caracteres")
        String marca,

        @NotBlank(message = "El modelo es obligatorio")
        @Size(max = 100, message = "El modelo admite hasta 100 caracteres")
        String modelo,

        @NotNull(message = "La talla es obligatoria")
        @DecimalMin(value = "30.0", message = "Talla mínima permitida: 30")
        @DecimalMax(value = "50.0", message = "Talla máxima permitida: 50")
        Double talla,

        @NotBlank(message = "Selecciona el pie de la zapatilla")
        @Pattern(regexp = "DERECHO|IZQUIERDO", message = "El valor debe ser DERECHO o IZQUIERDO")
        String pie,

        @NotNull(message = "El precio es obligatorio")
        @DecimalMin(value = "0.01", message = "El precio debe ser mayor a cero")
        @DecimalMax(value = "99999999.99", message = "El precio supera el máximo permitido")
        Double precio,

        @Size(max = 500, message = "La descripción admite hasta 500 caracteres")
        String descripcion
) {
}
