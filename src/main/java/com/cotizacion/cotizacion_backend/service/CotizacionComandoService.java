package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.*;
import com.cotizacion.cotizacion_backend.entity.*;
import com.cotizacion.cotizacion_backend.entity.HistorialEstadosCotizacion.EstadoCotizacion;
import com.cotizacion.cotizacion_backend.exception.ReglaNegocioException;
import com.cotizacion.cotizacion_backend.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;


@Service
public class CotizacionComandoService {

    @Autowired private CotizacionCalculoService calculo;
    @Autowired private CotizacionConsultaService consulta;
    @Autowired private CotizacionRepository cotizacionRepo;
    @Autowired private CotizacionDetalleRepository detalleRepo;
    @Autowired private ClienteRepository clienteRepo;
    @Autowired private UsuarioRepository usuarioRepo;
    @Autowired private HistorialEstadosCotizacionRepository historialRepo;
    @Autowired private ReglasMarkupRepository reglasMarkupRepo;

    @Transactional
    public CotizacionResponseDTO guardar(MuebleInputDTO input, Integer idCliente, Integer idUsuario,
                                          CotizacionCalculoService.Resultado resultado) {
        CategoriaProducto categoria = resultado.categoria();
        Cerradura cerradura = resultado.cerradura();
        Base base = resultado.base();
        ReglasMarkup regla = resultado.regla();
        PrediccionResponseDTO responseML = resultado.prediccion();
        Integer cantidadMuebles = (input.getCantidad() != null) ? input.getCantidad() : 1;
        BigDecimal costoUnitario = resultado.costoFabricacion();
        // El precio sugerido es unitario × markup; la cantidad no lo multiplica.
        BigDecimal precioVentaSugerido = resultado.precioVentaSugerido();
        if (costoUnitario.signum() <= 0 || resultado.precioVentaSugerido().signum() <= 0) {
            throw new ReglaNegocioException("El costo y el precio sugerido deben ser mayores que cero");
        }
        Integer nPuertas = resultado.nPuertas();
        Integer nCuerpos = resultado.nCuerpos();

        Cliente cliente = clienteRepo.findById(idCliente.longValue()).orElseThrow(() -> new ReglaNegocioException(HttpStatus.NOT_FOUND, "Cliente no encontrado"));
        Usuario usuario = usuarioRepo.findById(idUsuario.longValue()).orElseThrow(() -> new ReglaNegocioException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        Cotizacion cotizacion = new Cotizacion();
        cotizacion.setCliente(cliente);
        cotizacion.setUsuario(usuario);
        cotizacion.setNumeroCotizacion(generarNumeroCotizacion());
        cotizacion.setFechaCotizacion(LocalDateTime.now());
        cotizacion.setEstado("Pendiente");

        Cotizacion cotizacionGuardada = cotizacionRepo.save(cotizacion);

        CotizacionDetalle detalle = new CotizacionDetalle();
        detalle.setCotizacion(cotizacionGuardada);
        detalle.setCategoriaProducto(categoria);
        String familiaAGuardar = (input.getCodigoFamilia() != null && !input.getCodigoFamilia().trim().isEmpty())
                ? input.getCodigoFamilia().trim()
                : categoria.getNombre();

        detalle.setFamilia_producto(familiaAGuardar);
        detalle.setCerradura(cerradura);
        detalle.setBase(base);
        detalle.setIdEspesor(input.getIdEspesor());
        detalle.setIdTipoPuerta(input.getIdTipoPuerta());
        detalle.setIdReglasMarkup(regla.getIdReglasMarkup());
        detalle.setCantidad(cantidadMuebles);
        detalle.setAltoCm(BigDecimal.valueOf(input.getAlto()));
        detalle.setAnchoCm(BigDecimal.valueOf(input.getAncho()));
        detalle.setFondoCm(BigDecimal.valueOf(input.getFondo()));

        detalle.setCantidadPuertas(nPuertas);
        detalle.setCantidadCasilleros(nPuertas == 0 ? nCuerpos : 0);

        detalle.setCantidadBandejas(input.getCantidadBandejas());
        detalle.setTechoInclinado(input.getTechoInclinado() != null && input.getTechoInclinado());
        detalle.setCostoFabricacionUni(costoUnitario);
        detalle.setConfianzaMl(responseML.getMapeEsperadoPct());
        detalle.setErrorPromedioMape(responseML.getMapeMedianaPct());
        detalle.setVersionModeloMl(responseML.getModelo());
        detalle.setMarkupAplicado(regla.getMarkup());
        detalle.setPrecioVentaSugerido(precioVentaSugerido);

        detalle.setAplicaDescuento(regla.getAplicaDescuento() != null ? regla.getAplicaDescuento() : false);
        detalle.setDescuentoSugeridoMin(regla.getDescuentoMinPct());
        detalle.setDescuentoSugeridoMax(regla.getDescuentoMaxPct());

        detalle.setIdColor(input.getIdColor() != null ? input.getIdColor() : 1);
        detalle.setIdEspesor(input.getIdEspesor());

        detalleRepo.save(detalle);

        CotizacionResponseDTO respuesta = calculo.respuesta(resultado);
        respuesta.setCostoFabricacionUnitario(costoUnitario);
        respuesta.setPrecioVentaSugerido(precioVentaSugerido);
        return respuesta;
    }

    @Transactional
    public CotizacionResponseDTO actualizar(Integer idCotizacion, MuebleInputDTO input, Integer idUsuario) {
        Cotizacion cotizacion = cotizacionRepo.findById(idCotizacion)
                .orElseThrow(() -> new ReglaNegocioException(HttpStatus.NOT_FOUND, "Cotización no encontrada"));

        List<CotizacionDetalle> detalles = detalleRepo.findByCotizacion_IdCotizacion(idCotizacion);
        if (detalles.isEmpty()) {
            throw new ReglaNegocioException("La cotización no tiene productos que se puedan actualizar");
        }
        CotizacionDetalle detalle = detalles.get(0);

        CotizacionCalculoService.Resultado resultado = calculo.calcular(input, false);
        CategoriaProducto categoria = resultado.categoria();
        Cerradura cerradura = resultado.cerradura();
        Base base = resultado.base();
        ReglasMarkup regla = resultado.regla();
        PrediccionResponseDTO responseML = resultado.prediccion();
        Integer cantidadMuebles = (input.getCantidad() != null) ? input.getCantidad() : 1;
        BigDecimal costoUnitario = resultado.costoFabricacion();
        BigDecimal costoTotal = total(costoUnitario, cantidadMuebles);
        // El precio sugerido es unitario × markup; la cantidad no lo multiplica.
        BigDecimal precioVentaSugerido = resultado.precioVentaSugerido();
        Integer nPuertas = resultado.nPuertas();
        Integer nCuerpos = resultado.nCuerpos();

        detalle.setCategoriaProducto(categoria);
        String familiaAGuardar = (input.getCodigoFamilia() != null && !input.getCodigoFamilia().trim().isEmpty())
                ? input.getCodigoFamilia().trim()
                : categoria.getNombre();

        detalle.setFamilia_producto(familiaAGuardar);
        detalle.setCerradura(cerradura);
        detalle.setBase(base);
        detalle.setIdEspesor(input.getIdEspesor());
        detalle.setIdTipoPuerta(input.getIdTipoPuerta());
        detalle.setIdReglasMarkup(regla.getIdReglasMarkup());

        detalle.setCantidad(cantidadMuebles);
        detalle.setAltoCm(input.getAlto() != null ? BigDecimal.valueOf(input.getAlto()) : null);
        detalle.setAnchoCm(input.getAncho() != null ? BigDecimal.valueOf(input.getAncho()) : null);
        detalle.setFondoCm(input.getFondo() != null ? BigDecimal.valueOf(input.getFondo()) : null);
        detalle.setCantidadPuertas(nPuertas);
        detalle.setCantidadCasilleros(nPuertas == 0 ? nCuerpos : 0);
        detalle.setCantidadBandejas(input.getCantidadBandejas());
        detalle.setTechoInclinado(input.getTechoInclinado() != null && input.getTechoInclinado());

        detalle.setCostoFabricacionUni(costoUnitario);
        detalle.setCostoFabricacion(costoTotal);
        detalle.setConfianzaMl(responseML.getMapeEsperadoPct());
        detalle.setErrorPromedioMape(responseML.getMapeMedianaPct());
        detalle.setVersionModeloMl(responseML.getModelo());
        detalle.setMarkupAplicado(regla.getMarkup());
        detalle.setPrecioVentaSugerido(precioVentaSugerido);

        detalle.setAplicaDescuento(regla.getAplicaDescuento() != null ? regla.getAplicaDescuento() : false);
        detalle.setDescuentoSugeridoMin(regla.getDescuentoMinPct());
        detalle.setDescuentoSugeridoMax(regla.getDescuentoMaxPct());

        registrarCambio(cotizacion, cotizacion.getEstado(), aEstado(cotizacion.getEstado()), idUsuario);
        detalleRepo.save(detalle);

        CotizacionResponseDTO respuesta = calculo.respuesta(resultado);
        respuesta.setPrecioVentaSugerido(precioVentaSugerido);
        return respuesta;
    }

    @Transactional
    public CotizacionDetalleDTO reestimar(Integer id, CotizacionReestimacionDTO input, Integer idUsuario) {
        Cotizacion cotizacion = cotizacionRepo.findById(id)
                .orElseThrow(() -> new ReglaNegocioException(HttpStatus.NOT_FOUND, "Cotización no encontrada"));

        if (!"Pendiente".equalsIgnoreCase(cotizacion.getEstado())) {
            throw new ReglaNegocioException(HttpStatus.CONFLICT, "Solo se puede reestimar una cotización en estado pendiente");
        }

        List<CotizacionDetalle> detalles = detalleRepo.findByCotizacion_IdCotizacion(id);
        if (detalles.isEmpty()) {
            throw new ReglaNegocioException("La cotización no tiene productos que se puedan reestimar");
        }
        CotizacionDetalle detalle = detalles.get(0);

        BigDecimal markup = detalle.getMarkupAplicado();
        if ((markup == null || markup.compareTo(BigDecimal.ZERO) <= 0)
                && detalle.getIdReglasMarkup() != null) {
            ReglasMarkup regla = reglasMarkupRepo.findById(detalle.getIdReglasMarkup()).orElse(null);
            if (regla != null && regla.getMarkup() != null) {
                markup = regla.getMarkup();
            }
        }
        if (markup == null || markup.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ReglaNegocioException("No hay una regla de precio configurada para esta cotización. Contacta al administrador");
        }

        BigDecimal costo = input.getCostoFabricacion();
        if (costo == null || costo.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ReglaNegocioException("El costo de fabricación debe ser mayor que cero");
        }

        BigDecimal costoUnitario = costo.setScale(0, RoundingMode.HALF_UP);
        // El precio sugerido es unitario × markup; la cantidad no lo multiplica.
        BigDecimal precioSugerido = costoUnitario.multiply(markup).setScale(0, RoundingMode.HALF_UP);

        // El monto editado es unitario: reemplaza costo_fabricacion y deja
        // costo_fabricacion_uni con el estimado ML original como histórico.
        detalle.setCostoFabricacion(costoUnitario);
        detalle.setMarkupAplicado(markup);
        detalle.setPrecioVentaSugerido(precioSugerido);
        detalle.setConfianzaMl(BigDecimal.ZERO);

        registrarCambio(cotizacion, cotizacion.getEstado(), aEstado(cotizacion.getEstado()), idUsuario);
        detalleRepo.save(detalle);

        return consulta.obtenerCotizacionDetalle(id);
    }

    @Transactional
    public void cancelar(Integer id, String motivo, Integer idUsuario) {
        Cotizacion cotizacion = cotizacionRepo.findById(id)
                .orElseThrow(() -> new ReglaNegocioException(HttpStatus.NOT_FOUND, "Cotización no encontrada"));

        if (!"Pendiente".equalsIgnoreCase(cotizacion.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Solo se puede rechazar una cotización en estado pendiente");
        }

        registrarCambio(cotizacion, cotizacion.getEstado(), EstadoCotizacion.Cancelada, idUsuario);

        cotizacion.setEstado("RECHAZADA");
        cotizacion.setObservaciones(motivo);

        cotizacionRepo.save(cotizacion);
    }

    @Transactional
    public void aceptar(Integer id, Integer idUsuario) {
        Cotizacion cotizacion = cotizacionRepo.findById(id)
                .orElseThrow(() -> new ReglaNegocioException(HttpStatus.NOT_FOUND, "Cotización no encontrada"));

        registrarCambio(cotizacion, cotizacion.getEstado(), EstadoCotizacion.Aceptada, idUsuario);

        cotizacion.setEstado("APROBADO");
        cotizacion.setObservaciones("Aprobada por el asesor comercial.");

        cotizacionRepo.save(cotizacion);
    }

    private void registrarCambio(Cotizacion cotizacion, String estadoAnterior,
                                 EstadoCotizacion estadoNuevo, Integer idUsuario) {
        Usuario usuario = usuarioRepo.findById(idUsuario.longValue())
                .orElseThrow(() -> new ReglaNegocioException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        cotizacion.setUsuario(usuario);

        if (estadoNuevo == null) {
            return;
        }

        historialRepo.save(HistorialEstadosCotizacion.builder()
                .cotizacion(cotizacion)
                .estadoAnterior(aEstado(estadoAnterior))
                .estadoNuevo(estadoNuevo)
                .usuario(usuario)
                .build());
    }

    private EstadoCotizacion aEstado(String estado) {
        if (estado == null) {
            return null;
        }
        return switch (estado.trim().toUpperCase()) {
            case "PENDIENTE" -> EstadoCotizacion.Pendiente;
            case "APROBADO", "ACEPTADA", "ACEPTADO" -> EstadoCotizacion.Aceptada;
            case "RECHAZADA", "CANCELADA", "CANCELADO" -> EstadoCotizacion.Cancelada;
            default -> null;
        };
    }

    private BigDecimal total(BigDecimal unitario, Integer cantidad) {
        int unidades = (cantidad == null || cantidad < 0) ? 1 : cantidad;
        return unitario.multiply(BigDecimal.valueOf(unidades)).setScale(0, RoundingMode.HALF_UP);
    }

    private String generarNumeroCotizacion() {
        String prefijo = String.format("COT-%d", LocalDateTime.now().getYear());
        long correlativo = cotizacionRepo.findMaxCorrelativoPorPrefijo(prefijo).longValue() + 1;
        return String.format("%s-%05d", prefijo, correlativo);
    }
}
