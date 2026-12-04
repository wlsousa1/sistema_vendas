package com.willian.sistema_vendas.dto;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Atualização parcial (PATCH): só os campos enviados são alterados; os que vierem nulos são mantidos. */
public record ProdutoPatchRequest(

		@Size(max = 30, message = "O código deve ter no máximo 30 caracteres")
		@Pattern(regexp = ".*\\S.*", message = "O código não pode ficar em branco")
		String codigo,

		@Size(min = 2, max = 120, message = "O nome deve ter entre 2 e 120 caracteres")
		@Pattern(regexp = ".*\\S.*", message = "O nome não pode ficar em branco")
		String nome,

		@Size(max = 500, message = "A descrição deve ter no máximo 500 caracteres")
		String descricao,

		@Schema(example = "229.90")
		@DecimalMin(value = "0.01", message = "O preço deve ser maior que zero")
		@Digits(integer = 8, fraction = 2, message = "O preço deve ter no máximo 8 dígitos inteiros e 2 decimais")
		BigDecimal preco,

		@Schema(example = "30")
		@PositiveOrZero(message = "A quantidade em estoque não pode ser negativa")
		Integer quantidadeEstoque,

		Boolean ativo) {
}
