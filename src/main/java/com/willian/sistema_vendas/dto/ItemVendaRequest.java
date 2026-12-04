package com.willian.sistema_vendas.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ItemVendaRequest(

		@Schema(example = "1")
		@NotNull(message = "O id do produto é obrigatório")
		Long produtoId,

		@Schema(example = "2")
		@NotNull(message = "A quantidade é obrigatória")
		@Positive(message = "A quantidade deve ser maior que zero")
		Integer quantidade) {
}
