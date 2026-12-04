package com.willian.sistema_vendas.controllers.exceptions;

import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.willian.sistema_vendas.services.exceptions.AcessoNegadoException;
import com.willian.sistema_vendas.services.exceptions.RecursoNaoEncontradoException;
import com.willian.sistema_vendas.services.exceptions.RegraNegocioException;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Tratamento global de exceções: transforma cada erro em uma resposta JSON padronizada
 * ({@link StandardError}) com o código HTTP adequado.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	// 404 - registro não encontrado
	@ExceptionHandler(RecursoNaoEncontradoException.class)
	public ResponseEntity<StandardError> recursoNaoEncontrado(RecursoNaoEncontradoException e,
			HttpServletRequest request) {
		return resposta(HttpStatus.NOT_FOUND, "Recurso não encontrado", e.getMessage(), request);
	}

	// 422 - violação de regra de negócio
	@ExceptionHandler(RegraNegocioException.class)
	public ResponseEntity<StandardError> regraNegocio(RegraNegocioException e, HttpServletRequest request) {
		return resposta(HttpStatus.UNPROCESSABLE_CONTENT, "Regra de negócio violada", e.getMessage(), request);
	}

	// 403 - autenticado, mas sem direito sobre o registro
	@ExceptionHandler({ AcessoNegadoException.class, AccessDeniedException.class })
	public ResponseEntity<StandardError> acessoNegado(RuntimeException e, HttpServletRequest request) {
		return resposta(HttpStatus.FORBIDDEN, "Acesso negado", e.getMessage(), request);
	}

	// 400 - campos obrigatórios ou inválidos no corpo da requisição (@Valid)
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<StandardError> validacao(MethodArgumentNotValidException e, HttpServletRequest request) {
		List<CampoErro> campos = e.getBindingResult().getFieldErrors().stream()
				.map(f -> new CampoErro(f.getField(), f.getDefaultMessage()))
				.toList();
		HttpStatus status = HttpStatus.BAD_REQUEST;
		StandardError erro = new StandardError(Instant.now(), status.value(), "Erro de validação",
				"Um ou mais campos estão inválidos. Verifique a lista 'campos'.", request.getRequestURI(), campos);
		return ResponseEntity.status(status).body(erro);
	}

	// 400 - validação de parâmetros de método (ex.: elementos de lista)
	@ExceptionHandler(HandlerMethodValidationException.class)
	public ResponseEntity<StandardError> validacaoMetodo(HandlerMethodValidationException e,
			HttpServletRequest request) {
		List<CampoErro> campos = e.getAllErrors().stream()
				.map(err -> new CampoErro("parâmetro", err.getDefaultMessage()))
				.toList();
		HttpStatus status = HttpStatus.BAD_REQUEST;
		return ResponseEntity.status(status).body(new StandardError(Instant.now(), status.value(),
				"Erro de validação", "Um ou mais parâmetros estão inválidos.", request.getRequestURI(), campos));
	}

	// 400 - JSON malformado ou valor que não existe num enum (ex.: formaPagamento "BOLETO")
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<StandardError> corpoInvalido(HttpMessageNotReadableException e, HttpServletRequest request) {
		return resposta(HttpStatus.BAD_REQUEST, "Requisição inválida",
				"O corpo da requisição está ausente, malformado ou tem um valor inválido "
						+ "(verifique os tipos e os valores aceitos nos campos de lista fechada).",
				request);
	}

	// 400 - parâmetro de URL com tipo errado (ex.: /produtos/abc)
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<StandardError> tipoInvalido(MethodArgumentTypeMismatchException e,
			HttpServletRequest request) {
		return resposta(HttpStatus.BAD_REQUEST, "Requisição inválida",
				"O valor '" + e.getValue() + "' não é válido para o parâmetro '" + e.getName() + "'.", request);
	}

	// 409 - conflito no banco (ex.: chave única) ou edição simultânea do mesmo registro
	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<StandardError> integridade(DataIntegrityViolationException e, HttpServletRequest request) {
		return resposta(HttpStatus.CONFLICT, "Conflito de dados",
				"A operação viola uma restrição do banco de dados (registro duplicado ou em uso).", request);
	}

	@ExceptionHandler(OptimisticLockingFailureException.class)
	public ResponseEntity<StandardError> concorrencia(OptimisticLockingFailureException e,
			HttpServletRequest request) {
		return resposta(HttpStatus.CONFLICT, "Conflito de dados",
				"O registro foi alterado por outra operação ao mesmo tempo. Tente novamente.", request);
	}

	// 405 - método HTTP não suportado no endpoint
	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<StandardError> metodoNaoSuportado(HttpRequestMethodNotSupportedException e,
			HttpServletRequest request) {
		return resposta(HttpStatus.METHOD_NOT_ALLOWED, "Método não permitido",
				"O método " + e.getMethod() + " não é suportado neste endpoint.", request);
	}

	// 415 - corpo enviado sem Content-Type: application/json
	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<StandardError> tipoMidia(HttpMediaTypeNotSupportedException e, HttpServletRequest request) {
		return resposta(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de conteúdo não suportado",
				"Envie o corpo da requisição em JSON (Content-Type: application/json).", request);
	}

	// 404 - endpoint inexistente
	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<StandardError> rotaInexistente(NoResourceFoundException e, HttpServletRequest request) {
		return resposta(HttpStatus.NOT_FOUND, "Recurso não encontrado",
				"O endpoint " + request.getRequestURI() + " não existe.", request);
	}

	// 500 - qualquer erro não previsto
	@ExceptionHandler(Exception.class)
	public ResponseEntity<StandardError> erroInterno(Exception e, HttpServletRequest request) {
		log.error("Erro não tratado em {}", request.getRequestURI(), e);
		return resposta(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno",
				"Ocorreu um erro inesperado no servidor.", request);
	}

	private ResponseEntity<StandardError> resposta(HttpStatus status, String erro, String mensagem,
			HttpServletRequest request) {
		StandardError body = new StandardError(Instant.now(), status.value(), erro, mensagem,
				request.getRequestURI());
		return ResponseEntity.status(status).body(body);
	}
}
