package com.grupob.banquito.corepasivos.cuenta.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "instruccionesAcreditacion", schema = "public")
public class InstruccionAcreditacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idInstruccionAcreditacion")
    private Integer idInstruccionAcreditacion;

    @Column(name = "numeroOperacion")
    private String numeroOperacion;

    @Column(name = "idCuenta")
    private Integer idCuenta;

    @Column(name = "idempotenciaKey", updatable = false)
    private String idempotenciaKey;

    @Column(name = "monto")
    private BigDecimal monto;

    @Column(name = "estado")
    private String estado;

    @Column(name = "registradoEn")
    private OffsetDateTime registradoEn;

    @Column(name = "uuidInstruccion", updatable = false)
    private UUID uuidInstruccion;

    @Column(name = "idMovimiento")
    private Integer idMovimiento;

    @Column(name = "uuidTransaccion")
    private UUID uuidTransaccion;

    @Column(name = "respuesta")
    private String respuesta;

    @Column(name = "ultimoError")
    private String ultimoError;

    @Column(name = "fechaNegocio")
    private LocalDate fechaNegocio;

    @Column(name = "usuarioCreacion", updatable = false)
    private String usuarioCreacion;

    @Column(name = "fechaCreacion", updatable = false)
    private OffsetDateTime fechaCreacion;

    @Column(name = "usuarioModificacion")
    private String usuarioModificacion;

    @Column(name = "fechaModificacion")
    private OffsetDateTime fechaModificacion;

    public Integer getIdInstruccionAcreditacion() { return idInstruccionAcreditacion; }
    public String getNumeroOperacion() { return numeroOperacion; }
    public void setNumeroOperacion(String numeroOperacion) { this.numeroOperacion = numeroOperacion; }
    public Integer getIdCuenta() { return idCuenta; }
    public void setIdCuenta(Integer idCuenta) { this.idCuenta = idCuenta; }
    public String getIdempotenciaKey() { return idempotenciaKey; }
    public void setIdempotenciaKey(String idempotenciaKey) { this.idempotenciaKey = idempotenciaKey; }
    public BigDecimal getMonto() { return monto; }
    public void setMonto(BigDecimal monto) { this.monto = monto; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public OffsetDateTime getRegistradoEn() { return registradoEn; }
    public void setRegistradoEn(OffsetDateTime registradoEn) { this.registradoEn = registradoEn; }
    public UUID getUuidInstruccion() { return uuidInstruccion; }
    public void setUuidInstruccion(UUID uuidInstruccion) { this.uuidInstruccion = uuidInstruccion; }
    public Integer getIdMovimiento() { return idMovimiento; }
    public void setIdMovimiento(Integer idMovimiento) { this.idMovimiento = idMovimiento; }
    public UUID getUuidTransaccion() { return uuidTransaccion; }
    public void setUuidTransaccion(UUID uuidTransaccion) { this.uuidTransaccion = uuidTransaccion; }
    public String getRespuesta() { return respuesta; }
    public void setRespuesta(String respuesta) { this.respuesta = respuesta; }
    public String getUltimoError() { return ultimoError; }
    public void setUltimoError(String ultimoError) { this.ultimoError = ultimoError; }
    public LocalDate getFechaNegocio() { return fechaNegocio; }
    public void setFechaNegocio(LocalDate fechaNegocio) { this.fechaNegocio = fechaNegocio; }
    public String getUsuarioCreacion() { return usuarioCreacion; }
    public void setUsuarioCreacion(String usuarioCreacion) { this.usuarioCreacion = usuarioCreacion; }
    public OffsetDateTime getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(OffsetDateTime fechaCreacion) { this.fechaCreacion = fechaCreacion; }
}
