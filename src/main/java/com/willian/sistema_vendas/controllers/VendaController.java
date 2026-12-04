package com.willian.sistema_vendas.controllers;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.willian.sistema_vendas.dto.VendaPatchRequest;
import com.willian.sistema_vendas.dto.VendaRequest;
import com.willian.sistema_vendas.dto.VendaResponse;
import com.willian.sistema_vendas.services.VendaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * O usuário autenticado (Authentication) é passado ao service: ele é o vendedor das vendas novas
 * e define quais vendas podem ser vistas/alteradas.
 */
@RestController
@RequestMapping("/vendas")
@Tag(name = "Vendas", description = "Registro de vendas com itens, baixa e devolução de estoque")
public class VendaController {

	private final VendaService service;

	public VendaController(VendaService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(summary = "Listar vendas",
			description = "ADMIN vê todas as vendas; VENDEDOR vê apenas as próprias. Mais recentes primeiro.")
	public ResponseEntity<List<VendaResponse>> findAll(Authentication auth) {
		return ResponseEntity.ok(service.findAll(auth.getName()));
	}

	@GetMapping("/{id}")
	@Operation(summary = "Buscar venda por ID",
			description = "Retorna a venda com seus itens. 404 se não existir; 403 se for de outro vendedor.")
	public ResponseEntity<VendaResponse> findById(@PathVariable Long id, Authentication auth) {
		return ResponseEntity.ok(service.findById(id, auth.getName()));
	}

	@PostMapping
	@Operation(summary = "Registrar venda",
			description = "Registra uma venda para o usuário autenticado. Para cada item, o produto precisa "
					+ "existir, estar ativo e ter estoque suficiente; o estoque é baixado e o preço é copiado do "
					+ "produto. O desconto não pode passar do subtotal. Retorna 201 com o cabeçalho Location.")
	public ResponseEntity<VendaResponse> insert(@Valid @RequestBody VendaRequest dto, Authentication auth) {
		VendaResponse nova = service.insert(dto, auth.getName());
		URI uri = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(nova.id())
				.toUri();
		return ResponseEntity.created(uri).body(nova);
	}

	@PutMapping("/{id}")
	@Operation(summary = "Atualizar venda (completa)",
			description = "Substitui todos os dados e itens da venda: o estoque dos itens antigos é devolvido e "
					+ "o dos novos é baixado. Venda cancelada não pode ser alterada (422).")
	public ResponseEntity<VendaResponse> update(@PathVariable Long id, @Valid @RequestBody VendaRequest dto,
			Authentication auth) {
		return ResponseEntity.ok(service.update(id, dto, auth.getName()));
	}

	@PatchMapping("/{id}")
	@Operation(summary = "Atualizar venda (parcial)",
			description = "Altera só os campos enviados (formaPagamento, nomeCliente, desconto, observacao); os "
					+ "demais são preservados. Os itens só mudam pelo PUT.")
	public ResponseEntity<VendaResponse> patch(@PathVariable Long id, @Valid @RequestBody VendaPatchRequest dto,
			Authentication auth) {
		return ResponseEntity.ok(service.patch(id, dto, auth.getName()));
	}

	@PatchMapping("/{id}/cancelar")
	@Operation(summary = "Cancelar venda",
			description = "Muda o status para CANCELADA e devolve os itens ao estoque. A venda continua no "
					+ "histórico. Uma venda já cancelada não pode ser cancelada de novo (422).")
	public ResponseEntity<VendaResponse> cancelar(@PathVariable Long id, Authentication auth) {
		return ResponseEntity.ok(service.cancelar(id, auth.getName()));
	}

	@DeleteMapping("/{id}")
	@Operation(summary = "Excluir venda",
			description = "Apaga a venda e seus itens. Se ela não estava cancelada, os itens voltam ao estoque. "
					+ "Perfil: ADMIN.")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}
}
