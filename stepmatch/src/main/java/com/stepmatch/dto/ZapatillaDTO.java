package com.stepmatch.dto;

import com.stepmatch.model.Zapatilla;
import java.time.LocalDateTime;

public record ZapatillaDTO(
        Long id,
        String marca,
        String modelo,
        Double talla,
        String pie,
        Double precio,
        Double precioEspera,
        String descripcion,
        String estado,
        String imagenUrl,
        LocalDateTime fechaPublicacion,
        String vendedor,
        String modalidad,
        Double precioFinal
) {

    public static ZapatillaDTO desde(Zapatilla z) {
        return new ZapatillaDTO(
                z.getId(),
                z.getMarca(),
                z.getModelo(),
                z.getTalla(),
                z.getPie(),
                z.getPrecio(),
                z.getPrecioEspera(),
                z.getDescripcion(),
                z.getEstado(),
                z.getImagenUrl(),
                z.getFechaPublicacion(),
                z.getUsuario() != null ? z.getUsuario().getNombre() : null,
                z.getModalidad() != null ? z.getModalidad().name() : null,
                z.getPrecioFinal()
        );
    }
}
