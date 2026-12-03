package es.safareyes.schoolevents.service;

import es.safareyes.schoolevents.DTO.*;
import es.safareyes.schoolevents.Excepciones.ConflictoException;
import es.safareyes.schoolevents.Excepciones.CredencialesIncorrectasException;
import es.safareyes.schoolevents.Excepciones.RecursoNoEncontradoException;
import es.safareyes.schoolevents.Modelos.RolEnum;
import es.safareyes.schoolevents.Modelos.Usuario;
import es.safareyes.schoolevents.Repositorios.CursoRepository;
import es.safareyes.schoolevents.Repositorios.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final CursoRepository cursoRepository;
    private final Mapeador mapeador;

    @Transactional
    public UsuarioResponseDTO registrar(UsuarioRequestDTO dto) {
        if (usuarioRepository.existsByEmail(dto.email().toLowerCase())) {
            throw new ConflictoException("Ya existe una cuenta con ese email");
        }
        if (usuarioRepository.existsByUsername(dto.username())) {
            throw new ConflictoException("Ya existe una cuenta con ese nombre de usuario");
        }
        Usuario u = new Usuario();
        u.setNombre(dto.nombre().trim());
        u.setApellidos(dto.apellidos().trim());
        u.setUsername(dto.username().trim());
        u.setEmail(dto.email().trim().toLowerCase());
        // TODO SEGURIDAD (paso 2): guardar passwordEncoder.encode(...) en vez de la contraseña en claro
        u.setPassword(dto.password());
        u.setRol(RolEnum.ESTUDIANTE);
        u.setCurso(cursoRepository.findById(dto.cursoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el curso " + dto.cursoId())));
        return mapeador.aUsuario(usuarioRepository.save(u));
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO login(LoginRequestDTO dto) {
        // Mismo mensaje si falla el email o la contraseña: no se revela cuál de los dos
        // TODO SEGURIDAD (paso 2): comparar con passwordEncoder.matches(...) en vez de equals
        Usuario u = usuarioRepository.findByEmail(dto.email().trim().toLowerCase())
                .filter(x -> dto.password().equals(x.getPassword()))
                .orElseThrow(CredencialesIncorrectasException::new);
        // TODO SEGURIDAD (paso 4): generar un JWT y devolver AuthResponseDTO(token, "Bearer", segundos, usuario).
        // Mientras tanto se devuelve el usuario: usa su "id" en la cabecera X-Usuario-Id.
        return mapeador.aUsuario(u);
    }
}
