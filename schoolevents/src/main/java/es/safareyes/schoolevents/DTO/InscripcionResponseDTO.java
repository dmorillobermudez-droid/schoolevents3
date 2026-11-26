package es.safareyes.schoolevents.DTO;

import es.safareyes.schoolevents.Modelos.Inscripcion;

import java.time.LocalDateTime;

public record InscripcionResponseDTO(
        Long id, Long eventoId, String eventoTitulo, UsuarioResponseDTO usuario,
        Inscripcion.Tipo tipo, Inscripcion.Estado estado, Inscripcion.Asistencia asistencia,
        LocalDateTime fechaSolicitud, Integer posicionEspera) {

    public InscripcionResponseDTO conPosicion(Integer posicion) {
        return new InscripcionResponseDTO(id, eventoId, eventoTitulo, usuario, tipo, estado, asistencia,
                fechaSolicitud, posicion);
    }
}
