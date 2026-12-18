package com.grupob.banquito.corepasivos.cuenta.internal;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CuentaRepository extends JpaRepository<Cuenta, Integer> {

    List<Cuenta> findByClienteIdClienteOrderByIdCuentaAsc(Integer idCliente);

    List<Cuenta> findByClienteIdClienteAndEstadoCuentaOrderByIdCuentaAsc(Integer idCliente, EstadoCuenta estadoCuenta);

    List<Cuenta> findByEstadoCuentaOrderByIdCuentaAsc(EstadoCuenta estadoCuenta);

    @EntityGraph(attributePaths = "cliente")
    Optional<Cuenta> findByNumeroCuenta(String numeroCuenta);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cuenta c join fetch c.cliente where c.idCuenta = :idCuenta")
    Optional<Cuenta> findByIdParaActualizacion(@Param("idCuenta") Integer idCuenta);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cuenta c join fetch c.cliente where c.numeroCuenta = :numeroCuenta")
    Optional<Cuenta> findByNumeroCuentaParaActualizacion(@Param("numeroCuenta") String numeroCuenta);
}
