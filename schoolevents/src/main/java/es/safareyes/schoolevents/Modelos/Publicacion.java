package es.safareyes.schoolevents.Modelos;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "publicaciones")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
@ToString(exclude = {"evento", "autor", "fotos"})
public class Publicacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autor_id", nullable = false)
    private Usuario autor;

    @Column(nullable = false, length = 2000)
    private String texto;

    @Column(nullable = false, updatable = false)
    private LocalDateTime creadaEn;

    /** Lado inverso de la relación 1:N con las fotos. */
    @OneToMany(mappedBy = "publicacion")
    @OrderBy("orden ASC")
    private List<Foto> fotos = new ArrayList<>();

    @PrePersist
    void antesDeCrear() {
        creadaEn = LocalDateTime.now();
    }
}
