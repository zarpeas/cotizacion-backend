package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.*;
import com.cotizacion.cotizacion_backend.repository.CotizacionRepository;
import com.cotizacion.cotizacion_backend.security.AppUserPrincipal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CotizacionService {

    @Autowired private CotizacionConsultaService consulta;
    @Autowired private CotizacionComandoService comando;
    @Autowired private CotizacionCalculoService calculo;
    @Autowired private PrediccionSesionService prediccionSesion;
    @Autowired private CotizacionRepository cotizacionRepo;

    private static final int MAX_REINTENTOS_NUMERO = 3;

    public Page<CotizacionListadoDTO> listarCotizaciones(String search, String estado,
                                                         Pageable pageable, AppUserPrincipal principal) {

        return consulta.listarCotizaciones(search, estado, pageable, null);
    }

    public CotizacionResponseDTO procesarCotizacion(MuebleInputDTO input) {
        CotizacionCalculoService.Resultado resultado = calculo.calcular(input, true);
        prediccionSesion.guardar(input, resultado);
        return calculo.respuesta(resultado);
    }

    public CotizacionResponseDTO procesarYGuardarCotizacion(MuebleInputDTO input, Integer idCliente,
                                                            AppUserPrincipal principal) {
        Integer idUsuario = principal.getIdUsuario();
        CotizacionCalculoService.Resultado resultado = prediccionSesion.obtener(input);
        for (int intento = 1; intento <= MAX_REINTENTOS_NUMERO; intento++) {
            try {
                CotizacionResponseDTO respuesta = comando.guardar(input, idCliente, idUsuario, resultado);
                prediccionSesion.limpiar();
                return respuesta;
            } catch (DataIntegrityViolationException e) {
                if (!esNumeroDuplicado(e) || intento == MAX_REINTENTOS_NUMERO) {
                    throw e;
                }
            }
        }
        throw new IllegalStateException("No se pudo generar un número de cotización único");
    }

    private boolean esNumeroDuplicado(DataIntegrityViolationException e) {
        Throwable causa = e.getMostSpecificCause();
        String mensaje = causa != null ? causa.getMessage() : null;
        return mensaje != null && mensaje.contains("uq_cotizaciones_numero");
    }

    public void cancelarCotizacion(Integer id, String motivo, AppUserPrincipal principal) {
        verificarExistencia(id);
        comando.cancelar(id, motivo, principal.getIdUsuario());
    }

    public CotizacionListadoDTO obtenerCotizacionPorId(Integer id, AppUserPrincipal principal) {
        verificarExistencia(id);
        return consulta.obtenerCotizacionPorId(id);
    }

    public CotizacionResponseDTO actualizarCotizacion(Integer idCotizacion, MuebleInputDTO input,
                                                       AppUserPrincipal principal) {
        verificarExistencia(idCotizacion);
        return comando.actualizar(idCotizacion, input, principal.getIdUsuario());
    }

    public CotizacionDetalleDTO obtenerCotizacionDetalle(Integer id, AppUserPrincipal principal) {
        verificarExistencia(id);
        return consulta.obtenerCotizacionDetalle(id);
    }

    public CotizacionDetalleDTO reestimarCotizacion(Integer id, CotizacionReestimacionDTO input,
                                                    AppUserPrincipal principal) {
        verificarExistencia(id);
        return comando.reestimar(id, input, principal.getIdUsuario());
    }

    public void aceptarCotizacion(Integer id, AppUserPrincipal principal) {
        comando.aceptar(id, principal.getIdUsuario());
    }

    private void verificarExistencia(Integer id) {
        if (!cotizacionRepo.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cotización no encontrada");
        }
    }
}
