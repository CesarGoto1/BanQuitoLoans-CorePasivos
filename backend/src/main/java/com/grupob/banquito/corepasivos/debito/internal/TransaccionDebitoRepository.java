package com.grupob.banquito.corepasivos.debito.internal;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaccionDebitoRepository extends JpaRepository<TransaccionDebito, Integer> {

    Optional<TransaccionDebito> findByIdempotenciaKey(String idempotenciaKey);

    Optional<TransaccionDebito> findByUuidTransaccion(UUID uuidTransaccion);
}
