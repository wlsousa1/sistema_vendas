package com.willian.sistema_vendas.dto;

import java.math.BigDecimal;

import com.willian.sistema_vendas.entities.ItemVenda;

public record ItemVendaResponse(Long produtoId, String produtoCodigo, String produtoNome, Integer quantidade,
		BigDecimal precoUnitario, BigDecimal subtotal) {

	public static ItemVendaResponse de(ItemVenda item) {
		return new ItemVendaResponse(item.getProduto().getId(), item.getProduto().getCodigo(),
				item.getProduto().getNome(), item.getQuantidade(), item.getPrecoUnitario(), item.getSubtotal());
	}
}
