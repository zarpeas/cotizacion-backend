package com.cotizacion.cotizacion_backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;


@Data
@Builder
@JsonInclude(JsonInclude.Include.ALWAYS)
public class PrediccionRequestDTO {

    private String familia;
    private Double alto;
    private Double ancho;
    private Double fondo;
    private Double espesor;

    @JsonProperty("kg_total")
    private Double kgTotal;

    private String cerradura;
    private String base;

    @JsonProperty("tipo_puerta")
    private String tipoPuerta;

    /** Puertas por cuerpo. El total lo calcula el ML con los cuerpos del texto. */
    @JsonProperty("numero_puertas")
    private Integer numeroPuertas;

    /** Casilleros cuando el mueble es "sin puerta"; 0 en el resto. */
    @JsonProperty("numero_puertas_casilleros")
    private Integer numeroPuertasCasilleros;

    private Integer bandejas;

    @JsonProperty("techo_inclinado")
    private Integer techoInclinado;

    @JsonProperty("producto_txt")
    private String productoTxt;

    private Integer cantidad;
    private String color;
}
