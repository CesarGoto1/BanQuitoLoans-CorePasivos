package com.grupob.banquito.corepasivos.acceso.internal;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AccesoRolInterceptor implements HandlerInterceptor {

    private static final String CABECERA_IDENTIFICACION = "X-Identificacion";
    private static final String CABECERA_ROL = "X-Rol";
    private static final String PREFIJO_ANALISTA = "/api/analista/";
    private static final String PREFIJO_PASIVOS = "/api/v1/pasivos/";
    private static final String PREFIJO_CLIENTE = "/api/cliente/";

    @Override
    public boolean preHandle(HttpServletRequest peticion, HttpServletResponse respuesta, Object manejador) {
        String identificacion = peticion.getHeader(CABECERA_IDENTIFICACION);
        RolUsuario rol = leerRol(peticion.getHeader(CABECERA_ROL));
        if (identificacion == null || identificacion.isBlank() || rol == null) {
            throw new AccesoDenegadoException(HttpStatus.UNAUTHORIZED, "Sesión no válida",
                    "Debe iniciar sesión para usar este servicio.");
        }
        String ruta = peticion.getRequestURI();
        if ((ruta.startsWith(PREFIJO_ANALISTA) || ruta.startsWith(PREFIJO_PASIVOS)) && rol != RolUsuario.ANALISTA) {
            throw new AccesoDenegadoException(HttpStatus.FORBIDDEN, "Acceso no permitido",
                    "Solo un analista puede ejecutar esta operación.");
        }
        if (ruta.startsWith(PREFIJO_CLIENTE) && rol != RolUsuario.CLIENTE) {
            throw new AccesoDenegadoException(HttpStatus.FORBIDDEN, "Acceso no permitido",
                    "Solo un cliente puede consultar sus propias cuentas.");
        }
        return true;
    }

    private RolUsuario leerRol(String rol) {
        if (rol == null) {
            return null;
        }
        return Arrays.stream(RolUsuario.values())
                .filter(valor -> valor.name().equalsIgnoreCase(rol.trim()))
                .findFirst()
                .orElse(null);
    }
}
