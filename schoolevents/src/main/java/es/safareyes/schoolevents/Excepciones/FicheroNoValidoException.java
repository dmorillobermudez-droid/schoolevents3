package es.safareyes.schoolevents.Excepciones;

import org.springframework.http.HttpStatus;

/** 415 (tipo no permitido), 413 (demasiado grande) o 400 (fichero vacío). */
public class FicheroNoValidoException extends RuntimeException {
    private final HttpStatus estado;

    public FicheroNoValidoException(String mensaje, HttpStatus estado) {
        super(mensaje);
        this.estado = estado;
    }

    public HttpStatus getEstado() { return estado; }
}
