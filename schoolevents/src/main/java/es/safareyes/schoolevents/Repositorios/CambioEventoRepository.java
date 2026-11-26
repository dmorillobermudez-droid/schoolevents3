package es.safareyes.schoolevents.Repositorios;

import es.safareyes.schoolevents.Modelos.CambioEvento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CambioEventoRepository extends JpaRepository<CambioEvento, Long> {

    List<CambioEvento> findByEventoIdOrderByFechaDesc(Long eventoId);

    boolean existsByAutorId(Long autorId);
}
