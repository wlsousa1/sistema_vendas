package com.willian.sistema_vendas.services.exceptions;

/** Lançada quando um registro buscado pelo ID (ou e-mail) não existe. Vira HTTP 404. */
public class RecursoNaoEncontradoException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public RecursoNaoEncontradoException(String recurso, Object id) {
		super(recurso + " não encontrado(a). Id: " + id);
	}

	public RecursoNaoEncontradoException(String mensagem) {
		super(mensagem);
	}
}
