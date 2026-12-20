package com.grupob.banquito.corepasivos.cuenta.internal;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstruccionAcreditacionRepository extends JpaRepository<InstruccionAcreditacion, Integer> {

    Optional<InstruccionAcreditacion> findByIdempotenciaKey(String idempotenciaKey);
}
