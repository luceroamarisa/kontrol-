package com.tusistema.sistemaventas.controller;

import com.tusistema.sistemaventas.dto.ExhaustionPredictionResponse; // <-- NUEVO DTO
import com.tusistema.sistemaventas.dto.PrediccionInventarioDTO;
import com.tusistema.sistemaventas.dto.PrediccionResultadoDTO;
import com.tusistema.sistemaventas.model.Producto;
import com.tusistema.sistemaventas.repository.ProductoRepository; // Puede quitarse si no se usa directamente
import com.tusistema.sistemaventas.service.InventarioPrediccionService;
import com.tusistema.sistemaventas.service.PrediccionService;
import com.tusistema.sistemaventas.service.ProductoService; // <-- AÑADIDO
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/prediccion")
public class PrediccionController {

    private final PrediccionService prediccionService;
    private final ProductoRepository productoRepository; // Lo dejamos por si lo usas en otros métodos
    private final InventarioPrediccionService inventarioPrediccionService;
    private final ProductoService productoService; // <-- AÑADIDO

    @Autowired
    public PrediccionController(PrediccionService prediccionService,
                                ProductoRepository productoRepository,
                                InventarioPrediccionService inventarioPrediccionService,
                                ProductoService productoService) { // <-- AÑADIDO
        this.prediccionService = prediccionService;
        this.productoRepository = productoRepository;
        this.inventarioPrediccionService = inventarioPrediccionService;
        this.productoService = productoService; // <-- AÑADIDO
    }

    // --- (Tus métodos existentes mostrarPrediccion y exportarExcel se mantienen) ---
    @GetMapping
    public String mostrarPrediccion(
            @RequestParam(name = "fechaInicio", required = false) String fechaInicioStr,
            @RequestParam(name = "fechaFin", required = false) String fechaFinStr,
            @RequestParam(name = "granularidad", defaultValue = "DIARIA") String granularidad,
            @RequestParam(name = "productoId", required = false) String productoId,
            Model model) {

        LocalDate fechaFin = (fechaFinStr == null || fechaFinStr.isEmpty()) ? LocalDate.now() : LocalDate.parse(fechaFinStr);
        LocalDate fechaInicio = (fechaInicioStr == null || fechaInicioStr.isEmpty()) ? fechaFin.minusDays(30) : LocalDate.parse(fechaInicioStr);

        PrediccionResultadoDTO resultado = prediccionService.analizarYPredecir(fechaInicio, fechaFin, granularidad, productoId);
        model.addAttribute("resultado", resultado);

        List<Producto> productos = productoRepository.findAll(); // Usas el repo aquí
        model.addAttribute("productos", productos);
        model.addAttribute("productoIdSeleccionado", productoId);
        model.addAttribute("fechaInicio", fechaInicio.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        model.addAttribute("fechaFin", fechaFin.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        model.addAttribute("granularidadActual", granularidad);
        model.addAttribute("pageTitle", "Análisis y Predicción de Ventas"); // Añadir título

        return "prediccion"; // Asume que tienes /templates/prediccion.html
    }

    @GetMapping("/exportar-excel")
    public void exportarExcel(
            @RequestParam(name = "fechaInicio", required = false) String fechaInicioStr,
            @RequestParam(name = "fechaFin", required = false) String fechaFinStr,
            @RequestParam(name = "granularidad", defaultValue = "DIARIA") String granularidad,
            @RequestParam(name = "productoId", required = false) String productoId,
            HttpServletResponse response) throws IOException {

        LocalDate fechaFin = (fechaFinStr == null || fechaFinStr.isEmpty()) ? LocalDate.now() : LocalDate.parse(fechaFinStr);
        LocalDate fechaInicio = (fechaInicioStr == null || fechaInicioStr.isEmpty()) ? fechaFin.minusDays(30) : LocalDate.parse(fechaInicioStr);

        prediccionService.generarExcelPrediccion(response, fechaInicio, fechaFin, granularidad, productoId);
    }

    // --- (Tu método mostrarPrediccionInventario se mantiene, asume que usa InventarioPrediccionService) ---
    @GetMapping("/inventario")
    public String mostrarPrediccionInventario(Model model) {
        List<PrediccionInventarioDTO> predicciones = inventarioPrediccionService.obtenerPrediccionesInventario();
        model.addAttribute("predicciones", predicciones);
        model.addAttribute("pageTitle", "Predicción de Inventario"); // Añadir título
        return "inventario/inventario-prediccion";
    }


    // ============================================
    // == NUEVO ENDPOINT PARA PREDICCIÓN PYTHON ==
    // ============================================
    /**
     * Endpoint para mostrar la predicción de agotamiento de stock obtenida del servicio Python.
     */
    @GetMapping("/agotamiento") // Ruta: /prediccion/agotamiento
    public String mostrarPrediccionAgotamientoPython(Model model) {

        // 1. Obtener predicciones desde Python
        List<ExhaustionPredictionResponse> predicciones = prediccionService.obtenerPrediccionAgotamientoPython();

        // 2. Obtener nombres de productos correspondientes
        List<String> productoIds = predicciones.stream()
                                            .map(ExhaustionPredictionResponse::productId)
                                            .collect(Collectors.toList());
        // Llama al NUEVO método en ProductoService
        Map<String, String> nombresProductos = productoService.obtenerProductosPorIds(productoIds).stream()
                                                    .collect(Collectors.toMap(Producto::getId, Producto::getNombre));

        // 3. Preparar datos para la vista (Map o DTO)
        List<Map<String, Object>> prediccionesVista = predicciones.stream().map(p -> {
            Map<String, Object> map = new HashMap<>();
            map.put("nombreProducto", nombresProductos.getOrDefault(p.productId(), "ID: " + p.productId())); // Nombre o ID
            map.put("diasRestantes", p.daysRemaining());
            map.put("productoId", p.productId());
            return map;
        }).sorted(Comparator.comparingDouble(m -> (double) m.get("diasRestantes"))) // Ordenar por días
          .collect(Collectors.toList());

        // 4. Añadir al modelo
        model.addAttribute("predicciones", prediccionesVista);
        model.addAttribute("pageTitle", "Predicción de Agotamiento (Python)");

        // 5. Devolver nombre de la plantilla
        return "prediccion/prediccion-agotamiento"; // Necesitas crear este HTML
    }
}