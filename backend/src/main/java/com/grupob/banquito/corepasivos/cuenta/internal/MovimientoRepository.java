package com.grupob.banquito.corepasivos.cuenta.internal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoRepository extends JpaRepository<Movimiento, Integer> {

    Page<Movimiento> findByCuentaIdCuentaOrderByFechaHoraMovimientoDescIdMovimientoDesc(Integer idCuenta, Pageable paginacion);
}
