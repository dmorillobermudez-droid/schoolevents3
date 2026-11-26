package es.safareyes.schoolevents.DTO;

import es.safareyes.schoolevents.Modelos.RolEnum;

public record UsuarioResponseDTO(Long id, String nombre, String apellidos, String username, String email,
                                 RolEnum rol, String curso) {
}
