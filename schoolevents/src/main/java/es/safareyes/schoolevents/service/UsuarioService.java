package es.safareyes.schoolevents.service;

import es.safareyes.schoolevents.DTO.Mapeador;
import es.safareyes.schoolevents.DTO.PeticionesDTO;
import es.safareyes.schoolevents.DTO.UsuarioResponseDTO;
import es.safareyes.schoolevents.Excepciones.ConflictoException;
import es.safareyes.schoolevents.Excepciones.RecursoNoEncontradoException;
import es.safareyes.schoolevents.Excepciones.ReglaNegocioException;
import es.safareyes.schoolevents.Modelos.Inscripcion;
import es.safareyes.schoolevents.Modelos.RolEnum;
import es.safareyes.schoolevents.Modelos.Usuario;
import es.safareyes.schoolevents.Repositorios.*;
import es.safareyes.schoolevents.Seguridad.UsuarioPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Gestión de usuarios por el administrador (los estudiantes se dan de alta solos con /auth/registro). */
@Slf4j
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final CursoRepository cursoRepository;
    private final EventoRepository eventoRepository;
    private final PublicacionRepository publicacionRepository;
    private final CambioEventoRepository cambioEventoRepository;
    private final InscripcionRepository inscripcionRepository;
    private final InscripcionService inscripcionService;
    private final PasswordEncoder passwordEncoder;
    private final Mapeador mapeador;

    @Transactional(readOnly = true)
    public Page<UsuarioResponseDTO> listar(Pageable pageable) {
        return usuarioRepository.findAll(pageable).map(mapeador::aUsuario);
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO obtener(Long id) {
        return mapeador.aUsuario(buscar(id));
    }

    /** Mi perfil: cada persona ve solo el suyo. */
    @Transactional(readOnly = true)
    public UsuarioResponseDTO yo(UsuarioPrincipal principal) {
        return obtener(principal.id());
    }

    /** Alta con cualquier rol. Un ESTUDIANTE necesita curso; el personal no lo lleva. */
    @Transactional
    public UsuarioResponseDTO crear(PeticionesDTO.NuevoUsuario dto) {
        String email = dto.email().trim().toLowerCase();
        String username = dto.username().trim();
        if (usuarioRepository.existsByEmail(email)) {
            throw new ConflictoException("Ya existe una cuenta con ese email");
        }
        if (usuarioRepository.existsByUsername(username)) {
            throw new ConflictoException("Ya existe una cuenta con ese nombre de usuario");
        }
        if (dto.rol() == RolEnum.ESTUDIANTE && dto.cursoId() == null) {
            throw new ReglaNegocioException("Un estudiante debe tener curso (cursoId)");
        }
        if (dto.rol() != RolEnum.ESTUDIANTE && dto.cursoId() != null) {
            throw new ReglaNegocioException("Solo los estudiantes tienen curso");
        }
        Usuario u = new Usuario();
        u.setNombre(dto.nombre().trim());
        u.setApellidos(dto.apellidos().trim());
        u.setUsername(username);
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode(dto.password()));   // BCrypt, nunca en claro
        u.setRol(dto.rol());
        if (dto.cursoId() != null) {
            u.setCurso(cursoRepository.findById(dto.cursoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el curso " + dto.cursoId())));
        }
        Usuario guardado = usuarioRepository.save(u);
        log.info("Usuario {} creado con rol {}", guardado.getId(), guardado.getRol());
        return mapeador.aUsuario(guardado);
    }

    /**
     * Borra un usuario y, en cascada, sus inscripciones y notificaciones.
     * No se borra a quien organiza eventos o ha publicado/modificado algo: se perdería el historial.
     */
    @Transactional
    public void borrar(Long id, UsuarioPrincipal principal) {
        if (id.equals(principal.id())) {
            throw new ReglaNegocioException("No puedes borrar tu propia cuenta");
        }
        Usuario u = buscar(id);
        if (eventoRepository.existsByOrganizadorId(id)) {
            throw new ConflictoException("No se puede borrar: organiza eventos");
        }
        if (publicacionRepository.existsByAutorId(id) || cambioEventoRepository.existsByAutorId(id)) {
            throw new ConflictoException("No se puede borrar: tiene publicaciones o cambios de eventos a su nombre");
        }
        // Eventos en los que tenía plaza: al borrarlo, entra el primero de la lista de espera (RN-05)
        List<Long> eventosConPlaza = inscripcionRepository.findByUsuarioIdOrderByEventoFechaInicioAsc(id).stream()
                .filter(i -> i.getTipo() == Inscripcion.Tipo.ASISTIRE && i.getEstado() == Inscripcion.Estado.ACTIVA)
                .map(i -> i.getEvento().getId())
                .toList();
        usuarioRepository.delete(u);
        usuarioRepository.flush();   // la BD borra en cascada sus inscripciones y notificaciones
        eventosConPlaza.forEach(inscripcionService::promoverListaEspera);
        log.info("Usuario {} borrado por el administrador {}", id, principal.id());
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario " + id));
    }
}
