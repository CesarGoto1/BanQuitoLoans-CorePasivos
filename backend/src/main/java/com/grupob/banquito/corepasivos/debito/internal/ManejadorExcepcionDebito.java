package com.grupob.banquito.corepasivos.debito.internal;

import com.grupob.banquito.corepasivos.cuenta.ClienteNoEncontradoException;
import com.grupob.banquito.corepasivos.cuenta.CuentaNoActivaException;
import com.grupob.banquito.corepasivos.cuenta.CuentaNoEncontradaException;
import com.grupob.banquito.corepasivos.cuenta.OperacionCuentaInvalidaException;
import com.grupob.banquito.corepasivos.cuenta.SaldoInsuficienteException;
import com.grupob.banquito.corepasivos.debito.DebitoInvalidoException;
import com.grupob.banquito.corepasivos.debito.IdempotenciaDebitoConflictoException;
import com.grupob.banquito.corepasivos.debito.TransaccionDebitoNoEncontradaException;
import java.util.stream.Collectors;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.grupob.banquito.corepasivos.debito")
public class ManejadorExcepcionDebito {

    @ExceptionHandler(TransaccionDebitoNoEncontradaException.class)
    public ProblemDetail manejarTransaccionNoEncontrada(TransaccionDebitoNoEncontradaException excepcion) {
        return problema(HttpStatus.NOT_FOUND, "Transacción de débito no encontrada", excepcion.getMessage());
    }

    @ExceptionHandler(ClienteNoEncontradoException.class)
    public ProblemDetail manejarClienteNoEncontrado(ClienteNoEncontradoException excepcion) {
        return problema(HttpStatus.NOT_FOUND, "Cliente no encontrado", excepcion.getMessage());
    }

    @ExceptionHandler(CuentaNoEncontradaException.class)
    public ProblemDetail manejarCuentaNoEncontrada(CuentaNoEncontradaException excepcion) {
        return problema(HttpStatus.NOT_FOUND, "Cuenta no encontrada", excepcion.getMessage());
    }

    @ExceptionHandler(IdempotenciaDebitoConflictoException.class)
    public ProblemDetail manejarIdempotenciaConflicto(IdempotenciaDebitoConflictoException excepcion) {
        return problema(HttpStatus.CONFLICT, "Conflicto de idempotencia", excepcion.getMessage());
    }

    @ExceptionHandler(DebitoInvalidoException.class)
    public ProblemDetail manejarDebitoInvalido(DebitoInvalidoException excepcion) {
        return problema(HttpStatus.CONFLICT, "Solicitud de débito no válida", excepcion.getMessage());
    }

    @ExceptionHandler(CuentaNoActivaException.class)
    public ProblemDetail manejarCuentaNoActiva(CuentaNoActivaException excepcion) {
        return problema(HttpStatus.CONFLICT, "Cuenta no activa", excepcion.getMessage());
    }

    @ExceptionHandler(SaldoInsuficienteException.class)
    public ProblemDetail manejarSaldoInsuficiente(SaldoInsuficienteException excepcion) {
        return problema(HttpStatus.CONFLICT, "Saldo insuficiente", excepcion.getMessage());
    }

    @ExceptionHandler(OperacionCuentaInvalidaException.class)
    public ProblemDetail manejarOperacionCuentaInvalida(OperacionCuentaInvalidaException excepcion) {
        return problema(HttpStatus.CONFLICT, "Operación sobre cuenta no válida", excepcion.getMessage());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ProblemDetail manejarConcurrencia(ObjectOptimisticLockingFailureException excepcion) {
        return problema(HttpStatus.CONFLICT, "Transacción modificada concurrentemente",
                "Otro proceso modificó el débito al mismo tiempo. Intente nuevamente.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail manejarDatosInvalidos(MethodArgumentNotValidException excepcion) {
        String detalle = excepcion.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return problema(HttpStatus.BAD_REQUEST, "Datos no válidos", detalle);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail manejarCuerpoIlegible(HttpMessageNotReadableException excepcion) {
        return problema(HttpStatus.BAD_REQUEST, "Datos no válidos", "El cuerpo de la petición no tiene el formato esperado.");
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ProblemDetail manejarCabeceraFaltante(MissingRequestHeaderException excepcion) {
        return problema(HttpStatus.BAD_REQUEST, "Datos no válidos", "Falta la cabecera " + excepcion.getHeaderName() + ".");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ProblemDetail manejarParametroFaltante(MissingServletRequestParameterException excepcion) {
        return problema(HttpStatus.BAD_REQUEST, "Datos no válidos", "Falta el dato " + excepcion.getParameterName() + ".");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail manejarTipoInvalido(MethodArgumentTypeMismatchException excepcion) {
        return problema(HttpStatus.BAD_REQUEST, "Datos no válidos", "El dato " + excepcion.getName() + " no tiene el formato esperado.");
    }

    private ProblemDetail problema(HttpStatus estado, String titulo, String detalle) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setTitle(titulo);
        return problema;
    }
}
