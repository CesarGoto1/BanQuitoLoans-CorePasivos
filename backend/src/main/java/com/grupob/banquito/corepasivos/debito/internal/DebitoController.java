package com.grupob.banquito.corepasivos.debito.internal;

import com.grupob.banquito.corepasivos.debito.DebitoService;
import com.grupob.banquito.corepasivos.debito.ResultadoDebito;
import com.grupob.banquito.corepasivos.debito.SolicitudDebito;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Débitos", description = "Débito preventivo automático con débito parcial y barrido multicuenta")
@RestController
@RequestMapping("/api")
public class DebitoController {

    private final DebitoService debitoService;

    public DebitoController(DebitoService debitoService) {
        this.debitoService = debitoService;
    }

    @Operation(summary = "Solicita un débito automático sobre la cuenta principal y cuentas secundarias activas")
    @PostMapping("/v1/pasivos/debitos/solicitar")
    public RespuestaDebitoRest solicitarDebito(
            @RequestHeader("X-Identificacion") String usuario,
            @RequestHeader(value = "X-Idempotencia-Key", required = false) String cabeceraIdempotencia,
            @Valid @RequestBody PeticionSolicitarDebitoRest peticion) {
        String idempotenciaKey = cabeceraIdempotencia != null && !cabeceraIdempotencia.isBlank()
                ? cabeceraIdempotencia
                : peticion.idempotenciaKey();
        ResultadoDebito resultado = debitoService.solicitarDebito(new SolicitudDebito(
                idempotenciaKey,
                peticion.numeroOperacion(),
                peticion.identificacionCliente(),
                peticion.cuentaPrincipal(),
                peticion.montoSolicitado(),
                peticion.permitirDebitoParcial(),
                peticion.permitirBarridoMulticuenta(),
                peticion.fechaNegocio(),
                usuario));
        return RespuestaDebitoRest.desde(resultado);
    }

    @Operation(summary = "Consulta el detalle de una transacción de débito por su UUID")
    @GetMapping("/analista/debitos/{uuidTransaccion}")
    public RespuestaDebitoRest consultarDebito(@PathVariable UUID uuidTransaccion) {
        return RespuestaDebitoRest.desde(debitoService.consultarPorUuid(uuidTransaccion));
    }
}
