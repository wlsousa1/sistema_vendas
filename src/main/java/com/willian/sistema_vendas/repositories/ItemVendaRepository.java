package com.willian.sistema_vendas.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import com.willian.sistema_vendas.entities.ItemVenda;

public interface ItemVendaRepository extends JpaRepository<ItemVenda, Long> {

	boolean existsByProdutoId(Long produtoId);
}
