package es.safareyes.schoolevents.Seguridad;

import es.safareyes.schoolevents.Modelos.RolEnum;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

/** Identidad que sale del token JWT (id, email y rol). Los controladores la reciben con @AuthenticationPrincipal. */
public record UsuarioPrincipal(Long id, String email, RolEnum rol) {

    public boolean esAdmin() {
        return rol == RolEnum.ADMIN;
    }

    /** Spring Security espera los roles con el prefijo ROLE_. */
    public List<GrantedAuthority> autoridades() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
    }
}
