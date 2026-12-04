package com.willian.sistema_vendas.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.willian.sistema_vendas.dto.ItemVendaRequest;
import com.willian.sistema_vendas.dto.VendaPatchRequest;
import com.willian.sistema_vendas.dto.VendaRequest;
import com.willian.sistema_vendas.dto.VendaResponse;
import com.willian.sistema_vendas.entities.ItemVenda;
import com.willian.sistema_vendas.entities.Produto;
import com.willian.sistema_vendas.entities.Usuario;
import com.willian.sistema_vendas.entities.Venda;
import com.willian.sistema_vendas.entities.enums.StatusVenda;
import com.willian.sistema_vendas.repositories.VendaRepository;
import com.willian.sistema_vendas.services.exceptions.AcessoNegadoException;
import com.willian.sistema_vendas.services.exceptions.RecursoNaoEncontradoException;
import com.willian.sistema_vendas.services.exceptions.RegraNegocioException;

/**
 * Regras de negócio da venda:
 * 1. A venda precisa ter ao menos um item (validado no DTO).
 * 2. Só produtos ativos podem ser vendidos.
 * 3. Só vende se houver estoque suficiente; ao vender, o estoque é baixado.
 * 4. O preço unitário é copiado do produto no momento da venda.
 * 5. O desconto não pode ser maior que o subtotal da venda.
 * 6. Venda cancelada não pode ser alterada nem cancelada de novo.
 * 7. Cancelar ou excluir uma venda concluída devolve os itens ao estoque.
 * 8. O vendedor só enxerga e altera as próprias vendas; o ADMIN enxerga todas.
 */
@Service
public class VendaService {

	private final VendaRepository repository;
	private final ProdutoService produtoService;
	private final UsuarioService usuarioService;

	public VendaService(VendaRepository repository, ProdutoService produtoService, UsuarioService usuarioService) {
		this.repository = repository;
		this.produtoService = produtoService;
		this.usuarioService = usuarioService;
	}

	@Transactional(readOnly = true)
	public List<VendaResponse> findAll(String emailLogado) {
		Usuario logado = usuarioService.buscarPorEmail(emailLogado);
		List<Venda> vendas = logado.isAdmin()
				? repository.findAllByOrderByIdDesc()
				: repository.findByVendedorIdOrderByIdDesc(logado.getId());
		return vendas.stream().map(VendaResponse::de).toList();
	}

	@Transactional(readOnly = true)
	public VendaResponse findById(Long id, String emailLogado) {
		Venda venda = buscarComPermissao(id, emailLogado);
		return VendaResponse.de(venda);
	}

	@Transactional
	public VendaResponse insert(VendaRequest dto, String emailLogado) {
		Usuario vendedor = usuarioService.buscarPorEmail(emailLogado);

		Venda venda = new Venda();
		venda.setVendedor(vendedor);
		venda.setStatus(StatusVenda.CONCLUIDA);
		copiarDados(dto, venda);
		adicionarItens(venda, dto.itens());
		aplicarDesconto(venda, dto.desconto());

		return VendaResponse.de(repository.save(venda));
	}

	@Transactional
	public VendaResponse update(Long id, VendaRequest dto, String emailLogado) {
		Venda venda = buscarComPermissao(id, emailLogado);
		validarNaoCancelada(venda);

		// Devolve o estoque dos itens antigos antes de lançar os novos
		devolverEstoque(venda);
		venda.getItens().clear();

		copiarDados(dto, venda);
		adicionarItens(venda, dto.itens());
		aplicarDesconto(venda, dto.desconto());

		return VendaResponse.de(repository.save(venda));
	}

