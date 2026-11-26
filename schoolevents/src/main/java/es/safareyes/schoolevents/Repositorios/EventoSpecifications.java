package es.safareyes.schoolevents.Repositorios;

import es.safareyes.schoolevents.DTO.EventoFiltroDTO;
import es.safareyes.schoolevents.Modelos.Curso;
import es.safareyes.schoolevents.Modelos.Evento;
import es.safareyes.schoolevents.Modelos.RolEnum;
import es.safareyes.schoolevents.Seguridad.UsuarioPrincipal;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;
import java.util.Set;

/** Q7 · filtros opcionales y combinables del listado de eventos: cada método devuelve null si su filtro no viene. */
public final class EventoSpecifications {

    private EventoSpecifications() {}

    public static Specification<Evento> construir(EventoFiltroDTO f, UsuarioPrincipal usuario) {
        return Specification.where(visiblePara(usuario))
                .and(texto(f.texto()))
                .and(categoria(f.categoriaId()))
                .and(curso(f.cursoId()))
                .and(estado(f.estado()))
                .and(desde(f))
                .and(hasta(f));
    }

    /** Público y estudiantes ven PUBLICADO y FINALIZADO; el organizador además los suyos; el admin todo. */
    private static Specification<Evento> visiblePara(UsuarioPrincipal u) {
        return (root, query, cb) -> {
            if (u != null && u.esAdmin()) {
                return null;
            }
            Predicate publico = root.get("estado").in(Evento.Estado.PUBLICADO, Evento.Estado.FINALIZADO);
            if (u != null && u.rol() == RolEnum.ORGANIZADOR) {
                return cb.or(publico, cb.equal(root.get("organizador").get("id"), u.id()));
            }
            return publico;
        };
    }

    private static Specification<Evento> texto(String texto) {
        return (root, query, cb) -> {
            if (texto == null || texto.isBlank()) {
                return null;
            }
            String patron = "%" + texto.trim().toLowerCase(Locale.ROOT) + "%";
            return cb.or(cb.like(cb.lower(root.get("titulo")), patron),
                    cb.like(cb.lower(root.get("descripcion")), patron));
        };
    }

    private static Specification<Evento> categoria(Long id) {
        return (root, query, cb) -> id == null ? null : cb.equal(root.get("categoria").get("id"), id);
    }

    /** Eventos de un curso: los asignados a él o los abiertos a todos (sin cursos). */
    private static Specification<Evento> curso(Long cursoId) {
        return (root, query, cb) -> {
            if (cursoId == null) {
                return null;
            }
            Subquery<Long> sub = query.subquery(Long.class);
            Root<Evento> e2 = sub.from(Evento.class);
            Join<Evento, Curso> c = e2.join("cursos");
            sub.select(e2.get("id")).where(cb.equal(e2.get("id"), root.get("id")), cb.equal(c.get("id"), cursoId));
            return cb.or(cb.isEmpty(root.<Set<Curso>>get("cursos")), cb.exists(sub));
        };
    }

    private static Specification<Evento> estado(Evento.Estado estado) {
        return (root, query, cb) -> estado == null ? null : cb.equal(root.get("estado"), estado);
    }

    private static Specification<Evento> desde(EventoFiltroDTO f) {
        return (root, query, cb) -> f.desde() == null ? null
                : cb.greaterThanOrEqualTo(root.get("fechaInicio"), f.desde().atStartOfDay());
    }

    private static Specification<Evento> hasta(EventoFiltroDTO f) {
        return (root, query, cb) -> f.hasta() == null ? null
                : cb.lessThan(root.get("fechaInicio"), f.hasta().plusDays(1).atStartOfDay());
    }
}
