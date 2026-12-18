package com.grupob.banquito.corepasivos.debito.internal;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetalleDebitoCuentaRepository extends JpaRepository<DetalleDebitoCuenta, Integer> {

    List<DetalleDebitoCuenta> findByTransaccionIdTransaccionDebitoOrderByIdDetalleDebitoCuentaAsc(Integer idTransaccionDebito);
}
