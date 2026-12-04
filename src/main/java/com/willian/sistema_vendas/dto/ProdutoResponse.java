package com.willian.sistema_vendas.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.willian.sistema_vendas.entities.Produto;

public record ProdutoResponse(Long id, String codigo, String nome, String descricao, BigDecimal preco,
		Integer quantidadeEstoque, Boolean ativo, LocalDateTime dataCadastro) {

	public static ProdutoResponse de(Produto produto) {
		return new ProdutoResponse(produto.getId(), produto.getCodigo(), produto.getNome(), produto.getDescricao(),
				produto.getPreco(), produto.getQuantidadeEstoque(), produto.getAtivo(), produto.getDataCadastro());
	}
}
