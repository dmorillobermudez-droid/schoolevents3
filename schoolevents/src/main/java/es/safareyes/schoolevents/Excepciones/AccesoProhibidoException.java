package es.safareyes.schoolevents.Excepciones;

/** 403: recurso ajeno o curso no permitido */
public class AccesoProhibidoException extends RuntimeException {
    public AccesoProhibidoException(String mensaje) { super(mensaje); }
}
