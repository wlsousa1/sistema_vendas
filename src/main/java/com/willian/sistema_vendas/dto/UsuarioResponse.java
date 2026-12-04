package com.willian.sistema_vendas.dto;

import java.time.LocalDateTime;

import com.willian.sistema_vendas.entities.Usuario;
import com.willian.sistema_vendas.entities.enums.Perfil;

/** Resposta da API para usuário. Não tem o campo senha: a senha nunca sai da API. */
public record UsuarioResponse(Long id, String nome, String email, Perfil perfil, Boolean ativo,
		LocalDateTime dataCadastro) {

	public static UsuarioResponse de(Usuario usuario) {
		return new UsuarioResponse(usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getPerfil(),
				usuario.getAtivo(), usuario.getDataCadastro());
	}
}
