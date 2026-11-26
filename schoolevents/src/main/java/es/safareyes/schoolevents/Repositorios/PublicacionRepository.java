package es.safareyes.schoolevents.Repositorios;

import es.safareyes.schoolevents.Modelos.Publicacion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PublicacionRepository extends JpaRepository<Publicacion, Long> {

    /** Q8 · publicaciones con fotos y autor en UNA consulta (sin N+1). */
    @EntityGraph(attributePaths = {"fotos", "autor"})
    List<Publicacion> findByEventoIdOrderByCreadaEnDesc(Long eventoId);

    boolean existsByAutorId(Long autorId);
}
