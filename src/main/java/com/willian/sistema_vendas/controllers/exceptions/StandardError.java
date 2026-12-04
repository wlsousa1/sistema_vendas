package com.willian.sistema_vendas.controllers.exceptions;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Formato padrão de todas as respostas de erro da API. */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record StandardError(Instant timestamp, Integer status, String erro, String mensagem, String caminho,
		List<CampoErro> campos) {

	public StandardError(Instant timestamp, Integer status, String erro, String mensagem, String caminho) {
		this(timestamp, status, erro, mensagem, caminho, List.of());
	}
}
