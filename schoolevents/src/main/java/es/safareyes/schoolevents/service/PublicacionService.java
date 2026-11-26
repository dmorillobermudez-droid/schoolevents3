package es.safareyes.schoolevents.service;

import es.safareyes.schoolevents.DTO.Mapeador;
import es.safareyes.schoolevents.DTO.RespuestasDTO;
import es.safareyes.schoolevents.Excepciones.*;
import es.safareyes.schoolevents.Modelos.*;
import es.safareyes.schoolevents.Repositorios.*;
import es.safareyes.schoolevents.Seguridad.UsuarioPrincipal;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Publicaciones de resultados de un evento y subida/descarga de sus fotos. */
@Slf4j
@Service
public class PublicacionService {

    private static final int MAX_FOTOS = 10;
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Map<String, String> EXTENSIONES = Map.of("image/jpeg", "jpg", "image/png", "png", "image/webp", "webp");

    private final EventoRepository eventoRepository;
    private final PublicacionRepository publicacionRepository;
    private final FotoRepository fotoRepository;
    private final InscripcionRepository inscripcionRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacionService notificacionService;
    private final Mapeador mapeador;
    private final Path carpeta;

    public PublicacionService(EventoRepository eventoRepository, PublicacionRepository publicacionRepository,
                              FotoRepository fotoRepository, InscripcionRepository inscripcionRepository,
                              UsuarioRepository usuarioRepository, NotificacionService notificacionService,
                              Mapeador mapeador, @Value("${app.storage.dir:./uploads}") String directorio) {
        this.eventoRepository = eventoRepository;
        this.publicacionRepository = publicacionRepository;
        this.fotoRepository = fotoRepository;
        this.inscripcionRepository = inscripcionRepository;
        this.usuarioRepository = usuarioRepository;
        this.notificacionService = notificacionService;
        this.mapeador = mapeador;
        this.carpeta = Path.of(directorio).toAbsolutePath().normalize();
    }

    @PostConstruct
    void crearCarpeta() throws IOException {
        Files.createDirectories(carpeta);
    }

    @Transactional
    public RespuestasDTO.Publicacion crear(Long eventoId, String texto, UsuarioPrincipal principal) {
        Evento evento = eventoRepository.findById(eventoId).orElseThrow(() -> noExisteEvento(eventoId));
        // Solo se publican resultados cuando el evento ya ha terminado
        if (evento.getEstado() != Evento.Estado.FINALIZADO) {
            throw new ReglaNegocioException("Solo se publican resultados en eventos FINALIZADO");
        }
        // Regla de propiedad: el organizador (o admin) o un estudiante que asistió de verdad
        boolean esGestor = evento.esGestionadoPor(principal.id(), principal.rol());
        boolean asistio = inscripcionRepository.existsByEventoIdAndUsuarioIdAndAsistencia(
                eventoId, principal.id(), Inscripcion.Asistencia.CONFIRMADA);
        if (!esGestor && !asistio) {
            throw new AccesoProhibidoException("Solo el organizador o quienes asistieron al evento pueden publicar");
        }
        Publicacion p = new Publicacion();
        p.setEvento(evento);
        p.setAutor(usuarioRepository.getReferenceById(principal.id()));
        p.setTexto(texto.trim());
        p = publicacionRepository.save(p);
        notificacionService.notificarInscritos(evento, Notificacion.Tipo.NUEVOS_RESULTADOS,
                "Nuevos resultados publicados en «" + evento.getTitulo() + "»",
                Notificacion.Recurso.PUBLICACION, p.getId(), principal.id());
        return mapeador.aPublicacion(p);
    }

    @Transactional(readOnly = true)
    public List<RespuestasDTO.Publicacion> listar(Long eventoId, UsuarioPrincipal principal) {
        Evento evento = eventoRepository.findById(eventoId).orElseThrow(() -> noExisteEvento(eventoId));
        if (!evento.esVisiblePara(principal == null ? null : principal.id(), principal == null ? null : principal.rol())) {
            throw noExisteEvento(eventoId);
        }
        return mapeador.aPublicaciones(publicacionRepository.findByEventoIdOrderByCreadaEnDesc(eventoId));
    }

