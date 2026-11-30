package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.MuebleInputDTO;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;

/** Keeps the single ML prediction in the session so confirmation reuses the values shown to the user. */
@Service
public class PrediccionSesionService {

    private static final String ATTRIBUTO = "prediccion_cotizacion";

    private final HttpSession session;

    public PrediccionSesionService(HttpSession session) {
        this.session = session;
    }

    public void guardar(MuebleInputDTO input, CotizacionCalculoService.Resultado resultado) {
        session.setAttribute(ATTRIBUTO, new Entrada(copia(input), resultado));
    }

    public CotizacionCalculoService.Resultado obtener(MuebleInputDTO input) {
        Object valor = session.getAttribute(ATTRIBUTO);
        if (!(valor instanceof Entrada entrada) || !entrada.correspondeA(input)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Debe calcular la cotización con los datos actuales antes de guardar.");
        }
        return entrada.resultado();
    }

    public void limpiar() {
        session.removeAttribute(ATTRIBUTO);
    }

    private static MuebleInputDTO copia(MuebleInputDTO input) {
        MuebleInputDTO copia = new MuebleInputDTO();
        copia.setIdCategoriaProducto(input.getIdCategoriaProducto());
        copia.setIdBase(input.getIdBase());
        copia.setIdCerradura(input.getIdCerradura());
        copia.setIdTipoPuerta(input.getIdTipoPuerta());
        copia.setIdEspesor(input.getIdEspesor());
        copia.setAlto(input.getAlto());
        copia.setAncho(input.getAncho());
        copia.setFondo(input.getFondo());
        copia.setCantidad(input.getCantidad());
        copia.setCantidadPuertas(input.getCantidadPuertas());
        copia.setCantidadBandejas(input.getCantidadBandejas());
        copia.setCantidadCasilleros(input.getCantidadCasilleros());
        copia.setTechoInclinado(input.getTechoInclinado());
        copia.setKgTotal(input.getKgTotal());
        copia.setDivisiones(input.getDivisiones());
        copia.setIdColor(input.getIdColor());
        copia.setCodigoFamilia(input.getCodigoFamilia());
        return copia;
    }

    private record Entrada(MuebleInputDTO input, CotizacionCalculoService.Resultado resultado) {

        boolean correspondeA(MuebleInputDTO otro) {
            return Objects.equals(input.getIdCategoriaProducto(), otro.getIdCategoriaProducto())
                    && Objects.equals(input.getIdBase(), otro.getIdBase())
                    && Objects.equals(input.getIdCerradura(), otro.getIdCerradura())
                    && Objects.equals(input.getIdTipoPuerta(), otro.getIdTipoPuerta())
                    && Objects.equals(input.getIdEspesor(), otro.getIdEspesor())
                    && Objects.equals(input.getAlto(), otro.getAlto())
                    && Objects.equals(input.getAncho(), otro.getAncho())
                    && Objects.equals(input.getFondo(), otro.getFondo())
                    && Objects.equals(input.getCantidad(), otro.getCantidad())
                    && Objects.equals(input.getCantidadPuertas(), otro.getCantidadPuertas())
                    && Objects.equals(input.getCantidadBandejas(), otro.getCantidadBandejas())
                    && Objects.equals(input.getCantidadCasilleros(), otro.getCantidadCasilleros())
                    && Objects.equals(input.getTechoInclinado(), otro.getTechoInclinado())
                    && Objects.equals(input.getKgTotal(), otro.getKgTotal())
                    && Objects.equals(input.getDivisiones(), otro.getDivisiones())
                    && Objects.equals(input.getIdColor(), otro.getIdColor())
                    && Objects.equals(input.getCodigoFamilia(), otro.getCodigoFamilia());
        }
    }
}
