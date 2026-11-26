package es.safareyes.schoolevents.DTO;

public record AuthResponseDTO(String token, String tipo, long expiraEnSegundos, UsuarioResponseDTO usuario) {
}
