package es.safareyes.schoolevents.Modelos;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Historial de cambios de inicio, fin o lugar de un evento publicado (RN-06). */
@Entity
@Table(name = "cambios_evento")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
@ToString(exclude = {"evento", "autor"})
public class CambioEvento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;

    @Column(nullable = false, length = 50)
    private String campo;

    @Column(length = 255)
    private String valorAnterior;

    @Column(length = 255)
    private String valorNuevo;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autor_id", nullable = false)
    private Usuario autor;
}
