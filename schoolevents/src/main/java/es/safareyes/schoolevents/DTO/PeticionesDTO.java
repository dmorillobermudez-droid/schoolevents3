package es.safareyes.schoolevents.DTO;

import es.safareyes.schoolevents.Modelos.Categoria;
import es.safareyes.schoolevents.Modelos.Evento;
import es.safareyes.schoolevents.Modelos.Inscripcion;
import es.safareyes.schoolevents.Modelos.RolEnum;
import jakarta.validation.constraints.*;

/** Peticiones pequeñas agrupadas en un solo fichero. */
public final class PeticionesDTO {

    private PeticionesDTO() {}

    public record CambioEstado(@NotNull Evento.Estado estado) {}

    public record PasarLista(@NotNull Inscripcion.Asistencia asistencia) {}

    public record NuevaCategoria(@NotBlank @Size(min = 1, max = 100) @NotNull Categoria categoria) {}

    public record NuevaPublicacion(@NotBlank @Size(max = 100) String nombre,
                                   @NotBlank @Size(max = 100) String icono,
                                   @NotBlank @Pattern(regexp = "#[0-9A-Fa-f]{6}$" , message = "El color debe tener el formato #RRGGBB") String color ) {} //para estidar

    public record NuevoCurso(@NotBlank @Size(max = 100) String nombre) {}

    public record NuevoLugar(@NotBlank @Size(max = 100) String nombre,
                             @NotNull @Positive Integer aforo) {}

    /** Alta de usuarios por un administrador: puede elegir cualquier rol. cursoId solo para ESTUDIANTE. */
    public record NuevoUsuario(@NotBlank @Size(max = 100) String nombre,
                               @NotBlank @Size(max = 150) String apellidos,
                               @NotBlank @Size(min = 3, max = 50) String username,
                               @NotBlank @Email @Size(max = 150) String email,
                               @NotBlank @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres") String password,
                               @NotNull RolEnum rol,
                               Long cursoId) {}
}
