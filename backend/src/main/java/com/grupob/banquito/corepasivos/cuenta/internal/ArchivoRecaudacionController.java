package com.grupob.banquito.corepasivos.cuenta.internal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Recaudación")
class ArchivoRecaudacionController {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss");
    private static final ZoneId ZONA = ZoneId.of("America/Guayaquil");
    private static final Map<CanalMovimiento, String> CANAL = Map.of(
            CanalMovimiento.VENTANILLA, "VEN", CanalMovimiento.BANCA_WEB, "WEB", CanalMovimiento.TRANSFERENCIA, "TRF");

    private final MovimientoRepository movimientoRepository;

    ArchivoRecaudacionController(MovimientoRepository movimientoRepository) {
        this.movimientoRepository = movimientoRepository;
    }

    @Operation(summary = "Genera el archivo de recaudación de una fecha de proceso")
    @GetMapping(value = "/api/recaudaciones/archivo", produces = MediaType.TEXT_PLAIN_VALUE)
    @Transactional(readOnly = true)
    public String generar(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaProceso) {
        List<Movimiento> pagos = movimientoRepository.findByFechaMovimientoAndConceptoMovimientoAndCanalInOrderByIdMovimientoAsc(
                fechaProceso, ConceptoMovimiento.COBRO_CUOTA, CANAL.keySet());
        List<String> detalles = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        int numero = 1;
        for (Movimiento pago : pagos) {
            total = total.add(pago.getMontoMovimiento());
            detalles.add(String.join(",", "D", String.valueOf(numero++), pago.getUuidTransaccion().toString(),
                    pago.getNumeroOperacion(), pago.getCuenta().getCliente().getCedulaCliente(),
                    pago.getMontoMovimiento().setScale(2).toPlainString(),
                    pago.getFechaHoraMovimiento().atZoneSameInstant(ZONA).toLocalDateTime().format(FECHA_HORA),
                    CANAL.get(pago.getCanal()), texto(pago.getReferencia())));
        }
        String nombre = "REC_" + fechaProceso.format(DateTimeFormatter.BASIC_ISO_DATE) + "_001";
        String cantidad = String.valueOf(detalles.size());
        StringBuilder archivo = new StringBuilder()
                .append(String.join(",", "H", nombre, fechaProceso.toString(), LocalDateTime.now(ZONA).format(FECHA_HORA), cantidad,
                        total.toPlainString()))
                .append('\n');
        detalles.forEach(detalle -> archivo.append(detalle).append('\n'));
        archivo.append(String.join(",", "T", cantidad, total.toPlainString(), sha256(String.join("\n", detalles)))).append('\n');
        return archivo.toString();
    }

    private static String texto(String valor) {
        if (valor == null) {
            return "";
        }
        String limpio = valor.replace("\n", " ").replace("\r", " ");
        return limpio.contains(",") || limpio.contains("\"") ? "\"" + limpio.replace("\"", "\"\"") + "\"" : limpio;
    }

    private static String sha256(String contenido) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenido.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException excepcion) {
            throw new IllegalStateException("SHA-256 no está disponible.", excepcion);
        }
    }
}
