package com.stepmatch.service;

import com.stepmatch.model.Modalidad;
import com.stepmatch.model.Usuario;
import com.stepmatch.model.Zapatilla;
import com.stepmatch.repository.ZapatillaRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ZapatillaService {

    public static final int DIAS_GARANTIA = 4;

    private final ZapatillaRepository zapatillaRepository;
    private final Clock clock;

    @Transactional
    public Zapatilla guardar(Zapatilla z) {
        return zapatillaRepository.save(z);
    }

    @Transactional(readOnly = true)
    public List<Zapatilla> listarTodos() {
        return zapatillaRepository.findAllByOrderByFechaPublicacionDesc();
    }

    @Transactional(readOnly = true)
    public Optional<Zapatilla> buscarPorId(Long id) {
        return id == null ? Optional.empty() : zapatillaRepository.findById(id);
    }

    @Transactional
    public void eliminar(Long id) {
        zapatillaRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public long contarPorEstado(String estado) {
        return zapatillaRepository.countByEstado(estado);
    }

    @Transactional(readOnly = true)
    public long contarParejasPosibles() {
        return zapatillaRepository.contarParejasPosibles();
    }

    @Transactional(readOnly = true)
    public Set<Long> idsConPareja() {
        return new HashSet<>(zapatillaRepository.findIdsConPareja());
    }

    @Transactional(readOnly = true)
    public List<Zapatilla> buscarParCompatible(Double talla, String pie) {
        String pieContrario = Zapatilla.DERECHO.equals(pie) ? Zapatilla.IZQUIERDO : Zapatilla.DERECHO;
        return zapatillaRepository.findByTallaAndPieAndEstado(talla, pieContrario, Zapatilla.DISPONIBLE);
    }

    @Transactional
    public Zapatilla adquirir(Long zapatillaId, Modalidad modalidad, Usuario comprador) {
        if (modalidad == null) {
            throw new IllegalStateException("Elige una modalidad de adquisición.");
        }
        if (comprador == null) {
            throw new IllegalStateException("Inicia sesión para continuar.");
        }
        Zapatilla z = buscarPorId(zapatillaId)
                .orElseThrow(() -> new IllegalStateException("La zapatilla seleccionada ya no existe."));
        if (!Zapatilla.DISPONIBLE.equals(z.getEstado())) {
            throw new IllegalStateException("Esta zapatilla ya no está disponible.");
        }
        if (z.perteneceA(comprador)) {
            throw new IllegalStateException("No puedes adquirir tu propia publicación.");
        }

        switch (modalidad) {
            case INMEDIATA -> {
                z.setEstado(Zapatilla.VENDIDO);
                z.setPrecioFinal(z.getPrecio());
            }
            case ESPERA -> {
                z.setEstado(Zapatilla.EN_ESPERA);
                z.setPrecioFinal(z.getPrecioEspera());
            }
            case GARANTIA -> {
                z.setEstado(Zapatilla.EN_ESPERA);
                z.setPrecioFinal(z.getPrecio());
                z.setFechaReserva(LocalDateTime.now(clock));
            }
        }
        z.setModalidad(modalidad);
        z.setComprador(comprador);
        return zapatillaRepository.save(z);
    }

    @Scheduled(fixedRate = 3_600_000)
    @Transactional
    public int aplicarGarantiasVencidas() {
        return aplicarGarantiasVencidas(LocalDateTime.now(clock));
    }

    @Transactional
    public int aplicarGarantiasVencidas(LocalDateTime ahora) {
        List<Zapatilla> vencidas = zapatillaRepository.findGarantiasVencidas(
                Modalidad.GARANTIA, ahora.minusDays(DIAS_GARANTIA));
        vencidas.forEach(z -> z.setPrecioFinal(z.getPrecioEspera()));
        zapatillaRepository.saveAll(vencidas);
        return vencidas.size();
    }
}
