package com.willian.sistema_vendas.services;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.willian.sistema_vendas.dto.UsuarioPatchRequest;
import com.willian.sistema_vendas.dto.UsuarioRequest;
import com.willian.sistema_vendas.dto.UsuarioResponse;
import com.willian.sistema_vendas.entities.Usuario;
import com.willian.sistema_vendas.entities.enums.Perfil;
import com.willian.sistema_vendas.repositories.UsuarioRepository;
import com.willian.sistema_vendas.repositories.VendaRepository;
import com.willian.sistema_vendas.services.exceptions.RecursoNaoEncontradoException;
import com.willian.sistema_vendas.services.exceptions.RegraNegocioException;

@Service
public class UsuarioService {

	private final UsuarioRepository repository;
	private final VendaRepository vendaRepository;
	private final PasswordEncoder passwordEncoder;

	public UsuarioService(UsuarioRepository repository, VendaRepository vendaRepository,
			PasswordEncoder passwordEncoder) {
		this.repository = repository;
		this.vendaRepository = vendaRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional(readOnly = true)
	public List<UsuarioResponse> findAll() {
		return repository.findAll(Sort.by("id")).stream().map(UsuarioResponse::de).toList();
	}

	@Transactional(readOnly = true)
	public UsuarioResponse findById(Long id) {
		return UsuarioResponse.de(buscarEntidade(id));
	}

	@Transactional(readOnly = true)
	public UsuarioResponse findByEmail(String email) {
		return UsuarioResponse.de(buscarPorEmail(email));
	}

	@Transactional
	public UsuarioResponse insert(UsuarioRequest dto) {
		String email = normalizarEmail(dto.email());
		if (repository.existsByEmailIgnoreCase(email)) {
			throw new RegraNegocioException("Já existe um usuário cadastrado com o e-mail " + email + ".");
		}
		Usuario usuario = new Usuario();
		usuario.setNome(dto.nome().trim());
		usuario.setEmail(email);
		usuario.setSenha(passwordEncoder.encode(dto.senha()));
		usuario.setPerfil(dto.perfil());
		usuario.setAtivo(dto.ativo() == null ? true : dto.ativo());
		return UsuarioResponse.de(repository.save(usuario));
	}

	@Transactional
	public UsuarioResponse update(Long id, UsuarioRequest dto, String emailLogado) {
		Usuario usuario = buscarEntidade(id);
		String email = normalizarEmail(dto.email());
		validarEmailUnico(email, id);
		boolean ativo = dto.ativo() == null ? true : dto.ativo();
		validarAlteracaoDaPropriaConta(usuario, emailLogado, dto.perfil(), ativo);

		usuario.setNome(dto.nome().trim());
		usuario.setEmail(email);
		usuario.setSenha(passwordEncoder.encode(dto.senha()));
		usuario.setPerfil(dto.perfil());
		usuario.setAtivo(ativo);
		return UsuarioResponse.de(repository.save(usuario));
	}

	@Transactional
	public UsuarioResponse patch(Long id, UsuarioPatchRequest dto, String emailLogado) {
		Usuario usuario = buscarEntidade(id);
		Perfil novoPerfil = dto.perfil() != null ? dto.perfil() : usuario.getPerfil();
		boolean novoAtivo = dto.ativo() != null ? dto.ativo() : usuario.getAtivo();
		validarAlteracaoDaPropriaConta(usuario, emailLogado, novoPerfil, novoAtivo);

		// Só altera o que veio preenchido; o resto é preservado
		if (dto.nome() != null) {
			usuario.setNome(dto.nome().trim());
		}
		if (dto.email() != null) {
			String email = normalizarEmail(dto.email());
			validarEmailUnico(email, id);
			usuario.setEmail(email);
		}
		if (dto.senha() != null) {
			usuario.setSenha(passwordEncoder.encode(dto.senha()));
		}
		usuario.setPerfil(novoPerfil);
		usuario.setAtivo(novoAtivo);
		return UsuarioResponse.de(repository.save(usuario));
	}

	@Transactional
	public void delete(Long id, String emailLogado) {
		Usuario usuario = buscarEntidade(id);
		if (usuario.getEmail().equalsIgnoreCase(emailLogado)) {
			throw new RegraNegocioException("Você não pode excluir o seu próprio usuário.");
		}
		if (vendaRepository.existsByVendedorId(id)) {
			throw new RegraNegocioException("O usuário " + usuario.getNome()
					+ " possui vendas registradas e não pode ser excluído. Desative-o com PATCH {\"ativo\": false}.");
		}
		repository.delete(usuario);
	}

	// ---------- métodos usados por outros services ----------

	@Transactional(readOnly = true)
	public Usuario buscarPorEmail(String email) {
		return repository.findByEmailIgnoreCase(email)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado. E-mail: " + email));
	}

	// ---------- regras auxiliares ----------

	private Usuario buscarEntidade(Long id) {
		return repository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", id));
	}

	private void validarEmailUnico(String email, Long id) {
		if (repository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
			throw new RegraNegocioException("Já existe outro usuário cadastrado com o e-mail " + email + ".");
		}
	}

	/** Impede que o administrador logado tire o próprio acesso (e fique trancado fora do sistema). */
	private void validarAlteracaoDaPropriaConta(Usuario usuario, String emailLogado, Perfil perfil, boolean ativo) {
		if (!usuario.getEmail().equalsIgnoreCase(emailLogado)) {
			return;
		}
		if (!ativo) {
			throw new RegraNegocioException("Você não pode desativar o seu próprio usuário.");
		}
		if (usuario.isAdmin() && perfil != Perfil.ADMIN) {
			throw new RegraNegocioException("Você não pode remover o seu próprio perfil de administrador.");
		}
	}

	private String normalizarEmail(String email) {
		return email.trim().toLowerCase();
	}
}
