package com.willian.sistema_vendas.dto;

import com.willian.sistema_vendas.entities.Usuario;

/** Dados resumidos do vendedor dentro da resposta de uma venda (sem e-mail e sem senha). */
public record VendedorResumo(Long id, String nome) {

	public static VendedorResumo de(Usuario usuario) {
		return new VendedorResumo(usuario.getId(), usuario.getNome());
	}
}
