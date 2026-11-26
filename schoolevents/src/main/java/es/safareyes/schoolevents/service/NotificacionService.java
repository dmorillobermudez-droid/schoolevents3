package es.safareyes.schoolevents.service;

import es.safareyes.schoolevents.DTO.Mapeador;
import es.safareyes.schoolevents.DTO.RespuestasDTO.NotificacionDTO;
import es.safareyes.schoolevents.Excepciones.AccesoProhibidoException;
import es.safareyes.schoolevents.Excepciones.RecursoNoEncontradoException;
import es.safareyes.schoolevents.Modelos.Evento;
import es.safareyes.schoolevents.Modelos.Inscripcion;
import es.safareyes.schoolevents.Modelos.Notificacion;
import es.safareyes.schoolevents.Modelos.Usuario;
import es.safareyes.schoolevents.Repositorios.InscripcionRepository;
import es.safareyes.schoolevents.Repositorios.NotificacionRepository;
import es.safareyes.schoolevents.Seguridad.UsuarioPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificacionService {

    private final NotificacionRepository notificacionRepository;
    private final InscripcionRepository inscripcionRepository;
    private final Mapeador mapeador;

    /** Crea una notificación para una persona (la usan los demás servicios). */
    @Transactional
    public void notificar(Usuario destinatario, Notificacion.Tipo tipo, String mensaje,
                          Notificacion.Recurso recurso, Long recursoId) {
        Notificacion n = new Notificacion();
        n.setDestinatario(destinatario);
        n.setTipo(tipo);
        n.setMensaje(mensaje);
        n.setRecurso(recurso);
        n.setRecursoId(recursoId);
        notificacionRepository.save(n);
    }

    /** Avisa a todos los inscritos del evento (de cualquier tipo) menos a quien hizo el cambio. */
    @Transactional
    public void notificarInscritos(Evento evento, Notificacion.Tipo tipo, String mensaje,
                                   Notificacion.Recurso recurso, Long recursoId, Long autorId) {
        for (Inscripcion i : inscripcionRepository.findByEventoId(evento.getId())) {
            if (!i.getUsuario().getId().equals(autorId)) {
                notificar(i.getUsuario(), tipo, mensaje, recurso, recursoId);
            }
        }
    }

    @Transactional(readOnly = true)
    public Page<NotificacionDTO> listar(Boolean leida, Pageable pageable, UsuarioPrincipal usuario) {
        Page<Notificacion> pagina = leida == null
                ? notificacionRepository.findByDestinatarioId(usuario.id(), pageable)
                : notificacionRepository.findByDestinatarioIdAndLeida(usuario.id(), leida, pageable);
        return pagina.map(mapeador::aNotificacion);
    }

    @Transactional
    public NotificacionDTO marcarLeida(Long id, UsuarioPrincipal usuario) {
        Notificacion n = notificacionRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la notificación " + id));
        // Regla de propiedad: cada persona solo toca las suyas
        if (!n.getDestinatario().getId().equals(usuario.id())) {
            throw new AccesoProhibidoException("Esta notificación no es tuya");
        }
        n.setLeida(true);
        return mapeador.aNotificacion(n);
    }
}
