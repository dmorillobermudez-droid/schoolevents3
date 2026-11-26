package es.safareyes.schoolevents.DTO;

import es.safareyes.schoolevents.Modelos.Notificacion;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Respuestas pequeñas agrupadas en un solo fichero. */
public final class RespuestasDTO {

    private RespuestasDTO() {}

    public record Lugar(Long id, String nombre, Integer aforo) {}

    public record Curso(Long id, String nombre) {}

    public record Foto(Long id, String nombreOriginal, String tipoContenido, Long tamanio, Integer orden, String url) {}

    public record Publicacion(Long id, Long eventoId, String autor, String texto, LocalDateTime creadaEn, List<Foto> fotos) {}

    public record NotificacionDTO(Long id, Notificacion.Tipo tipo, String mensaje, Notificacion.Recurso recurso,
                                  Long recursoId, boolean leida, LocalDateTime creadaEn) {}

    public record CalendarioItem(Long id, String titulo, String hora, String categoria, String lugar) {}

    public record DiaCalendario(LocalDate dia, List<CalendarioItem> eventos) {}

    public record Calendario(int anio, int mes, List<DiaCalendario> dias) {}

    public record ParticipacionMes(String mes, String categoria, long total) {}

    public record Informe(LocalDate desde, LocalDate hasta, long total,
                          List<ParticipacionDto> porCategoriaYCurso, List<ParticipacionMes> porMes) {}
}
