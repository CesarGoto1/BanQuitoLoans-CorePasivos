package com.grupob.banquito.corepasivos.cuenta.internal;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Integer> {

    Optional<Cliente> findByCedulaCliente(String cedulaCliente);
}
