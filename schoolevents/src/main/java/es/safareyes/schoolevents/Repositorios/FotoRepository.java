package es.safareyes.schoolevents.Repositorios;

import es.safareyes.schoolevents.Modelos.Foto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FotoRepository extends JpaRepository<Foto, Long> {

    long countByPublicacionId(Long publicacionId);

    /** Última foto de una publicación (para calcular el siguiente orden sin chocar tras un borrado). */
    Optional<Foto> findFirstByPublicacionIdOrderByOrdenDesc(Long publicacionId);

    /** Todas las fotos de un evento, publicación a publicación. */
    List<Foto> findByPublicacionEventoIdOrderByPublicacionIdAscOrdenAsc(Long eventoId);
}
