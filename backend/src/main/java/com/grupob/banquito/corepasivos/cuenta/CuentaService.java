package com.grupob.banquito.corepasivos.cuenta;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CuentaService {

    List<ResumenCuenta> listarCuentasActivasCliente(String cedulaCliente);

    ResumenCuenta obtenerCuentaPrincipal(String cedulaCliente);

    List<ResumenCuenta> listarCuentasCliente(String cedulaCliente, boolean soloActivas);

    ResumenCuenta obtenerCuentaPorNumero(String numeroCuenta);

    ResultadoSaldoPromedio calcularSaldoPromedio90Dias(String cedulaCliente, LocalDate fechaCorte);

    ResultadoMovimiento debitarCuenta(SolicitudDebitoCuenta solicitud);

    Optional<ResultadoMovimiento> debitarHastaDisponible(SolicitudDebitoCuenta solicitud);

    ResultadoMovimiento acreditarCuenta(SolicitudCreditoCuenta solicitud);
}
