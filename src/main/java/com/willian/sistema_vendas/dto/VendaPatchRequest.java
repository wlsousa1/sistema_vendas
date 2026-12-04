package com.willian.sistema_vendas.dto;

import java.math.BigDecimal;

import com.willian.sistema_vendas.entities.enums.FormaPagamento;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Atualização parcial (PATCH) dos dados da venda: só os campos enviados são alterados.
 * Os itens só mudam pelo PUT, e o cancelamento tem endpoint próprio.
 */
public record VendaPatchRequest(

		@Schema(example = "CARTAO_CREDITO")
		FormaPagamento formaPagamento,

		@Size(max = 100, message = "O nome do cliente deve ter no máximo 100 caracteres")
		String nomeCliente,

		@Schema(example = "5.00")
		@PositiveOrZero(message = "O desconto não pode ser negativo")
		@Digits(integer = 10, fraction = 2, message = "O desconto deve ter no máximo 2 casas decimais")
		BigDecimal desconto,

		@Size(max = 255, message = "A observação deve ter no máximo 255 caracteres")
		String observacao) {
}
