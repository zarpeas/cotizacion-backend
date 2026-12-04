package com.cotizacion.cotizacion_backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class MuebleInputDTO {


    @NotNull(message = "La categoría de producto es obligatoria") private Integer idCategoriaProducto;
    @NotNull(message = "La base es obligatoria") private Integer idBase;
    @NotNull(message = "La cerradura es obligatoria") private Integer idCerradura;
    @NotNull(message = "El tipo de puerta es obligatorio") private Integer idTipoPuerta;
    @NotNull(message = "El espesor es obligatorio") private Integer idEspesor;


    @NotNull(message = "El alto es obligatorio") private Double alto;
    @NotNull(message = "El ancho es obligatorio") private Double ancho;
    @NotNull(message = "El fondo es obligatorio") private Double fondo;


    @JsonIgnore private BigDecimal costoFabricacionUnitario;
    @JsonIgnore private BigDecimal precioVentaSugerido;


    private Integer cantidad;
    private Integer cantidadPuertas;
    private Integer cantidadBandejas;
    private Integer cantidadCasilleros;
    private Boolean techoInclinado;


    private Double kgTotal;
    private Integer divisiones;

    private Integer idColor;
    private String codigoFamilia;
}