package com.cotizacion.cotizacion_backend.repository;

import com.cotizacion.cotizacion_backend.entity.HistorialEstadosCotizacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HistorialEstadosCotizacionRepository
        extends JpaRepository<HistorialEstadosCotizacion, Long> {
}
