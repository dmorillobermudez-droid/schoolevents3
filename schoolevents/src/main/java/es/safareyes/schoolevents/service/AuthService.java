package es.safareyes.schoolevents.service;

import es.safareyes.schoolevents.DTO.*;
import es.safareyes.schoolevents.Excepciones.ConflictoException;
import es.safareyes.schoolevents.Excepciones.RecursoNoEncontradoException;
import es.safareyes.schoolevents.Modelos.RolEnum;
import es.safareyes.schoolevents.Modelos.Usuario;
import es.safareyes.schoolevents.Repositorios.CursoRepository;
import es.safareyes.schoolevents.Repositorios.UsuarioRepository;
import es.safareyes.schoolevents.Seguridad.JwtService;
import es.safareyes.schoolevents.Seguridad.UsuarioPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final CursoRepository cursoRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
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
        u.setPassword(passwordEncoder.encode(dto.password()));   // BCrypt, nunca en claro
        u.setRol(RolEnum.ESTUDIANTE);
        u.setCurso(cursoRepository.findById(dto.cursoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el curso " + dto.cursoId())));
        return mapeador.aUsuario(usuarioRepository.save(u));
    }

    @Transactional(readOnly = true)
    public AuthResponseDTO login(LoginRequestDTO dto) {
        // Mismo mensaje si falla el email o la contraseña: no se revela cuál de los dos
        Usuario u = usuarioRepository.findByEmail(dto.email().trim().toLowerCase())
                .filter(x -> passwordEncoder.matches(dto.password(), x.getPassword()))
                .orElseThrow(() -> new BadCredentialsException("Credenciales incorrectas"));
        String token = jwtService.generar(new UsuarioPrincipal(u.getId(), u.getEmail(), u.getRol()));
        return new AuthResponseDTO(token, "Bearer", jwtService.segundosDeValidez(), mapeador.aUsuario(u));
    }
}
