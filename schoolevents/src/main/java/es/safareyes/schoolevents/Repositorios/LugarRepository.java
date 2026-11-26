package es.safareyes.schoolevents.Repositorios;

import es.safareyes.schoolevents.Modelos.Lugar;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LugarRepository extends JpaRepository<Lugar, Long> {

    boolean existsByNombreIgnoreCase(String nombre);
}
