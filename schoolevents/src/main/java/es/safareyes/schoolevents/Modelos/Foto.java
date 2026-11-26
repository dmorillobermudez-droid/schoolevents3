package es.safareyes.schoolevents.Modelos;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Solo metadatos: el fichero está en disco con nombre UUID (claveDisco). */
@Entity
@Table(name = "fotos_publicacion")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
@ToString(exclude = "publicacion")
public class Foto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "publicacion_id", nullable = false)
    private Publicacion publicacion;

    @Column(nullable = false, length = 255)
    private String nombreOriginal;

    @Column(nullable = false, unique = true, length = 100)
    private String claveDisco;

    @Column(nullable = false, length = 50)
    private String tipoContenido;

    @Column(nullable = false)
    private Long tamanio;

    @Column(nullable = false)
    private Integer orden;

    @Column(nullable = false, updatable = false)
    private LocalDateTime subidaEn;

    @PrePersist
    void antesDeCrear() {
        subidaEn = LocalDateTime.now();
    }
}
