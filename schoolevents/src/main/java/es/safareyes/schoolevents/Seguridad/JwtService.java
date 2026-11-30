package es.safareyes.schoolevents.Seguridad;

import es.safareyes.schoolevents.Modelos.RolEnum;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;

@Service
public class JwtService {

    private final SecretKey clave;
    private final long minutos;

    public JwtService(@Value("${app.jwt.secret}") String secreto,
                      @Value("${app.jwt.expiration-minutes:60}") long minutos) {
        if (secreto == null || secreto.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 caracteres");
        }
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.minutos = minutos;
    }

    public String generar(UsuarioPrincipal p) {
        Date ahora = new Date();
        return Jwts.builder()
                .subject(p.email())
                .claim("uid", p.id())
                .claim("rol", p.rol().name())
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + minutos * 60_000))
                .signWith(clave)
                .compact();
    }

    /** Devuelve la identidad si la firma es correcta y el token no ha caducado. */
    public Optional<UsuarioPrincipal> validar(String token) {// devuelve la entiedad si es correcto y el token esta bien escrito o ha caducado
        try {
            Claims c = Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
            Long id = ((Number) c.get("uid")).longValue();
            return Optional.of(new UsuarioPrincipal(id, c.getSubject(), RolEnum.valueOf(c.get("rol", String.class))));
        } catch (JwtException | IllegalArgumentException | ClassCastException | NullPointerException e) {
            return Optional.empty();
        }
    }

    public long segundosDeValidez() {
        return minutos * 60;
    } //aqui es el tiempo q tienes  esos permisos
}
