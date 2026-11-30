package com.cotizacion.cotizacion_backend.security;

import com.cotizacion.cotizacion_backend.entity.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/** Authenticated user whose id and role are taken from the database, never from the browser. */
public class AppUserPrincipal implements UserDetails {

    private final Integer idUsuario;
    private final String username;
    private final String passwordHash;
    private final String nombres;
    private final String apellidos;
    private final String rol;
    private final boolean enabled;

    public AppUserPrincipal(Usuario usuario) {
        this.idUsuario = usuario.getIdUsuario();
        this.username = usuario.getUsername();
        this.passwordHash = usuario.getPasswordHash();
        this.nombres = usuario.getNombres();
        this.apellidos = usuario.getApellidos();
        this.rol = usuario.getRol();
        this.enabled = Boolean.TRUE.equals(usuario.getEstado());
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public String getNombres() {
        return nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public String getRol() {
        return rol;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (rol == null || rol.isBlank()) {
            return List.of();
        }
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol.trim().toUpperCase()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
