package es.safareyes.schoolevents.Repositorios;

import es.safareyes.schoolevents.Modelos.Notificacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    /** Q6 · paginado. */
    Page<Notificacion> findByDestinatarioId(Long destinatarioId, Pageable pageable);

    /** Q6 · paginado con filtro leída / no leída. */
    Page<Notificacion> findByDestinatarioIdAndLeida(Long destinatarioId, boolean leida, Pageable pageable);
}
