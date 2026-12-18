package com.grupob.banquito.corepasivos.debito.internal;

import com.grupob.banquito.corepasivos.cuenta.CuentaService;
import com.grupob.banquito.corepasivos.cuenta.ResultadoMovimiento;
import com.grupob.banquito.corepasivos.cuenta.ResumenCuenta;
import com.grupob.banquito.corepasivos.cuenta.SolicitudDebitoCuenta;
import com.grupob.banquito.corepasivos.debito.DebitoInvalidoException;
import com.grupob.banquito.corepasivos.debito.DetalleDebitoResultado;
import com.grupob.banquito.corepasivos.debito.IdempotenciaDebitoConflictoException;
import com.grupob.banquito.corepasivos.debito.ResultadoDebito;
import com.grupob.banquito.corepasivos.debito.SolicitudDebito;
import com.grupob.banquito.corepasivos.debito.TransaccionDebitoNoEncontradaException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DebitoServiceImplTest {

    private static final String CEDULA = "1712345678";
    private static final String OPERACION = "LOAN-2026-0089";
    private static final String CUENTA_PRINCIPAL = "1002003001";
    private static final String CUENTA_SECUNDARIA = "1002003005";
    private static final LocalDate FECHA = LocalDate.of(2026, 11, 1);

    private CuentaService cuentaService;
    private TransaccionDebitoRepository transaccionDebitoRepository;
    private DetalleDebitoCuentaRepository detalleDebitoCuentaRepository;
    private DebitoServiceImpl debitoService;

    @BeforeEach
    void preparar() {
        cuentaService = mock(CuentaService.class);
        transaccionDebitoRepository = mock(TransaccionDebitoRepository.class);
        detalleDebitoCuentaRepository = mock(DetalleDebitoCuentaRepository.class);
        debitoService = new DebitoServiceImpl(
                cuentaService,
                transaccionDebitoRepository,
                detalleDebitoCuentaRepository);
        when(transaccionDebitoRepository.findByIdempotenciaKey(any())).thenReturn(Optional.empty());
        when(transaccionDebitoRepository.save(any(TransaccionDebito.class))).thenAnswer(invocacion -> {
            TransaccionDebito tx = invocacion.getArgument(0);
            if (tx.getIdTransaccionDebito() == null) {
                tx.setIdTransaccionDebito(1);
            }
            return tx;
        });
        when(detalleDebitoCuentaRepository.save(any(DetalleDebitoCuenta.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void ejecutaBarridoMulticuentaTotalEscenarioCliente004() {
        ResumenCuenta principal = resumenCuenta(10, CEDULA, CUENTA_PRINCIPAL, "500.00", "ACTIVA");
        ResumenCuenta secundaria = resumenCuenta(15, CEDULA, CUENTA_SECUNDARIA, "500.00", "ACTIVA");
        when(cuentaService.obtenerCuentaPorNumero(CUENTA_PRINCIPAL)).thenReturn(principal);
        when(cuentaService.listarCuentasActivasCliente(CEDULA)).thenReturn(List.of(principal, secundaria));
        when(cuentaService.debitarHastaDisponible(any(SolicitudDebitoCuenta.class))).thenAnswer(invocacion -> {
            SolicitudDebitoCuenta req = invocacion.getArgument(0);
            if (req.idCuenta().equals(10)) {
                return Optional.of(new ResultadoMovimiento(101, 10, CUENTA_PRINCIPAL, UUID.randomUUID(), new BigDecimal("500.00"), BigDecimal.ZERO));
            }
            return Optional.of(new ResultadoMovimiento(102, 15, CUENTA_SECUNDARIA, UUID.randomUUID(), new BigDecimal("411.44"), new BigDecimal("88.56")));
        });

        ResultadoDebito resultado = debitoService.solicitarDebito(new SolicitudDebito(
                "KEY-004", OPERACION, CEDULA, CUENTA_PRINCIPAL, new BigDecimal("911.44"), true, true, FECHA, "ANALISTA01"));

        assertThat(resultado.estado()).isEqualTo("TOTAL");
        assertThat(resultado.montoCobradoTotal()).isEqualByComparingTo("911.44");
        assertThat(resultado.montoPendiente()).isEqualByComparingTo("0.00");
        assertThat(resultado.proximoReintentoEnMinutos()).isZero();
        assertThat(resultado.desgloseCobros()).hasSize(2);
        assertThat(resultado.desgloseCobros().get(0).tipo()).isEqualTo("PRINCIPAL");
        assertThat(resultado.desgloseCobros().get(0).montoCobrado()).isEqualByComparingTo("500.00");
        assertThat(resultado.desgloseCobros().get(1).tipo()).isEqualTo("SECUNDARIA");
        assertThat(resultado.desgloseCobros().get(1).montoCobrado()).isEqualByComparingTo("411.44");
        verify(detalleDebitoCuentaRepository, times(2)).save(any(DetalleDebitoCuenta.class));
    }

    @Test
    void ejecutaDebitoParcialConReintentoEscenarioCliente005() {
        ResumenCuenta principal = resumenCuenta(10, CEDULA, CUENTA_PRINCIPAL, "120.00", "ACTIVA");
        ResumenCuenta secundaria = resumenCuenta(15, CEDULA, CUENTA_SECUNDARIA, "80.00", "ACTIVA");
        when(cuentaService.obtenerCuentaPorNumero(CUENTA_PRINCIPAL)).thenReturn(principal);
        when(cuentaService.listarCuentasActivasCliente(CEDULA)).thenReturn(List.of(principal, secundaria));
        when(cuentaService.debitarHastaDisponible(any(SolicitudDebitoCuenta.class))).thenAnswer(invocacion -> {
            SolicitudDebitoCuenta req = invocacion.getArgument(0);
            if (req.idCuenta().equals(10)) {
                return Optional.of(new ResultadoMovimiento(101, 10, CUENTA_PRINCIPAL, UUID.randomUUID(), new BigDecimal("120.00"), BigDecimal.ZERO));
            }
            return Optional.of(new ResultadoMovimiento(102, 15, CUENTA_SECUNDARIA, UUID.randomUUID(), new BigDecimal("80.00"), BigDecimal.ZERO));
        });

        ResultadoDebito resultado = debitoService.solicitarDebito(new SolicitudDebito(
                "KEY-005", OPERACION, CEDULA, CUENTA_PRINCIPAL, new BigDecimal("911.44"), true, true, FECHA, "ANALISTA01"));

        assertThat(resultado.estado()).isEqualTo("PARCIAL");
        assertThat(resultado.montoCobradoTotal()).isEqualByComparingTo("200.00");
        assertThat(resultado.montoPendiente()).isEqualByComparingTo("711.44");
        assertThat(resultado.proximoReintentoEnMinutos()).isEqualTo(60);
        assertThat(resultado.desgloseCobros()).hasSize(2);
    }

    @Test
    void registraSinFondosCuandoCuentasEstanEnCero() {
        ResumenCuenta principal = resumenCuenta(10, CEDULA, CUENTA_PRINCIPAL, "0.00", "ACTIVA");
        when(cuentaService.obtenerCuentaPorNumero(CUENTA_PRINCIPAL)).thenReturn(principal);
        when(cuentaService.listarCuentasActivasCliente(CEDULA)).thenReturn(List.of(principal));
        when(cuentaService.debitarHastaDisponible(any(SolicitudDebitoCuenta.class))).thenReturn(Optional.empty());

        ResultadoDebito resultado = debitoService.solicitarDebito(new SolicitudDebito(
                "KEY-000", OPERACION, CEDULA, CUENTA_PRINCIPAL, new BigDecimal("911.44"), true, true, FECHA, "ANALISTA01"));

        assertThat(resultado.estado()).isEqualTo("SIN_FONDOS");
        assertThat(resultado.montoCobradoTotal()).isEqualByComparingTo("0.00");
        assertThat(resultado.montoPendiente()).isEqualByComparingTo("911.44");
        assertThat(resultado.proximoReintentoEnMinutos()).isEqualTo(60);
        assertThat(resultado.desgloseCobros()).isEmpty();
        verify(detalleDebitoCuentaRepository, never()).save(any());
    }

    @Test
    void respetaBanderaSinBarridoMulticuenta() {
        ResumenCuenta principal = resumenCuenta(10, CEDULA, CUENTA_PRINCIPAL, "300.00", "ACTIVA");
        when(cuentaService.obtenerCuentaPorNumero(CUENTA_PRINCIPAL)).thenReturn(principal);
        when(cuentaService.debitarHastaDisponible(any(SolicitudDebitoCuenta.class)))
                .thenReturn(Optional.of(new ResultadoMovimiento(101, 10, CUENTA_PRINCIPAL, UUID.randomUUID(), new BigDecimal("300.00"), BigDecimal.ZERO)));

        ResultadoDebito resultado = debitoService.solicitarDebito(new SolicitudDebito(
                "KEY-NO-BARRIDO", OPERACION, CEDULA, CUENTA_PRINCIPAL, new BigDecimal("500.00"), true, false, FECHA, "ANALISTA01"));

        assertThat(resultado.estado()).isEqualTo("PARCIAL");
        assertThat(resultado.montoCobradoTotal()).isEqualByComparingTo("300.00");
        verify(cuentaService, never()).listarCuentasActivasCliente(any());
        verify(cuentaService, times(1)).debitarHastaDisponible(any());
    }

    @Test
    void respetaBanderaSinDebitoParcial() {
        ResumenCuenta principal = resumenCuenta(10, CEDULA, CUENTA_PRINCIPAL, "400.00", "ACTIVA");
        ResumenCuenta secundaria = resumenCuenta(15, CEDULA, CUENTA_SECUNDARIA, "200.00", "ACTIVA");
        when(cuentaService.obtenerCuentaPorNumero(CUENTA_PRINCIPAL)).thenReturn(principal);
        when(cuentaService.listarCuentasActivasCliente(CEDULA)).thenReturn(List.of(principal, secundaria));

        ResultadoDebito resultado = debitoService.solicitarDebito(new SolicitudDebito(
                "KEY-NO-PARCIAL", OPERACION, CEDULA, CUENTA_PRINCIPAL, new BigDecimal("911.44"), false, true, FECHA, "ANALISTA01"));

        assertThat(resultado.estado()).isEqualTo("SIN_FONDOS");
        assertThat(resultado.montoCobradoTotal()).isEqualByComparingTo("0.00");
        assertThat(resultado.proximoReintentoEnMinutos()).isEqualTo(60);
        verify(cuentaService, never()).debitarHastaDisponible(any());
    }

    @Test
    void garantizaIdempotenciaYDetectaConflictoDePayload() {
        UUID uuid = UUID.randomUUID();
        TransaccionDebito existente = new TransaccionDebito(50);
        existente.setUuidTransaccion(uuid);
        existente.setNumeroOperacion(OPERACION);
        existente.setCedulaCliente(CEDULA);
        existente.setNumeroCuentaPrincipal(CUENTA_PRINCIPAL);
        existente.setIdempotenciaKey("KEY-IDEM");
        existente.setMontoSolicitado(new BigDecimal("911.44"));
        existente.setMontoCobrado(new BigDecimal("600.00"));
        existente.setEstado(EstadoTransaccionDebito.PARCIAL);
        existente.setCreadoEn(OffsetDateTime.now());
        existente.setFechaModificacion(OffsetDateTime.now());

        DetalleDebitoCuenta d1 = new DetalleDebitoCuenta(1);
        d1.setIdCuenta(10);
        d1.setTipo(TipoDetalleDebito.PRINCIPAL);
        d1.setMonto(new BigDecimal("400.00"));
        DetalleDebitoCuenta d2 = new DetalleDebitoCuenta(2);
        d2.setIdCuenta(15);
        d2.setTipo(TipoDetalleDebito.SECUNDARIA);
        d2.setMonto(new BigDecimal("200.00"));

        when(transaccionDebitoRepository.findByIdempotenciaKey("KEY-IDEM")).thenReturn(Optional.of(existente));
        when(detalleDebitoCuentaRepository.findByTransaccionIdTransaccionDebitoOrderByIdDetalleDebitoCuentaAsc(50))
                .thenReturn(List.of(d1, d2));
        when(cuentaService.listarCuentasCliente(CEDULA, false)).thenReturn(List.of(
                resumenCuenta(10, CEDULA, CUENTA_PRINCIPAL, "0.00", "ACTIVA"),
                resumenCuenta(15, CEDULA, CUENTA_SECUNDARIA, "0.00", "ACTIVA")));

        ResultadoDebito repetido = debitoService.solicitarDebito(new SolicitudDebito(
                "KEY-IDEM", OPERACION, CEDULA, CUENTA_PRINCIPAL, new BigDecimal("911.44"), true, true, FECHA, "ANALISTA01"));

        assertThat(repetido.uuidTransaccion()).isEqualTo(uuid);
        assertThat(repetido.estado()).isEqualTo("PARCIAL");
        assertThat(repetido.montoCobradoTotal()).isEqualByComparingTo("600.00");
        assertThat(repetido.montoPendiente()).isEqualByComparingTo("311.44");
        verify(cuentaService, never()).debitarHastaDisponible(any());

        assertThatThrownBy(() -> debitoService.solicitarDebito(new SolicitudDebito(
                "KEY-IDEM", OPERACION, CEDULA, CUENTA_PRINCIPAL, new BigDecimal("500.00"), true, true, FECHA, "ANALISTA01")))
                .isInstanceOf(IdempotenciaDebitoConflictoException.class);
    }

    @Test
    void validaPertenenciaDeCuentaConsultaYProyeccionRest() {
        ResumenCuenta cuentaOtroCliente = resumenCuenta(10, "1799999999", CUENTA_PRINCIPAL, "500.00", "ACTIVA");
        when(cuentaService.obtenerCuentaPorNumero(CUENTA_PRINCIPAL)).thenReturn(cuentaOtroCliente);

        assertThatThrownBy(() -> debitoService.solicitarDebito(new SolicitudDebito(
                "KEY-AJENA", OPERACION, CEDULA, CUENTA_PRINCIPAL, new BigDecimal("100.00"), true, true, FECHA, "ANALISTA01")))
                .isInstanceOf(DebitoInvalidoException.class);

        UUID uuidInexistente = UUID.randomUUID();
        when(transaccionDebitoRepository.findByUuidTransaccion(uuidInexistente)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> debitoService.consultarPorUuid(uuidInexistente))
                .isInstanceOf(TransaccionDebitoNoEncontradaException.class);

        ResultadoDebito resultado = new ResultadoDebito(
                UUID.randomUUID(),
                "TOTAL",
                new BigDecimal("911.44"),
                new BigDecimal("911.44"),
                new BigDecimal("0.00"),
                List.of(
                        new DetalleDebitoResultado(CUENTA_PRINCIPAL, new BigDecimal("500.00"), "PRINCIPAL", UUID.randomUUID()),
                        new DetalleDebitoResultado(CUENTA_SECUNDARIA, new BigDecimal("411.44"), "SECUNDARIA", UUID.randomUUID())),
                0,
                OffsetDateTime.now());

        RespuestaDebitoRest rest = RespuestaDebitoRest.desde(resultado);
        assertThat(rest.desgloseCobros().get(0).tipo()).isEqualTo("PRINCIPAL");
        assertThat(rest.desgloseCobros().get(1).tipo()).isEqualTo("BARRIDO_SECUNDARIA");
    }

    private ResumenCuenta resumenCuenta(Integer id, String cedula, String numero, String saldo, String estado) {
        return new ResumenCuenta(
                id,
                1,
                cedula,
                numero,
                "AHORROS",
                new BigDecimal(saldo),
                FECHA.minusYears(1),
                estado);
    }
}
