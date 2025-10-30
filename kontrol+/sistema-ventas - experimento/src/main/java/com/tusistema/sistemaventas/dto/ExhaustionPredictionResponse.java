package com.tusistema.sistemaventas.dto;

/**
 * Representa un objeto en la respuesta JSON del servicio Python.
 * Los nombres (productId, daysRemaining) deben coincidir con el JSON.
 */
public record ExhaustionPredictionResponse(String productId, double daysRemaining) {}