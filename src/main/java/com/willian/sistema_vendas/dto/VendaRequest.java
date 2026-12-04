package com.willian.sistema_vendas.dto;

import java.math.BigDecimal;
import java.util.List;

import com.willian.sistema_vendas.entities.enums.FormaPagamento;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Dados para registrar (POST) ou substituir (PUT) uma venda.
 * O vendedor é sempre o usuário autenticado; o preço vem do cadastro do produto.
 */
public record VendaRequest(

		@Schema(example = "PIX")
		@NotNull(message = "A forma de pagamento é obrigatória (DINHEIRO, PIX, CARTAO_DEBITO ou CARTAO_CREDITO)")
		FormaPagamento formaPagamento,

		@Schema(example = "Carlos Pereira")
		@Size(max = 100, message = "O nome do cliente deve ter no máximo 100 caracteres")
		String nomeCliente,

		@Schema(example = "10.00", description = "Desconto em reais; opcional (padrão 0)")
		@PositiveOrZero(message = "O desconto não pode ser negativo")
		@Digits(integer = 10, fraction = 2, message = "O desconto deve ter no máximo 2 casas decimais")
		BigDecimal desconto,

		@Schema(example = "Entregar na loja")
		@Size(max = 255, message = "A observação deve ter no máximo 255 caracteres")
		String observacao,

		@NotEmpty(message = "A venda deve ter pelo menos um item")
		List<@Valid @NotNull(message = "O item não pode ser nulo") ItemVendaRequest> itens) {
}
