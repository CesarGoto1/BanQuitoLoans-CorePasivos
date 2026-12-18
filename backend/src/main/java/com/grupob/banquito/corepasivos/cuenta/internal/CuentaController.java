package com.grupob.banquito.corepasivos.cuenta.internal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Cuentas", description = "Consulta de cuentas, movimientos, saldo promedio de 90 días y cierre de saldos diarios")
@RestController
@RequestMapping("/api")
public class CuentaController {

    private final GestionCuentaService gestionCuentaService;

    public CuentaController(GestionCuentaService gestionCuentaService) {
        this.gestionCuentaService = gestionCuentaService;
    }

    @Operation(summary = "Lista las cuentas activas del cliente autenticado")
    @GetMapping("/cliente/cuentas")
    public List<RespuestaCuenta> listarCuentasPropias(@RequestHeader("X-Identificacion") String cedula) {
        return gestionCuentaService.consultarCuentasCliente(cedula, true);
    }

    @Operation(summary = "Lista los movimientos de una cuenta propia del cliente autenticado")
    @GetMapping("/cliente/cuentas/{numeroCuenta}/movimientos")
    public Page<RespuestaMovimiento> listarMovimientosPropios(
            @RequestHeader("X-Identificacion") String cedula,
            @PathVariable String numeroCuenta,
            Pageable paginacion) {
        return gestionCuentaService.listarMovimientosCuentaPropia(numeroCuenta, cedula, paginacion);
    }

    @Operation(summary = "Lista las cuentas de un cliente por cédula")
    @GetMapping("/analista/clientes/{cedula}/cuentas")
    public List<RespuestaCuenta> listarCuentasCliente(
            @PathVariable String cedula,
            @RequestParam(defaultValue = "false") boolean soloActivas) {
        return gestionCuentaService.consultarCuentasCliente(cedula, soloActivas);
    }

    @Operation(summary = "Calcula el saldo promedio mensual de 90 días de un cliente")
    @GetMapping("/analista/clientes/{cedula}/saldo-promedio")
    public RespuestaSaldoPromedio consultarSaldoPromedio90Dias(
            @PathVariable String cedula,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCorte) {
        return gestionCuentaService.consultarSaldoPromedio90Dias(cedula, fechaCorte);
    }

    @Operation(summary = "Registra un depósito o retiro manual sobre una cuenta")
    @PostMapping("/analista/cuentas/{numeroCuenta}/movimientos")
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaMovimiento registrarMovimientoManual(
            @RequestHeader("X-Identificacion") String usuario,
            @PathVariable String numeroCuenta,
            @Valid @RequestBody PeticionRegistrarMovimientoManual peticion) {
        return gestionCuentaService.registrarMovimientoManual(numeroCuenta, peticion, usuario);
    }

    @Operation(summary = "Ejecuta el cierre de saldos diarios de cuentas activas para una fecha")
    @PostMapping("/analista/saldos-diarios/cierre")
    public RespuestaCierreSaldosDiarios ejecutarCierreSaldosDiarios(
            @RequestHeader("X-Identificacion") String usuario,
            @Valid @RequestBody PeticionCierreSaldosDiarios peticion) {
        return gestionCuentaService.ejecutarCierreSaldosDiarios(peticion.fecha(), usuario);
    }
}
