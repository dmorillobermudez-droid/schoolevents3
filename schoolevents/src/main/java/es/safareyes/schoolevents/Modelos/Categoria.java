package es.safareyes.schoolevents.Modelos;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "categorias")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
@ToString
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String nombre;

    /** Nombre del icono que dibuja el cliente (por ejemplo "trophy"). */
    @Column(nullable = false, length = 50)
    private String icono;

    /** Color en hexadecimal (#RRGGBB). */
    @Column(nullable = false, length = 7)
    private String color;
}
