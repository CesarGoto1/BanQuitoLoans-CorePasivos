package com.grupob.banquito.corepasivos.cuenta.internal;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record PeticionCierreSaldosDiarios(
        @NotNull(message = "La fecha de cierre es obligatoria")
        LocalDate fecha) {
}
