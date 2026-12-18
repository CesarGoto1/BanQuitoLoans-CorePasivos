package com.grupob.banquito.corepasivos.cuenta.internal;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface GestionCuentaService {

    List<RespuestaCuenta> consultarCuentasCliente(String cedulaCliente, boolean soloActivas);

    Page<RespuestaMovimiento> listarMovimientosCuentaPropia(String numeroCuenta, String cedulaCliente, Pageable paginacion);

    RespuestaSaldoPromedio consultarSaldoPromedio90Dias(String cedulaCliente, LocalDate fechaCorte);

    RespuestaMovimiento registrarMovimientoManual(String numeroCuenta, PeticionRegistrarMovimientoManual peticion, String usuario);

    RespuestaCierreSaldosDiarios ejecutarCierreSaldosDiarios(LocalDate fecha, String usuario);
}
