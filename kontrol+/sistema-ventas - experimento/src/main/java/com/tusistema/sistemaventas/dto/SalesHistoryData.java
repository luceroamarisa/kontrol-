package com.tusistema.sistemaventas.dto;

import java.time.LocalDate;

/**
 * Representa un registro de venta histórica enviado al servicio Python.
 */
public record SalesHistoryData(LocalDate date, String productId, int quantity) {}