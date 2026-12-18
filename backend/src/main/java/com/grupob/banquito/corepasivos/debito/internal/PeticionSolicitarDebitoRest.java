package com.grupob.banquito.corepasivos.debito.internal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PeticionSolicitarDebitoRest(
        @NotBlank(message = "El número de operación es obligatorio")
        @Size(max = 20, message = "El número de operación no puede superar los 20 caracteres")
        String numeroOperacion,
        @NotBlank(message = "La identificación del cliente es obligatoria")
        @Pattern(regexp = "^[0-9]{10}$", message = "La identificación debe tener 10 dígitos numéricos")
        String identificacionCliente,
        @NotBlank(message = "La cuenta principal es obligatoria")
        @Pattern(regexp = "^[0-9]{10,20}$", message = "La cuenta principal debe tener entre 10 y 20 dígitos numéricos")
        String cuentaPrincipal,
        @NotNull(message = "El monto solicitado es obligatorio")
        @DecimalMin(value = "0.01", message = "El monto solicitado debe ser mayor que cero")
        @Digits(integer = 10, fraction = 2, message = "El monto solicitado debe tener hasta dos decimales")
        BigDecimal montoSolicitado,
        boolean permitirDebitoParcial,
        boolean permitirBarridoMulticuenta,
        @Size(max = 120, message = "La clave de idempotencia no puede superar los 120 caracteres")
        String idempotenciaKey,
        LocalDate fechaNegocio) {
}
