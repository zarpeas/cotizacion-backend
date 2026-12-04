package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.LoginResponse;
import com.cotizacion.cotizacion_backend.repository.UsuarioRepository;
import com.cotizacion.cotizacion_backend.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;

    public AuthService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional
    public void registrarIngreso(String username) {
        usuarioRepository.findByUsername(username).ifPresent(usuario -> {
            usuario.setFecha_entrada(LocalDateTime.now());
            usuarioRepository.save(usuario);
        });
    }

    public LoginResponse construirRespuesta(AppUserPrincipal principal) {
        return new LoginResponse(
                principal.getIdUsuario(),
                principal.getNombres(),
                principal.getApellidos(),
                principal.getUsername(),
                principal.getRol());
    }
}
