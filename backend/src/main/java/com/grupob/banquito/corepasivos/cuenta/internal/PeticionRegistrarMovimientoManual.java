package com.grupob.banquito.corepasivos.cuenta.internal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PeticionRegistrarMovimientoManual(
        @NotNull(message = "El concepto es obligatorio")
        ConceptoMovimiento concepto,
        @NotNull(message = "El monto es obligatorio")
        @DecimalMin(value = "0.01", message = "El monto debe ser mayor que cero")
        @Digits(integer = 10, fraction = 2, message = "El monto debe tener hasta dos decimales")
        BigDecimal monto,
        CanalMovimiento canal,
        @Size(max = 100, message = "La referencia no puede superar los 100 caracteres")
        String referencia,
        LocalDate fechaMovimiento,
        @Size(max = 20, message = "El número de operación no puede superar los 20 caracteres")
        String numeroOperacion) {

    public PeticionRegistrarMovimientoManual(ConceptoMovimiento concepto, BigDecimal monto, CanalMovimiento canal, String referencia,
            LocalDate fechaMovimiento) {
        this(concepto, monto, canal, referencia, fechaMovimiento, null);
    }
}
