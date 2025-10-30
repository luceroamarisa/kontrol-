package com.tusistema.sistemaventas.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;
import java.time.LocalDateTime;

@Document(collection = "movimientos_inventario")
public class MovimientoInventario {

    // Constantes para los tipos de movimiento
    public static final String TIPO_VENTA = "SALIDA_POR_VENTA";
    public static final String TIPO_COMPRA = "ENTRADA_POR_COMPRA";
    public static final String TIPO_DEVOLUCION = "ENTRADA_POR_DEVOLUCION";
    public static final String TIPO_AJUSTE_MANUAL = "AJUSTE_MANUAL";
    public static final String TIPO_INICIAL = "STOCK_INICIAL";

    @Id
    private String id;
    
    @Indexed
    private String productoId;
    
    private LocalDateTime fecha;
    
    private String tipoMovimiento;
    
    // La cantidad del movimiento. Positivo para entradas, negativo para salidas.
    private int cantidad; 
    
    // Opcional pero muy recomendado: guardar el stock antes y después del movimiento
    private int stockAnterior;
    private int stockNuevo;

    private String motivo; // Ej: "Venta #F-123", "Ajuste por producto dañado"
    
    private String usuarioId; // Quién hizo el movimiento

    public MovimientoInventario() {
        this.fecha = LocalDateTime.now();
    }

    // Getters y Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getProductoId() { return productoId; }
    public void setProductoId(String productoId) { this.productoId = productoId; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
    public String getTipoMovimiento() { return tipoMovimiento; }
    public void setTipoMovimiento(String tipoMovimiento) { this.tipoMovimiento = tipoMovimiento; }
    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
    public int getStockAnterior() { return stockAnterior; }
    public void setStockAnterior(int stockAnterior) { this.stockAnterior = stockAnterior; }
    public int getStockNuevo() { return stockNuevo; }
    public void setStockNuevo(int stockNuevo) { this.stockNuevo = stockNuevo; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public String getUsuarioId() { return usuarioId; }
    public void setUsuarioId(String usuarioId) { this.usuarioId = usuarioId; }
}