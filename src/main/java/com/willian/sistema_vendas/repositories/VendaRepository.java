package com.willian.sistema_vendas.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.willian.sistema_vendas.entities.Venda;

public interface VendaRepository extends JpaRepository<Venda, Long> {

	// Traz o vendedor junto na mesma consulta (evita uma consulta extra por venda)
	@EntityGraph(attributePaths = "vendedor")
	List<Venda> findAllByOrderByIdDesc();

	@EntityGraph(attributePaths = "vendedor")
	List<Venda> findByVendedorIdOrderByIdDesc(Long vendedorId);

	boolean existsByVendedorId(Long vendedorId);
}
