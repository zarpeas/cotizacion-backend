package com.cotizacion.cotizacion_backend.controller;

import com.cotizacion.cotizacion_backend.dto.ReglaMarkupDTO;
import com.cotizacion.cotizacion_backend.service.ReglaMarkupService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reglas-markup")
public class ReglaMarkupController {

    @Autowired private ReglaMarkupService service;

    @GetMapping
    public List<ReglaMarkupDTO> listar() {
        return service.listar();
    }

    @PostMapping
    public ResponseEntity<ReglaMarkupDTO> crear(@Valid @RequestBody ReglaMarkupDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(dto));
    }

    @PutMapping("/{id}")
    public ReglaMarkupDTO actualizar(@PathVariable Integer id,
                                     @Valid @RequestBody ReglaMarkupDTO dto) {
        return service.actualizar(id, dto);
    }

    @PatchMapping("/{id}/estado")
    public ReglaMarkupDTO cambiarEstado(@PathVariable Integer id,
                                        @RequestParam boolean activo) {
        return service.cambiarEstado(id, activo);
    }
}
