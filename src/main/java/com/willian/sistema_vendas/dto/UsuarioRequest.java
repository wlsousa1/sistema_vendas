package com.willian.sistema_vendas.dto;

import com.willian.sistema_vendas.entities.enums.Perfil;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Dados para cadastrar (POST) ou substituir (PUT) um usuário. Todos os campos são obrigatórios, menos "ativo". */
public record UsuarioRequest(

		@Schema(example = "Ana Souza")
		@NotBlank(message = "O nome é obrigatório")
		@Size(min = 3, max = 100, message = "O nome deve ter entre 3 e 100 caracteres")
		String nome,

		@Schema(example = "ana@vendas.com")
		@NotBlank(message = "O e-mail é obrigatório")
		@Email(message = "E-mail inválido")
		@Size(max = 120, message = "O e-mail deve ter no máximo 120 caracteres")
		String email,

		@Schema(example = "senha123")
		@NotBlank(message = "A senha é obrigatória")
		@Size(min = 6, max = 50, message = "A senha deve ter entre 6 e 50 caracteres")
		String senha,

		@Schema(example = "VENDEDOR")
		@NotNull(message = "O perfil é obrigatório (ADMIN ou VENDEDOR)")
		Perfil perfil,

		@Schema(example = "true", description = "Opcional; se não for informado, o usuário fica ativo")
		Boolean ativo) {
}
