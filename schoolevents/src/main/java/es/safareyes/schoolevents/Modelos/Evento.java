package es.safareyes.schoolevents.Modelos;

import jakarta.persistence.*;
import lombok.*;

import org.hibernate.annotations.BatchSize;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "eventos")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
@ToString(exclude = {"categoria", "lugar", "organizador", "cursos"})
public class Evento {

    public enum Estado { BORRADOR, PUBLICADO, FINALIZADO, CANCELADO }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, length = 2000)
    private String descripcion;

    @Column(length = 1000)
    private String requisitos;

    @Column(nullable = false)
    private LocalDateTime fechaInicio;

    @Column(nullable = false)
    private LocalDateTime fechaFin;

    /** Opcional: si es null se puede uno apuntar hasta que empiece el evento. */
    private LocalDateTime fechaLimiteInscripcion;

    /** Opcional: si es null no hay límite de plazas. */
    private Integer aforo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Estado estado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lugar_id", nullable = false)
    private Lugar lugar;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organizador_id", nullable = false)
    private Usuario organizador;

    /** N:M con curso. Vacío = abierto a todo el centro. */
    @BatchSize(size = 50)   // evita una consulta por evento al listar
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "eventos_cursos",
            joinColumns = @JoinColumn(name = "evento_id"),
            inverseJoinColumns = @JoinColumn(name = "curso_id"))
    private Set<Curso> cursos = new HashSet<>();

    @Column(nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    @Column(nullable = false)
    private LocalDateTime actualizadoEn;

    /** Regla de propiedad: solo el organizador del evento o un administrador. */
    public boolean esGestionadoPor(Long usuarioId, RolEnum rol) {
        return rol == RolEnum.ADMIN || (usuarioId != null && organizador.getId().equals(usuarioId));
    }

    /** Borradores y cancelados solo los ve quien los gestiona; PUBLICADO y FINALIZADO los ve cualquiera. */
    public boolean esVisiblePara(Long usuarioId, RolEnum rol) {
        if (estado == Estado.PUBLICADO || estado == Estado.FINALIZADO) {
            return true;
        }
        return rol != null && rol != RolEnum.ESTUDIANTE && esGestionadoPor(usuarioId, rol);
    }

    @PrePersist
    void antesDeCrear() {
        creadoEn = LocalDateTime.now();
        actualizadoEn = creadoEn;
    }

    @PreUpdate
    void antesDeActualizar() {
        actualizadoEn = LocalDateTime.now();
    }
}
