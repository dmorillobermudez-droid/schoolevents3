package es.safareyes.schoolevents.Repositorios;

import es.safareyes.schoolevents.Modelos.Evento;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EventoRepository extends JpaRepository<Evento, Long>, JpaSpecificationExecutor<Evento> {

    /** Q5 · proyección de interfaz (solo las columnas del calendario). */
    interface CalendarioView {
        Long getId();
        String getTitulo();
        String getDia();        // yyyy-MM-dd
        String getHora();       // HH:mm
        String getCategoria();
        String getLugar();
    }

    /** Q7 + Q6 + Q8 · filtros dinámicos (Specification), paginado y con lugar/categoría/organizador en la misma consulta. */
    @Override
    @EntityGraph(attributePaths = {"lugar", "categoria", "organizador"})
    Page<Evento> findAll(Specification<Evento> spec, Pageable pageable);

    /** Q8 · detalle completo en una sola consulta. */
    @EntityGraph(attributePaths = {"lugar", "categoria", "organizador", "cursos"})
    @Query("SELECT e FROM Evento e WHERE e.id = :id")
    Optional<Evento> findDetalleById(@Param("id") Long id);

    boolean existsByLugarId(Long lugarId);

    boolean existsByCategoriaId(Long categoriaId);// lo mismo q en CategoriaRepository

    boolean existsByCursosId(Long cursoId);

    boolean existsByOrganizadorId(Long organizadorId);

    /** Bloqueo pesimista: dos inscripciones a la vez no pueden pasarse del aforo. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Evento e WHERE e.id = :id")
    Optional<Evento> findByIdConBloqueo(@Param("id") Long id);

    /** Q1 · derivada con And + Between + OrderBy (recordatorios). */
    List<Evento> findByEstadoAndFechaInicioBetweenOrderByFechaInicioAsc(Evento.Estado estado,
                                                                        LocalDateTime desde, LocalDateTime hasta);

    /** Q2 · JPQL con COUNT: eventos no cancelados que se solapan en un lugar (RN-01). */
    @Query("""
            SELECT COUNT(e) FROM Evento e
            WHERE e.lugar.id = :lugarId AND e.estado <> :cancelado AND e.id <> :excluirId
              AND e.fechaInicio < :fin AND e.fechaFin > :inicio
            """)
    long contarSolapamientos(@Param("lugarId") Long lugarId, @Param("inicio") LocalDateTime inicio,
                             @Param("fin") LocalDateTime fin, @Param("excluirId") Long excluirId,
                             @Param("cancelado") Evento.Estado cancelado);

    /** Q3 · SQL nativo de PostgreSQL (EXTRACT, TO_CHAR): eventos de un mes para el calendario. */
    @Query(value = """
            SELECT e.id AS "id", e.titulo AS "titulo",
                   TO_CHAR(e.fecha_inicio, 'YYYY-MM-DD') AS "dia",
                   TO_CHAR(e.fecha_inicio, 'HH24:MI') AS "hora",
                   c.nombre AS "categoria", l.nombre AS "lugar"
            FROM eventos e
            JOIN categorias c ON c.id = e.categoria_id
            JOIN lugares l ON l.id = e.lugar_id
            WHERE e.estado IN ('PUBLICADO', 'FINALIZADO')
              AND EXTRACT(YEAR FROM e.fecha_inicio) = :anio
              AND EXTRACT(MONTH FROM e.fecha_inicio) = :mes
            ORDER BY e.fecha_inicio
            """, nativeQuery = true)
    List<CalendarioView> calendarioDelMes(@Param("anio") int anio, @Param("mes") int mes);

    /** Q4 · UPDATE masivo (tarea programada): pasa a FINALIZADO los publicados ya terminados. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Evento e SET e.estado = :nuevo, e.actualizadoEn = :ahora
            WHERE e.estado = :actual AND e.fechaFin < :ahora
            """)
    int cambiarEstadoTerminados(@Param("actual") Evento.Estado actual, @Param("nuevo") Evento.Estado nuevo,
                                @Param("ahora") LocalDateTime ahora);
}
