package com.grupob.banquito.corepasivos.cuenta.internal;

import com.grupob.banquito.corepasivos.cuenta.ClienteNoEncontradoException;
import com.grupob.banquito.corepasivos.cuenta.CuentaNoActivaException;
import com.grupob.banquito.corepasivos.cuenta.CuentaNoEncontradaException;
import com.grupob.banquito.corepasivos.cuenta.CuentaService;
import com.grupob.banquito.corepasivos.cuenta.OperacionCuentaInvalidaException;
import com.grupob.banquito.corepasivos.cuenta.ResultadoMovimiento;
import com.grupob.banquito.corepasivos.cuenta.ResultadoSaldoPromedio;
import com.grupob.banquito.corepasivos.cuenta.ResumenCuenta;
import com.grupob.banquito.corepasivos.cuenta.SaldoInsuficienteException;
import com.grupob.banquito.corepasivos.cuenta.SolicitudCreditoCuenta;
import com.grupob.banquito.corepasivos.cuenta.SolicitudDebitoCuenta;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CuentaServiceImpl implements CuentaService, GestionCuentaService {

    private static final int VENTANA_SALDO_PROMEDIO_DIAS = 90;
    private static final BigDecimal CERO_MONETARIO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final ClienteRepository clienteRepository;
    private final CuentaRepository cuentaRepository;
    private final MovimientoRepository movimientoRepository;
    private final SaldoDiarioRepository saldoDiarioRepository;

    public CuentaServiceImpl(ClienteRepository clienteRepository,
                             CuentaRepository cuentaRepository,
                             MovimientoRepository movimientoRepository,
                             SaldoDiarioRepository saldoDiarioRepository) {
        this.clienteRepository = clienteRepository;
        this.cuentaRepository = cuentaRepository;
        this.movimientoRepository = movimientoRepository;
        this.saldoDiarioRepository = saldoDiarioRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public ResumenCuenta obtenerCuentaPrincipal(String cedulaCliente) {
        return buscarCuentasDeCliente(cedulaCliente, true).stream()
                .min(Comparator.comparing((Cuenta cuenta) -> cuenta.getTipoCuenta() != TipoCuenta.AHORROS)
                        .thenComparing(Cuenta::getFechaApertura, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Cuenta::getIdCuenta))
                .map(this::aResumenCuenta)
                .orElseThrow(() -> new CuentaNoEncontradaException("El cliente " + cedulaCliente.trim()
                        + " no tiene una cuenta activa."));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResumenCuenta> listarCuentasActivasCliente(String cedulaCliente) {
        return listarCuentasCliente(cedulaCliente, true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResumenCuenta> listarCuentasCliente(String cedulaCliente, boolean soloActivas) {
        return buscarCuentasDeCliente(cedulaCliente, soloActivas).stream()
                .map(this::aResumenCuenta)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ResumenCuenta obtenerCuentaPorNumero(String numeroCuenta) {
        Cuenta cuenta = buscarCuentaPorNumero(numeroCuenta);
        return aResumenCuenta(cuenta);
    }

    @Override
    @Transactional(readOnly = true)
    public ResultadoSaldoPromedio calcularSaldoPromedio90Dias(String cedulaCliente, LocalDate fechaCorte) {
        if (fechaCorte == null) {
            throw new OperacionCuentaInvalidaException("La fecha de corte es obligatoria.");
        }
        Cliente cliente = buscarCliente(cedulaCliente);
        List<Cuenta> cuentasActivas = cuentaRepository.findByClienteIdClienteAndEstadoCuentaOrderByIdCuentaAsc(
                cliente.getIdCliente(), EstadoCuenta.ACTIVA);
        if (cuentasActivas.isEmpty()) {
            return new ResultadoSaldoPromedio(
                    cliente.getCedulaCliente(),
                    VENTANA_SALDO_PROMEDIO_DIAS,
                    fechaCorte,
                    CERO_MONETARIO,
                    0);
        }
        LocalDate fechaInicio = fechaCorte.minusDays(VENTANA_SALDO_PROMEDIO_DIAS - 1L);
        BigDecimal sumaPromedios = BigDecimal.ZERO;
        for (Cuenta cuenta : cuentasActivas) {
            sumaPromedios = sumaPromedios.add(calcularPromedioCuenta(cuenta, fechaInicio, fechaCorte));
        }
        BigDecimal promedioConsolidado = sumaPromedios.setScale(2, RoundingMode.HALF_UP);
        return new ResultadoSaldoPromedio(
                cliente.getCedulaCliente(),
                VENTANA_SALDO_PROMEDIO_DIAS,
                fechaCorte,
                promedioConsolidado,
                cuentasActivas.size());
    }

    @Override
    @Transactional
    public ResultadoMovimiento debitarCuenta(SolicitudDebitoCuenta solicitud) {
        DatosMovimientoDebito datos = validarSolicitudDebito(solicitud);
        Cuenta cuenta = buscarCuentaParaActualizacion(solicitud.idCuenta());
        validarCuentaActiva(cuenta);
        if (cuenta.getSaldoCuenta().compareTo(datos.monto()) < 0) {
            throw new SaldoInsuficienteException("La cuenta " + cuenta.getNumeroCuenta() + " no tiene saldo suficiente.");
        }
        return aplicarMovimiento(cuenta, TipoMovimiento.DEBITO, datos.concepto(), datos.monto(),
                datos.numeroOperacion(), datos.canal(), datos.referencia(),
                datos.fechaMovimiento(), datos.fechaHoraMovimiento(), datos.usuario());
    }

    @Override
    @Transactional
    public Optional<ResultadoMovimiento> debitarHastaDisponible(SolicitudDebitoCuenta solicitud) {
        DatosMovimientoDebito datos = validarSolicitudDebito(solicitud);
        Cuenta cuenta = buscarCuentaParaActualizacion(solicitud.idCuenta());
        validarCuentaActiva(cuenta);
        if (cuenta.getSaldoCuenta().compareTo(BigDecimal.ZERO) <= 0) {
            return Optional.empty();
        }
        BigDecimal montoAplicar = cuenta.getSaldoCuenta().min(datos.monto()).setScale(2, RoundingMode.HALF_UP);
        return Optional.of(aplicarMovimiento(cuenta, TipoMovimiento.DEBITO, datos.concepto(), montoAplicar,
                datos.numeroOperacion(), datos.canal(), datos.referencia(),
                datos.fechaMovimiento(), datos.fechaHoraMovimiento(), datos.usuario()));
    }

    @Override
    @Transactional
    public ResultadoMovimiento acreditarCuenta(SolicitudCreditoCuenta solicitud) {
        if (solicitud == null) {
            throw new OperacionCuentaInvalidaException("La solicitud de acreditación es obligatoria.");
        }
        BigDecimal monto = validarYNormalizarMonto(solicitud.monto());
        ConceptoMovimiento concepto = leerConcepto(solicitud.conceptoMovimiento(), true);
        String numeroOperacion = validarNumeroOperacion(concepto, solicitud.numeroOperacion());
        CanalMovimiento canal = leerCanal(solicitud.canal());
        Cuenta cuenta = buscarCuentaPorNumeroParaActualizacion(solicitud.numeroCuenta());
        validarCuentaActiva(cuenta);
        if (solicitud.cedulaCliente() != null && !solicitud.cedulaCliente().isBlank()
                && !cuenta.getCliente().getCedulaCliente().equals(solicitud.cedulaCliente().trim())) {
            throw new OperacionCuentaInvalidaException("La cuenta no pertenece a la cédula indicada.");
        }
        return aplicarMovimiento(
                cuenta,
                TipoMovimiento.CREDITO,
                concepto,
                monto,
                numeroOperacion,
                canal,
                normalizarTexto(solicitud.referencia()),
                solicitud.fechaMovimiento() != null ? solicitud.fechaMovimiento() : LocalDate.now(),
                solicitud.fechaHoraMovimiento() != null ? solicitud.fechaHoraMovimiento() : OffsetDateTime.now(),
                normalizarUsuario(solicitud.usuario()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<RespuestaCuenta> consultarCuentasCliente(String cedulaCliente, boolean soloActivas) {
        return buscarCuentasDeCliente(cedulaCliente, soloActivas).stream()
                .map(RespuestaCuenta::desde)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RespuestaMovimiento> listarMovimientosCuentaPropia(String numeroCuenta, String cedulaCliente, Pageable paginacion) {
        Cuenta cuenta = buscarCuentaPorNumero(numeroCuenta);
        if (!cuenta.getCliente().getCedulaCliente().equals(cedulaCliente)) {
            throw new CuentaAjenaException("No tiene permiso para consultar los movimientos de esta cuenta.");
        }
        return movimientoRepository.findByCuentaIdCuentaOrderByFechaHoraMovimientoDescIdMovimientoDesc(
                cuenta.getIdCuenta(), paginacion).map(RespuestaMovimiento::desde);
    }

    @Override
    @Transactional(readOnly = true)
    public RespuestaSaldoPromedio consultarSaldoPromedio90Dias(String cedulaCliente, LocalDate fechaCorte) {
        return RespuestaSaldoPromedio.desde(calcularSaldoPromedio90Dias(cedulaCliente, fechaCorte));
    }

    @Override
    @Transactional
    public RespuestaMovimiento registrarMovimientoManual(String numeroCuenta,
                                                         PeticionRegistrarMovimientoManual peticion,
                                                         String usuario) {
        boolean pagoCuota = peticion.concepto() == ConceptoMovimiento.COBRO_CUOTA;
        if (peticion.concepto() != ConceptoMovimiento.DEPOSITO && peticion.concepto() != ConceptoMovimiento.RETIRO && !pagoCuota) {
            throw new OperacionCuentaInvalidaException("Solo se permiten movimientos manuales de DEPOSITO, RETIRO o COBRO_CUOTA.");
        }
        String numeroOperacion = normalizarTexto(peticion.numeroOperacion());
        if (pagoCuota && (numeroOperacion == null || peticion.canal() == CanalMovimiento.DEBITO_AUTOMATICO)) {
            throw new OperacionCuentaInvalidaException(
                    "El pago de cuota necesita el número de operación y un canal de ventanilla, banca web o transferencia.");
        }
        BigDecimal monto = validarYNormalizarMonto(peticion.monto());
        Cuenta cuenta = buscarCuentaPorNumeroParaActualizacion(numeroCuenta);
        validarCuentaActiva(cuenta);
        TipoMovimiento tipoMovimiento = peticion.concepto().esCredito() ? TipoMovimiento.CREDITO : TipoMovimiento.DEBITO;
        if (tipoMovimiento == TipoMovimiento.DEBITO && cuenta.getSaldoCuenta().compareTo(monto) < 0) {
            throw new SaldoInsuficienteException("La cuenta " + cuenta.getNumeroCuenta() + " no tiene saldo suficiente.");
        }
        OffsetDateTime ahora = OffsetDateTime.now();
        LocalDate fechaMovimiento = peticion.fechaMovimiento() != null ? peticion.fechaMovimiento() : LocalDate.now();
        CanalMovimiento canal = peticion.canal() != null ? peticion.canal() : CanalMovimiento.VENTANILLA;
        Movimiento movimiento = ejecutarMovimientoEnCuenta(
                cuenta,
                tipoMovimiento,
                peticion.concepto(),
                monto,
                pagoCuota ? numeroOperacion : null,
                canal,
                normalizarTexto(peticion.referencia()),
                fechaMovimiento,
                ahora,
                normalizarUsuario(usuario));
        return RespuestaMovimiento.desde(movimiento);
    }

    @Override
    @Transactional
    public RespuestaCierreSaldosDiarios ejecutarCierreSaldosDiarios(LocalDate fecha, String usuario) {
        if (fecha == null) {
            throw new OperacionCuentaInvalidaException("La fecha de cierre es obligatoria.");
        }
        List<Cuenta> cuentasActivas = cuentaRepository.findByEstadoCuentaOrderByIdCuentaAsc(EstadoCuenta.ACTIVA);
        OffsetDateTime ahora = OffsetDateTime.now();
        String usuarioNormalizado = normalizarUsuario(usuario);
        int creados = 0;
        int actualizados = 0;
        for (Cuenta cuenta : cuentasActivas) {
            Optional<SaldoDiario> existente = saldoDiarioRepository.findByCuentaIdCuentaAndFecha(cuenta.getIdCuenta(), fecha);
            if (existente.isPresent()) {
                SaldoDiario saldoDiario = existente.get();
                saldoDiario.setSaldoCierre(cuenta.getSaldoCuenta().setScale(2, RoundingMode.HALF_UP));
                saldoDiario.setUsuarioModificacion(usuarioNormalizado);
                saldoDiario.setFechaModificacion(ahora);
                saldoDiarioRepository.save(saldoDiario);
                actualizados++;
            } else {
                SaldoDiario saldoDiario = new SaldoDiario();
                saldoDiario.setCuenta(cuenta);
                saldoDiario.setFecha(fecha);
                saldoDiario.setSaldoCierre(cuenta.getSaldoCuenta().setScale(2, RoundingMode.HALF_UP));
                saldoDiario.setUsuarioCreacion(usuarioNormalizado);
                saldoDiario.setFechaCreacion(ahora);
                saldoDiarioRepository.save(saldoDiario);
                creados++;
            }
        }
        return new RespuestaCierreSaldosDiarios(fecha, cuentasActivas.size(), creados, actualizados);
    }

    private List<Cuenta> buscarCuentasDeCliente(String cedulaCliente, boolean soloActivas) {
        Cliente cliente = buscarCliente(cedulaCliente);
        if (soloActivas) {
            return cuentaRepository.findByClienteIdClienteAndEstadoCuentaOrderByIdCuentaAsc(
                    cliente.getIdCliente(), EstadoCuenta.ACTIVA);
        }
        return cuentaRepository.findByClienteIdClienteOrderByIdCuentaAsc(cliente.getIdCliente());
    }

    private Cliente buscarCliente(String cedulaCliente) {
        if (cedulaCliente == null || cedulaCliente.isBlank()) {
            throw new OperacionCuentaInvalidaException("La cédula del cliente es obligatoria.");
        }
        return clienteRepository.findByCedulaCliente(cedulaCliente.trim())
                .orElseThrow(() -> new ClienteNoEncontradoException("No existe un cliente con cédula " + cedulaCliente.trim() + "."));
    }

    private Cuenta buscarCuentaPorNumero(String numeroCuenta) {
        if (numeroCuenta == null || numeroCuenta.isBlank()) {
            throw new OperacionCuentaInvalidaException("El número de cuenta es obligatorio.");
        }
        return cuentaRepository.findByNumeroCuenta(numeroCuenta.trim())
                .orElseThrow(() -> new CuentaNoEncontradaException("No existe la cuenta " + numeroCuenta.trim() + "."));
    }

    private Cuenta buscarCuentaParaActualizacion(Integer idCuenta) {
        if (idCuenta == null) {
            throw new OperacionCuentaInvalidaException("El identificador de la cuenta es obligatorio.");
        }
        return cuentaRepository.findByIdParaActualizacion(idCuenta)
                .orElseThrow(() -> new CuentaNoEncontradaException("No existe la cuenta con id " + idCuenta + "."));
    }

    private Cuenta buscarCuentaPorNumeroParaActualizacion(String numeroCuenta) {
        if (numeroCuenta == null || numeroCuenta.isBlank()) {
            throw new OperacionCuentaInvalidaException("El número de cuenta es obligatorio.");
        }
        return cuentaRepository.findByNumeroCuentaParaActualizacion(numeroCuenta.trim())
                .orElseThrow(() -> new CuentaNoEncontradaException("No existe la cuenta " + numeroCuenta.trim() + "."));
    }

    private void validarCuentaActiva(Cuenta cuenta) {
        if (!cuenta.estaActiva()) {
            throw new CuentaNoActivaException("La cuenta " + cuenta.getNumeroCuenta() + " no está activa.");
        }
    }

    private BigDecimal calcularPromedioCuenta(Cuenta cuenta, LocalDate fechaInicio, LocalDate fechaCorte) {
        List<SaldoDiario> saldos = saldoDiarioRepository.findByCuentaIdCuentaAndFechaBetweenOrderByFechaAsc(
                cuenta.getIdCuenta(), fechaInicio, fechaCorte);
        if (saldos.isEmpty()) {
            return cuenta.getSaldoCuenta();
        }
        BigDecimal suma = saldos.stream()
                .map(SaldoDiario::getSaldoCierre)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return suma.divide(BigDecimal.valueOf(saldos.size()), 6, RoundingMode.HALF_UP);
    }

    private DatosMovimientoDebito validarSolicitudDebito(SolicitudDebitoCuenta solicitud) {
        if (solicitud == null) {
            throw new OperacionCuentaInvalidaException("La solicitud de débito es obligatoria.");
        }
        BigDecimal monto = validarYNormalizarMonto(solicitud.monto());
        ConceptoMovimiento concepto = leerConcepto(solicitud.conceptoMovimiento(), false);
        String numeroOperacion = validarNumeroOperacion(concepto, solicitud.numeroOperacion());
        CanalMovimiento canal = leerCanal(solicitud.canal());
        LocalDate fechaMovimiento = solicitud.fechaMovimiento() != null ? solicitud.fechaMovimiento() : LocalDate.now();
        OffsetDateTime fechaHoraMovimiento = solicitud.fechaHoraMovimiento() != null
                ? solicitud.fechaHoraMovimiento()
                : OffsetDateTime.now();
        return new DatosMovimientoDebito(
                monto,
                concepto,
                numeroOperacion,
                canal,
                normalizarTexto(solicitud.referencia()),
                fechaMovimiento,
                fechaHoraMovimiento,
                normalizarUsuario(solicitud.usuario()));
    }

    private ResultadoMovimiento aplicarMovimiento(Cuenta cuenta,
                                                  TipoMovimiento tipoMovimiento,
                                                  ConceptoMovimiento concepto,
                                                  BigDecimal monto,
                                                  String numeroOperacion,
                                                  CanalMovimiento canal,
                                                  String referencia,
                                                  LocalDate fechaMovimiento,
                                                  OffsetDateTime fechaHoraMovimiento,
                                                  String usuario) {
        Movimiento movimiento = ejecutarMovimientoEnCuenta(
                cuenta,
                tipoMovimiento,
                concepto,
                monto,
                numeroOperacion,
                canal,
                referencia,
                fechaMovimiento,
                fechaHoraMovimiento,
                usuario);
        return new ResultadoMovimiento(
                movimiento.getIdMovimiento(),
                cuenta.getIdCuenta(),
                cuenta.getNumeroCuenta(),
                movimiento.getUuidTransaccion(),
                movimiento.getMontoMovimiento(),
                movimiento.getSaldoPosterior());
    }

    private Movimiento ejecutarMovimientoEnCuenta(Cuenta cuenta,
                                                  TipoMovimiento tipoMovimiento,
                                                  ConceptoMovimiento concepto,
                                                  BigDecimal monto,
                                                  String numeroOperacion,
                                                  CanalMovimiento canal,
                                                  String referencia,
                                                  LocalDate fechaMovimiento,
                                                  OffsetDateTime fechaHoraMovimiento,
                                                  String usuario) {
        BigDecimal saldoActual = cuenta.getSaldoCuenta().setScale(2, RoundingMode.HALF_UP);
        BigDecimal saldoPosterior = tipoMovimiento == TipoMovimiento.CREDITO
                ? saldoActual.add(monto).setScale(2, RoundingMode.HALF_UP)
                : saldoActual.subtract(monto).setScale(2, RoundingMode.HALF_UP);
        OffsetDateTime ahora = OffsetDateTime.now();
        cuenta.setSaldoCuenta(saldoPosterior);
        cuenta.setUsuarioModificacion(usuario);
        cuenta.setFechaModificacion(ahora);
        cuentaRepository.save(cuenta);

        Movimiento movimiento = new Movimiento();
        movimiento.setCuenta(cuenta);
        movimiento.setTipoMovimiento(tipoMovimiento);
        movimiento.setConceptoMovimiento(concepto);
        movimiento.setMontoMovimiento(monto);
        movimiento.setSaldoPosterior(saldoPosterior);
        movimiento.setFechaMovimiento(fechaMovimiento);
        movimiento.setFechaHoraMovimiento(fechaHoraMovimiento);
        movimiento.setUuidTransaccion(UUID.randomUUID());
        movimiento.setNumeroOperacion(numeroOperacion);
        movimiento.setCanal(canal);
        movimiento.setReferencia(referencia);
        movimiento.setUsuarioCreacion(usuario);
        movimiento.setFechaCreacion(ahora);
        return movimientoRepository.save(movimiento);
    }

    private BigDecimal validarYNormalizarMonto(BigDecimal monto) {
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new OperacionCuentaInvalidaException("El monto debe ser mayor que cero.");
        }
        BigDecimal normalizado = monto.setScale(2, RoundingMode.HALF_UP);
        if (normalizado.compareTo(BigDecimal.ZERO) <= 0) {
            throw new OperacionCuentaInvalidaException("El monto debe ser mayor que cero.");
        }
        return normalizado;
    }

    private ConceptoMovimiento leerConcepto(String codigoConcepto, boolean esperaCredito) {
        if (codigoConcepto == null || codigoConcepto.isBlank()) {
            throw new OperacionCuentaInvalidaException("El concepto del movimiento es obligatorio.");
        }
        try {
            ConceptoMovimiento concepto = ConceptoMovimiento.valueOf(codigoConcepto.trim().toUpperCase());
            if (concepto.esCredito() != esperaCredito) {
                throw new OperacionCuentaInvalidaException("El concepto " + concepto.name() + " no corresponde al tipo de movimiento.");
            }
            return concepto;
        } catch (IllegalArgumentException excepcion) {
            throw new OperacionCuentaInvalidaException("Concepto de movimiento no válido: " + codigoConcepto + ".");
        }
    }

    private String validarNumeroOperacion(ConceptoMovimiento concepto, String numeroOperacion) {
        String normalizado = normalizarTexto(numeroOperacion);
        if (concepto.requiereNumeroOperacion() && normalizado == null) {
            throw new OperacionCuentaInvalidaException("El concepto " + concepto.name() + " requiere número de operación.");
        }
        if (!concepto.requiereNumeroOperacion() && normalizado != null) {
            throw new OperacionCuentaInvalidaException("El concepto " + concepto.name() + " no admite número de operación.");
        }
        return normalizado;
    }

    private CanalMovimiento leerCanal(String codigoCanal) {
        if (codigoCanal == null || codigoCanal.isBlank()) {
            return null;
        }
        try {
            return CanalMovimiento.valueOf(codigoCanal.trim().toUpperCase());
        } catch (IllegalArgumentException excepcion) {
            throw new OperacionCuentaInvalidaException("Canal de movimiento no válido: " + codigoCanal + ".");
        }
    }

    private String normalizarTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }

    private String normalizarUsuario(String usuario) {
        if (usuario == null || usuario.isBlank()) {
            return "SISTEMA";
        }
        return usuario.trim();
    }

    private ResumenCuenta aResumenCuenta(Cuenta cuenta) {
        return new ResumenCuenta(
                cuenta.getIdCuenta(),
                cuenta.getCliente().getIdCliente(),
                cuenta.getCliente().getCedulaCliente(),
                cuenta.getNumeroCuenta(),
                cuenta.getTipoCuenta().name(),
                cuenta.getSaldoCuenta(),
                cuenta.getFechaApertura(),
                cuenta.getEstadoCuenta().name());
    }

    private record DatosMovimientoDebito(
            BigDecimal monto,
            ConceptoMovimiento concepto,
            String numeroOperacion,
            CanalMovimiento canal,
            String referencia,
            LocalDate fechaMovimiento,
            OffsetDateTime fechaHoraMovimiento,
            String usuario) {
    }
}
