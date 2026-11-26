package es.safareyes.schoolevents.Excepciones;

/** 409: duplicados o estado incompatible */
public class ConflictoException extends RuntimeException {
    public ConflictoException(String mensaje) { super(mensaje); }
}
