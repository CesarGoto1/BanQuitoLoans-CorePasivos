package com.grupob.banquito.corepasivos.cuenta.internal;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SaldoDiarioRepository extends JpaRepository<SaldoDiario, Integer> {

    List<SaldoDiario> findByCuentaIdCuentaAndFechaBetweenOrderByFechaAsc(Integer idCuenta, LocalDate fechaDesde, LocalDate fechaHasta);

    Optional<SaldoDiario> findByCuentaIdCuentaAndFecha(Integer idCuenta, LocalDate fecha);
}
