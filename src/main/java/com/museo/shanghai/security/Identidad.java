package com.museo.shanghai.security;

import com.museo.shanghai.entity.Usuario;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

public final class Identidad extends User {
    private final long id;
    private final long revision;

    public Identidad(Usuario usuario, boolean habilitado) {
        super(usuario.correo, usuario.passwordHash, habilitado, true, true, true,
                AuthorityUtils.createAuthorityList("ROLE_" + usuario.rol.codigo.name()));
        this.id = usuario.id;
        this.revision = usuario.revisionSesion;
    }

    public long id() {
        return id;
    }

    public long revision() {
        return revision;
    }
}
