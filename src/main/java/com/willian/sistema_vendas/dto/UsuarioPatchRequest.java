package com.willian.sistema_vendas.dto;

import com.willian.sistema_vendas.entities.enums.Perfil;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Atualização parcial (PATCH): só os campos enviados são alterados; os que vierem nulos são mantidos. */
public record UsuarioPatchRequest(

		@Schema(example = "Ana Souza Lima")
		@Size(min = 3, max = 100, message = "O nome deve ter entre 3 e 100 caracteres")
		@Pattern(regexp = ".*\\S.*", message = "O nome não pode ficar em branco")
		String nome,

		@Email(message = "E-mail inválido")
		@Size(max = 120, message = "O e-mail deve ter no máximo 120 caracteres")
		@Pattern(regexp = ".*\\S.*", message = "O e-mail não pode ficar em branco")
		String email,

		@Size(min = 6, max = 50, message = "A senha deve ter entre 6 e 50 caracteres")
		String senha,

		Perfil perfil,

		@Schema(example = "false")
		Boolean ativo) {
}
