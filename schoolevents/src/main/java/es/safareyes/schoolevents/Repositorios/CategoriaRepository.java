package es.safareyes.schoolevents.Repositorios;

import es.safareyes.schoolevents.Modelos.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    boolean existsByNombreIgnoreCase(String nombre);//esto es para q me ignore mientras estudio si no no arranca
}
