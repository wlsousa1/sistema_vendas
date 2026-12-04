package com.willian.sistema_vendas.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.willian.sistema_vendas.entities.Produto;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

	List<Produto> findByNomeContainingIgnoreCaseOrderByNome(String nome);

	boolean existsByCodigoIgnoreCase(String codigo);

	boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);
}
