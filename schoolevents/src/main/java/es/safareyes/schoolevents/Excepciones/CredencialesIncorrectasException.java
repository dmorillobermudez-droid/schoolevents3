package es.safareyes.schoolevents.Excepciones;

/** Login con email o contraseña incorrectos (401). Sustituye a BadCredentialsException de Spring Security. */
public class CredencialesIncorrectasException extends RuntimeException {
    public CredencialesIncorrectasException() {
        super("Credenciales incorrectas");
    }
}
