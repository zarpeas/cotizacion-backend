package com.cotizacion.cotizacion_backend.controller;


import com.cotizacion.cotizacion_backend.dto.DashboardStatsDTO;
import com.cotizacion.cotizacion_backend.security.AppUserPrincipal;
import com.cotizacion.cotizacion_backend.service.CotizacionService;
import com.cotizacion.cotizacion_backend.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired
    private DashboardService dashboardService;

    @GetMapping("/stats")
    public ResponseEntity<DashboardStatsDTO> getStats(@AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(dashboardService.obtenerEstadisticas(principal));
    }


}