package com.grupob.banquito.corepasivos.cuenta.internal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PeticionAcreditarDesembolso(
        String version,
        @NotBlank String numeroOperacion,
        @NotBlank String cedulaCliente,
        String cuentaDestino,
        BigDecimal montoAprobado,
        BigDecimal contribucionSolca,
        @NotNull @DecimalMin("0.01") BigDecimal montoNeto,
        LocalDate fechaDesembolso,
        @NotBlank String claveIdempotencia,
        @NotNull UUID uuidInstruccion) {
}
