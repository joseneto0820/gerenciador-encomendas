package br.com.gerenciador.gerenciadorencomendas.internal.cliente.repository;

import br.com.gerenciador.gerenciadorencomendas.internal.cliente.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
}
