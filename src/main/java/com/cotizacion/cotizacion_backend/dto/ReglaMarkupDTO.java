package com.cotizacion.cotizacion_backend.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ReglaMarkupDTO {

    private Integer idReglasMarkup;

    @NotNull(message = "La cantidad mínima es obligatoria")
    @Min(value = 1, message = "La cantidad mínima debe ser al menos 1")
    private Integer cantidadMin;

    @Min(value = 1, message = "La cantidad máxima debe ser al menos 1")
    private Integer cantidadMax;

    @NotNull(message = "El markup es obligatorio")
    @DecimalMin(value = "1.00", message = "El markup mínimo permitido es 1.00")
    @DecimalMax(value = "10.00", message = "El markup máximo permitido es 10.00")
    private BigDecimal markup;

    private Boolean aplicaDescuento;

    @DecimalMin(value = "0.00", message = "El descuento mínimo no puede ser negativo")
    @DecimalMax(value = "100.00", message = "El descuento mínimo no puede superar 100%")
    private BigDecimal descuentoMinPct;

    @DecimalMin(value = "0.00", message = "El descuento máximo no puede ser negativo")
    @DecimalMax(value = "100.00", message = "El descuento máximo no puede superar 100%")
    private BigDecimal descuentoMaxPct;

    private Boolean estado;
}
