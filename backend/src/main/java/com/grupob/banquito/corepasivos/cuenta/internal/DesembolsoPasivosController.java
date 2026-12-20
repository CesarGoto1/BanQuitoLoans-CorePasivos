package com.grupob.banquito.corepasivos.cuenta.internal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Desembolsos", description = "Acreditación del monto neto de los desembolsos de Gestión de Cartera")
@RestController
@RequestMapping("/api/v1/pasivos/desembolsos")
public class DesembolsoPasivosController {

    private final AcreditacionDesembolsoService acreditacionDesembolsoService;

    public DesembolsoPasivosController(AcreditacionDesembolsoService acreditacionDesembolsoService) {
        this.acreditacionDesembolsoService = acreditacionDesembolsoService;
    }

    @Operation(summary = "Acredita un desembolso en la cuenta del cliente (idempotente por claveIdempotencia)")
    @PostMapping
    public RespuestaAcreditacionDesembolso acreditar(@RequestHeader("X-Identificacion") String usuario,
            @Valid @RequestBody PeticionAcreditarDesembolso peticion) {
        return acreditacionDesembolsoService.acreditar(peticion, usuario);
    }
}
