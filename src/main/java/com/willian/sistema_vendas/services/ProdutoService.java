package com.willian.sistema_vendas.services;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.willian.sistema_vendas.dto.ProdutoPatchRequest;
import com.willian.sistema_vendas.dto.ProdutoRequest;
import com.willian.sistema_vendas.dto.ProdutoResponse;
import com.willian.sistema_vendas.entities.Produto;
import com.willian.sistema_vendas.repositories.ItemVendaRepository;
import com.willian.sistema_vendas.repositories.ProdutoRepository;
import com.willian.sistema_vendas.services.exceptions.RecursoNaoEncontradoException;
import com.willian.sistema_vendas.services.exceptions.RegraNegocioException;

@Service
public class ProdutoService {

	private final ProdutoRepository repository;
	private final ItemVendaRepository itemVendaRepository;

	public ProdutoService(ProdutoRepository repository, ItemVendaRepository itemVendaRepository) {
		this.repository = repository;
		this.itemVendaRepository = itemVendaRepository;
	}

	@Transactional(readOnly = true)
	public List<ProdutoResponse> findAll(String nome) {
		List<Produto> produtos = (nome == null || nome.isBlank())
				? repository.findAll(Sort.by("id"))
				: repository.findByNomeContainingIgnoreCaseOrderByNome(nome.trim());
		return produtos.stream().map(ProdutoResponse::de).toList();
	}

	@Transactional(readOnly = true)
	public ProdutoResponse findById(Long id) {
		return ProdutoResponse.de(buscarEntidade(id));
	}

	@Transactional
	public ProdutoResponse insert(ProdutoRequest dto) {
		String codigo = normalizarCodigo(dto.codigo());
		if (repository.existsByCodigoIgnoreCase(codigo)) {
			throw new RegraNegocioException("Já existe um produto cadastrado com o código " + codigo + ".");
		}
		Produto produto = new Produto();
		copiarDados(dto, produto, codigo);
		return ProdutoResponse.de(repository.save(produto));
	}

	@Transactional
	public ProdutoResponse update(Long id, ProdutoRequest dto) {
		Produto produto = buscarEntidade(id);
		String codigo = normalizarCodigo(dto.codigo());
		validarCodigoUnico(codigo, id);
		copiarDados(dto, produto, codigo);
		return ProdutoResponse.de(repository.save(produto));
	}

	@Transactional
	public ProdutoResponse patch(Long id, ProdutoPatchRequest dto) {
		Produto produto = buscarEntidade(id);
		// Só altera o que veio preenchido; o resto é preservado
		if (dto.codigo() != null) {
			String codigo = normalizarCodigo(dto.codigo());
			validarCodigoUnico(codigo, id);
			produto.setCodigo(codigo);
		}
		if (dto.nome() != null) {
			produto.setNome(dto.nome().trim());
		}
		if (dto.descricao() != null) {
			produto.setDescricao(dto.descricao().trim());
		}
		if (dto.preco() != null) {
			produto.setPreco(dto.preco());
		}
		if (dto.quantidadeEstoque() != null) {
			produto.setQuantidadeEstoque(dto.quantidadeEstoque());
		}
		if (dto.ativo() != null) {
			produto.setAtivo(dto.ativo());
		}
		return ProdutoResponse.de(repository.save(produto));
	}

	@Transactional
	public void delete(Long id) {
		Produto produto = buscarEntidade(id);
		// Regra de negócio: apagar o produto apagaria o histórico das vendas
		if (itemVendaRepository.existsByProdutoId(id)) {
			throw new RegraNegocioException("O produto " + produto.getNome()
					+ " já foi vendido e não pode ser excluído. Desative-o com PATCH {\"ativo\": false}.");
		}
		repository.delete(produto);
	}

	// ---------- usado pelo VendaService ----------

	@Transactional(readOnly = true)
	public Produto buscarEntidade(Long id) {
		return repository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Produto", id));
	}

	// ---------- auxiliares ----------

	private void copiarDados(ProdutoRequest dto, Produto produto, String codigo) {
		produto.setCodigo(codigo);
		produto.setNome(dto.nome().trim());
		produto.setDescricao(dto.descricao() == null ? null : dto.descricao().trim());
		produto.setPreco(dto.preco());
		produto.setQuantidadeEstoque(dto.quantidadeEstoque());
		produto.setAtivo(dto.ativo() == null ? true : dto.ativo());
	}

	private void validarCodigoUnico(String codigo, Long id) {
		if (repository.existsByCodigoIgnoreCaseAndIdNot(codigo, id)) {
			throw new RegraNegocioException("Já existe outro produto cadastrado com o código " + codigo + ".");
		}
	}

	private String normalizarCodigo(String codigo) {
		return codigo.trim().toUpperCase();
	}
}
