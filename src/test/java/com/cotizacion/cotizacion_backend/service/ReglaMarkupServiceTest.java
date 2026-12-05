package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.ReglaMarkupDTO;
import com.cotizacion.cotizacion_backend.entity.ReglasMarkup;
import com.cotizacion.cotizacion_backend.repository.ReglasMarkupRepository;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReglaMarkupServiceTest {

    @Mock private ReglasMarkupRepository repo;
    @InjectMocks private ReglaMarkupService service;

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rechazaRangoInvertido() {
        ReglaMarkupDTO dto = dto(10, 5, "3.50");

        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.crear(dto));

        assertTrue(ex.getMessage().contains("cantidad máxima"));
    }

    @Test
    void rechazaSolapamientoConUnaReglaActiva() {
        when(repo.findAll()).thenReturn(List.of(regla(1, 1, 5, "3.50", true)));

        ReglaMarkupDTO dto = dto(3, 8, "3.00");

        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.crear(dto));

        assertTrue(ex.getMessage().contains("se solapa"));
        assertTrue(ex.getMessage().contains("1 a 5"));
    }

    @Test
    void permiteRangosAdyacentes() {
        when(repo.findAll()).thenReturn(List.of(regla(1, 1, 5, "3.50", true)));
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ReglaMarkupDTO guardada = service.crear(dto(6, 10, "3.00"));

        assertEquals(6, guardada.getCantidadMin());
        assertEquals(10, guardada.getCantidadMax());
    }

    @Test
    void rechazaDescuentoInvertido() {
        ReglaMarkupDTO dto = dto(1, 5, "3.50");
        dto.setAplicaDescuento(true);
        dto.setDescuentoMinPct(new BigDecimal("10.00"));
        dto.setDescuentoMaxPct(new BigDecimal("5.00"));

        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.crear(dto));

        assertTrue(ex.getMessage().contains("descuento mínimo"));
    }

    @Test
    void guardaValoresYDefaults() {
        when(repo.findAll()).thenReturn(List.of());
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ReglaMarkupDTO dto = dto(1, 5, "3.50");
        dto.setAplicaDescuento(null);
        dto.setEstado(null);

        ReglaMarkupDTO guardada = service.crear(dto);

        assertEquals(Boolean.FALSE, guardada.getAplicaDescuento());
        assertNull(guardada.getDescuentoMinPct());
        assertNull(guardada.getDescuentoMaxPct());
        assertEquals(Boolean.TRUE, guardada.getEstado());
    }

    @Test
    void noPermiteDesactivarLaUltimaReglaActiva() {
        ReglasMarkup regla = regla(1, 1, 5, "3.50", true);
        when(repo.findById(1)).thenReturn(Optional.of(regla));
        when(repo.findAll()).thenReturn(List.of(regla));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.cambiarEstado(1, false));

        assertTrue(ex.getMessage().contains("al menos una regla"));
    }

    @Test
    void activarValidaElSolapamiento() {
        ReglasMarkup activa = regla(1, 1, 5, "3.50", true);
        ReglasMarkup inactiva = regla(2, 3, 8, "3.00", false);
        when(repo.findById(2)).thenReturn(Optional.of(inactiva));
        when(repo.findAll()).thenReturn(List.of(activa, inactiva));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.cambiarEstado(2, true));

        assertTrue(ex.getMessage().contains("se solapa"));
    }

    @Test
    void validaLosLimitesDelContrato() {
        ReglaMarkupDTO dto = dto(0, 5, "0.50");

        Set<String> mensajes = validator.validate(dto).stream()
                .map(v -> v.getMessage())
                .collect(Collectors.toSet());

        assertTrue(mensajes.stream().anyMatch(m -> m.contains("cantidad mínima")));
        assertTrue(mensajes.stream().anyMatch(m -> m.contains("markup mínimo")));
    }

    private ReglaMarkupDTO dto(Integer min, Integer max, String markup) {
        ReglaMarkupDTO dto = new ReglaMarkupDTO();
        dto.setCantidadMin(min);
        dto.setCantidadMax(max);
        dto.setMarkup(new BigDecimal(markup));
        return dto;
    }

    private ReglasMarkup regla(Integer id, Integer min, Integer max,
                               String markup, boolean estado) {
        return ReglasMarkup.builder()
                .idReglasMarkup(id)
                .cantidadMin(min)
                .cantidadMax(max)
                .markup(new BigDecimal(markup))
                .aplicaDescuento(false)
                .estado(estado)
                .build();
    }
}
