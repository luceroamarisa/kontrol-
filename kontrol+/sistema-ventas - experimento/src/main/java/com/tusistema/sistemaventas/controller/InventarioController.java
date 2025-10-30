package com.tusistema.sistemaventas.controller;

import com.tusistema.sistemaventas.dto.InventarioVistaDTO;
import com.tusistema.sistemaventas.model.Inventario;
import com.tusistema.sistemaventas.model.MovimientoInventario;
import com.tusistema.sistemaventas.model.Producto;
import com.tusistema.sistemaventas.repository.InventarioRepository;
import com.tusistema.sistemaventas.repository.MovimientoInventarioRepository;
import com.tusistema.sistemaventas.repository.ProductoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/inventario")
@PreAuthorize("isAuthenticated()") // Es una buena práctica asegurar toda la clase
public class InventarioController {

    private static final Logger logger = LoggerFactory.getLogger(InventarioController.class);

    private final InventarioRepository inventarioRepository;
    private final ProductoRepository productoRepository;
    private final MovimientoInventarioRepository movimientoInventarioRepository;

    public InventarioController(InventarioRepository inventarioRepository,
                                ProductoRepository productoRepository,
                                MovimientoInventarioRepository movimientoInventarioRepository) {
        this.inventarioRepository = inventarioRepository;
        this.productoRepository = productoRepository;
        this.movimientoInventarioRepository = movimientoInventarioRepository;
    }

    @GetMapping
    public String listarInventario(Model model) {
        List<Inventario> inventarios = inventarioRepository.findAll();
        Map<String, Producto> productosMap = productoRepository.findAll().stream()
                .collect(Collectors.toMap(Producto::getId, p -> p));

        List<InventarioVistaDTO> inventarioVista = inventarios.stream().map(inv -> {
            Producto producto = productosMap.get(inv.getProductoId());
            InventarioVistaDTO dto = new InventarioVistaDTO();
            dto.setProductoId(inv.getProductoId());
            dto.setCantidadActual(inv.getCantidad());
            dto.setFechaUltimaActualizacion(inv.getFechaUltimaActualizacion());
            if (producto != null) {
                dto.setProductoNombre(producto.getNombre());
                dto.setProductoCategoria(producto.getCategoria());
            } else {
                dto.setProductoNombre("Producto no encontrado");
                dto.setProductoCategoria("-");
            }
            return dto;
        }).collect(Collectors.toList());

        model.addAttribute("inventario", inventarioVista);
        model.addAttribute("pageTitle", "Gestión de Inventario");
        // Esta línea le dice a Thymeleaf que busque el archivo: templates/inventario/lista.html
        return "inventario/lista";
    }

    @GetMapping("/historial/{productoId}")
    public String verHistorialProducto(@PathVariable String productoId, Model model) {
        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));

        List<MovimientoInventario> movimientos = movimientoInventarioRepository.findByProductoIdOrderByFechaDesc(productoId);

        model.addAttribute("producto", producto);
        model.addAttribute("movimientos", movimientos);
        model.addAttribute("pageTitle", "Historial: " + producto.getNombre());

        // Esta línea le dice a Thymeleaf que busque el archivo: templates/inventario/historial.html
        return "inventario/historial";
    }
}