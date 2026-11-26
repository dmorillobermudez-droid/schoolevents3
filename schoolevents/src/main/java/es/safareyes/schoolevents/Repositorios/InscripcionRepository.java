package es.safareyes.schoolevents.Repositorios;

import es.safareyes.schoolevents.DTO.ParticipacionDto;
import es.safareyes.schoolevents.Modelos.Evento;
import es.safareyes.schoolevents.Modelos.Inscripcion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface InscripcionRepository extends JpaRepository<Inscripcion, Long> {

    /** Q5 · proyección de interfaz para el informe mensual. */
    interface MesView {
        String getMes();
        String getCategoria();
        Long getTotal();
    }

    /** Q1 · una inscripción por persona y evento. */
    Optional<Inscripcion> findByUsuarioIdAndEventoId(Long usuarioId, Long eventoId);

    /** Q1 · count: plazas ocupadas (ASISTIRE + ACTIVA). */
    long countByEventoIdAndTipoAndEstado(Long eventoId, Inscripcion.Tipo tipo, Inscripcion.Estado estado);

    /** Q1 · findFirst + OrderBy: el primero de la lista de espera. */
    Optional<Inscripcion> findFirstByEventoIdAndEstadoOrderByFechaSolicitudAsc(Long eventoId, Inscripcion.Estado estado);

    /** Q1 · cuántos hay por delante en la lista de espera. */
    long countByEventoIdAndEstadoAndFechaSolicitudLessThan(Long eventoId, Inscripcion.Estado estado, LocalDateTime fecha);

    /** Q1 · exists: ¿asistió de verdad? */
    boolean existsByEventoIdAndUsuarioIdAndAsistencia(Long eventoId, Long usuarioId, Inscripcion.Asistencia asistencia);

    /** Q1 + Q8 · agenda del estudiante (OrderBy sobre propiedad anidada). */
    @EntityGraph(attributePaths = {"evento", "usuario", "usuario.curso"})
    List<Inscripcion> findByUsuarioIdOrderByEventoFechaInicioAsc(Long usuarioId);

    /** Q6 + Q8 · inscritos de un evento, paginados y con usuario y curso cargados a la vez. */
    @EntityGraph(attributePaths = {"evento", "usuario", "usuario.curso"})
    Page<Inscripcion> findByEventoId(Long eventoId, Pageable pageable);

    /** Todos los inscritos del evento (para avisarles). */
    @EntityGraph(attributePaths = "usuario")
    List<Inscripcion> findByEventoId(Long eventoId);

    /** Q2 · JPQL con JOIN FETCH: quienes tienen plaza (para los recordatorios). */
    @Query("""
            SELECT i FROM Inscripcion i JOIN FETCH i.usuario
            WHERE i.evento.id = :eventoId AND i.tipo = :tipo AND i.estado = :estado
            """)
    List<Inscripcion> findConPlaza(@Param("eventoId") Long eventoId, @Param("tipo") Inscripcion.Tipo tipo,
                                   @Param("estado") Inscripcion.Estado estado);

    /** Q2 + Q5 · JPQL con JOIN + GROUP BY + COUNT proyectado a un record (SELECT new). */
    @Query("""
            SELECT new es.safareyes.schoolevents.DTO.ParticipacionDto(c.nombre, cu.nombre, COUNT(i))
            FROM Inscripcion i JOIN i.evento e JOIN e.categoria c JOIN i.usuario u JOIN u.curso cu
            WHERE e.estado = :estado AND i.asistencia = :asistencia
              AND e.fechaInicio >= :desde AND e.fechaInicio < :hasta
            GROUP BY c.nombre, cu.nombre
            ORDER BY c.nombre, cu.nombre
            """)
    List<ParticipacionDto> participacionPorCategoriaYCurso(@Param("estado") Evento.Estado estado,
                                                           @Param("asistencia") Inscripcion.Asistencia asistencia,
                                                           @Param("desde") LocalDateTime desde,
                                                           @Param("hasta") LocalDateTime hasta);

    /** Q3 · SQL nativo: serie mensual con DATE_TRUNC y COALESCE. */
    @Query(value = """
            SELECT TO_CHAR(DATE_TRUNC('month', e.fecha_inicio), 'YYYY-MM') AS "mes",
                   c.nombre AS "categoria",
                   CAST(COALESCE(COUNT(i.id), 0) AS BIGINT) AS "total"
            FROM inscripciones i
            JOIN eventos e ON e.id = i.evento_id
            JOIN categorias c ON c.id = e.categoria_id
            WHERE e.estado = 'FINALIZADO' AND i.asistencia = 'CONFIRMADA'
              AND e.fecha_inicio >= :desde AND e.fecha_inicio < :hasta
            GROUP BY DATE_TRUNC('month', e.fecha_inicio), c.nombre
            ORDER BY DATE_TRUNC('month', e.fecha_inicio), c.nombre
            """, nativeQuery = true)
    List<MesView> participacionMensual(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
