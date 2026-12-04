package com.willian.sistema_vendas.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.willian.sistema_vendas.entities.Venda;
import com.willian.sistema_vendas.entities.enums.FormaPagamento;
import com.willian.sistema_vendas.entities.enums.StatusVenda;

public record VendaResponse(Long id, LocalDateTime dataHora, VendedorResumo vendedor, String nomeCliente,
		FormaPagamento formaPagamento, StatusVenda status, BigDecimal subtotal, BigDecimal desconto,
		BigDecimal valorTotal, String observacao, List<ItemVendaResponse> itens) {

	public static VendaResponse de(Venda venda) {
		return new VendaResponse(venda.getId(), venda.getDataHora(), VendedorResumo.de(venda.getVendedor()),
				venda.getNomeCliente(), venda.getFormaPagamento(), venda.getStatus(), venda.getSubtotal(),
				venda.getDesconto(), venda.getValorTotal(), venda.getObservacao(),
				venda.getItens().stream().map(ItemVendaResponse::de).toList());
	}
}
