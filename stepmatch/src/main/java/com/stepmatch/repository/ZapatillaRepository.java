package com.stepmatch.repository;

import com.stepmatch.model.Modalidad;
import com.stepmatch.model.Zapatilla;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ZapatillaRepository extends JpaRepository<Zapatilla, Long> {

    List<Zapatilla> findByTallaAndPieAndEstado(Double talla, String pie, String estado);

    List<Zapatilla> findAllByOrderByFechaPublicacionDesc();

    long countByEstado(String estado);

    @Query("SELECT COUNT(z1) FROM Zapatilla z1, Zapatilla z2 WHERE z1.pie = 'IZQUIERDO' AND z2.pie = 'DERECHO'"
            + " AND z1.talla = z2.talla AND z1.estado = 'DISPONIBLE' AND z2.estado = 'DISPONIBLE'"
            + " AND z1.usuario <> z2.usuario")
    long contarParejasPosibles();

    @Query("SELECT DISTINCT z1.id FROM Zapatilla z1, Zapatilla z2 WHERE z1.pie <> z2.pie"
            + " AND z1.talla = z2.talla AND z1.estado = 'DISPONIBLE' AND z2.estado = 'DISPONIBLE'"
            + " AND z1.usuario <> z2.usuario")
    List<Long> findIdsConPareja();

    @Query("SELECT z FROM Zapatilla z WHERE z.modalidad = :modalidad"
            + " AND z.fechaReserva < :limite AND z.precioFinal = z.precio")
    List<Zapatilla> findGarantiasVencidas(@Param("modalidad") Modalidad modalidad,
                                          @Param("limite") LocalDateTime limite);
}
