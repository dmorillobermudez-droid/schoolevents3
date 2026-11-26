package es.safareyes.schoolevents.Repositorios;

import es.safareyes.schoolevents.Modelos.Curso;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CursoRepository extends JpaRepository<Curso, Long> {

    boolean existsByNombreIgnoreCase(String nombre);
}
