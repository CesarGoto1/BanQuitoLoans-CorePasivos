package com.grupob.banquito.corepasivos.cuenta.internal;

import com.grupob.banquito.corepasivos.cuenta.ClienteNoEncontradoException;
import com.grupob.banquito.corepasivos.cuenta.CuentaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Clientes (integración)", description = "Datos básicos del cliente para otros microservicios")
@RestController
@RequestMapping("/api/v1/pasivos/clientes")
public class ClientePasivosController {

    private final ClienteRepository clientes;
    private final CuentaService cuentaService;

    public ClientePasivosController(ClienteRepository clientes, CuentaService cuentaService) {
        this.clientes = clientes;
        this.cuentaService = cuentaService;
    }

    @Operation(summary = "Cuenta principal del cliente: la de ahorros activa más antigua (destino del desembolso y del débito)")
    @GetMapping("/{cedula}/cuenta-principal")
    public RespuestaCuenta obtenerCuentaPrincipal(@PathVariable String cedula) {
        return RespuestaCuenta.desde(cuentaService.obtenerCuentaPrincipal(cedula));
    }

    @Operation(summary = "Busca un cliente por cédula")
    @GetMapping("/{cedula}")
    public RespuestaClientePasivos buscarPorCedula(@PathVariable String cedula) {
        return clientes.findByCedulaCliente(cedula).map(RespuestaClientePasivos::desde)
                .orElseThrow(() -> new ClienteNoEncontradoException("No existe un cliente con cédula " + cedula + "."));
    }

    @Operation(summary = "Busca un cliente por su identificador interno")
    @GetMapping
    public RespuestaClientePasivos buscarPorId(@RequestParam Integer idCliente) {
        return clientes.findById(idCliente).map(RespuestaClientePasivos::desde)
                .orElseThrow(() -> new ClienteNoEncontradoException("No existe un cliente con id " + idCliente + "."));
    }

    public record RespuestaClientePasivos(Integer idCliente, String cedulaCliente, String nombresCliente,
                                          String apellidosCliente, String estado) {
        static RespuestaClientePasivos desde(Cliente cliente) {
            return new RespuestaClientePasivos(cliente.getIdCliente(), cliente.getCedulaCliente(),
                    cliente.getNombresCliente(), cliente.getApellidosCliente(), cliente.getEstadoCliente().name());
        }
    }
}
