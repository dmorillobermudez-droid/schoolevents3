package es.safareyes.schoolevents.Seguridad;

import es.safareyes.schoolevents.Modelos.RolEnum;

/**
 * Identidad del usuario que hace la petición (id, email y rol).
 * Ahora la rellena el paquete Provisional a partir de la cabecera X-Usuario-Id.
 *
 * TODO SEGURIDAD (paso 5): añadir el método autoridades() para que Spring Security conozca el rol
 * (List<GrantedAuthority> con "ROLE_" + rol.name()).
 */
public record UsuarioPrincipal(Long id, String email, RolEnum rol) {

    public boolean esAdmin() {
        return rol == RolEnum.ADMIN;
    }
}
