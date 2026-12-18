package com.grupob.banquito.corepasivos.acceso.internal;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccesoRolInterceptorTest {

    private final AccesoRolInterceptor interceptor = new AccesoRolInterceptor();

    @Test
    void rechazaCuandoFaltaCabeceraIdentificacion() {
        MockHttpServletRequest peticion = new MockHttpServletRequest("GET", "/api/cliente/cuentas");
        peticion.addHeader("X-Rol", "CLIENTE");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        assertThatThrownBy(() -> interceptor.preHandle(peticion, respuesta, new Object()))
                .isInstanceOf(AccesoDenegadoException.class)
                .satisfies(excepcion -> assertThat(((AccesoDenegadoException) excepcion).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void rechazaCuandoFaltaOEsInvalidoRol() {
        MockHttpServletRequest sinRol = new MockHttpServletRequest("GET", "/api/analista/clientes");
        sinRol.addHeader("X-Identificacion", "1712345678");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        assertThatThrownBy(() -> interceptor.preHandle(sinRol, respuesta, new Object()))
                .isInstanceOf(AccesoDenegadoException.class)
                .satisfies(excepcion -> assertThat(((AccesoDenegadoException) excepcion).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));

        MockHttpServletRequest rolInvalido = new MockHttpServletRequest("GET", "/api/analista/clientes");
        rolInvalido.addHeader("X-Identificacion", "1712345678");
        rolInvalido.addHeader("X-Rol", "INVITADO");

        assertThatThrownBy(() -> interceptor.preHandle(rolInvalido, respuesta, new Object()))
                .isInstanceOf(AccesoDenegadoException.class)
                .satisfies(excepcion -> assertThat(((AccesoDenegadoException) excepcion).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void rechazaClienteEnRutasDeAnalista() {
        MockHttpServletRequest peticion = new MockHttpServletRequest("GET", "/api/analista/clientes");
        peticion.addHeader("X-Identificacion", "1712345678");
        peticion.addHeader("X-Rol", "CLIENTE");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        assertThatThrownBy(() -> interceptor.preHandle(peticion, respuesta, new Object()))
                .isInstanceOf(AccesoDenegadoException.class)
                .satisfies(excepcion -> assertThat(((AccesoDenegadoException) excepcion).getStatusCode())
                        .isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void rechazaClienteEnRutasDeDebitosPasivos() {
        MockHttpServletRequest peticion = new MockHttpServletRequest("POST", "/api/v1/pasivos/debitos/solicitar");
        peticion.addHeader("X-Identificacion", "1712345678");
        peticion.addHeader("X-Rol", "CLIENTE");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        assertThatThrownBy(() -> interceptor.preHandle(peticion, respuesta, new Object()))
                .isInstanceOf(AccesoDenegadoException.class)
                .satisfies(excepcion -> assertThat(((AccesoDenegadoException) excepcion).getStatusCode())
                        .isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void rechazaAnalistaEnRutasDeCliente() {
        MockHttpServletRequest peticion = new MockHttpServletRequest("GET", "/api/cliente/cuentas");
        peticion.addHeader("X-Identificacion", "1712345678");
        peticion.addHeader("X-Rol", "ANALISTA");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        assertThatThrownBy(() -> interceptor.preHandle(peticion, respuesta, new Object()))
                .isInstanceOf(AccesoDenegadoException.class)
                .satisfies(excepcion -> assertThat(((AccesoDenegadoException) excepcion).getStatusCode())
                        .isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void permiteAnalistaEnRutasDeAnalistaYDebitosPasivos() {
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        MockHttpServletRequest peticionAnalista = new MockHttpServletRequest("GET", "/api/analista/clientes");
        peticionAnalista.addHeader("X-Identificacion", "1712345678");
        peticionAnalista.addHeader("X-Rol", "ANALISTA");

        MockHttpServletRequest peticionDebito = new MockHttpServletRequest("POST", "/api/v1/pasivos/debitos/solicitar");
        peticionDebito.addHeader("X-Identificacion", "1712345678");
        peticionDebito.addHeader("X-Rol", "ANALISTA");

        assertThat(interceptor.preHandle(peticionAnalista, respuesta, new Object())).isTrue();
        assertThat(interceptor.preHandle(peticionDebito, respuesta, new Object())).isTrue();
    }

    @Test
    void permiteClienteEnRutasDeCliente() {
        MockHttpServletRequest peticion = new MockHttpServletRequest("GET", "/api/cliente/cuentas");
        peticion.addHeader("X-Identificacion", "1712345678");
        peticion.addHeader("X-Rol", "CLIENTE");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        assertThat(interceptor.preHandle(peticion, respuesta, new Object())).isTrue();
    }
}
