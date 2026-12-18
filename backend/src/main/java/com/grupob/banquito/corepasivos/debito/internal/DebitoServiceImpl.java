package com.grupob.banquito.corepasivos.debito.internal;

import com.grupob.banquito.corepasivos.cuenta.CuentaNoActivaException;
import com.grupob.banquito.corepasivos.cuenta.CuentaService;
import com.grupob.banquito.corepasivos.cuenta.ResultadoMovimiento;
import com.grupob.banquito.corepasivos.cuenta.ResumenCuenta;
import com.grupob.banquito.corepasivos.cuenta.SaldoInsuficienteException;
import com.grupob.banquito.corepasivos.cuenta.SolicitudDebitoCuenta;
import com.grupob.banquito.corepasivos.debito.DebitoInvalidoException;
import com.grupob.banquito.corepasivos.debito.DebitoService;
import com.grupob.banquito.corepasivos.debito.DetalleDebitoResultado;
import com.grupob.banquito.corepasivos.debito.IdempotenciaDebitoConflictoException;
import com.grupob.banquito.corepasivos.debito.ResultadoDebito;
import com.grupob.banquito.corepasivos.debito.SolicitudDebito;
import com.grupob.banquito.corepasivos.debito.TransaccionDebitoNoEncontradaException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DebitoServiceImpl implements DebitoService {

    private static final int REINTENTO_MINUTOS_DEFECTO = 60;
    private static final BigDecimal CERO_MONETARIO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final CuentaService cuentaService;
    private final TransaccionDebitoRepository transaccionDebitoRepository;
    private final DetalleDebitoCuentaRepository detalleDebitoCuentaRepository;

    public DebitoServiceImpl(CuentaService cuentaService,
                             TransaccionDebitoRepository transaccionDebitoRepository,
                             DetalleDebitoCuentaRepository detalleDebitoCuentaRepository) {
        this.cuentaService = cuentaService;
        this.transaccionDebitoRepository = transaccionDebitoRepository;
        this.detalleDebitoCuentaRepository = detalleDebitoCuentaRepository;
    }

    @Override
    @Transactional
    public ResultadoDebito solicitarDebito(SolicitudDebito solicitud) {
        DatosPeticionDebito datos = validarYNormalizar(solicitud);
        Optional<TransaccionDebito> existente = transaccionDebitoRepository.findByIdempotenciaKey(datos.idempotenciaKey());
        if (existente.isPresent()) {
            TransaccionDebito transaccionExistente = existente.get();
            validarCoincidenciaIdempotencia(transaccionExistente, datos);
            return reconstruirResultado(transaccionExistente);
        }

        List<CandidataDebito> candidatas = construirCuentasCandidatas(datos);
        OffsetDateTime ahora = OffsetDateTime.now();
        TransaccionDebito transaccion = registrarCabeceraInicial(datos, ahora);

        if (!datos.permitirDebitoParcial() && saldoTotalDisponible(candidatas).compareTo(datos.montoSolicitado()) < 0) {
            return finalizarTransaccion(transaccion, CERO_MONETARIO, EstadoTransaccionDebito.SIN_FONDOS, List.of(), datos.usuario(), ahora);
        }

        BigDecimal montoPendiente = datos.montoSolicitado();
        BigDecimal montoCobradoTotal = CERO_MONETARIO;
        List<DetalleDebitoResultado> desglose = new ArrayList<>();

        for (CandidataDebito candidata : candidatas) {
            if (montoPendiente.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            Optional<ResultadoMovimiento> movimientoOpt = cuentaService.debitarHastaDisponible(new SolicitudDebitoCuenta(
                    candidata.cuenta().idCuenta(),
                    montoPendiente,
                    "COBRO_CUOTA",
                    datos.numeroOperacion(),
                    "DEBITO_AUTOMATICO",
                    "Debito automatico " + datos.numeroOperacion(),
                    datos.fechaNegocio(),
                    ahora,
                    datos.usuario()));
            if (movimientoOpt.isPresent()) {
                ResultadoMovimiento movimiento = movimientoOpt.get();
                guardarDetalle(transaccion, candidata, movimiento, datos.usuario(), ahora);
                montoCobradoTotal = montoCobradoTotal.add(movimiento.montoAplicado()).setScale(2, RoundingMode.HALF_UP);
                montoPendiente = datos.montoSolicitado().subtract(montoCobradoTotal).setScale(2, RoundingMode.HALF_UP);
                desglose.add(new DetalleDebitoResultado(
                        movimiento.numeroCuenta(),
                        movimiento.montoAplicado(),
                        candidata.tipo().name(),
                        movimiento.uuidTransaccion()));
            }
        }

        if (!datos.permitirDebitoParcial() && montoPendiente.compareTo(BigDecimal.ZERO) > 0) {
            throw new SaldoInsuficienteException("Saldo insuficiente para cubrir el débito total solicitado.");
        }

        EstadoTransaccionDebito estadoFinal = determinarEstadoFinal(montoPendiente, montoCobradoTotal);
        return finalizarTransaccion(transaccion, montoCobradoTotal, estadoFinal, desglose, datos.usuario(), OffsetDateTime.now());
    }

    @Override
    @Transactional(readOnly = true)
    public ResultadoDebito consultarPorUuid(UUID uuidTransaccion) {
        if (uuidTransaccion == null) {
            throw new DebitoInvalidoException("El UUID de transacción es obligatorio.");
        }
        TransaccionDebito transaccion = transaccionDebitoRepository.findByUuidTransaccion(uuidTransaccion)
                .orElseThrow(() -> new TransaccionDebitoNoEncontradaException(
                        "No existe una transacción de débito con UUID " + uuidTransaccion + "."));
        return reconstruirResultado(transaccion);
    }

    @Override
    @Transactional(readOnly = true)
    public ResultadoDebito consultarPorIdempotencia(String idempotenciaKey) {
        if (idempotenciaKey == null || idempotenciaKey.isBlank()) {
            throw new DebitoInvalidoException("La clave de idempotencia es obligatoria.");
        }
        TransaccionDebito transaccion = transaccionDebitoRepository.findByIdempotenciaKey(idempotenciaKey.trim())
                .orElseThrow(() -> new TransaccionDebitoNoEncontradaException(
                        "No existe una transacción de débito para la clave de idempotencia indicada."));
        return reconstruirResultado(transaccion);
    }

    private DatosPeticionDebito validarYNormalizar(SolicitudDebito solicitud) {
        if (solicitud == null) {
            throw new DebitoInvalidoException("La solicitud de débito es obligatoria.");
        }
        String numeroOperacion = exigirTexto(solicitud.numeroOperacion(), "El número de operación es obligatorio.");
        String cedulaCliente = exigirTexto(solicitud.cedulaCliente(), "La identificación del cliente es obligatoria.");
        String cuentaPrincipal = exigirTexto(solicitud.numeroCuentaPrincipal(), "La cuenta principal es obligatoria.");
        if (solicitud.montoSolicitado() == null || solicitud.montoSolicitado().compareTo(BigDecimal.ZERO) <= 0) {
            throw new DebitoInvalidoException("El monto solicitado debe ser mayor que cero.");
        }
        BigDecimal montoNormalizado = solicitud.montoSolicitado().setScale(2, RoundingMode.HALF_UP);
        if (montoNormalizado.compareTo(BigDecimal.ZERO) <= 0) {
            throw new DebitoInvalidoException("El monto solicitado debe ser mayor que cero.");
        }
        String idempotenciaKey = solicitud.idempotenciaKey() == null || solicitud.idempotenciaKey().isBlank()
                ? UUID.randomUUID().toString()
                : solicitud.idempotenciaKey().trim();
        LocalDate fechaNegocio = solicitud.fechaNegocio() != null ? solicitud.fechaNegocio() : LocalDate.now();
        String usuario = solicitud.usuario() == null || solicitud.usuario().isBlank()
                ? "SISTEMA"
                : solicitud.usuario().trim();
        return new DatosPeticionDebito(
                idempotenciaKey,
                numeroOperacion,
                cedulaCliente,
                cuentaPrincipal,
                montoNormalizado,
                solicitud.permitirDebitoParcial(),
                solicitud.permitirBarridoMulticuenta(),
                fechaNegocio,
                usuario);
    }

    private void validarCoincidenciaIdempotencia(TransaccionDebito existente, DatosPeticionDebito datos) {
        boolean coincide = existente.getNumeroOperacion().equals(datos.numeroOperacion())
                && existente.getCedulaCliente().equals(datos.cedulaCliente())
                && existente.getNumeroCuentaPrincipal().equals(datos.numeroCuentaPrincipal())
                && existente.getMontoSolicitado().compareTo(datos.montoSolicitado()) == 0;
        if (!coincide) {
            throw new IdempotenciaDebitoConflictoException(
                    "La clave de idempotencia " + datos.idempotenciaKey() + " ya fue usada con datos distintos.");
        }
    }

    private List<CandidataDebito> construirCuentasCandidatas(DatosPeticionDebito datos) {
        ResumenCuenta cuentaPrincipal = cuentaService.obtenerCuentaPorNumero(datos.numeroCuentaPrincipal());
        if (!cuentaPrincipal.cedulaCliente().equals(datos.cedulaCliente())) {
            throw new DebitoInvalidoException("La cuenta principal no pertenece al cliente indicado.");
        }
        boolean principalActiva = "ACTIVA".equals(cuentaPrincipal.estadoCuenta());
        if (!principalActiva && !datos.permitirBarridoMulticuenta()) {
            throw new CuentaNoActivaException("La cuenta " + cuentaPrincipal.numeroCuenta() + " no está activa.");
        }
        List<CandidataDebito> candidatas = new ArrayList<>();
        if (principalActiva) {
            candidatas.add(new CandidataDebito(cuentaPrincipal, TipoDetalleDebito.PRINCIPAL));
        }
        if (datos.permitirBarridoMulticuenta()) {
            List<ResumenCuenta> activas = cuentaService.listarCuentasActivasCliente(datos.cedulaCliente());
            for (ResumenCuenta cuenta : activas) {
                if (!cuenta.idCuenta().equals(cuentaPrincipal.idCuenta())) {
                    candidatas.add(new CandidataDebito(cuenta, TipoDetalleDebito.SECUNDARIA));
                }
            }
        }
        return candidatas;
    }

    private TransaccionDebito registrarCabeceraInicial(DatosPeticionDebito datos, OffsetDateTime ahora) {
        TransaccionDebito transaccion = new TransaccionDebito();
        transaccion.setUuidTransaccion(UUID.randomUUID());
        transaccion.setNumeroOperacion(datos.numeroOperacion());
        transaccion.setCedulaCliente(datos.cedulaCliente());
        transaccion.setNumeroCuentaPrincipal(datos.numeroCuentaPrincipal());
        transaccion.setIdempotenciaKey(datos.idempotenciaKey());
        transaccion.setMontoSolicitado(datos.montoSolicitado());
        transaccion.setMontoCobrado(CERO_MONETARIO);
        transaccion.setEstado(EstadoTransaccionDebito.EN_PROCESO);
        transaccion.setCreadoEn(ahora);
        transaccion.setFechaNegocio(datos.fechaNegocio());
        transaccion.setUsuarioCreacion(datos.usuario());
        transaccion.setFechaCreacion(ahora);
        return transaccionDebitoRepository.save(transaccion);
    }

    private BigDecimal saldoTotalDisponible(List<CandidataDebito> candidatas) {
        return candidatas.stream()
                .map(candidata -> candidata.cuenta().saldoCuenta())
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private void guardarDetalle(TransaccionDebito transaccion,
                                CandidataDebito candidata,
                                ResultadoMovimiento movimiento,
                                String usuario,
                                OffsetDateTime ahora) {
        DetalleDebitoCuenta detalle = new DetalleDebitoCuenta();
        detalle.setIdMovimiento(movimiento.idMovimiento());
        detalle.setTransaccion(transaccion);
        detalle.setIdCuenta(candidata.cuenta().idCuenta());
        detalle.setTipo(candidata.tipo());
        detalle.setMonto(movimiento.montoAplicado());
        detalle.setUsuarioCreacion(usuario);
        detalle.setFechaCreacion(ahora);
        detalleDebitoCuentaRepository.save(detalle);
    }

    private EstadoTransaccionDebito determinarEstadoFinal(BigDecimal montoPendiente, BigDecimal montoCobradoTotal) {
        if (montoPendiente.compareTo(BigDecimal.ZERO) == 0) {
            return EstadoTransaccionDebito.TOTAL;
        }
        if (montoCobradoTotal.compareTo(BigDecimal.ZERO) > 0) {
            return EstadoTransaccionDebito.PARCIAL;
        }
        return EstadoTransaccionDebito.SIN_FONDOS;
    }

    private ResultadoDebito finalizarTransaccion(TransaccionDebito transaccion,
                                                 BigDecimal montoCobradoTotal,
                                                 EstadoTransaccionDebito estadoFinal,
                                                 List<DetalleDebitoResultado> desglose,
                                                 String usuario,
                                                 OffsetDateTime ahora) {
        transaccion.setMontoCobrado(montoCobradoTotal);
        transaccion.setEstado(estadoFinal);
        transaccion.setUsuarioModificacion(usuario);
        transaccion.setFechaModificacion(ahora);
        TransaccionDebito guardada = transaccionDebitoRepository.save(transaccion);
        BigDecimal montoPendiente = guardada.getMontoSolicitado()
                .subtract(guardada.getMontoCobrado())
                .setScale(2, RoundingMode.HALF_UP);
        int proximoReintento = calcularProximoReintento(estadoFinal);
        return new ResultadoDebito(
                guardada.getUuidTransaccion(),
                guardada.getEstado().name(),
                guardada.getMontoSolicitado(),
                guardada.getMontoCobrado(),
                montoPendiente,
                List.copyOf(desglose),
                proximoReintento,
                ahora);
    }

    private ResultadoDebito reconstruirResultado(TransaccionDebito transaccion) {
        List<DetalleDebitoCuenta> detalles = detalleDebitoCuentaRepository
                .findByTransaccionIdTransaccionDebitoOrderByIdDetalleDebitoCuentaAsc(transaccion.getIdTransaccionDebito());
        Map<Integer, String> cuentasPorId = cuentaService.listarCuentasCliente(transaccion.getCedulaCliente(), false).stream()
                .collect(Collectors.toMap(ResumenCuenta::idCuenta, ResumenCuenta::numeroCuenta));
        List<DetalleDebitoResultado> desglose = detalles.stream()
                .map(detalle -> new DetalleDebitoResultado(
                        cuentasPorId.getOrDefault(detalle.getIdCuenta(), ""),
                        detalle.getMonto(),
                        detalle.getTipo().name(),
                        null))
                .toList();
        BigDecimal montoPendiente = transaccion.getMontoSolicitado()
                .subtract(transaccion.getMontoCobrado())
                .setScale(2, RoundingMode.HALF_UP);
        OffsetDateTime fechaProcesamiento = transaccion.getFechaModificacion() != null
                ? transaccion.getFechaModificacion()
                : transaccion.getCreadoEn();
        return new ResultadoDebito(
                transaccion.getUuidTransaccion(),
                transaccion.getEstado().name(),
                transaccion.getMontoSolicitado(),
                transaccion.getMontoCobrado(),
                montoPendiente,
                desglose,
                calcularProximoReintento(transaccion.getEstado()),
                fechaProcesamiento);
    }

    private int calcularProximoReintento(EstadoTransaccionDebito estado) {
        if (estado == EstadoTransaccionDebito.TOTAL || estado == EstadoTransaccionDebito.RECHAZADO) {
            return 0;
        }
        return REINTENTO_MINUTOS_DEFECTO;
    }

    private String exigirTexto(String texto, String mensaje) {
        if (texto == null || texto.isBlank()) {
            throw new DebitoInvalidoException(mensaje);
        }
        return texto.trim();
    }

    private record DatosPeticionDebito(
            String idempotenciaKey,
            String numeroOperacion,
            String cedulaCliente,
            String numeroCuentaPrincipal,
            BigDecimal montoSolicitado,
            boolean permitirDebitoParcial,
            boolean permitirBarridoMulticuenta,
            LocalDate fechaNegocio,
            String usuario) {
    }

    private record CandidataDebito(
            ResumenCuenta cuenta,
            TipoDetalleDebito tipo) {
    }
}
