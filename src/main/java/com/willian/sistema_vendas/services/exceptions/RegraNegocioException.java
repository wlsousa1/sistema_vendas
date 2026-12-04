package com.willian.sistema_vendas.services.exceptions;

/** Lançada quando uma operação viola uma regra de negócio do sistema. Vira HTTP 422. */
public class RegraNegocioException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public RegraNegocioException(String mensagem) {
		super(mensagem);
	}
}
