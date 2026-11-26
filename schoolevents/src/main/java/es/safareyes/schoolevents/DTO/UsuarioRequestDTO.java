package es.safareyes.schoolevents.DTO;

import jakarta.validation.constraints.*;

/** Registro de un estudiante (el rol siempre es ESTUDIANTE; los demás roles los crea un admin). */
public record UsuarioRequestDTO(
        @NotBlank @Size(max = 100) String nombre,
        @NotBlank @Size(max = 150) String apellidos,
        @NotBlank @Size(min = 3, max = 50) String username,
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres") String password,
        @NotNull Long cursoId) {
}
