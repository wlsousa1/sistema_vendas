package com.willian.sistema_vendas.controllers;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.willian.sistema_vendas.dto.ProdutoPatchRequest;
import com.willian.sistema_vendas.dto.ProdutoRequest;
import com.willian.sistema_vendas.dto.ProdutoResponse;
import com.willian.sistema_vendas.services.ProdutoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/produtos")
@Tag(name = "Produtos", description = "Catálogo de produtos e controle de estoque")
public class ProdutoController {

	private final ProdutoService service;

	public ProdutoController(ProdutoService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(summary = "Listar produtos",
			description = "Retorna todos os produtos. Com o parâmetro 'nome', filtra pelos que contêm o texto. "
					+ "Perfis: ADMIN e VENDEDOR.")
	public ResponseEntity<List<ProdutoResponse>> findAll(
			@Parameter(description = "Parte do nome do produto (opcional)", example = "mouse")
			@RequestParam(required = false) String nome) {
		return ResponseEntity.ok(service.findAll(nome));
	}

	@GetMapping("/{id}")
	@Operation(summary = "Buscar produto por ID",
			description = "Retorna um produto pelo ID, ou 404 se não existir. Perfis: ADMIN e VENDEDOR.")
	public ResponseEntity<ProdutoResponse> findById(@PathVariable Long id) {
		return ResponseEntity.ok(service.findById(id));
	}

	@PostMapping
	@Operation(summary = "Cadastrar produto",
			description = "Cadastra um produto. O código não pode se repetir (422). Retorna 201 com o "
					+ "cabeçalho Location. Perfil: ADMIN.")
	public ResponseEntity<ProdutoResponse> insert(@Valid @RequestBody ProdutoRequest dto) {
		ProdutoResponse novo = service.insert(dto);
		URI uri = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(novo.id())
				.toUri();
		return ResponseEntity.created(uri).body(novo);
	}

	@PutMapping("/{id}")
	@Operation(summary = "Atualizar produto (completo)",
			description = "Substitui todos os dados do produto; todos os campos obrigatórios devem ser enviados. "
					+ "Perfil: ADMIN.")
	public ResponseEntity<ProdutoResponse> update(@PathVariable Long id, @Valid @RequestBody ProdutoRequest dto) {
		return ResponseEntity.ok(service.update(id, dto));
	}

	@PatchMapping("/{id}")
	@Operation(summary = "Atualizar produto (parcial)",
			description = "Altera só os campos enviados; os demais são preservados. Ex.: {\"preco\": 199.90} ou "
					+ "{\"ativo\": false}. Perfil: ADMIN.")
	public ResponseEntity<ProdutoResponse> patch(@PathVariable Long id, @Valid @RequestBody ProdutoPatchRequest dto) {
		return ResponseEntity.ok(service.patch(id, dto));
	}

	@DeleteMapping("/{id}")
	@Operation(summary = "Excluir produto",
			description = "Exclui um produto que nunca foi vendido (204). Produto com vendas não pode ser "
					+ "excluído (422): desative-o com PATCH. Perfil: ADMIN.")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}
}
