package com.grupob.banquito.corepasivos.cuenta.internal;

import com.grupob.banquito.corepasivos.cuenta.ClienteNoEncontradoException;
import com.grupob.banquito.corepasivos.cuenta.CuentaNoActivaException;
import com.grupob.banquito.corepasivos.cuenta.CuentaNoEncontradaException;
import com.grupob.banquito.corepasivos.cuenta.OperacionCuentaInvalidaException;
import com.grupob.banquito.corepasivos.cuenta.ResultadoMovimiento;
import com.grupob.banquito.corepasivos.cuenta.ResultadoSaldoPromedio;
import com.grupob.banquito.corepasivos.cuenta.ResumenCuenta;
import com.grupob.banquito.corepasivos.cuenta.SaldoInsuficienteException;
import com.grupob.banquito.corepasivos.cuenta.SolicitudCreditoCuenta;
import com.grupob.banquito.corepasivos.cuenta.SolicitudDebitoCuenta;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CuentaServiceImplTest {

    private static final String CEDULA = "1712345678";
    private static final LocalDate FECHA = LocalDate.of(2026, 10, 31);

    private ClienteRepository clienteRepository;
    private CuentaRepository cuentaRepository;
    private MovimientoRepository movimientoRepository;
    private SaldoDiarioRepository saldoDiarioRepository;
    private CuentaServiceImpl cuentaService;

    @BeforeEach
    void preparar() {
        clienteRepository = mock(ClienteRepository.class);
        cuentaRepository = mock(CuentaRepository.class);
        movimientoRepository = mock(MovimientoRepository.class);
        saldoDiarioRepository = mock(SaldoDiarioRepository.class);
        cuentaService = new CuentaServiceImpl(
                clienteRepository,
                cuentaRepository,
                movimientoRepository,
                saldoDiarioRepository);
        when(cuentaRepository.save(any(Cuenta.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        when(movimientoRepository.save(any(Movimiento.class))).thenAnswer(invocacion -> {
            Movimiento movimiento = invocacion.getArgument(0);
            if (movimiento.getIdMovimiento() == null) {
                movimiento.setIdMovimiento(100);
            }
            return movimiento;
        });
        when(saldoDiarioRepository.save(any(SaldoDiario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void listaCuentasActivasYTodasLasCuentasDelCliente() {
        Cliente cliente = cliente(1, CEDULA);
        Cuenta activa = cuenta(10, cliente, "1002003001", new BigDecimal("500.00"), EstadoCuenta.ACTIVA);
        Cuenta cerrada = cuenta(11, cliente, "1002003002", new BigDecimal("0.00"), EstadoCuenta.CERRADA);
        when(clienteRepository.findByCedulaCliente(CEDULA)).thenReturn(Optional.of(cliente));
        when(cuentaRepository.findByClienteIdClienteAndEstadoCuentaOrderByIdCuentaAsc(1, EstadoCuenta.ACTIVA))
                .thenReturn(List.of(activa));
        when(cuentaRepository.findByClienteIdClienteOrderByIdCuentaAsc(1))
                .thenReturn(List.of(activa, cerrada));

        List<ResumenCuenta> activas = cuentaService.listarCuentasActivasCliente(CEDULA);
        List<ResumenCuenta> todas = cuentaService.listarCuentasCliente(CEDULA, false);

        assertThat(activas).hasSize(1);
        assertThat(activas.getFirst().numeroCuenta()).isEqualTo("1002003001");
        assertThat(todas).hasSize(2);
    }

    @Test
    void cuentaPrincipalEsLaDeAhorrosActivaMasAntigua() {
        Cliente cliente = cliente(1, CEDULA);
        Cuenta corriente = cuenta(10, cliente, "1002003005", new BigDecimal("500.00"), EstadoCuenta.ACTIVA);
        corriente.setTipoCuenta(TipoCuenta.CORRIENTE);
        corriente.setFechaApertura(FECHA.minusYears(5));
        Cuenta ahorrosReciente = cuenta(11, cliente, "1002003002", new BigDecimal("100.00"), EstadoCuenta.ACTIVA);
        ahorrosReciente.setFechaApertura(FECHA.minusMonths(2));
        Cuenta ahorrosAntigua = cuenta(12, cliente, "1002003001", new BigDecimal("500.00"), EstadoCuenta.ACTIVA);
        ahorrosAntigua.setFechaApertura(FECHA.minusYears(2));
        when(clienteRepository.findByCedulaCliente(CEDULA)).thenReturn(Optional.of(cliente));
        when(cuentaRepository.findByClienteIdClienteAndEstadoCuentaOrderByIdCuentaAsc(1, EstadoCuenta.ACTIVA))
                .thenReturn(List.of(corriente, ahorrosReciente, ahorrosAntigua));

        assertThat(cuentaService.obtenerCuentaPrincipal(CEDULA).numeroCuenta()).isEqualTo("1002003001");
    }

    @Test
    void cuentaPrincipalUsaCorrienteSiNoHayAhorrosYFallaSinCuentasActivas() {
        Cliente cliente = cliente(1, CEDULA);
        Cuenta corriente = cuenta(10, cliente, "1002003005", new BigDecimal("500.00"), EstadoCuenta.ACTIVA);
        corriente.setTipoCuenta(TipoCuenta.CORRIENTE);
        when(clienteRepository.findByCedulaCliente(CEDULA)).thenReturn(Optional.of(cliente));
        when(cuentaRepository.findByClienteIdClienteAndEstadoCuentaOrderByIdCuentaAsc(1, EstadoCuenta.ACTIVA))
                .thenReturn(List.of(corriente))
                .thenReturn(List.of());

        assertThat(cuentaService.obtenerCuentaPrincipal(CEDULA).numeroCuenta()).isEqualTo("1002003005");
        assertThatThrownBy(() -> cuentaService.obtenerCuentaPrincipal(CEDULA))
                .isInstanceOf(CuentaNoEncontradaException.class);
    }

    @Test
    void fallaAlListarCuentasSiClienteNoExiste() {
        when(clienteRepository.findByCedulaCliente("1799999999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cuentaService.listarCuentasActivasCliente("1799999999"))
                .isInstanceOf(ClienteNoEncontradoException.class);
    }

    @Test
    void obtieneCuentaPorNumeroYFallaSiNoExiste() {
        Cliente cliente = cliente(1, CEDULA);
        Cuenta cuenta = cuenta(10, cliente, "1002003001", new BigDecimal("500.00"), EstadoCuenta.ACTIVA);
        when(cuentaRepository.findByNumeroCuenta("1002003001")).thenReturn(Optional.of(cuenta));
        when(cuentaRepository.findByNumeroCuenta("9999999999")).thenReturn(Optional.empty());

        ResumenCuenta resumen = cuentaService.obtenerCuentaPorNumero("1002003001");

        assertThat(resumen.saldoCuenta()).isEqualByComparingTo("500.00");
        assertThatThrownBy(() -> cuentaService.obtenerCuentaPorNumero("9999999999"))
                .isInstanceOf(CuentaNoEncontradaException.class);
    }

    @Test
    void debitaCuentaYRegistraMovimientoExacto() {
        Cliente cliente = cliente(1, CEDULA);
        Cuenta cuenta = cuenta(10, cliente, "1002003001", new BigDecimal("500.00"), EstadoCuenta.ACTIVA);
        when(cuentaRepository.findByIdParaActualizacion(10)).thenReturn(Optional.of(cuenta));

        ResultadoMovimiento resultado = cuentaService.debitarCuenta(new SolicitudDebitoCuenta(
                10,
                new BigDecimal("185.44"),
                "COBRO_CUOTA",
                "LOAN-2026-0089",
                "DEBITO_AUTOMATICO",
                "Cuota 1",
                FECHA,
                OffsetDateTime.now(),
                "ANALISTA01"));

        assertThat(resultado.montoAplicado()).isEqualByComparingTo("185.44");
        assertThat(resultado.saldoPosterior()).isEqualByComparingTo("314.56");
        assertThat(cuenta.getSaldoCuenta()).isEqualByComparingTo("314.56");
        assertThat(resultado.uuidTransaccion()).isNotNull();
        verify(movimientoRepository).save(any(Movimiento.class));
    }

    @Test
    void rechazaDebitoPorSaldoInsuficienteOCuentaInactivaOReglasDeConcepto() {
        Cliente cliente = cliente(1, CEDULA);
        Cuenta cuentaSinSaldo = cuenta(10, cliente, "1002003001", new BigDecimal("50.00"), EstadoCuenta.ACTIVA);
        Cuenta cuentaInactiva = cuenta(11, cliente, "1002003002", new BigDecimal("500.00"), EstadoCuenta.INACTIVA);
        when(cuentaRepository.findByIdParaActualizacion(10)).thenReturn(Optional.of(cuentaSinSaldo));
        when(cuentaRepository.findByIdParaActualizacion(11)).thenReturn(Optional.of(cuentaInactiva));

        assertThatThrownBy(() -> cuentaService.debitarCuenta(new SolicitudDebitoCuenta(
                10, new BigDecimal("100.00"), "COBRO_CUOTA", "LOAN-1", "DEBITO_AUTOMATICO", null, FECHA, null, "USR")))
                .isInstanceOf(SaldoInsuficienteException.class);

        assertThatThrownBy(() -> cuentaService.debitarCuenta(new SolicitudDebitoCuenta(
                11, new BigDecimal("100.00"), "COBRO_CUOTA", "LOAN-1", "DEBITO_AUTOMATICO", null, FECHA, null, "USR")))
                .isInstanceOf(CuentaNoActivaException.class);

        assertThatThrownBy(() -> cuentaService.debitarCuenta(new SolicitudDebitoCuenta(
                10, new BigDecimal("10.00"), "DESEMBOLSO", "LOAN-1", "DEBITO_AUTOMATICO", null, FECHA, null, "USR")))
                .isInstanceOf(OperacionCuentaInvalidaException.class);

        assertThatThrownBy(() -> cuentaService.debitarCuenta(new SolicitudDebitoCuenta(
                10, new BigDecimal("10.00"), "COBRO_CUOTA", null, "DEBITO_AUTOMATICO", null, FECHA, null, "USR")))
                .isInstanceOf(OperacionCuentaInvalidaException.class);

        assertThatThrownBy(() -> cuentaService.debitarCuenta(new SolicitudDebitoCuenta(
                10, new BigDecimal("10.00"), "RETIRO", "LOAN-1", "VENTANILLA", null, FECHA, null, "USR")))
                .isInstanceOf(OperacionCuentaInvalidaException.class);

        verify(movimientoRepository, never()).save(any());
    }

    @Test
    void debitaHastaDisponibleTotalParcialYVacio() {
        Cliente cliente = cliente(1, CEDULA);
        Cuenta cuentaTotal = cuenta(10, cliente, "1002003001", new BigDecimal("600.00"), EstadoCuenta.ACTIVA);
        Cuenta cuentaParcial = cuenta(11, cliente, "1002003002", new BigDecimal("300.00"), EstadoCuenta.ACTIVA);
        Cuenta cuentaCero = cuenta(12, cliente, "1002003003", new BigDecimal("0.00"), EstadoCuenta.ACTIVA);
        when(cuentaRepository.findByIdParaActualizacion(10)).thenReturn(Optional.of(cuentaTotal));
        when(cuentaRepository.findByIdParaActualizacion(11)).thenReturn(Optional.of(cuentaParcial));
        when(cuentaRepository.findByIdParaActualizacion(12)).thenReturn(Optional.of(cuentaCero));

        Optional<ResultadoMovimiento> cobroTotal = cuentaService.debitarHastaDisponible(new SolicitudDebitoCuenta(
                10, new BigDecimal("411.44"), "COBRO_CUOTA", "LOAN-1", "DEBITO_AUTOMATICO", null, FECHA, null, "USR"));
        Optional<ResultadoMovimiento> cobroParcial = cuentaService.debitarHastaDisponible(new SolicitudDebitoCuenta(
                11, new BigDecimal("500.00"), "COBRO_CUOTA", "LOAN-1", "DEBITO_AUTOMATICO", null, FECHA, null, "USR"));
        Optional<ResultadoMovimiento> sinFondos = cuentaService.debitarHastaDisponible(new SolicitudDebitoCuenta(
                12, new BigDecimal("500.00"), "COBRO_CUOTA", "LOAN-1", "DEBITO_AUTOMATICO", null, FECHA, null, "USR"));

        assertThat(cobroTotal).isPresent();
        assertThat(cobroTotal.get().montoAplicado()).isEqualByComparingTo("411.44");
        assertThat(cobroTotal.get().saldoPosterior()).isEqualByComparingTo("188.56");

        assertThat(cobroParcial).isPresent();
        assertThat(cobroParcial.get().montoAplicado()).isEqualByComparingTo("300.00");
        assertThat(cobroParcial.get().saldoPosterior()).isEqualByComparingTo("0.00");

        assertThat(sinFondos).isEmpty();
    }

    @Test
    void acreditaDesembolsoYValidaTitularEstadoYConcepto() {
        Cliente cliente = cliente(1, CEDULA);
        Cuenta cuentaActiva = cuenta(10, cliente, "1002003001", new BigDecimal("100.00"), EstadoCuenta.ACTIVA);
        Cuenta cuentaCerrada = cuenta(11, cliente, "1002003002", new BigDecimal("100.00"), EstadoCuenta.CERRADA);
        when(cuentaRepository.findByNumeroCuentaParaActualizacion("1002003001")).thenReturn(Optional.of(cuentaActiva));
        when(cuentaRepository.findByNumeroCuentaParaActualizacion("1002003002")).thenReturn(Optional.of(cuentaCerrada));

        ResultadoMovimiento resultado = cuentaService.acreditarCuenta(new SolicitudCreditoCuenta(
                "1002003001",
                CEDULA,
                new BigDecimal("9950.00"),
                "DESEMBOLSO",
                "LOAN-2026-0001",
                "TRANSFERENCIA",
                "Desembolso neto",
                FECHA,
                OffsetDateTime.now(),
                "ANALISTA01"));

        assertThat(resultado.montoAplicado()).isEqualByComparingTo("9950.00");
        assertThat(resultado.saldoPosterior()).isEqualByComparingTo("10050.00");

        assertThatThrownBy(() -> cuentaService.acreditarCuenta(new SolicitudCreditoCuenta(
                "1002003001", "1799999999", new BigDecimal("100.00"), "DESEMBOLSO", "LOAN-1", "TRANSFERENCIA", null, FECHA, null, "USR")))
                .isInstanceOf(OperacionCuentaInvalidaException.class);

        assertThatThrownBy(() -> cuentaService.acreditarCuenta(new SolicitudCreditoCuenta(
                "1002003002", CEDULA, new BigDecimal("100.00"), "DESEMBOLSO", "LOAN-1", "TRANSFERENCIA", null, FECHA, null, "USR")))
                .isInstanceOf(CuentaNoActivaException.class);

        assertThatThrownBy(() -> cuentaService.acreditarCuenta(new SolicitudCreditoCuenta(
                "1002003001", CEDULA, new BigDecimal("100.00"), "DEPOSITO", "LOAN-1", "VENTANILLA", null, FECHA, null, "USR")))
                .isInstanceOf(OperacionCuentaInvalidaException.class);
    }

    @Test
    void calculaSaldoPromedio90DiasConSaldosDiariosYRespaldoDeSaldoActual() {
        Cliente cliente = cliente(1, CEDULA);
        Cuenta cuentaConHistorial = cuenta(10, cliente, "1002003001", new BigDecimal("400.00"), EstadoCuenta.ACTIVA);
        Cuenta cuentaSinHistorial = cuenta(11, cliente, "1002003002", new BigDecimal("250.00"), EstadoCuenta.ACTIVA);
        when(clienteRepository.findByCedulaCliente(CEDULA)).thenReturn(Optional.of(cliente));
        when(cuentaRepository.findByClienteIdClienteAndEstadoCuentaOrderByIdCuentaAsc(1, EstadoCuenta.ACTIVA))
                .thenReturn(List.of(cuentaConHistorial, cuentaSinHistorial));
        when(saldoDiarioRepository.findByCuentaIdCuentaAndFechaBetweenOrderByFechaAsc(10, FECHA.minusDays(89), FECHA))
                .thenReturn(List.of(
                        saldoDiario(cuentaConHistorial, FECHA.minusDays(2), new BigDecimal("1000.00")),
                        saldoDiario(cuentaConHistorial, FECHA.minusDays(1), new BigDecimal("1100.00")),
                        saldoDiario(cuentaConHistorial, FECHA, new BigDecimal("1200.01"))));
        when(saldoDiarioRepository.findByCuentaIdCuentaAndFechaBetweenOrderByFechaAsc(11, FECHA.minusDays(89), FECHA))
                .thenReturn(List.of());

        ResultadoSaldoPromedio resultado = cuentaService.calcularSaldoPromedio90Dias(CEDULA, FECHA);

        assertThat(resultado.ventanaDias()).isEqualTo(90);
        assertThat(resultado.cuentasEvaluadas()).isEqualTo(2);
        assertThat(resultado.promedioMensual()).isEqualByComparingTo("1350.00");

        when(cuentaRepository.findByClienteIdClienteAndEstadoCuentaOrderByIdCuentaAsc(1, EstadoCuenta.ACTIVA))
                .thenReturn(List.of());
        ResultadoSaldoPromedio sinCuentas = cuentaService.calcularSaldoPromedio90Dias(CEDULA, FECHA);
        assertThat(sinCuentas.cuentasEvaluadas()).isZero();
        assertThat(sinCuentas.promedioMensual()).isEqualByComparingTo("0.00");
    }

    @Test
    void listaMovimientosPropiosYBloqueaAccesoACuentaAjena() {
        Cliente titular = cliente(1, CEDULA);
        Cuenta cuenta = cuenta(10, titular, "1002003001", new BigDecimal("500.00"), EstadoCuenta.ACTIVA);
        Movimiento movimiento = new Movimiento(1);
        movimiento.setCuenta(cuenta);
        movimiento.setTipoMovimiento(TipoMovimiento.CREDITO);
        movimiento.setConceptoMovimiento(ConceptoMovimiento.DEPOSITO);
        movimiento.setMontoMovimiento(new BigDecimal("500.00"));
        movimiento.setSaldoPosterior(new BigDecimal("500.00"));
        movimiento.setFechaMovimiento(FECHA);
        movimiento.setFechaHoraMovimiento(OffsetDateTime.now());
        movimiento.setUuidTransaccion(UUID.randomUUID());
        movimiento.setCanal(CanalMovimiento.VENTANILLA);
        Pageable paginacion = PageRequest.of(0, 10);

        when(cuentaRepository.findByNumeroCuenta("1002003001")).thenReturn(Optional.of(cuenta));
        when(movimientoRepository.findByCuentaIdCuentaOrderByFechaHoraMovimientoDescIdMovimientoDesc(10, paginacion))
                .thenReturn(new PageImpl<>(List.of(movimiento)));

        Page<RespuestaMovimiento> propios = cuentaService.listarMovimientosCuentaPropia("1002003001", CEDULA, paginacion);
        assertThat(propios.getTotalElements()).isEqualTo(1);

        assertThatThrownBy(() -> cuentaService.listarMovimientosCuentaPropia("1002003001", "1799999999", paginacion))
                .isInstanceOf(CuentaAjenaException.class);
    }

    @Test
    void registraMovimientosManualesYRechazaConceptosDePrestamo() {
        Cliente cliente = cliente(1, CEDULA);
        Cuenta cuenta = cuenta(10, cliente, "1002003001", new BigDecimal("300.00"), EstadoCuenta.ACTIVA);
        when(cuentaRepository.findByNumeroCuentaParaActualizacion("1002003001")).thenReturn(Optional.of(cuenta));

        RespuestaMovimiento deposito = cuentaService.registrarMovimientoManual(
                "1002003001",
                new PeticionRegistrarMovimientoManual(ConceptoMovimiento.DEPOSITO, new BigDecimal("200.00"), null, "Ventanilla", FECHA),
                "ANALISTA01");
        RespuestaMovimiento retiro = cuentaService.registrarMovimientoManual(
                "1002003001",
                new PeticionRegistrarMovimientoManual(ConceptoMovimiento.RETIRO, new BigDecimal("50.00"), CanalMovimiento.BANCA_WEB, "Retiro", FECHA),
                "ANALISTA01");

        assertThat(deposito.saldoPosterior()).isEqualByComparingTo("500.00");
        assertThat(deposito.canal()).isEqualTo("VENTANILLA");
        assertThat(retiro.saldoPosterior()).isEqualByComparingTo("450.00");
        assertThat(retiro.canal()).isEqualTo("BANCA_WEB");

        assertThatThrownBy(() -> cuentaService.registrarMovimientoManual(
                "1002003001",
                new PeticionRegistrarMovimientoManual(ConceptoMovimiento.DESEMBOLSO, new BigDecimal("100.00"), null, null, FECHA),
                "ANALISTA01"))
                .isInstanceOf(OperacionCuentaInvalidaException.class);
    }

    @Test
    void ejecutaCierreSaldosDiariosCreandoYActualizandoIdempotentemente() {
        Cliente cliente = cliente(1, CEDULA);
        Cuenta nueva = cuenta(10, cliente, "1002003001", new BigDecimal("500.00"), EstadoCuenta.ACTIVA);
        Cuenta existente = cuenta(11, cliente, "1002003002", new BigDecimal("820.50"), EstadoCuenta.ACTIVA);
        SaldoDiario saldoPrevio = saldoDiario(existente, FECHA, new BigDecimal("700.00"));
        when(cuentaRepository.findByEstadoCuentaOrderByIdCuentaAsc(EstadoCuenta.ACTIVA))
                .thenReturn(List.of(nueva, existente));
        when(saldoDiarioRepository.findByCuentaIdCuentaAndFecha(10, FECHA)).thenReturn(Optional.empty());
        when(saldoDiarioRepository.findByCuentaIdCuentaAndFecha(11, FECHA)).thenReturn(Optional.of(saldoPrevio));

        RespuestaCierreSaldosDiarios cierre = cuentaService.ejecutarCierreSaldosDiarios(FECHA, "ANALISTA01");

        assertThat(cierre.cuentasProcesadas()).isEqualTo(2);
        assertThat(cierre.registrosCreados()).isEqualTo(1);
        assertThat(cierre.registrosActualizados()).isEqualTo(1);
        assertThat(saldoPrevio.getSaldoCierre()).isEqualByComparingTo("820.50");
        assertThat(saldoPrevio.getUsuarioModificacion()).isEqualTo("ANALISTA01");
    }

    private Cliente cliente(Integer id, String cedula) {
        Cliente cliente = new Cliente(id);
        cliente.setCedulaCliente(cedula);
        cliente.setNombresCliente("Juan");
        cliente.setApellidosCliente("Pérez");
        cliente.setEstadoCliente(EstadoCliente.ACTIVO);
        return cliente;
    }

    private Cuenta cuenta(Integer id, Cliente cliente, String numero, BigDecimal saldo, EstadoCuenta estado) {
        Cuenta cuenta = new Cuenta(id);
        cuenta.setCliente(cliente);
        cuenta.setNumeroCuenta(numero);
        cuenta.setTipoCuenta(TipoCuenta.AHORROS);
        cuenta.setSaldoCuenta(saldo);
        cuenta.setFechaApertura(FECHA.minusYears(1));
        cuenta.setEstadoCuenta(estado);
        cuenta.setSaldoInicialControl(saldo);
        return cuenta;
    }

    private SaldoDiario saldoDiario(Cuenta cuenta, LocalDate fecha, BigDecimal saldoCierre) {
        SaldoDiario saldoDiario = new SaldoDiario();
        saldoDiario.setCuenta(cuenta);
        saldoDiario.setFecha(fecha);
        saldoDiario.setSaldoCierre(saldoCierre);
        return saldoDiario;
    }
}
