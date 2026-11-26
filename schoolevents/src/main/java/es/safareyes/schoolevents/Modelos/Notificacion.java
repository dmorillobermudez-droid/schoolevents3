package es.safareyes.schoolevents.Modelos;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "notificaciones")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
@ToString(exclude = "destinatario")
public class Notificacion {

    public enum Tipo { EVENTO_MODIFICADO, EVENTO_CANCELADO, PLAZA_OBTENIDA, RECORDATORIO_24H, RECORDATORIO_1H, NUEVOS_RESULTADOS }
    public enum Recurso { EVENTO, PUBLICACION }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destinatario_id", nullable = false)
    private Usuario destinatario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Tipo tipo;

    @Column(nullable = false, length = 500)
    private String mensaje;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Recurso recurso;

    @Column(nullable = false)
    private Long recursoId;

    @Column(nullable = false)
    private boolean leida;

    @Column(nullable = false, updatable = false)
    private LocalDateTime creadaEn;

    @PrePersist
    void antesDeCrear() {
        creadaEn = LocalDateTime.now();
    }
}
