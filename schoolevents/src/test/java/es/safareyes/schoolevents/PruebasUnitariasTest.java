package es.safareyes.schoolevents;

import es.safareyes.schoolevents.Modelos.RolEnum;
import es.safareyes.schoolevents.Seguridad.JwtService;
import es.safareyes.schoolevents.Seguridad.UsuarioPrincipal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas sin Spring ni base de datos: rápidas y fáciles de explicar. */
class PruebasUnitariasTest {

    @Test
    void tokenValidoDevuelveLaIdentidad() {
        var jwt = new JwtService("clave-de-prueba-de-al-menos-32-caracteres!!", 60);
        String token = jwt.generar(new UsuarioPrincipal(7L, "a@b.es", RolEnum.ESTUDIANTE));
        var identidad = jwt.validar(token);
        assertTrue(identidad.isPresent());
        assertEquals(7L, identidad.get().id());
        assertEquals(RolEnum.ESTUDIANTE, identidad.get().rol());
    }

    @Test
    void tokenManipuladoSeRechaza() {
        var jwt = new JwtService("clave-de-prueba-de-al-menos-32-caracteres!!", 60);
        String token = jwt.generar(new UsuarioPrincipal(7L, "a@b.es", RolEnum.ESTUDIANTE));
        assertTrue(jwt.validar(token + "x").isEmpty());
    }
}
