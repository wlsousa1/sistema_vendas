package com.willian.sistema_vendas.controllers.exceptions;

/** Um campo que não passou na validação e o motivo. */
public record CampoErro(String campo, String mensagem) {
}
