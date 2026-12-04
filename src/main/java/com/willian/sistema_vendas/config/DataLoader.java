package com.willian.sistema_vendas.config;

import java.math.BigDecimal;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.willian.sistema_vendas.entities.Produto;
import com.willian.sistema_vendas.entities.Usuario;
import com.willian.sistema_vendas.entities.enums.Perfil;
import com.willian.sistema_vendas.repositories.ProdutoRepository;
import com.willian.sistema_vendas.repositories.UsuarioRepository;

/**
 * Carga inicial: cria os usuários e produtos de exemplo quando as tabelas estão vazias.
 * As senhas passam pelo BCrypt, por isso a carga é feita em Java (e não num import.sql).
 * Roda nos dois perfis; no MySQL só na primeira execução, porque depois as tabelas já têm dados.
 */
@Component
public class DataLoader implements CommandLineRunner {

	private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

	private final UsuarioRepository usuarioRepository;
	private final ProdutoRepository produtoRepository;
	private final PasswordEncoder passwordEncoder;

	public DataLoader(UsuarioRepository usuarioRepository, ProdutoRepository produtoRepository,
			PasswordEncoder passwordEncoder) {
		this.usuarioRepository = usuarioRepository;
		this.produtoRepository = produtoRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	@Transactional
	public void run(String... args) {
		if (usuarioRepository.count() == 0) {
			usuarioRepository.saveAll(List.of(
					new Usuario("Administrador", "admin@vendas.com", passwordEncoder.encode("admin123"), Perfil.ADMIN),
					new Usuario("João Vendedor", "joao@vendas.com", passwordEncoder.encode("vendedor123"), Perfil.VENDEDOR),
					new Usuario("Maria Vendedora", "maria@vendas.com", passwordEncoder.encode("vendedor123"), Perfil.VENDEDOR)));
			log.info("Carga inicial: 3 usuários criados (admin, joao, maria).");
		}

		if (produtoRepository.count() == 0) {
			produtoRepository.saveAll(List.of(
					new Produto("NOT-001", "Notebook Dell Inspiron 15", "Intel Core i5, 16 GB de RAM, SSD de 512 GB",
							new BigDecimal("3899.90"), 10),
					new Produto("MOU-001", "Mouse sem fio Logitech M280", "Mouse óptico sem fio, 1000 DPI",
							new BigDecimal("89.90"), 50),
					new Produto("TEC-001", "Teclado Mecânico Redragon Kumara", "Teclado mecânico ABNT2, switch outemu blue",
							new BigDecimal("219.90"), 25),
					new Produto("MON-001", "Monitor LG 24 polegadas", "Monitor IPS Full HD, 75 Hz, HDMI",
							new BigDecimal("899.00"), 8),
					new Produto("HDS-001", "Headset HyperX Cloud Stinger", "Headset gamer com microfone, P2",
							new BigDecimal("299.90"), 15),
					new Produto("SSD-001", "SSD Kingston NV2 1 TB", "SSD NVMe M.2, leitura de até 3500 MB/s",
							new BigDecimal("449.90"), 3)));
			log.info("Carga inicial: 6 produtos criados.");
		}
	}
}
