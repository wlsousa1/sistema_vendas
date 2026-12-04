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

import com.willian.sistema_vendas.dto.UsuarioPatchRequest;
import com.willian.sistema_vendas.dto.UsuarioRequest;
import com.willian.sistema_vendas.dto.UsuarioResponse;
import com.willian.sistema_vendas.services.UsuarioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/usuarios")
@Tag(name = "Usuários", description = "Cadastro de usuários e perfis de acesso (somente ADMIN, exceto /usuarios/me)")
public class UsuarioController {

	private final UsuarioService service;

	public UsuarioController(UsuarioService service) {
		this.service = service;
	}

	@GetMapping("/me")
	@Operation(summary = "Meus dados",
			description = "Retorna os dados do usuário autenticado. Perfis: ADMIN e VENDEDOR.")
	public ResponseEntity<UsuarioResponse> me(Authentication auth) {
		return ResponseEntity.ok(service.findByEmail(auth.getName()));
	}

	@GetMapping
	@Operation(summary = "Listar usuários", description = "Retorna todos os usuários, sem as senhas. Perfil: ADMIN.")
	public ResponseEntity<List<UsuarioResponse>> findAll() {
		return ResponseEntity.ok(service.findAll());
	}

	@GetMapping("/{id}")
	@Operation(summary = "Buscar usuário por ID",
			description = "Retorna um usuário pelo ID, ou 404 se não existir. Perfil: ADMIN.")
	public ResponseEntity<UsuarioResponse> findById(@PathVariable Long id) {
		return ResponseEntity.ok(service.findById(id));
	}

	@PostMapping
	@Operation(summary = "Cadastrar usuário",
			description = "Cadastra um usuário com perfil ADMIN ou VENDEDOR. A senha é gravada com BCrypt e "
					+ "nunca é devolvida. O e-mail não pode se repetir (422). Perfil: ADMIN.")
	public ResponseEntity<UsuarioResponse> insert(@Valid @RequestBody UsuarioRequest dto) {
		UsuarioResponse novo = service.insert(dto);
		URI uri = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(novo.id())
				.toUri();
		return ResponseEntity.created(uri).body(novo);
	}

	@PutMapping("/{id}")
	@Operation(summary = "Atualizar usuário (completo)",
			description = "Substitui todos os dados do usuário, inclusive a senha. Perfil: ADMIN.")
	public ResponseEntity<UsuarioResponse> update(@PathVariable Long id, @Valid @RequestBody UsuarioRequest dto,
			Authentication auth) {
		return ResponseEntity.ok(service.update(id, dto, auth.getName()));
	}

	@PatchMapping("/{id}")
	@Operation(summary = "Atualizar usuário (parcial)",
			description = "Altera só os campos enviados; os demais são preservados. Ex.: {\"ativo\": false} "
					+ "desativa o usuário, que deixa de conseguir entrar. Perfil: ADMIN.")
	public ResponseEntity<UsuarioResponse> patch(@PathVariable Long id, @Valid @RequestBody UsuarioPatchRequest dto,
			Authentication auth) {
		return ResponseEntity.ok(service.patch(id, dto, auth.getName()));
	}

	@DeleteMapping("/{id}")
	@Operation(summary = "Excluir usuário",
			description = "Exclui um usuário sem vendas (204). Não é possível excluir a si mesmo nem um usuário "
					+ "com vendas registradas (422). Perfil: ADMIN.")
	public ResponseEntity<Void> delete(@PathVariable Long id, Authentication auth) {
		service.delete(id, auth.getName());
		return ResponseEntity.noContent().build();
	}
}
