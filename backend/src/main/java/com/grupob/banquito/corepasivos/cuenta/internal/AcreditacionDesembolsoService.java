package com.grupob.banquito.corepasivos.cuenta.internal;

import com.grupob.banquito.corepasivos.cuenta.CuentaNoEncontradaException;
import com.grupob.banquito.corepasivos.cuenta.CuentaService;
import com.grupob.banquito.corepasivos.cuenta.ResultadoMovimiento;
import com.grupob.banquito.corepasivos.cuenta.ResumenCuenta;
import com.grupob.banquito.corepasivos.cuenta.SolicitudCreditoCuenta;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AcreditacionDesembolsoService {

    private static final String ESTADO_ACREDITADA = "ACREDITADA";

    private final CuentaService cuentaService;
    private final CuentaRepository cuentaRepository;
    private final InstruccionAcreditacionRepository instruccionRepository;

    public AcreditacionDesembolsoService(CuentaService cuentaService, CuentaRepository cuentaRepository,
            InstruccionAcreditacionRepository instruccionRepository) {
        this.cuentaService = cuentaService;
        this.cuentaRepository = cuentaRepository;
        this.instruccionRepository = instruccionRepository;
    }

    @Transactional
    public RespuestaAcreditacionDesembolso acreditar(PeticionAcreditarDesembolso peticion, String usuario) {
        Optional<InstruccionAcreditacion> existente = instruccionRepository.findByIdempotenciaKey(peticion.claveIdempotencia());
        if (existente.isPresent() && ESTADO_ACREDITADA.equals(existente.get().getEstado())) {
            InstruccionAcreditacion instruccion = existente.get();
            String numeroCuenta = cuentaRepository.findById(instruccion.getIdCuenta()).map(Cuenta::getNumeroCuenta).orElse("");
            return respuesta(instruccion, numeroCuenta, true);
        }
        String numeroCuenta = resolverCuenta(peticion);
        LocalDate fecha = peticion.fechaDesembolso() != null ? peticion.fechaDesembolso() : LocalDate.now();
        OffsetDateTime ahora = OffsetDateTime.now();
        ResultadoMovimiento movimiento = cuentaService.acreditarCuenta(new SolicitudCreditoCuenta(numeroCuenta,
                peticion.cedulaCliente(), peticion.montoNeto(), "DESEMBOLSO", peticion.numeroOperacion(), "TRANSFERENCIA",
                peticion.claveIdempotencia(), fecha, ahora, usuario));
        InstruccionAcreditacion instruccion = existente.orElseGet(InstruccionAcreditacion::new);
        instruccion.setNumeroOperacion(peticion.numeroOperacion());
        instruccion.setIdCuenta(movimiento.idCuenta());
        instruccion.setIdempotenciaKey(peticion.claveIdempotencia());
        instruccion.setMonto(movimiento.montoAplicado());
        instruccion.setEstado(ESTADO_ACREDITADA);
        instruccion.setRegistradoEn(ahora);
        instruccion.setUuidInstruccion(peticion.uuidInstruccion());
        instruccion.setIdMovimiento(movimiento.idMovimiento());
        instruccion.setUuidTransaccion(movimiento.uuidTransaccion());
        instruccion.setFechaNegocio(fecha);
        instruccion.setUsuarioCreacion(usuario);
        instruccion.setFechaCreacion(ahora);
        return respuesta(instruccionRepository.save(instruccion), movimiento.numeroCuenta(), false);
    }

    private String resolverCuenta(PeticionAcreditarDesembolso peticion) {
        if (peticion.cuentaDestino() != null && !peticion.cuentaDestino().isBlank()) {
            return peticion.cuentaDestino().trim();
        }
        return cuentaService.listarCuentasActivasCliente(peticion.cedulaCliente()).stream()
                .map(ResumenCuenta::numeroCuenta)
                .findFirst()
                .orElseThrow(() -> new CuentaNoEncontradaException("El cliente " + peticion.cedulaCliente()
                        + " no tiene una cuenta activa para acreditar el desembolso."));
    }

    private RespuestaAcreditacionDesembolso respuesta(InstruccionAcreditacion instruccion, String numeroCuenta, boolean repetido) {
        return new RespuestaAcreditacionDesembolso(instruccion.getUuidInstruccion(), instruccion.getUuidTransaccion(),
                instruccion.getIdempotenciaKey(), instruccion.getNumeroOperacion(), numeroCuenta, instruccion.getMonto(),
                instruccion.getEstado(), repetido);
    }
}
