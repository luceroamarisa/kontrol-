package com.tusistema.sistemaventas.service;

import com.tusistema.sistemaventas.model.Inventario;
import com.tusistema.sistemaventas.model.MovimientoInventario;
import com.tusistema.sistemaventas.repository.InventarioRepository;
import com.tusistema.sistemaventas.repository.MovimientoInventarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class InventarioService {

    private final InventarioRepository inventarioRepository;
    private final MovimientoInventarioRepository movimientoRepository;

    public InventarioService(InventarioRepository inventarioRepository, MovimientoInventarioRepository movimientoRepository) {
        this.inventarioRepository = inventarioRepository;
        this.movimientoRepository = movimientoRepository;
    }

    /**
     * Método principal para cualquier actualización de stock. Es transaccional,
     * lo que significa que si algo falla, toda la operación se deshace.
     * @param productoId El ID del producto a afectar.
     * @param cantidad La cantidad a mover (negativa para salidas, positiva para entradas).
     * @param tipoMovimiento Usar las constantes de MovimientoInventario (ej. TIPO_VENTA).
     * @param motivo La razón del movimiento (ej. "Venta Factura #F-123").
     * @param usuarioId El ID del usuario que realiza la operación.
     */
    @Transactional
    public void registrarMovimiento(String productoId, int cantidad, String tipoMovimiento, String motivo, String usuarioId) {
        // 1. Buscamos el inventario actual del producto.
        Inventario inventario = inventarioRepository.findByProductoId(productoId)
                .orElse(new Inventario(productoId, 0)); // Si no existe, creamos uno nuevo con stock 0.

        int stockAnterior = inventario.getCantidad();
        int stockNuevo = stockAnterior + cantidad;

        // Validamos que haya stock suficiente para las salidas
        if (stockNuevo < 0) {
            // En un futuro, puedes crear una excepción personalizada, ej. InsufficientStockException
            throw new RuntimeException("Stock insuficiente para el producto ID: " + productoId);
        }

        // 2. Actualizamos el saldo del inventario.
        inventario.setCantidad(stockNuevo);
        inventario.setFechaUltimaActualizacion(LocalDateTime.now());
        inventarioRepository.save(inventario);

        // 3. Creamos el registro del movimiento histórico.
        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setProductoId(productoId);
        movimiento.setCantidad(cantidad);
        movimiento.setTipoMovimiento(tipoMovimiento);
        movimiento.setMotivo(motivo);
        movimiento.setUsuarioId(usuarioId);
        movimiento.setStockAnterior(stockAnterior);
        movimiento.setStockNuevo(stockNuevo);
        
        movimientoRepository.save(movimiento);
    }
    
    /**
     * Obtiene la cantidad de stock actual para un producto.
     * @param productoId El ID del producto.
     * @return la cantidad disponible.
     */
    public int obtenerStockActual(String productoId) {
        return inventarioRepository.findByProductoId(productoId)
                .map(Inventario::getCantidad)
                .orElse(0);
    }
}