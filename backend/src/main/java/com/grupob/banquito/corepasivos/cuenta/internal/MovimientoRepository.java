package com.grupob.banquito.corepasivos.cuenta.internal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoRepository extends JpaRepository<Movimiento, Integer> {

    @EntityGraph(attributePaths = {"cuenta", "cuenta.cliente"})
    List<Movimiento> findByFechaMovimientoAndConceptoMovimientoAndCanalInOrderByIdMovimientoAsc(LocalDate fechaMovimiento,
            ConceptoMovimiento conceptoMovimiento, Collection<CanalMovimiento> canales);

    Page<Movimiento> findByCuentaIdCuentaOrderByFechaHoraMovimientoDescIdMovimientoDesc(Integer idCuenta, Pageable paginacion);
}
