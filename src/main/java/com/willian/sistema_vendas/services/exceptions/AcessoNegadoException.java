package com.willian.sistema_vendas.services.exceptions;

/**
 * Lançada quando o usuário está autenticado, mas tenta mexer em um registro que não é dele
 * (ex.: um vendedor tentando alterar a venda de outro vendedor). Vira HTTP 403.
 */
public class AcessoNegadoException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public AcessoNegadoException(String mensagem) {
		super(mensagem);
	}
}
