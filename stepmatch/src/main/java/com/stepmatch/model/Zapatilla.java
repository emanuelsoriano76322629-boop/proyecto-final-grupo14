package com.stepmatch.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "zapatilla")
@Getter
@Setter
@NoArgsConstructor
public class Zapatilla {

    public static final String DERECHO = "DERECHO";
    public static final String IZQUIERDO = "IZQUIERDO";

    public static final String DISPONIBLE = "DISPONIBLE";
    public static final String EN_ESPERA = "EN_ESPERA";
    public static final String VENDIDO = "VENDIDO";

    // Descuento de la modalidad "espera de par" (15 %)
    public static final double DESCUENTO_ESPERA = 0.15;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "La marca es obligatoria")
    @Size(max = 100, message = "La marca admite hasta 100 caracteres")
    @Column(nullable = false, length = 100)
    private String marca;

    @NotBlank(message = "El modelo es obligatorio")
    @Size(max = 100, message = "El modelo admite hasta 100 caracteres")
    @Column(nullable = false, length = 100)
    private String modelo;

    @NotNull(message = "La talla es obligatoria")
    @DecimalMin(value = "30.0", message = "Talla mínima permitida: 30")
    @DecimalMax(value = "50.0", message = "Talla máxima permitida: 50")
    @Column(nullable = false, columnDefinition = "DECIMAL(3,1)")
    private Double talla;

    @NotBlank(message = "Selecciona el pie de la zapatilla")
    @Pattern(regexp = "DERECHO|IZQUIERDO", message = "El valor debe ser DERECHO o IZQUIERDO")
    @Column(nullable = false, length = 10)
    private String pie;

    // El tope coincide con DECIMAL(10,2); evita un error de la BD con montos enormes
    @NotNull(message = "El precio es obligatorio")
    @DecimalMin(value = "0.01", message = "El precio debe ser mayor a cero")
    @DecimalMax(value = "99999999.99", message = "El precio supera el máximo permitido")
    @Column(nullable = false, columnDefinition = "DECIMAL(10,2)")
    private Double precio;

    @Size(max = 500, message = "La descripción admite hasta 500 caracteres")
    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @NotNull(message = "El estado es obligatorio")
    @Pattern(regexp = "DISPONIBLE|EN_ESPERA|VENDIDO", message = "Estado no válido")
    @Column(length = 20)
    private String estado = DISPONIBLE;

    @Size(max = 255, message = "La URL de la imagen admite hasta 255 caracteres")
    @Column(name = "imagen_url", length = 255)
    private String imagenUrl;

    @Column(name = "fecha_publicacion")
    private LocalDateTime fechaPublicacion;

    // Propietario de la publicación
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    // Datos de la adquisición (CU-04)
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Modalidad modalidad;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "comprador_id")
    private Usuario comprador;

    @Column(name = "precio_final", columnDefinition = "DECIMAL(10,2)")
    private Double precioFinal;

    // Inicio del plazo de garantía de 4 días
    @Column(name = "fecha_reserva")
    private LocalDateTime fechaReserva;

    @PrePersist
    void alPublicar() {
        if (fechaPublicacion == null) {
            fechaPublicacion = LocalDateTime.now();
        }
        if (estado == null) {
            estado = DISPONIBLE;
        }
    }

    // Precio con descuento de la modalidad de espera
    @Transient
    public Double getPrecioEspera() {
        if (precio == null) {
            return null;
        }
        BigDecimal factor = BigDecimal.ONE.subtract(BigDecimal.valueOf(DESCUENTO_ESPERA));
        return BigDecimal.valueOf(precio).multiply(factor).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public boolean perteneceA(Usuario otro) {
        return otro != null && usuario != null && usuario.getId() != null
                && usuario.getId().equals(otro.getId());
    }

    public static Double redondear(Double monto) {
        return monto == null ? null : BigDecimal.valueOf(monto).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