    @Transactional
    public RespuestasDTO.Foto subirFoto(Long publicacionId, MultipartFile fichero, UsuarioPrincipal principal) {
        Publicacion p = publicacionRepository.findById(publicacionId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la publicación " + publicacionId));
        if (!p.getAutor().getId().equals(principal.id())) {
            throw new AccesoProhibidoException("Solo el autor de la publicación puede subir fotos");
        }
        long actuales = fotoRepository.countByPublicacionId(publicacionId);
        if (actuales >= MAX_FOTOS) {
            throw new ReglaNegocioException("Una publicación admite como máximo " + MAX_FOTOS + " fotos");
        }

        // --- validaciones del fichero ---
        if (fichero == null || fichero.isEmpty()) {
            throw new FicheroNoValidoException("No se ha enviado ningún fichero", HttpStatus.BAD_REQUEST);
        }
        if (fichero.getSize() > MAX_BYTES) {
            throw new FicheroNoValidoException("El fichero supera el tamaño máximo de 5 MB", HttpStatus.PAYLOAD_TOO_LARGE);
        }
        String tipo = fichero.getContentType() == null ? "" : fichero.getContentType().toLowerCase(Locale.ROOT);
        String extension = EXTENSIONES.get(tipo);
        if (extension == null) {
            throw new FicheroNoValidoException("Solo se admiten imágenes JPEG, PNG o WebP", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }
        try (InputStream in = fichero.getInputStream()) {
            // Se mira el contenido real (primeros bytes), no solo lo que dice el cliente
            if (!firmaCorrecta(tipo, in.readNBytes(12))) {
                throw new FicheroNoValidoException("El contenido no es una imagen " + tipo, HttpStatus.UNSUPPORTED_MEDIA_TYPE);
            }
        } catch (IOException e) {
            throw new FicheroNoValidoException("No se ha podido leer el fichero", HttpStatus.BAD_REQUEST);
        }

        // --- guardado: el nombre en disco es un UUID, nunca el que manda el cliente ---
        String clave = UUID.randomUUID() + "." + extension;
        try (InputStream in = fichero.getInputStream()) {
            Files.copy(in, carpeta.resolve(clave));
        } catch (IOException e) {
            throw new IllegalStateException("No se ha podido guardar el fichero", e);
        }
        String original = fichero.getOriginalFilename() == null ? "foto" : fichero.getOriginalFilename();
        Foto f = new Foto();
        f.setPublicacion(p);
        f.setNombreOriginal(original.length() > 255 ? original.substring(original.length() - 255) : original);
        f.setClaveDisco(clave);
        f.setTipoContenido(tipo);
        f.setTamanio(fichero.getSize());
        f.setOrden(fotoRepository.findFirstByPublicacionIdOrderByOrdenDesc(publicacionId)
                .map(ultima -> ultima.getOrden() + 1).orElse(1));
        return mapeador.aFoto(fotoRepository.save(f));
    }

    /** Datos para devolver la imagen. */
    public record FotoDescarga(Resource recurso, String tipoContenido) {}

    @Transactional(readOnly = true)
    public FotoDescarga descargar(Long fotoId) {
        Foto f = fotoRepository.findById(fotoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la foto " + fotoId));
        Path ruta = carpeta.resolve(f.getClaveDisco()).normalize();
        if (!ruta.startsWith(carpeta) || !Files.isReadable(ruta)) {
            throw new RecursoNoEncontradoException("El fichero de la imagen no está disponible");
        }
        return new FotoDescarga(new FileSystemResource(ruta), f.getTipoContenido());
    }

    /** Fotos de todas las publicaciones de un evento visible. */
    @Transactional(readOnly = true)
    public List<RespuestasDTO.Foto> fotosDeEvento(Long eventoId, UsuarioPrincipal principal) {
        Evento evento = eventoRepository.findById(eventoId).orElseThrow(() -> noExisteEvento(eventoId));
        if (!evento.esVisiblePara(principal == null ? null : principal.id(), principal == null ? null : principal.rol())) {
            throw noExisteEvento(eventoId);
        }
        return fotoRepository.findByPublicacionEventoIdOrderByPublicacionIdAscOrdenAsc(eventoId).stream()
                .map(mapeador::aFoto).toList();
    }

    /** Borra la foto (BD y fichero en disco). Solo el autor de la publicación o un administrador. */
    @Transactional
    public void borrarFoto(Long fotoId, UsuarioPrincipal principal) {
        Foto f = fotoRepository.findById(fotoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la foto " + fotoId));
        if (!principal.esAdmin() && !f.getPublicacion().getAutor().getId().equals(principal.id())) {
            throw new AccesoProhibidoException("Solo el autor de la publicación o un administrador puede borrar la foto");
        }
        fotoRepository.delete(f);
        fotoRepository.flush();
        Path ruta = carpeta.resolve(f.getClaveDisco()).normalize();
        try {
            if (ruta.startsWith(carpeta)) {
                Files.deleteIfExists(ruta);
            }
        } catch (IOException e) {
            log.warn("No se pudo borrar el fichero {} de la foto {}", ruta, fotoId, e);
        }
        log.info("Foto {} borrada por el usuario {}", fotoId, principal.id());
    }

    private static boolean firmaCorrecta(String tipo, byte[] b) {
        return switch (tipo) {
            case "image/jpeg" -> b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
            case "image/png" -> b.length >= 4 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
            case "image/webp" -> b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                    && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
            default -> false;
        };
    }

    private RecursoNoEncontradoException noExisteEvento(Long id) {
        return new RecursoNoEncontradoException("No existe el evento con id " + id);
    }
}
