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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventoService {

    private final EventoRepository eventoRepository;
    private final CategoriaRepository categoriaRepository;
    private final LugarRepository lugarRepository;
    private final CursoRepository cursoRepository;
    private final UsuarioRepository usuarioRepository;
    private final InscripcionRepository inscripcionRepository;
    private final CambioEventoRepository cambioEventoRepository;
    private final NotificacionService notificacionService;
    private final InscripcionService inscripcionService;
    private final Mapeador mapeador;
    private final Clock clock;

    // ---------- catálogos ----------

    @Transactional(readOnly = true)
    public List<CategoriaResponseDTO> categorias() {
        return categoriaRepository.findAll().stream().map(mapeador::aCategoria).toList();
    }

    @Transactional(readOnly = true)
    public List<RespuestasDTO.Lugar> lugares() {
        return lugarRepository.findAll().stream().map(mapeador::aLugar).toList();
    }

    // ---------- consultas ----------

    @Transactional(readOnly = true)
    public Page<EventoResponseDTO> listar(EventoFiltroDTO filtro, Pageable pageable, UsuarioPrincipal usuario) {
        return eventoRepository.findAll(EventoSpecifications.construir(filtro, usuario), pageable)
                .map(mapeador::aEvento);
    }

    @Transactional(readOnly = true)
    public RespuestasDTO.Calendario calendario(int mes, int anio) {
        if (mes < 1 || mes > 12) {
            throw new ReglaNegocioException("El mes debe estar entre 1 y 12");
        }
        // TreeMap = los días salen ordenados; cada día guarda sus eventos
        Map<LocalDate, List<RespuestasDTO.CalendarioItem>> porDia = new TreeMap<>();
        for (var v : eventoRepository.calendarioDelMes(anio, mes)) {
            porDia.computeIfAbsent(LocalDate.parse(v.getDia()), d -> new ArrayList<>())
                    .add(new RespuestasDTO.CalendarioItem(v.getId(), v.getTitulo(), v.getHora(), v.getCategoria(), v.getLugar()));
        }
        List<RespuestasDTO.DiaCalendario> dias = porDia.entrySet().stream()
                .map(e -> new RespuestasDTO.DiaCalendario(e.getKey(), e.getValue())).toList();
        return new RespuestasDTO.Calendario(anio, mes, dias);
    }

    @Transactional(readOnly = true)
    public EventoResponseDTO detalle(Long id, UsuarioPrincipal usuario) {
        Evento evento = eventoRepository.findDetalleById(id).orElseThrow(() -> noExiste(id));
        if (!evento.esVisiblePara(usuario == null ? null : usuario.id(), usuario == null ? null : usuario.rol())) {
            throw noExiste(id);   // un borrador no se revela a quien no puede verlo
        }
        List<String> cambios = cambioEventoRepository.findByEventoIdOrderByFechaDesc(id).stream()
                .map(c -> c.getCampo() + ": " + c.getValorAnterior() + " -> " + c.getValorNuevo()).toList();
        return mapeador.aEvento(evento).conExtras((int) plazasOcupadas(id), cambios);
    }

    // ---------- escritura ----------

    @Transactional
    public EventoResponseDTO crear(EventoRequestDTO dto, UsuarioPrincipal usuario) {
        Lugar lugar = buscarLugar(dto.lugarId());
        validarAforoYSolape(dto.aforo(), lugar, dto.fechaInicio(), dto.fechaFin(), -1L);

        Evento e = new Evento();
        rellenar(e, dto, lugar);
        e.setEstado(Evento.Estado.BORRADOR);
        e.setOrganizador(usuarioRepository.getReferenceById(usuario.id()));
        Evento guardado = eventoRepository.save(e);
        log.info("Evento {} creado en BORRADOR por el usuario {}", guardado.getId(), usuario.id());
        return mapeador.aEvento(guardado);
    }

    @Transactional
    public EventoResponseDTO editar(Long id, EventoRequestDTO dto, UsuarioPrincipal usuario) {
        Evento e = eventoRepository.findByIdConBloqueo(id).orElseThrow(() -> noExiste(id));
        exigirGestor(e, usuario);
        if (e.getEstado() != Evento.Estado.BORRADOR && e.getEstado() != Evento.Estado.PUBLICADO) {
            throw new ReglaNegocioException("Solo se pueden editar eventos en BORRADOR o PUBLICADO");
        }
        // Valores de antes, para el historial de cambios
        LocalDateTime inicioAntes = e.getFechaInicio();
        LocalDateTime finAntes = e.getFechaFin();
        String lugarAntes = e.getLugar().getNombre();

        Lugar lugar = buscarLugar(dto.lugarId());
        validarAforoYSolape(dto.aforo(), lugar, dto.fechaInicio(), dto.fechaFin(), id);
        if (dto.aforo() != null && plazasOcupadas(id) > dto.aforo()) {
            throw new ReglaNegocioException("No se puede reducir el aforo por debajo de las plazas ya ocupadas");
        }
        rellenar(e, dto, lugar);

        if (e.getEstado() == Evento.Estado.PUBLICADO) {
            List<String> campos = new ArrayList<>();
            registrar(e, usuario, "fechaInicio", inicioAntes, e.getFechaInicio(), campos);
            registrar(e, usuario, "fechaFin", finAntes, e.getFechaFin(), campos);
            registrar(e, usuario, "lugar", lugarAntes, lugar.getNombre(), campos);
            if (!campos.isEmpty()) {
                notificacionService.notificarInscritos(e, Notificacion.Tipo.EVENTO_MODIFICADO,
                        "El evento «" + e.getTitulo() + "» ha cambiado: " + String.join(", ", campos),
                        Notificacion.Recurso.EVENTO, id, usuario.id());
            }
        }
        eventoRepository.flush();
        inscripcionService.promoverListaEspera(id);   // por si ha aumentado el aforo
        return mapeador.aEvento(e);
    }

    @Transactional
    public EventoResponseDTO cambiarEstado(Long id, Evento.Estado nuevo, UsuarioPrincipal usuario) {
        Evento e = eventoRepository.findByIdConBloqueo(id).orElseThrow(() -> noExiste(id));
        exigirGestor(e, usuario);
        Evento.Estado actual = e.getEstado();

        // BORRADOR -> PUBLICADO, y BORRADOR|PUBLICADO -> CANCELADO. FINALIZADO lo pone la tarea programada.
        boolean valida = (actual == Evento.Estado.BORRADOR && nuevo == Evento.Estado.PUBLICADO)
                || ((actual == Evento.Estado.BORRADOR || actual == Evento.Estado.PUBLICADO) && nuevo == Evento.Estado.CANCELADO);
        if (!valida) {
            throw new ReglaNegocioException("Transición no válida: " + actual + " -> " + nuevo);
        }
        if (nuevo == Evento.Estado.PUBLICADO && !e.getFechaFin().isAfter(LocalDateTime.now(clock))) {
            throw new ReglaNegocioException("No se puede publicar un evento que ya ha terminado");
        }
        e.setEstado(nuevo);
        if (nuevo == Evento.Estado.CANCELADO) {
            notificacionService.notificarInscritos(e, Notificacion.Tipo.EVENTO_CANCELADO,
                    "El evento «" + e.getTitulo() + "» ha sido cancelado", Notificacion.Recurso.EVENTO, id, usuario.id());
        }
        log.info("Evento {}: {} -> {} (usuario {})", id, actual, nuevo, usuario.id());
        return mapeador.aEvento(e);
    }

    /** Lo llama la tarea programada: UPDATE masivo que se puede repetir sin efectos extra. */
    @Transactional
    public int finalizarEventosTerminados() {
        return eventoRepository.cambiarEstadoTerminados(Evento.Estado.PUBLICADO, Evento.Estado.FINALIZADO,
                LocalDateTime.now(clock));
    }

    // ---------- utilidades ----------

    private void rellenar(Evento e, EventoRequestDTO dto, Lugar lugar) {
        e.setTitulo(dto.titulo().trim());
        e.setDescripcion(dto.descripcion().trim());
        e.setRequisitos(dto.requisitos());
        e.setFechaInicio(dto.fechaInicio());
        e.setFechaFin(dto.fechaFin());
        e.setFechaLimiteInscripcion(dto.fechaLimiteInscripcion());
        e.setAforo(dto.aforo());
        e.setLugar(lugar);
        e.setCategoria(categoriaRepository.findById(dto.categoriaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la categoría " + dto.categoriaId())));
        Set<Curso> cursos = new HashSet<>();
        if (dto.cursoIds() != null) {
            cursos.addAll(cursoRepository.findAllById(dto.cursoIds()));
            if (cursos.size() != dto.cursoIds().size()) {
                throw new RecursoNoEncontradoException("Alguno de los cursos indicados no existe");
            }
        }
        e.setCursos(cursos);
    }

    private Lugar buscarLugar(Long id) {
        return lugarRepository.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("No existe el lugar " + id));
    }

    private long plazasOcupadas(Long eventoId) {
        return inscripcionRepository.countByEventoIdAndTipoAndEstado(eventoId, Inscripcion.Tipo.ASISTIRE, Inscripcion.Estado.ACTIVA);
    }

    /** RN: el aforo no supera el del lugar (422) y no hay otro evento a la vez en el mismo lugar (409). */
    private void validarAforoYSolape(Integer aforo, Lugar lugar, LocalDateTime inicio, LocalDateTime fin, Long excluirId) {
        if (aforo != null && aforo > lugar.getAforo()) {
            throw new ReglaNegocioException("El aforo del evento (" + aforo + ") supera el del lugar «"
                    + lugar.getNombre() + "» (" + lugar.getAforo() + ")");
        }
        if (eventoRepository.contarSolapamientos(lugar.getId(), inicio, fin, excluirId, Evento.Estado.CANCELADO) > 0) {
            throw new ConflictoException("Ya hay otro evento en «" + lugar.getNombre() + "» a esa hora");
        }
    }

    /** Regla de propiedad: solo el organizador del evento o un admin. */
    private void exigirGestor(Evento e, UsuarioPrincipal u) {
        if (!e.esGestionadoPor(u.id(), u.rol())) {
            throw new AccesoProhibidoException("Solo el organizador del evento o un administrador puede hacer esto");
        }
    }

    private void registrar(Evento e, UsuarioPrincipal autor, String campo, Object antes, Object despues, List<String> campos) {
        if (Objects.equals(antes, despues)) {
            return;
        }
        CambioEvento c = new CambioEvento();
        c.setEvento(e);
        c.setCampo(campo);
        c.setValorAnterior(String.valueOf(antes));
        c.setValorNuevo(String.valueOf(despues));
        c.setFecha(LocalDateTime.now(clock));
        c.setAutor(usuarioRepository.getReferenceById(autor.id()));
        cambioEventoRepository.save(c);
        campos.add(campo);
    }

    private RecursoNoEncontradoException noExiste(Long id) {
        return new RecursoNoEncontradoException("No existe el evento con id " + id);
    }
}