	@Transactional
	public VendaResponse patch(Long id, VendaPatchRequest dto, String emailLogado) {
		Venda venda = buscarComPermissao(id, emailLogado);
		validarNaoCancelada(venda);

		// Só altera o que veio preenchido; o resto é preservado
		if (dto.formaPagamento() != null) {
			venda.setFormaPagamento(dto.formaPagamento());
		}
		if (dto.nomeCliente() != null) {
			venda.setNomeCliente(textoOuNulo(dto.nomeCliente()));
		}
		if (dto.observacao() != null) {
			venda.setObservacao(textoOuNulo(dto.observacao()));
		}
		if (dto.desconto() != null) {
			aplicarDesconto(venda, dto.desconto());
		}
		return VendaResponse.de(repository.save(venda));
	}

	@Transactional
	public VendaResponse cancelar(Long id, String emailLogado) {
		Venda venda = buscarComPermissao(id, emailLogado);
		if (venda.isCancelada()) {
			throw new RegraNegocioException("A venda " + id + " já está cancelada.");
		}
		devolverEstoque(venda);
		venda.setStatus(StatusVenda.CANCELADA);
		return VendaResponse.de(repository.save(venda));
	}

	@Transactional
	public void delete(Long id) {
		Venda venda = repository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Venda", id));
		// Se a venda ainda estava valendo, os produtos voltam para o estoque
		if (!venda.isCancelada()) {
			devolverEstoque(venda);
		}
		repository.delete(venda);
	}

	// ---------- regras auxiliares ----------

	private Venda buscarComPermissao(Long id, String emailLogado) {
		Venda venda = repository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Venda", id));
		Usuario logado = usuarioService.buscarPorEmail(emailLogado);
		if (!logado.isAdmin() && !venda.getVendedor().getId().equals(logado.getId())) {
			throw new AcessoNegadoException("Acesso negado: a venda " + id + " pertence a outro vendedor.");
		}
		return venda;
	}

	private void validarNaoCancelada(Venda venda) {
		if (venda.isCancelada()) {
			throw new RegraNegocioException("A venda " + venda.getId() + " está cancelada e não pode ser alterada.");
		}
	}

	private void copiarDados(VendaRequest dto, Venda venda) {
		venda.setFormaPagamento(dto.formaPagamento());
		venda.setNomeCliente(textoOuNulo(dto.nomeCliente()));
		venda.setObservacao(textoOuNulo(dto.observacao()));
	}

	private void adicionarItens(Venda venda, List<ItemVendaRequest> itens) {
		// Se o mesmo produto vier repetido na lista, as quantidades são somadas em um item só
		Map<Long, Integer> quantidades = new LinkedHashMap<>();
		for (ItemVendaRequest item : itens) {
			quantidades.merge(item.produtoId(), item.quantidade(), Integer::sum);
		}

		quantidades.forEach((produtoId, quantidade) -> {
			Produto produto = produtoService.buscarEntidade(produtoId);
			if (!produto.getAtivo()) {
				throw new RegraNegocioException(
						"O produto " + produto.getNome() + " está inativo e não pode ser vendido.");
			}
			if (produto.getQuantidadeEstoque() < quantidade) {
				throw new RegraNegocioException("Estoque insuficiente para o produto " + produto.getNome()
						+ ". Disponível: " + produto.getQuantidadeEstoque() + ", solicitado: " + quantidade + ".");
			}
			produto.baixarEstoque(quantidade);
			venda.adicionarItem(new ItemVenda(produto, quantidade));
		});
	}

	private void aplicarDesconto(Venda venda, BigDecimal desconto) {
		BigDecimal valor = (desconto == null ? BigDecimal.ZERO : desconto).setScale(2, RoundingMode.HALF_UP);
		venda.setDesconto(valor);
		venda.recalcularTotais();
		if (valor.compareTo(venda.getSubtotal()) > 0) {
			throw new RegraNegocioException("O desconto (R$ " + valor + ") não pode ser maior que o subtotal da venda (R$ "
					+ venda.getSubtotal() + ").");
		}
	}

	private void devolverEstoque(Venda venda) {
		for (ItemVenda item : venda.getItens()) {
			item.getProduto().devolverEstoque(item.getQuantidade());
		}
	}

	private String textoOuNulo(String texto) {
		return (texto == null || texto.isBlank()) ? null : texto.trim();
	}
}
