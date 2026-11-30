package es.safareyes.schoolevents.DTO;

import es.safareyes.schoolevents.Modelos.*;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;
import java.util.Optional;

/** MapStruct genera la implementación en tiempo de compilación: entidad -> DTO sin escribir getters a mano. */
@Mapper(componentModel = "spring")
public interface Mapeador {

    CategoriaResponseDTO aCategoria(Optional<Categoria> categoria);

    CategoriaResponseDTO aCategoria(Categoria categoria);

    RespuestasDTO.Lugar aLugar(Lugar lugar);

    RespuestasDTO.Curso aCursoDto(Curso curso);

    @Mapping(source = "curso.nombre", target = "curso")
    UsuarioResponseDTO aUsuario(Usuario usuario);

    @Mapping(target = "organizador", expression = "java(evento.getOrganizador().getNombre() + \" \" + evento.getOrganizador().getApellidos())")
    @Mapping(target = "plazasOcupadas", ignore = true)
    @Mapping(target = "cambios", ignore = true)
    EventoResponseDTO aEvento(Evento evento);

    @Mapping(source = "evento.id", target = "eventoId")
    @Mapping(source = "evento.titulo", target = "eventoTitulo")
    @Mapping(target = "posicionEspera", ignore = true)
    InscripcionResponseDTO aInscripcion(Inscripcion inscripcion);

    RespuestasDTO.NotificacionDTO aNotificacion(Notificacion notificacion);

    @Mapping(target = "url", expression = "java(\"/api/v1/fotos/\" + foto.getId())")
    RespuestasDTO.Foto aFoto(Foto foto);

    @Mapping(source = "evento.id", target = "eventoId")
    @Mapping(target = "autor", expression = "java(publicacion.getAutor().getNombre() + \" \" + publicacion.getAutor().getApellidos())")
    RespuestasDTO.Publicacion aPublicacion(Publicacion publicacion);

    List<RespuestasDTO.Publicacion> aPublicaciones(List<Publicacion> publicaciones);

    /** Un curso se muestra solo con su nombre. */
    default String nombreCurso(Curso curso) {
        return curso.getNombre();
    }
}
