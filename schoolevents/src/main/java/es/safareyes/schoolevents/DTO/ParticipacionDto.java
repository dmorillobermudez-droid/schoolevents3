package es.safareyes.schoolevents.DTO;

/** Fila del informe: asistentes confirmados por categoría y curso. Se rellena directo desde JPQL (SELECT new). */
public record ParticipacionDto(String categoria, String curso, long total) {
}
