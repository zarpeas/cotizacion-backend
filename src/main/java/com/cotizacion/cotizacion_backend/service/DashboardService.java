package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.*;
import com.cotizacion.cotizacion_backend.entity.Cotizacion;
import com.cotizacion.cotizacion_backend.entity.CotizacionDetalle;
import com.cotizacion.cotizacion_backend.repository.ClienteRepository;
import com.cotizacion.cotizacion_backend.repository.CotizacionDetalleRepository;
import com.cotizacion.cotizacion_backend.repository.CotizacionRepository;
import com.cotizacion.cotizacion_backend.security.AppUserPrincipal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class DashboardService {

    @Autowired private ClienteRepository clienteRepo;
    @Autowired private CotizacionRepository cotizacionRepo;
    @Autowired private CotizacionDetalleRepository detalleRepo;

    public DashboardStatsDTO obtenerEstadisticas(AppUserPrincipal principal) {

        Integer idUsuario = idUsuarioFiltro(principal);

        // Los clientes son compartidos por la empresa
        Long totalClientes = clienteRepo.count();
        Long totalCotizaciones = idUsuario == null
                ? cotizacionRepo.count()
                : cotizacionRepo.countByUsuario_IdUsuario(idUsuario);
        Long cotizacionesMes = idUsuario == null
                ? cotizacionRepo.countCotizacionesMesActual()
                : cotizacionRepo.countCotizacionesMesActualPorUsuario(idUsuario);

        Double ingresos = idUsuario == null
                ? detalleRepo.sumPrecioSugerido()
                : detalleRepo.sumPrecioSugeridoPorUsuario(idUsuario);
        if (ingresos == null) ingresos = 0.0;

        Double promedio = idUsuario == null
                ? detalleRepo.avgPrecioSugerido()
                : detalleRepo.avgPrecioSugeridoPorUsuario(idUsuario);
        if (promedio == null) promedio = 0.0;

        // Gráfico de barras
        List<Object[]> evolucionRaw = idUsuario == null
                ? cotizacionRepo.getEvolucionUltimos6Meses()
                : cotizacionRepo.getEvolucionUltimos6MesesPorUsuario(idUsuario);
        List<MesDataDTO> porMes = new ArrayList<>();
        for (Object[] obj : evolucionRaw) {
            porMes.add(MesDataDTO.builder()
                    .mes((String) obj[0])
                    .cotizaciones(((Number) obj[1]).intValue())
                    .aceptadas(((Number) obj[2]).intValue())
                    .build());
        }

        // Gráfico de dona
        List<Object[]> familiasRaw = idUsuario == null
                ? detalleRepo.getDistribucionPorFamilia()
                : detalleRepo.getDistribucionPorFamiliaPorUsuario(idUsuario);
        List<FamiliaDataDTO> porFamilia = new ArrayList<>();
        for (Object[] obj : familiasRaw) {
            porFamilia.add(FamiliaDataDTO.builder()
                    .familia((String) obj[0])
                    .cantidad(((Number) obj[1]).intValue())
                    .build());
        }

        // Tabla de Cotizaciones Recientes
        List<Cotizacion> recientesRaw = idUsuario == null
                ? cotizacionRepo.findTop5ByOrderByIdCotizacionDesc()
                : cotizacionRepo.findTop5ByUsuario_IdUsuarioOrderByIdCotizacionDesc(idUsuario);
        List<CotizacionRecienteDTO> recientes = new ArrayList<>();

        for (Cotizacion c : recientesRaw) {

            List<CotizacionDetalle> detalles = detalleRepo.findByCotizacion_IdCotizacion(c.getIdCotizacion());
            double totalCotizacion = 0.0;
            String familiaPrincipal = "Varios";

            for (CotizacionDetalle d : detalles) {
                if (d.getPrecioVentaSugerido() != null) {
                    totalCotizacion += d.getPrecioVentaSugerido().doubleValue();
                }
                if (d.getCategoriaProducto() != null && !detalles.isEmpty() && familiaPrincipal.equals("Varios")) {
                    familiaPrincipal = d.getCategoriaProducto().getNombre();
                }
            }

            recientes.add(CotizacionRecienteDTO.builder()
                    .idCotizacion(c.getIdCotizacion())
                    .numeroCotizacion(c.getNumeroCotizacion())
                    .fechaCotizacion(c.getFechaCotizacion())
                    .estado(c.getEstado() != null ? c.getEstado() : "Pendiente")
                    .clienteNombre(c.getCliente() != null ? c.getCliente().getRazonSocial() : "Cliente Desconocido")
                    .familia(familiaPrincipal)
                    .total(totalCotizacion)
                    .build());
        }

        return DashboardStatsDTO.builder()
                .totalClientes(totalClientes)
                .totalCotizaciones(totalCotizaciones)
                .cotizacionesMes(cotizacionesMes)
                .cotizacionesPendientes(0L)
                .ingresosProyectados(ingresos)
                .precioPromedio(promedio)
                .cotizacionesRecientes(recientes)
                .porMes(porMes)
                .porFamilia(porFamilia)
                .build();
    }

    /** null = sin filtro (admin); el asesor solo agrega lo suyo. */
    private Integer idUsuarioFiltro(AppUserPrincipal principal) {
        return esAdmin(principal) ? null : principal.getIdUsuario();
    }

    private boolean esAdmin(AppUserPrincipal principal) {
        return principal != null && "ADMIN".equalsIgnoreCase(principal.getRol());
    }
}