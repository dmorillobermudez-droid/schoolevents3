package es.safareyes.schoolevents.service;

import es.safareyes.schoolevents.DTO.*;
import es.safareyes.schoolevents.Excepciones.*;
import es.safareyes.schoolevents.Modelos.*;
import es.safareyes.schoolevents.Repositorios.*;
import es.safareyes.schoolevents.Seguridad.UsuarioPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class InscripcionService {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM 'a las' HH:mm");

    private final EventoRepository eventoRepository;
    private final InscripcionRepository inscripcionRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacionService notificacionService;
    private final Mapeador mapeador;
    private final Clock clock;

    /** Devuelve la inscripción y si es nueva (201) o ya existía y se ha actualizado (200). */
    public record Resultado(InscripcionResponseDTO inscripcion, boolean creada) {}

    @Transactional
    public Resultado inscribir(Long eventoId, InscripcionRequestDTO dto, UsuarioPrincipal principal) {
        // Bloqueo de la fila del evento: dos inscripciones a la vez no pueden pasarse del aforo
        Evento evento = eventoRepository.findByIdConBloqueo(eventoId).orElseThrow(() -> noExiste(eventoId));
        if (evento.getEstado() == Evento.Estado.BORRADOR) {
            throw noExiste(eventoId);   // los estudiantes no ven borradores
        }
        Usuario usuario = usuarioRepository.findById(principal.id())
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));

        // Evento restringido a ciertos cursos -> 403
        if (!evento.getCursos().isEmpty()
                && (usuario.getCurso() == null
                || evento.getCursos().stream().noneMatch(c -> c.getId().equals(usuario.getCurso().getId())))) {
            throw new AccesoProhibidoException("Este evento no está abierto a tu curso");
        }
        // Cancelado, finalizado o fuera de plazo -> 422
        LocalDateTime ahora = LocalDateTime.now(clock);
        if (evento.getEstado() != Evento.Estado.PUBLICADO) {
            throw new ReglaNegocioException("No se admiten inscripciones en eventos " + evento.getEstado());
        }
        LocalDateTime limite = evento.getFechaLimiteInscripcion() != null
                ? evento.getFechaLimiteInscripcion() : evento.getFechaInicio();
        if (ahora.isAfter(limite)) {
            throw new ReglaNegocioException("El plazo de inscripción ha terminado");
        }

        Inscripcion existente = inscripcionRepository.findByUsuarioIdAndEventoId(usuario.getId(), eventoId).orElse(null);
        if (existente != null && existente.getTipo() == dto.tipo()) {
            return new Resultado(respuesta(existente), false);   // repetir la misma petición no cambia nada
        }

        boolean creada = existente == null;
        Inscripcion i = creada ? new Inscripcion() : existente;   // cambiar de tipo actualiza la misma fila
        boolean liberaPlaza = !creada && existente.getTipo() == Inscripcion.Tipo.ASISTIRE
                && existente.getEstado() == Inscripcion.Estado.ACTIVA;
        if (creada) {
            i.setEvento(evento);
            i.setUsuario(usuario);
        }
        i.setTipo(dto.tipo());
        i.setFechaSolicitud(ahora);
        i.setAsistencia(Inscripcion.Asistencia.PENDIENTE);
        if (dto.tipo() == Inscripcion.Tipo.ASISTIRE) {
            // «Asistiré» ocupa plaza; si el aforo está completo, va a la lista de espera
            boolean hayPlaza = evento.getAforo() == null || ocupadas(eventoId) < evento.getAforo();
            i.setEstado(hayPlaza ? Inscripcion.Estado.ACTIVA : Inscripcion.Estado.EN_ESPERA);
        } else {
            i.setEstado(Inscripcion.Estado.ACTIVA);
        }
        i = inscripcionRepository.saveAndFlush(i);
        if (liberaPlaza) {
            promoverListaEspera(eventoId);
        }
        return new Resultado(respuesta(i), creada);
    }

    @Transactional
    public void borrarse(Long eventoId, UsuarioPrincipal principal) {
        Evento evento = eventoRepository.findByIdConBloqueo(eventoId).orElseThrow(() -> noExiste(eventoId));
        Inscripcion i = inscripcionRepository.findByUsuarioIdAndEventoId(principal.id(), eventoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No estás inscrito en este evento"));
        if (evento.getEstado() == Evento.Estado.FINALIZADO) {
            throw new ReglaNegocioException("No puedes borrarte de un evento ya finalizado");
        }
        boolean teniaPlaza = i.getTipo() == Inscripcion.Tipo.ASISTIRE && i.getEstado() == Inscripcion.Estado.ACTIVA;
        inscripcionRepository.delete(i);
        inscripcionRepository.flush();
        if (teniaPlaza) {
            promoverListaEspera(eventoId);   // entra el primero de la lista
        }
    }

    @Transactional(readOnly = true)
    public List<InscripcionResponseDTO> agenda(UsuarioPrincipal principal) {
        return inscripcionRepository.findByUsuarioIdOrderByEventoFechaInicioAsc(principal.id())
                .stream().map(this::respuesta).toList();
    }

    @Transactional(readOnly = true)
    public Page<InscripcionResponseDTO> listarPorEvento(Long eventoId, Pageable pageable, UsuarioPrincipal principal) {
        Evento evento = eventoRepository.findById(eventoId).orElseThrow(() -> noExiste(eventoId));
        exigirGestor(evento, principal);
        return inscripcionRepository.findByEventoId(eventoId, pageable).map(this::respuesta);
    }

    @Transactional
    public InscripcionResponseDTO pasarLista(Long eventoId, Long inscripcionId, Inscripcion.Asistencia asistencia,
                                             UsuarioPrincipal principal) {
        Evento evento = eventoRepository.findById(eventoId).orElseThrow(() -> noExiste(eventoId));
        exigirGestor(evento, principal);
        Inscripcion i = inscripcionRepository.findById(inscripcionId)
                .filter(x -> x.getEvento().getId().equals(eventoId))
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la inscripción " + inscripcionId + " en este evento"));
        // Solo se pasa lista a quien tiene plaza
        if (i.getTipo() != Inscripcion.Tipo.ASISTIRE || i.getEstado() != Inscripcion.Estado.ACTIVA) {
            throw new ReglaNegocioException("Solo se pasa lista a las inscripciones con plaza");
        }
        if (evento.getEstado() != Evento.Estado.PUBLICADO && evento.getEstado() != Evento.Estado.FINALIZADO) {
            throw new ReglaNegocioException("No se pasa lista en eventos " + evento.getEstado());
        }
        if (LocalDateTime.now(clock).isBefore(evento.getFechaInicio())) {
            throw new ReglaNegocioException("Todavía no se puede pasar lista: el evento no ha empezado");
        }
        i.setAsistencia(asistencia);
        return respuesta(i);
    }

    /** Si hay plazas libres, entran los de la lista de espera por orden de llegada y se les avisa. */
    @Transactional
    public void promoverListaEspera(Long eventoId) {
        Evento evento = eventoRepository.findByIdConBloqueo(eventoId).orElseThrow(() -> noExiste(eventoId));
        if (evento.getAforo() == null || evento.getEstado() != Evento.Estado.PUBLICADO) {
            return;
        }
        long ocupadas = ocupadas(eventoId);
        while (ocupadas < evento.getAforo()) {
            Inscripcion siguiente = inscripcionRepository
                    .findFirstByEventoIdAndEstadoOrderByFechaSolicitudAsc(eventoId, Inscripcion.Estado.EN_ESPERA).orElse(null);
            if (siguiente == null) {
                break;
            }
            siguiente.setEstado(Inscripcion.Estado.ACTIVA);
            inscripcionRepository.saveAndFlush(siguiente);
            notificacionService.notificar(siguiente.getUsuario(), Notificacion.Tipo.PLAZA_OBTENIDA,
                    "Ya tienes plaza en «" + evento.getTitulo() + "»", Notificacion.Recurso.EVENTO, eventoId);
            ocupadas++;
        }
    }

    /**
     * Tarea programada: a quienes tienen plaza, un aviso 24 h antes y otro 1 h antes, cada uno una sola vez.
     * Se puede ejecutar muchas veces: las marcas recordatorio24h / recordatorio1h se guardan en la BD.
     */
    @Transactional
    public int enviarRecordatorios() {
        LocalDateTime ahora = LocalDateTime.now(clock);
        int enviados = 0;
        for (Evento ev : eventoRepository.findByEstadoAndFechaInicioBetweenOrderByFechaInicioAsc(
                Evento.Estado.PUBLICADO, ahora, ahora.plusHours(24))) {
            boolean dentroDeUnaHora = !ev.getFechaInicio().isAfter(ahora.plusHours(1));
            for (Inscripcion i : inscripcionRepository.findConPlaza(ev.getId(), Inscripcion.Tipo.ASISTIRE, Inscripcion.Estado.ACTIVA)) {
                if (!i.isRecordatorio24h()) {
                    notificacionService.notificar(i.getUsuario(), Notificacion.Tipo.RECORDATORIO_24H,
                            "Recordatorio: «" + ev.getTitulo() + "» es el " + ev.getFechaInicio().format(FORMATO),
                            Notificacion.Recurso.EVENTO, ev.getId());
                    i.setRecordatorio24h(true);
                    enviados++;
                }
                if (dentroDeUnaHora && !i.isRecordatorio1h()) {
                    notificacionService.notificar(i.getUsuario(), Notificacion.Tipo.RECORDATORIO_1H,
                            "En menos de una hora: «" + ev.getTitulo() + "» (" + ev.getFechaInicio().format(FORMATO) + ")",
                            Notificacion.Recurso.EVENTO, ev.getId());
                    i.setRecordatorio1h(true);
                    enviados++;
                }
            }
        }
        return enviados;
    }

    // ---------- utilidades ----------

    private long ocupadas(Long eventoId) {
        return inscripcionRepository.countByEventoIdAndTipoAndEstado(eventoId, Inscripcion.Tipo.ASISTIRE, Inscripcion.Estado.ACTIVA);
    }

    /** Convierte a DTO y, si está en espera, añade su posición en la cola. */
    private InscripcionResponseDTO respuesta(Inscripcion i) {
        InscripcionResponseDTO dto = mapeador.aInscripcion(i);
        if (i.getEstado() == Inscripcion.Estado.EN_ESPERA) {
            int posicion = (int) inscripcionRepository.countByEventoIdAndEstadoAndFechaSolicitudLessThan(
                    i.getEvento().getId(), Inscripcion.Estado.EN_ESPERA, i.getFechaSolicitud()) + 1;
            return dto.conPosicion(posicion);
        }
        return dto;
    }

    private void exigirGestor(Evento e, UsuarioPrincipal u) {
        if (!e.esGestionadoPor(u.id(), u.rol())) {
            throw new AccesoProhibidoException("Solo el organizador del evento o un administrador puede hacer esto");
        }
    }

    private RecursoNoEncontradoException noExiste(Long id) {
        return new RecursoNoEncontradoException("No existe el evento con id " + id);
    }
}
