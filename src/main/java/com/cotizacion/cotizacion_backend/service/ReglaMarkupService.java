package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.ReglaMarkupDTO;
import com.cotizacion.cotizacion_backend.entity.ReglasMarkup;
import com.cotizacion.cotizacion_backend.repository.ReglasMarkupRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;


@Service
public class ReglaMarkupService {

    @Autowired private ReglasMarkupRepository repo;

    public List<ReglaMarkupDTO> listar() {
        return repo.findAll().stream()
                .sorted(Comparator.comparing(ReglasMarkup::getCantidadMin,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public ReglaMarkupDTO crear(ReglaMarkupDTO dto) {
        validarRegla(dto, null);
        ReglasMarkup regla = new ReglasMarkup();
        aplicar(regla, dto);
        return toDto(repo.save(regla));
    }

    @Transactional
    public ReglaMarkupDTO actualizar(Integer id, ReglaMarkupDTO dto) {
        ReglasMarkup regla = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Regla comercial no encontrada"));
        validarRegla(dto, id);
        aplicar(regla, dto);
        return toDto(repo.save(regla));
    }

    @Transactional
    public ReglaMarkupDTO cambiarEstado(Integer id, boolean activo) {
        ReglasMarkup regla = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Regla comercial no encontrada"));

        if (activo) {
            ReglaMarkupDTO dto = toDto(regla);
            dto.setEstado(true);
            validarRegla(dto, id);
        } else {
            boolean otraActiva = repo.findAll().stream()
                    .anyMatch(r -> !r.getIdReglasMarkup().equals(id) && Boolean.TRUE.equals(r.getEstado()));
            if (!otraActiva) {
                throw new RuntimeException("Debe quedar al menos una regla comercial activa");
            }
        }

        regla.setEstado(activo);
        return toDto(repo.save(regla));
    }

    private void validarRegla(ReglaMarkupDTO dto, Integer idActual) {
        if (dto.getCantidadMin() == null) {
            throw new RuntimeException("La cantidad mínima es obligatoria");
        }
        if (dto.getCantidadMax() != null && dto.getCantidadMax() < dto.getCantidadMin()) {
            throw new RuntimeException("La cantidad máxima no puede ser menor que la mínima");
        }
        if (dto.getMarkup() == null) {
            throw new RuntimeException("El markup es obligatorio");
        }
        if (dto.getMarkup().compareTo(new BigDecimal("1.00")) < 0
                || dto.getMarkup().compareTo(new BigDecimal("10.00")) > 0) {
            throw new RuntimeException("El markup debe estar entre 1.00 y 10.00");
        }

        BigDecimal descMin = dto.getDescuentoMinPct();
        BigDecimal descMax = dto.getDescuentoMaxPct();
        if (Boolean.TRUE.equals(dto.getAplicaDescuento())) {
            if (descMin == null || descMax == null) {
                throw new RuntimeException("Si aplica descuento, debe indicar el mínimo y el máximo");
            }
            if (descMin.compareTo(descMax) > 0) {
                throw new RuntimeException("El descuento mínimo no puede superar al máximo");
            }
        }

        boolean activa = dto.getEstado() == null || Boolean.TRUE.equals(dto.getEstado());
        if (!activa) {
            return;
        }

        for (ReglasMarkup otra : repo.findAll()) {
            if (!Boolean.TRUE.equals(otra.getEstado())) continue;
            if (idActual != null && idActual.equals(otra.getIdReglasMarkup())) continue;
            if (seSolapan(dto.getCantidadMin(), dto.getCantidadMax(),
                    otra.getCantidadMin(), otra.getCantidadMax())) {
                throw new RuntimeException("El rango se solapa con la regla de "
                        + rango(otra.getCantidadMin(), otra.getCantidadMax()) + " unidades");
            }
        }
    }

    private boolean seSolapan(Integer minA, Integer maxA, Integer minB, Integer maxB) {
        boolean aAntesDeB = maxA != null && maxA < minB;
        boolean bAntesDeA = maxB != null && maxB < minA;
        return !aAntesDeB && !bAntesDeA;
    }

    private String rango(Integer min, Integer max) {
        return max == null ? min + " o más" : min + " a " + max;
    }

    private void aplicar(ReglasMarkup regla, ReglaMarkupDTO dto) {
        regla.setCantidadMin(dto.getCantidadMin());
        regla.setCantidadMax(dto.getCantidadMax());
        regla.setMarkup(dto.getMarkup());
        regla.setAplicaDescuento(Boolean.TRUE.equals(dto.getAplicaDescuento()));
        regla.setDescuentoMinPct(Boolean.TRUE.equals(dto.getAplicaDescuento())
                ? dto.getDescuentoMinPct() : null);
        regla.setDescuentoMaxPct(Boolean.TRUE.equals(dto.getAplicaDescuento())
                ? dto.getDescuentoMaxPct() : null);
        regla.setEstado(dto.getEstado() == null || Boolean.TRUE.equals(dto.getEstado()));
    }

    private ReglaMarkupDTO toDto(ReglasMarkup regla) {
        ReglaMarkupDTO dto = new ReglaMarkupDTO();
        dto.setIdReglasMarkup(regla.getIdReglasMarkup());
        dto.setCantidadMin(regla.getCantidadMin());
        dto.setCantidadMax(regla.getCantidadMax());
        dto.setMarkup(regla.getMarkup());
        dto.setAplicaDescuento(Boolean.TRUE.equals(regla.getAplicaDescuento()));
        dto.setDescuentoMinPct(regla.getDescuentoMinPct());
        dto.setDescuentoMaxPct(regla.getDescuentoMaxPct());
        dto.setEstado(Boolean.TRUE.equals(regla.getEstado()));
        return dto;
    }
}
