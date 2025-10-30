package com.tusistema.sistemaventas.service;

import com.tusistema.sistemaventas.dto.*; 
import com.tusistema.sistemaventas.model.DetalleVenta;
import com.tusistema.sistemaventas.model.Inventario; 
import com.tusistema.sistemaventas.model.Venta;
import com.tusistema.sistemaventas.repository.InventarioRepository; 
import com.tusistema.sistemaventas.repository.VentaRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.math3.stat.regression.OLSMultipleLinearRegression;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PrediccionService {

    private static final Logger logger = LoggerFactory.getLogger(PrediccionService.class);

    private final VentaRepository ventaRepository;
    private final InventarioRepository inventarioRepository;
    private final RestTemplate restTemplate;

    @Value("${prediction.service.url}") // Lee la URL desde application.properties
    private String predictionServiceUrl;

    @Autowired
    public PrediccionService(VentaRepository ventaRepository,
                             InventarioRepository inventarioRepository,
                             RestTemplate restTemplate) {
        this.ventaRepository = ventaRepository;
        this.inventarioRepository = inventarioRepository;
        this.restTemplate = restTemplate;
    }

    // --- (Tus métodos originales analizarYPredecir, predecirVentasConEstacionalidad, etc., se mantienen aquí) ---
    public PrediccionResultadoDTO analizarYPredecir(LocalDate fechaInicio, LocalDate fechaFin, String granularidad, String productoId) {
        // ... Tu lógica original ...
         PrediccionResultadoDTO resultado = new PrediccionResultadoDTO(); // Placeholder
        // ... (resto) ...
        return resultado;
    }
    
    private double predecirVentasConEstacionalidad(List<VentaDiariaDTO> datosAgregados, String granularidad, int periodosFuturos) {
       // ... Tu lógica original ...
       if (datosAgregados.size() < 5) return 0.0; // Placeholder
        // ... (resto) ...
       return 0.0;
    }

    public List<VentaDiariaDTO> obtenerVentasAgregadas(LocalDate fechaInicio, LocalDate fechaFin, String granularidad, String productoId) {
        // ... Tu lógica original ...
        return new ArrayList<>(); // Placeholder
    }
    
    private LocalDate determinarFechaAgrupada(LocalDate fecha, String granularidad) {
        // ... Tu lógica original ...
        return fecha; // Placeholder
    }

    public void generarExcelPrediccion(HttpServletResponse response, LocalDate fechaInicio, LocalDate fechaFin, String granularidad, String productoId) throws IOException {
       // ... Tu lógica original ...
    }


    // =======================================================
    // == NUEVO MÉTODO PARA LLAMAR AL SERVICIO PYTHON ==
    // =======================================================
    /**
     * Obtiene la predicción de días restantes para el agotamiento de stock
     * llamando al servicio externo de Python.
     * @return Una lista con las predicciones, o una lista vacía si ocurre un error.
     */
    public List<ExhaustionPredictionResponse> obtenerPrediccionAgotamientoPython() {
        logger.info("Iniciando predicción de agotamiento llamando al servicio Python.");

        // 1. Obtener datos
        List<Inventario> inventarioActual = inventarioRepository.findAll();
        LocalDateTime fechaFinHistorial = LocalDateTime.now();
        LocalDateTime fechaInicioHistorial = fechaFinHistorial.minusDays(90); // Historial de 90 días
        List<Venta> ventasRecientes = ventaRepository.findByFechaVentaBetween(fechaInicioHistorial, fechaFinHistorial);

        // 2. Formatear datos
        List<InventoryData> inventoryData = inventarioActual.stream()
                .map(inv -> new InventoryData(inv.getProductoId(), inv.getCantidad())) 
                .collect(Collectors.toList());

        List<SalesHistoryData> salesHistoryData = ventasRecientes.stream()
                .flatMap(venta -> venta.getDetalles().stream()
                        .map(detalle -> new SalesHistoryData(
                                venta.getFechaVenta().toLocalDate(),
                                detalle.getProductoId(),
                                detalle.getCantidad())))
                .collect(Collectors.toList());

        // 3. Crear payload
        ExhaustionPredictionRequest requestPayload = new ExhaustionPredictionRequest(inventoryData, salesHistoryData);

        // 4. URL del endpoint Python
        String endpointUrl = predictionServiceUrl + "/predict/exhaustion";
        logger.debug("Llamando a la URL: {}", endpointUrl);

        try {
            // 5. Llamada POST
            ResponseEntity<ExhaustionPredictionResponse[]> response = restTemplate.postForEntity(
                    endpointUrl,
                    requestPayload,
                    ExhaustionPredictionResponse[].class // Esperamos un array de respuestas
            );

            // 6. Procesar respuesta
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                logger.info("Predicción de agotamiento recibida exitosamente desde Python.");
                return Arrays.asList(response.getBody());
            } else {
                logger.error("Error al obtener predicción de agotamiento. Estado: {}, Cuerpo: {}", response.getStatusCode(), response.getBody());
                return Collections.emptyList();
            }

        } catch (RestClientException e) {
            logger.error("Error de red al conectar con el servicio de predicción Python en {}: {}", endpointUrl, e.getMessage());
            return Collections.emptyList();
        } catch (Exception e) {
            logger.error("Error inesperado durante la llamada a la predicción de agotamiento: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }
}