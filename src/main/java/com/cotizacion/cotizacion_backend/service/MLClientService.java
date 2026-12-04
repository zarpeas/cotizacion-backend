package com.cotizacion.cotizacion_backend.service;

import com.cotizacion.cotizacion_backend.dto.PrediccionRequestDTO;
import com.cotizacion.cotizacion_backend.dto.PrediccionResponseDTO;
import com.cotizacion.cotizacion_backend.exception.ReglaNegocioException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class MLClientService {

    private static final Logger log = LoggerFactory.getLogger(MLClientService.class);

    @Value("${ml.api.url:http://127.0.0.1:8000/predecir}")
    private String mlApiUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    public PrediccionResponseDTO obtenerPrediccion(PrediccionRequestDTO request) {
        try {

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);


            HttpEntity<PrediccionRequestDTO> entity = new HttpEntity<>(request, headers);

            ResponseEntity<PrediccionResponseDTO> response = restTemplate.postForEntity(
                    mlApiUrl,
                    entity,
                    PrediccionResponseDTO.class
            );

            return response.getBody();

        } catch (Exception e) {
            log.error("Error calling ML service at {}", mlApiUrl, e);
            throw new ReglaNegocioException(HttpStatus.SERVICE_UNAVAILABLE,
                    "El servicio de predicción no está disponible en este momento. Intenta nuevamente en unos segundos");
        }
    }
}