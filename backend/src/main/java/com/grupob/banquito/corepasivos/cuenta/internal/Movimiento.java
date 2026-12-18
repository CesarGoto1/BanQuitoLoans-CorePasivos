package com.grupob.banquito.corepasivos.cuenta.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "movimientos", schema = "public")
public class Movimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idMovimiento")
    private Integer idMovimiento;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCuenta")
    private Cuenta cuenta;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "tipoMovimiento")
    private TipoMovimiento tipoMovimiento;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "conceptoMovimiento")
    private ConceptoMovimiento conceptoMovimiento;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    @Column(name = "montoMovimiento")
    private BigDecimal montoMovimiento;

    @NotNull
    @DecimalMin("0")
    @Digits(integer = 10, fraction = 2)
    @Column(name = "saldoPosterior")
    private BigDecimal saldoPosterior;

    @NotNull
    @Column(name = "fechaMovimiento")
    private LocalDate fechaMovimiento;

    @NotNull
    @Column(name = "fechaHoraMovimiento")
    private OffsetDateTime fechaHoraMovimiento;

    @NotNull
    @Column(name = "uuidTransaccion", updatable = false)
    private UUID uuidTransaccion;

    @Size(max = 20)
    @Column(name = "numeroOperacion")
    private String numeroOperacion;

    @Enumerated(EnumType.STRING)
    @Column(name = "canal")
    private CanalMovimiento canal;

    @Size(max = 100)
    @Column(name = "referencia")
    private String referencia;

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

    public Movimiento() {
    }

    public Movimiento(Integer idMovimiento) {
        this.idMovimiento = idMovimiento;
    }

    public Integer getIdMovimiento() {
        return idMovimiento;
    }

    public void setIdMovimiento(Integer idMovimiento) {
        this.idMovimiento = idMovimiento;
    }

    public Cuenta getCuenta() {
        return cuenta;
    }

    public void setCuenta(Cuenta cuenta) {
        this.cuenta = cuenta;
    }

    public TipoMovimiento getTipoMovimiento() {
        return tipoMovimiento;
    }

    public void setTipoMovimiento(TipoMovimiento tipoMovimiento) {
        this.tipoMovimiento = tipoMovimiento;
    }

    public ConceptoMovimiento getConceptoMovimiento() {
        return conceptoMovimiento;
    }

    public void setConceptoMovimiento(ConceptoMovimiento conceptoMovimiento) {
        this.conceptoMovimiento = conceptoMovimiento;
    }

    public BigDecimal getMontoMovimiento() {
        return montoMovimiento;
    }

    public void setMontoMovimiento(BigDecimal montoMovimiento) {
        this.montoMovimiento = montoMovimiento;
    }

    public BigDecimal getSaldoPosterior() {
        return saldoPosterior;
    }

    public void setSaldoPosterior(BigDecimal saldoPosterior) {
        this.saldoPosterior = saldoPosterior;
    }

    public LocalDate getFechaMovimiento() {
        return fechaMovimiento;
    }

    public void setFechaMovimiento(LocalDate fechaMovimiento) {
        this.fechaMovimiento = fechaMovimiento;
    }

    public OffsetDateTime getFechaHoraMovimiento() {
        return fechaHoraMovimiento;
    }

    public void setFechaHoraMovimiento(OffsetDateTime fechaHoraMovimiento) {
        this.fechaHoraMovimiento = fechaHoraMovimiento;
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

    public CanalMovimiento getCanal() {
        return canal;
    }

    public void setCanal(CanalMovimiento canal) {
        this.canal = canal;
    }

    public String getReferencia() {
        return referencia;
    }

    public void setReferencia(String referencia) {
        this.referencia = referencia;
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
