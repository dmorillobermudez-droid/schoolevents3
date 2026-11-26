package es.safareyes.schoolevents.service;

import es.safareyes.schoolevents.DTO.Mapeador;
import es.safareyes.schoolevents.DTO.PeticionesDTO;
import es.safareyes.schoolevents.DTO.RespuestasDTO;
import es.safareyes.schoolevents.Excepciones.ConflictoException;
import es.safareyes.schoolevents.Excepciones.RecursoNoEncontradoException;
import es.safareyes.schoolevents.Modelos.Curso;
import es.safareyes.schoolevents.Modelos.Lugar;
import es.safareyes.schoolevents.Repositorios.CursoRepository;
import es.safareyes.schoolevents.Repositorios.EventoRepository;
import es.safareyes.schoolevents.Repositorios.LugarRepository;
import es.safareyes.schoolevents.Repositorios.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Mantenimiento de los catálogos que usa el resto de la app: cursos y lugares. */
@Slf4j
@Service
@RequiredArgsConstructor
public class CatalogoService {

    private final CursoRepository cursoRepository;
    private final LugarRepository lugarRepository;
    private final EventoRepository eventoRepository;
    private final UsuarioRepository usuarioRepository;
    private final Mapeador mapeador;

    // ---------- cursos ----------

    @Transactional(readOnly = true)
    public List<RespuestasDTO.Curso> cursos() {
        return cursoRepository.findAll(Sort.by("id")).stream().map(mapeador::aCursoDto).toList();
    }

    @Transactional(readOnly = true)
    public RespuestasDTO.Curso curso(Long id) {
        return mapeador.aCursoDto(buscarCurso(id));
    }

    @Transactional
    public RespuestasDTO.Curso crearCurso(PeticionesDTO.NuevoCurso dto) {
        String nombre = dto.nombre().trim();
        if (cursoRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoException("Ya existe el curso «" + nombre + "»");
        }
        Curso c = new Curso();
        c.setNombre(nombre);
        Curso guardado = cursoRepository.save(c);
        log.info("Curso {} creado: {}", guardado.getId(), nombre);
        return mapeador.aCursoDto(guardado);
    }

    /** No se borra un curso con alumnos o con eventos restringidos a él: se perdería información. */
    @Transactional
    public void borrarCurso(Long id) {
        Curso c = buscarCurso(id);
        if (usuarioRepository.existsByCursoId(id)) {
            throw new ConflictoException("No se puede borrar el curso «" + c.getNombre() + "»: tiene estudiantes");
        }
        if (eventoRepository.existsByCursosId(id)) {
            throw new ConflictoException("No se puede borrar el curso «" + c.getNombre() + "»: hay eventos restringidos a él");
        }
        cursoRepository.delete(c);
        log.info("Curso {} borrado", id);
    }

    // ---------- lugares ----------

    @Transactional(readOnly = true)
    public RespuestasDTO.Lugar lugar(Long id) {
        return mapeador.aLugar(buscarLugar(id));
    }

    @Transactional
    public RespuestasDTO.Lugar crearLugar(PeticionesDTO.NuevoLugar dto) {
        String nombre = dto.nombre().trim();
        if (lugarRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoException("Ya existe el lugar «" + nombre + "»");
        }
        Lugar l = new Lugar();
        l.setNombre(nombre);
        l.setAforo(dto.aforo());
        Lugar guardado = lugarRepository.save(l);
        log.info("Lugar {} creado: {} (aforo {})", guardado.getId(), nombre, dto.aforo());
        return mapeador.aLugar(guardado);
    }

    /** Un lugar con eventos (aunque estén cancelados) no se borra: los eventos lo necesitan. */
    @Transactional
    public void borrarLugar(Long id) {
        Lugar l = buscarLugar(id);
        if (eventoRepository.existsByLugarId(id)) {
            throw new ConflictoException("No se puede borrar «" + l.getNombre() + "»: tiene eventos asociados");
        }
        lugarRepository.delete(l);
        log.info("Lugar {} borrado", id);
    }

    // ---------- utilidades ----------

    private Curso buscarCurso(Long id) {
        return cursoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el curso " + id));
    }

    private Lugar buscarLugar(Long id) {
        return lugarRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el lugar " + id));
    }
}
