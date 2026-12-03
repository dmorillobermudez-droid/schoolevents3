package es.safareyes.schoolevents.service;


import es.safareyes.schoolevents.DTO.CategoriaResponseDTO;
import es.safareyes.schoolevents.DTO.Mapeador;
import es.safareyes.schoolevents.Excepciones.RecursoNoEncontradoException;
import es.safareyes.schoolevents.Modelos.Categoria;
import es.safareyes.schoolevents.Repositorios.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Mantenimiento de los catálogos que usa el resto de la app: cursos y lugares. */
@Slf4j
@Service
@RequiredArgsConstructor

public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final EventoRepository eventoRepository;
    private final Mapeador mapeador;



    private Optional<Categoria> buscar(Long id){
        return categoriaRepository.findById(id);
    };
    @Transactional(readOnly = true)
    public CategoriaResponseDTO findById(Long id) {
        return mapeador.aCategoria(buscar(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la categoría " + id)));
    }
}
