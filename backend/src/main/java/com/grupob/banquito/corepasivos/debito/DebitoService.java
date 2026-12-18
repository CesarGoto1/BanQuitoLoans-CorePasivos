package com.grupob.banquito.corepasivos.debito;

import java.util.UUID;

public interface DebitoService {

    ResultadoDebito solicitarDebito(SolicitudDebito solicitud);

    ResultadoDebito consultarPorUuid(UUID uuidTransaccion);

    ResultadoDebito consultarPorIdempotencia(String idempotenciaKey);
}
