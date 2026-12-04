package com.willian.sistema_vendas.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.willian.sistema_vendas.entities.enums.FormaPagamento;
import com.willian.sistema_vendas.entities.enums.StatusVenda;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "tb_venda")
public class Venda {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "data_hora", nullable = false, updatable = false)
	private LocalDateTime dataHora;

	// Muitas vendas pertencem a um usuário (o vendedor que registrou)
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "usuario_id", nullable = false)
	private Usuario vendedor;

	@Column(name = "nome_cliente", length = 100)
	private String nomeCliente;

	@Enumerated(EnumType.STRING)
	@Column(name = "forma_pagamento", nullable = false, length = 20)
	private FormaPagamento formaPagamento;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatusVenda status;

	// Soma dos itens, antes do desconto
	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal subtotal = BigDecimal.ZERO;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal desconto = BigDecimal.ZERO;

	// subtotal - desconto
	@Column(name = "valor_total", nullable = false, precision = 12, scale = 2)
	private BigDecimal valorTotal = BigDecimal.ZERO;

	@Column(length = 255)
	private String observacao;

	// Uma venda tem vários itens; os itens são salvos e apagados junto com a venda
	@OneToMany(mappedBy = "venda", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<ItemVenda> itens = new ArrayList<>();

	public Venda() {
	}

	@PrePersist
	public void prePersist() {
		dataHora = LocalDateTime.now();
		if (status == null) {
			status = StatusVenda.CONCLUIDA;
		}
	}

	public void adicionarItem(ItemVenda item) {
		item.setVenda(this);
		itens.add(item);
	}

	/** Recalcula subtotal e valor total a partir dos itens e do desconto. */
	public void recalcularTotais() {
		subtotal = itens.stream()
				.map(ItemVenda::getSubtotal)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		valorTotal = subtotal.subtract(desconto);
	}

	public boolean isCancelada() {
		return status == StatusVenda.CANCELADA;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public LocalDateTime getDataHora() {
		return dataHora;
	}

	public Usuario getVendedor() {
		return vendedor;
	}

	public void setVendedor(Usuario vendedor) {
		this.vendedor = vendedor;
	}

	public String getNomeCliente() {
		return nomeCliente;
	}

	public void setNomeCliente(String nomeCliente) {
		this.nomeCliente = nomeCliente;
	}

	public FormaPagamento getFormaPagamento() {
		return formaPagamento;
	}

	public void setFormaPagamento(FormaPagamento formaPagamento) {
		this.formaPagamento = formaPagamento;
	}

	public StatusVenda getStatus() {
		return status;
	}

	public void setStatus(StatusVenda status) {
		this.status = status;
	}

	public BigDecimal getSubtotal() {
		return subtotal;
	}

	public BigDecimal getDesconto() {
		return desconto;
	}

	public void setDesconto(BigDecimal desconto) {
		this.desconto = desconto;
	}

	public BigDecimal getValorTotal() {
		return valorTotal;
	}

	public String getObservacao() {
		return observacao;
	}

	public void setObservacao(String observacao) {
		this.observacao = observacao;
	}

	public List<ItemVenda> getItens() {
		return itens;
	}

	@Override
	public int hashCode() {
		return Objects.hash(id);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		if (obj == null || getClass() != obj.getClass()) {
			return false;
		}
		Venda other = (Venda) obj;
		return Objects.equals(id, other.id);
	}
}
