package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.MuebleInputDTO;
import com.cotizacion.cotizacion_backend.dto.PrediccionRequestDTO;
import com.cotizacion.cotizacion_backend.dto.PrediccionResponseDTO;
import com.cotizacion.cotizacion_backend.entity.Base;
import com.cotizacion.cotizacion_backend.entity.CategoriaProducto;
import com.cotizacion.cotizacion_backend.entity.Cerradura;
import com.cotizacion.cotizacion_backend.entity.Color;
import com.cotizacion.cotizacion_backend.entity.Espesor;
import com.cotizacion.cotizacion_backend.entity.ReglasMarkup;
import com.cotizacion.cotizacion_backend.entity.TipoPuerta;
import com.cotizacion.cotizacion_backend.repository.BaseRepository;
import com.cotizacion.cotizacion_backend.repository.CategoriaProductoRepository;
import com.cotizacion.cotizacion_backend.repository.CerraduraRepository;
import com.cotizacion.cotizacion_backend.repository.ColorRepository;
import com.cotizacion.cotizacion_backend.repository.EspesorRepository;
import com.cotizacion.cotizacion_backend.repository.ReglasMarkupRepository;
import com.cotizacion.cotizacion_backend.repository.TipoPuertaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CotizacionCalculoServiceTest {

    private static final Set<String> CLAVES_CONTRATO = Set.of(
            "familia", "alto", "ancho", "fondo", "espesor", "kg_total",
            "cerradura", "base", "tipo_puerta", "numero_puertas",
            "numero_puertas_casilleros", "bandejas", "techo_inclinado",
            "producto_txt", "cantidad", "color");

    @Mock private MLClientService mlClientService;
    @Mock private BaseRepository baseRepo;
    @Mock private CerraduraRepository cerraduraRepo;
    @Mock private CategoriaProductoRepository categoriaRepo;
    @Mock private TipoPuertaRepository tipoPuertaRepo;
    @Mock private EspesorRepository espesorRepo;
    @Mock private ReglasMarkupRepository reglasMarkupRepo;
    @Mock private ColorRepository colorRepo;

    @InjectMocks private CotizacionCalculoService service;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void armaExactamenteElContratoCanonicoParaElMl() {
        stubCatalogos(1, "Puerta lisa");
        when(reglasMarkupRepo.findReglaByCantidad(2)).thenReturn(Optional.of(regla()));
        when(mlClientService.obtenerPrediccion(any()))
                .thenReturn(PrediccionResponseDTO.builder()
                        .costoFabricacionUnitario(new BigDecimal("127442.44"))
                        .build());
        Color azul = new Color();
        azul.setNombre("Azul");
        lenient().when(colorRepo.findById(4)).thenReturn(Optional.of(azul));

        MuebleInputDTO input = inputBase();
        input.setCantidad(2);
        input.setCantidadPuertas(5);
        input.setCantidadCasilleros(0);
        input.setCantidadBandejas(0);
        input.setIdColor(4);

        service.calcular(input, true);

        PrediccionRequestDTO request = capturarRequest();
        JsonNode json = objectMapper.valueToTree(request);

        assertEquals(CLAVES_CONTRATO, new TreeSet<>(json.propertyNames()), "claves enviadas al ML");
        assertEquals("Lockers Oficina", json.get("familia").asString());
        assertEquals(210.0, json.get("alto").asDouble());
        assertEquals(55.0, json.get("ancho").asDouble());
        assertEquals(80.0, json.get("fondo").asDouble());
        assertEquals(0.6, json.get("espesor").asDouble());
        assertTrue(json.get("kg_total").isNull(), "kg_total viaja en null");
        assertEquals("Cerradura guantera", json.get("cerradura").asString());
        assertEquals("Zócalo", json.get("base").asString());
        assertEquals("Puerta lisa", json.get("tipo_puerta").asString());
        assertEquals(5, json.get("numero_puertas").asInt());
        assertEquals(0, json.get("numero_puertas_casilleros").asInt());
        assertEquals(0, json.get("bandejas").asInt());
        assertEquals(0, json.get("techo_inclinado").asInt());
        assertEquals("Locker 5 puertas", json.get("producto_txt").asString());
        assertEquals(2, json.get("cantidad").asInt());
        assertEquals("Azul", json.get("color").asString());
    }

    @Test
    void sinPuertaMandaCuerposYCasillerosSinPuertas() {
        stubCatalogos(4, "Sin puerta");
        when(reglasMarkupRepo.findReglaByCantidad(1)).thenReturn(Optional.of(regla()));
        when(mlClientService.obtenerPrediccion(any()))
                .thenReturn(PrediccionResponseDTO.builder()
                        .costoFabricacionUnitario(new BigDecimal("100000"))
                        .build());
        lenient().when(colorRepo.findById(1)).thenReturn(Optional.empty());

        MuebleInputDTO input = inputBase();
        input.setIdTipoPuerta(4);
        input.setCantidad(1);
        input.setCantidadPuertas(0);
        input.setCantidadCasilleros(3);
        input.setCantidadBandejas(0);
        input.setIdColor(null);

        service.calcular(input, true);

        JsonNode json = objectMapper.valueToTree(capturarRequest());

        assertEquals(0, json.get("numero_puertas").asInt());
        assertEquals(3, json.get("numero_puertas_casilleros").asInt());
        assertEquals("Locker 3 cuerpos (sin puerta)", json.get("producto_txt").asString());
        assertEquals("Gris Eco", json.get("color").asString(), "color por defecto");
    }

    private PrediccionRequestDTO capturarRequest() {
        ArgumentCaptor<PrediccionRequestDTO> captor =
                ArgumentCaptor.forClass(PrediccionRequestDTO.class);
        verify(mlClientService).obtenerPrediccion(captor.capture());
        return captor.getValue();
    }

    private void stubCatalogos(int idTipoPuerta, String nombreTipoPuerta) {
        when(categoriaRepo.findById(2)).thenReturn(Optional.of(categoria("Lockers Oficina")));
        when(baseRepo.findById(1)).thenReturn(Optional.of(base("Zócalo")));
        when(cerraduraRepo.findById(2)).thenReturn(Optional.of(cerradura("Cerradura guantera")));
        when(tipoPuertaRepo.findById(idTipoPuerta))
                .thenReturn(Optional.of(tipoPuerta(nombreTipoPuerta)));
        when(espesorRepo.findById(1)).thenReturn(Optional.of(espesor(0.6)));
    }

    private MuebleInputDTO inputBase() {
        MuebleInputDTO input = new MuebleInputDTO();
        input.setIdCategoriaProducto(2);
        input.setIdBase(1);
        input.setIdCerradura(2);
        input.setIdTipoPuerta(1);
        input.setIdEspesor(1);
        input.setAlto(210.0);
        input.setAncho(55.0);
        input.setFondo(80.0);
        return input;
    }

    private ReglasMarkup regla() {
        return ReglasMarkup.builder()
                .markup(new BigDecimal("3.50"))
                .aplicaDescuento(false)
                .build();
    }

    private CategoriaProducto categoria(String nombre) {
        CategoriaProducto c = new CategoriaProducto();
        c.setNombre(nombre);
        return c;
    }

    private Base base(String nombre) {
        Base b = new Base();
        b.setNombre(nombre);
        return b;
    }

    private Cerradura cerradura(String nombre) {
        Cerradura c = new Cerradura();
        c.setNombre(nombre);
        return c;
    }

    private TipoPuerta tipoPuerta(String nombre) {
        TipoPuerta t = new TipoPuerta();
        t.setNombre(nombre);
        return t;
    }

    private Espesor espesor(double milimetros) {
        Espesor e = new Espesor();
        e.setMilimetros(milimetros);
        return e;
    }
}
