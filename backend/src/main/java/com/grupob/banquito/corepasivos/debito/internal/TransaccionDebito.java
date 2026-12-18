package com.grupob.banquito.corepasivos.debito.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "transaccionesDebito", schema = "public")
public class TransaccionDebito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idTransaccionDebito")
    private Integer idTransaccionDebito;

    @NotNull
    @Column(name = "uuidTransaccion", updatable = false)
    private UUID uuidTransaccion;

    @NotNull
    @Size(max = 20)
    @Column(name = "numeroOperacion")
    private String numeroOperacion;

    @NotNull
    @Size(max = 10)
    @Column(name = "cedulaCliente")
    private String cedulaCliente;

    @NotNull
    @Size(max = 20)
    @Column(name = "numeroCuentaPrincipal")
    private String numeroCuentaPrincipal;

    @NotNull
    @Size(max = 120)
    @Column(name = "idempotenciaKey", updatable = false)
    private String idempotenciaKey;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    @Column(name = "montoSolicitado")
    private BigDecimal montoSolicitado;

    @NotNull
    @DecimalMin("0")
    @Digits(integer = 10, fraction = 2)
    @Column(name = "montoCobrado")
    private BigDecimal montoCobrado;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "estado")
    private EstadoTransaccionDebito estado;

    @NotNull
    @Column(name = "creadoEn", updatable = false)
    private OffsetDateTime creadoEn;

    @NotNull
    @Version
    @Column(name = "versionIntegridad")
    private Integer versionIntegridad;

    @NotNull
    @Column(name = "fechaNegocio")
    private LocalDate fechaNegocio;

    @NotNull
    @Size(max = 50)
    @Column(name = "usuarioCreacion", updatable = false)
    private String usuarioCreacion;

    @NotNull
    @Column(name = "fechaCreacion", updatable = false)
    private OffsetDateTime fechaCreacion;

    @Size(max = 50)
    @Column(name = "usuarioModificacion")
    private String usuarioModificacion;

    @Column(name = "fechaModificacion")
    private OffsetDateTime fechaModificacion;

    public TransaccionDebito() {
    }

    public TransaccionDebito(Integer idTransaccionDebito) {
        this.idTransaccionDebito = idTransaccionDebito;
    }

    public Integer getIdTransaccionDebito() {
        return idTransaccionDebito;
    }

    public void setIdTransaccionDebito(Integer idTransaccionDebito) {
        this.idTransaccionDebito = idTransaccionDebito;
    }

    public UUID getUuidTransaccion() {
        return uuidTransaccion;
    }

    public void setUuidTransaccion(UUID uuidTransaccion) {
        this.uuidTransaccion = uuidTransaccion;
    }

    public String getNumeroOperacion() {
        return numeroOperacion;
    }

    public void setNumeroOperacion(String numeroOperacion) {
        this.numeroOperacion = numeroOperacion;
    }

    public String getCedulaCliente() {
        return cedulaCliente;
    }

    public void setCedulaCliente(String cedulaCliente) {
        this.cedulaCliente = cedulaCliente;
    }

    public String getNumeroCuentaPrincipal() {
        return numeroCuentaPrincipal;
    }

    public void setNumeroCuentaPrincipal(String numeroCuentaPrincipal) {
        this.numeroCuentaPrincipal = numeroCuentaPrincipal;
    }

    public String getIdempotenciaKey() {
        return idempotenciaKey;
    }

    public void setIdempotenciaKey(String idempotenciaKey) {
        this.idempotenciaKey = idempotenciaKey;
    }

    public BigDecimal getMontoSolicitado() {
        return montoSolicitado;
    }

    public void setMontoSolicitado(BigDecimal montoSolicitado) {
        this.montoSolicitado = montoSolicitado;
    }

    public BigDecimal getMontoCobrado() {
        return montoCobrado;
    }

    public void setMontoCobrado(BigDecimal montoCobrado) {
        this.montoCobrado = montoCobrado;
    }

    public EstadoTransaccionDebito getEstado() {
        return estado;
    }

    public void setEstado(EstadoTransaccionDebito estado) {
        this.estado = estado;
    }

    public OffsetDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(OffsetDateTime creadoEn) {
        this.creadoEn = creadoEn;
    }

    public Integer getVersionIntegridad() {
        return versionIntegridad;
    }

    public void setVersionIntegridad(Integer versionIntegridad) {
        this.versionIntegridad = versionIntegridad;
    }

    public LocalDate getFechaNegocio() {
        return fechaNegocio;
    }

    public void setFechaNegocio(LocalDate fechaNegocio) {
        this.fechaNegocio = fechaNegocio;
    }

    public String getUsuarioCreacion() {
        return usuarioCreacion;
    }

    public void setUsuarioCreacion(String usuarioCreacion) {
        this.usuarioCreacion = usuarioCreacion;
    }

    public OffsetDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(OffsetDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public String getUsuarioModificacion() {
        return usuarioModificacion;
    }

    public void setUsuarioModificacion(String usuarioModificacion) {
        this.usuarioModificacion = usuarioModificacion;
    }

    public OffsetDateTime getFechaModificacion() {
        return fechaModificacion;
    }

    public void setFechaModificacion(OffsetDateTime fechaModificacion) {
        this.fechaModificacion = fechaModificacion;
    }
}
