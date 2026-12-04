package com.willian.sistema_vendas.dto;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Dados para cadastrar (POST) ou substituir (PUT) um produto. */
public record ProdutoRequest(

		@Schema(example = "TEC-010")
		@NotBlank(message = "O código é obrigatório")
		@Size(max = 30, message = "O código deve ter no máximo 30 caracteres")
		String codigo,

		@Schema(example = "Teclado Mecânico ABNT2")
		@NotBlank(message = "O nome é obrigatório")
		@Size(min = 2, max = 120, message = "O nome deve ter entre 2 e 120 caracteres")
		String nome,

		@Schema(example = "Teclado mecânico com switches azuis e iluminação RGB")
		@Size(max = 500, message = "A descrição deve ter no máximo 500 caracteres")
		String descricao,

		@Schema(example = "249.90")
		@NotNull(message = "O preço é obrigatório")
		@DecimalMin(value = "0.01", message = "O preço deve ser maior que zero")
		@Digits(integer = 8, fraction = 2, message = "O preço deve ter no máximo 8 dígitos inteiros e 2 decimais")
		BigDecimal preco,

		@Schema(example = "15")
		@NotNull(message = "A quantidade em estoque é obrigatória")
		@PositiveOrZero(message = "A quantidade em estoque não pode ser negativa")
		Integer quantidadeEstoque,

		@Schema(example = "true", description = "Opcional; se não for informado, o produto fica ativo")
		Boolean ativo) {
}
