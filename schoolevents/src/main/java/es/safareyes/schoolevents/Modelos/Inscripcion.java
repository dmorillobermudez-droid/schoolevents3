package es.safareyes.schoolevents.Modelos;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "inscripciones", uniqueConstraints =
        @UniqueConstraint(name = "uq_inscripcion", columnNames = {"evento_id", "usuario_id"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
@ToString(exclude = {"evento", "usuario"})
public class Inscripcion {

    public enum Tipo { ME_INTERESA, ASISTIRE }
    public enum Estado { ACTIVA, EN_ESPERA }
    public enum Asistencia { PENDIENTE, CONFIRMADA, AUSENTE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Tipo tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Estado estado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Asistencia asistencia;

    /** Cuándo pidió plaza: ordena la lista de espera. */
    @Column(nullable = false)
    private LocalDateTime fechaSolicitud;

    // Marcas para que los recordatorios no se envíen dos veces (la tarea es idempotente)
    @Column(name = "recordatorio_24h", nullable = false)
    private boolean recordatorio24h;

    @Column(name = "recordatorio_1h", nullable = false)
    private boolean recordatorio1h;
}
