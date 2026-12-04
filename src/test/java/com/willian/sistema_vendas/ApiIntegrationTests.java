package com.willian.sistema_vendas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;
import com.willian.sistema_vendas.entities.Produto;
import com.willian.sistema_vendas.repositories.ProdutoRepository;
import com.willian.sistema_vendas.repositories.UsuarioRepository;

/**
 * Testes de ponta a ponta: sobem a aplicação com H2, passam pela segurança (HTTP Basic real,
 * contra os usuários do banco) e verificam respostas, códigos HTTP e regras de negócio.
 * Cada teste roda numa transação desfeita ao final, então um não interfere no outro.
 */
@SpringBootTest(properties = "spring.jpa.show-sql=false")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ApiIntegrationTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	ProdutoRepository produtoRepository;

	@Autowired
	UsuarioRepository usuarioRepository;

	static RequestPostProcessor admin() {
		return httpBasic("admin@vendas.com", "admin123");
	}

	static RequestPostProcessor joao() {
		return httpBasic("joao@vendas.com", "vendedor123");
	}

	static RequestPostProcessor maria() {
		return httpBasic("maria@vendas.com", "vendedor123");
	}

	Produto novoProduto(String codigo, String preco, int estoque) {
		return produtoRepository.save(new Produto(codigo, "Produto " + codigo, null, new BigDecimal(preco), estoque));
	}

	int estoqueDe(Long id) {
		return produtoRepository.findById(id).orElseThrow().getQuantidadeEstoque();
	}

	Long criarVenda(RequestPostProcessor quem, String json) throws Exception {
		String resposta = mvc.perform(post("/vendas").with(quem).contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return ((Number) JsonPath.read(resposta, "$.id")).longValue();
	}

	// =====================================================================
	@Nested
	class Seguranca {

		@Test
		void semCredenciaisRetorna401() throws Exception {
			mvc.perform(get("/produtos"))
					.andExpect(status().isUnauthorized())
					.andExpect(jsonPath("$.erro").value("Não autenticado"));
		}

		@Test
		void senhaErradaRetorna401() throws Exception {
			mvc.perform(get("/produtos").with(httpBasic("admin@vendas.com", "errada")))
					.andExpect(status().isUnauthorized());
		}

		@Test
		void vendedorNaoCadastraProduto403() throws Exception {
			mvc.perform(post("/produtos").with(joao()).contentType(MediaType.APPLICATION_JSON)
					.content("{\"codigo\":\"X-1\",\"nome\":\"X\",\"preco\":10,\"quantidadeEstoque\":1}"))
					.andExpect(status().isForbidden())
					.andExpect(jsonPath("$.erro").value("Acesso negado"));
		}

		@Test
		void vendedorNaoListaUsuarios403() throws Exception {
			mvc.perform(get("/usuarios").with(joao())).andExpect(status().isForbidden());
		}

		@Test
		void vendedorConsultaProdutos200() throws Exception {
			mvc.perform(get("/produtos").with(joao())).andExpect(status().isOk());
		}

		@Test
		void swaggerEhPublico() throws Exception {
			mvc.perform(get("/v3/api-docs"))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.components.securitySchemes.basicAuth.scheme").value("basic"));
		}
	}

	// =====================================================================
	@Nested
	class Produtos {

		@Test
		void crudCompleto() throws Exception {
			// POST
			String criado = mvc.perform(post("/produtos").with(admin()).contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"codigo":" cab-hdmi ","nome":"Cabo HDMI 2m","descricao":"Cabo 4K",
							 "preco":39.90,"quantidadeEstoque":40}"""))
					.andExpect(status().isCreated())
					.andExpect(header().exists("Location"))
					.andExpect(jsonPath("$.codigo").value("CAB-HDMI"))
					.andExpect(jsonPath("$.ativo").value(true))
					.andReturn().getResponse().getContentAsString();
			Long id = ((Number) JsonPath.read(criado, "$.id")).longValue();

			// GET todos e por id
			mvc.perform(get("/produtos").with(admin()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$[*].codigo", hasItem("CAB-HDMI")));
			mvc.perform(get("/produtos/" + id).with(admin()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.nome").value("Cabo HDMI 2m"));

			// PUT
			mvc.perform(put("/produtos/" + id).with(admin()).contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"codigo":"CAB-HDMI","nome":"Cabo HDMI 3m","preco":49.90,"quantidadeEstoque":30}"""))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.nome").value("Cabo HDMI 3m"))
					.andExpect(jsonPath("$.descricao").doesNotExist());

			// PATCH: só o preço muda; o resto é preservado
			mvc.perform(patch("/produtos/" + id).with(admin()).contentType(MediaType.APPLICATION_JSON)
					.content("{\"preco\": 44.50}"))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.preco").value(44.50))
					.andExpect(jsonPath("$.nome").value("Cabo HDMI 3m"))
					.andExpect(jsonPath("$.quantidadeEstoque").value(30));

			// DELETE
			mvc.perform(delete("/produtos/" + id).with(admin())).andExpect(status().isNoContent());
			mvc.perform(get("/produtos/" + id).with(admin()))
					.andExpect(status().isNotFound())
					.andExpect(jsonPath("$.mensagem").value("Produto não encontrado(a). Id: " + id));
		}

		@Test
		void filtroPorNome() throws Exception {
			mvc.perform(get("/produtos").param("nome", "mouse").with(joao()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$[0].codigo").value("MOU-001"));
		}

		@Test
		void camposObrigatoriosRetornam400() throws Exception {
			mvc.perform(post("/produtos").with(admin()).contentType(MediaType.APPLICATION_JSON)
					.content("{\"nome\":\"\",\"preco\":-5,\"quantidadeEstoque\":-1}"))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.erro").value("Erro de validação"))
					.andExpect(jsonPath("$.campos[*].campo", hasItem("codigo")))
					.andExpect(jsonPath("$.campos[*].campo", hasItem("nome")))
					.andExpect(jsonPath("$.campos[*].campo", hasItem("preco")))
					.andExpect(jsonPath("$.campos[*].campo", hasItem("quantidadeEstoque")));
		}

		@Test
		void patchComNomeEmBrancoRetorna400() throws Exception {
			Produto p = novoProduto("PAT-1", "10.00", 1);
			mvc.perform(patch("/produtos/" + p.getId()).with(admin()).contentType(MediaType.APPLICATION_JSON)
					.content("{\"nome\":\"   \"}"))
					.andExpect(status().isBadRequest());
		}

		@Test
		void codigoDuplicadoRetorna422() throws Exception {
			mvc.perform(post("/produtos").with(admin()).contentType(MediaType.APPLICATION_JSON)
					.content("{\"codigo\":\"mou-001\",\"nome\":\"Outro\",\"preco\":10,\"quantidadeEstoque\":1}"))
					.andExpect(status().isUnprocessableContent())
					.andExpect(jsonPath("$.erro").value("Regra de negócio violada"));
		}

		@Test
		void idInexistenteRetorna404() throws Exception {
			mvc.perform(get("/produtos/99999").with(admin())).andExpect(status().isNotFound());
			mvc.perform(put("/produtos/99999").with(admin()).contentType(MediaType.APPLICATION_JSON)
					.content("{\"codigo\":\"Z\",\"nome\":\"Zz\",\"preco\":1,\"quantidadeEstoque\":1}"))
					.andExpect(status().isNotFound());
			mvc.perform(delete("/produtos/99999").with(admin())).andExpect(status().isNotFound());
		}

		@Test
		void idComTipoErradoRetorna400() throws Exception {
			mvc.perform(get("/produtos/abc").with(admin())).andExpect(status().isBadRequest());
		}

		@Test
		void produtoVendidoNaoPodeSerExcluido() throws Exception {
			Produto p = novoProduto("VEN-1", "10.00", 5);
			criarVenda(joao(), "{\"formaPagamento\":\"PIX\",\"itens\":[{\"produtoId\":" + p.getId()
					+ ",\"quantidade\":1}]}");
			mvc.perform(delete("/produtos/" + p.getId()).with(admin()))
					.andExpect(status().isUnprocessableContent());
		}
	}

	// =====================================================================
	@Nested
	class Vendas {

		@Test
		void registrarVendaBaixaEstoqueECalculaTotais() throws Exception {
			Produto a = novoProduto("A-1", "100.00", 10);
			Produto b = novoProduto("B-1", "25.50", 10);

			mvc.perform(post("/vendas").with(joao()).contentType(MediaType.APPLICATION_JSON).content("""
					{"formaPagamento":"PIX","nomeCliente":"Carlos","desconto":10,
					 "itens":[{"produtoId":%d,"quantidade":2},{"produtoId":%d,"quantidade":4},
					          {"produtoId":%d,"quantidade":1}]}""".formatted(a.getId(), b.getId(), a.getId())))
					.andExpect(status().isCreated())
					.andExpect(header().exists("Location"))
					.andExpect(jsonPath("$.vendedor.nome").value("João Vendedor"))
					.andExpect(jsonPath("$.status").value("CONCLUIDA"))
					.andExpect(jsonPath("$.itens.length()").value(2)) // produto repetido foi somado
					.andExpect(jsonPath("$.itens[0].quantidade").value(3))
					.andExpect(jsonPath("$.subtotal").value(402.00)) // 3*100 + 4*25.50
					.andExpect(jsonPath("$.valorTotal").value(392.00));

			assertThat(estoqueDe(a.getId())).isEqualTo(7);
			assertThat(estoqueDe(b.getId())).isEqualTo(6);
		}

		@Test
		void estoqueInsuficienteRetorna422ENaoAlteraNada() throws Exception {
			Produto a = novoProduto("A-2", "10.00", 5);
			Produto b = novoProduto("B-2", "10.00", 1);
			mvc.perform(post("/vendas").with(joao()).contentType(MediaType.APPLICATION_JSON).content("""
					{"formaPagamento":"DINHEIRO","itens":[{"produtoId":%d,"quantidade":2},
					 {"produtoId":%d,"quantidade":3}]}""".formatted(a.getId(), b.getId())))
					.andExpect(status().isUnprocessableContent())
					.andExpect(jsonPath("$.mensagem").value(
							"Estoque insuficiente para o produto Produto B-2. Disponível: 1, solicitado: 3."));
		}

		@Test
		void produtoInativoNaoPodeSerVendido() throws Exception {
			Produto p = novoProduto("INA-1", "10.00", 5);
			p.setAtivo(false);
			mvc.perform(post("/vendas").with(joao()).contentType(MediaType.APPLICATION_JSON)
					.content("{\"formaPagamento\":\"PIX\",\"itens\":[{\"produtoId\":" + p.getId()
							+ ",\"quantidade\":1}]}"))
					.andExpect(status().isUnprocessableContent());
		}

		@Test
		void descontoMaiorQueSubtotalRetorna422() throws Exception {
			Produto p = novoProduto("DES-1", "10.00", 5);
			mvc.perform(post("/vendas").with(joao()).contentType(MediaType.APPLICATION_JSON)
					.content("{\"formaPagamento\":\"PIX\",\"desconto\":50,\"itens\":[{\"produtoId\":" + p.getId()
							+ ",\"quantidade\":1}]}"))
					.andExpect(status().isUnprocessableContent());
		}

		@Test
		void vendaSemItensOuComProdutoInexistente() throws Exception {
			mvc.perform(post("/vendas").with(joao()).contentType(MediaType.APPLICATION_JSON)
					.content("{\"formaPagamento\":\"PIX\",\"itens\":[]}"))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.campos[0].campo").value("itens"));
			mvc.perform(post("/vendas").with(joao()).contentType(MediaType.APPLICATION_JSON)
					.content("{\"formaPagamento\":\"PIX\",\"itens\":[{\"produtoId\":99999,\"quantidade\":1}]}"))
					.andExpect(status().isNotFound());
			mvc.perform(post("/vendas").with(joao()).contentType(MediaType.APPLICATION_JSON)
					.content("{\"formaPagamento\":\"BOLETO\",\"itens\":[{\"produtoId\":1,\"quantidade\":1}]}"))
					.andExpect(status().isBadRequest());
			mvc.perform(post("/vendas").with(joao()).contentType(MediaType.APPLICATION_JSON)
					.content("{\"formaPagamento\":\"PIX\",\"itens\":[{\"produtoId\":1,\"quantidade\":0}]}"))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.campos[0].campo").value("itens[0].quantidade"));
		}

		@Test
		void putSubstituiItensEAjustaEstoque() throws Exception {
			Produto a = novoProduto("A-3", "10.00", 10);
			Produto b = novoProduto("B-3", "20.00", 10);
			Long id = criarVenda(joao(), "{\"formaPagamento\":\"PIX\",\"itens\":[{\"produtoId\":" + a.getId()
					+ ",\"quantidade\":4}]}");
			assertThat(estoqueDe(a.getId())).isEqualTo(6);

			mvc.perform(put("/vendas/" + id).with(joao()).contentType(MediaType.APPLICATION_JSON).content("""
					{"formaPagamento":"CARTAO_DEBITO","itens":[{"produtoId":%d,"quantidade":1},
					 {"produtoId":%d,"quantidade":2}]}""".formatted(a.getId(), b.getId())))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.formaPagamento").value("CARTAO_DEBITO"))
					.andExpect(jsonPath("$.valorTotal").value(50.00));

			assertThat(estoqueDe(a.getId())).isEqualTo(9);
			assertThat(estoqueDe(b.getId())).isEqualTo(8);
		}

		@Test
		void patchPreservaCamposNaoInformados() throws Exception {
			Produto a = novoProduto("A-4", "50.00", 10);
			Long id = criarVenda(joao(), "{\"formaPagamento\":\"PIX\",\"nomeCliente\":\"Ana\",\"observacao\":\"obs\","
					+ "\"itens\":[{\"produtoId\":" + a.getId() + ",\"quantidade\":2}]}");

			mvc.perform(patch("/vendas/" + id).with(joao()).contentType(MediaType.APPLICATION_JSON)
					.content("{\"desconto\": 15}"))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.desconto").value(15))
					.andExpect(jsonPath("$.valorTotal").value(85.00))
					.andExpect(jsonPath("$.nomeCliente").value("Ana"))
					.andExpect(jsonPath("$.observacao").value("obs"))
					.andExpect(jsonPath("$.formaPagamento").value("PIX"))
					.andExpect(jsonPath("$.itens.length()").value(1));
		}

		@Test
		void cancelarDevolveEstoqueEBloqueiaAlteracoes() throws Exception {
			Produto a = novoProduto("A-5", "10.00", 10);
			Long id = criarVenda(joao(), "{\"formaPagamento\":\"PIX\",\"itens\":[{\"produtoId\":" + a.getId()
					+ ",\"quantidade\":3}]}");
			assertThat(estoqueDe(a.getId())).isEqualTo(7);

			mvc.perform(patch("/vendas/" + id + "/cancelar").with(joao()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.status").value("CANCELADA"));
			assertThat(estoqueDe(a.getId())).isEqualTo(10);

			mvc.perform(patch("/vendas/" + id + "/cancelar").with(joao()))
					.andExpect(status().isUnprocessableContent());
			mvc.perform(patch("/vendas/" + id).with(joao()).contentType(MediaType.APPLICATION_JSON)
					.content("{\"observacao\":\"x\"}"))
					.andExpect(status().isUnprocessableContent());
		}

		@Test
		void vendedorSoVeAsPropriasVendas() throws Exception {
			Produto a = novoProduto("A-6", "10.00", 10);
			Long daMaria = criarVenda(maria(), "{\"formaPagamento\":\"PIX\",\"itens\":[{\"produtoId\":" + a.getId()
					+ ",\"quantidade\":1}]}");
			criarVenda(joao(), "{\"formaPagamento\":\"PIX\",\"itens\":[{\"produtoId\":" + a.getId()
					+ ",\"quantidade\":1}]}");

			mvc.perform(get("/vendas/" + daMaria).with(joao()))
					.andExpect(status().isForbidden())
					.andExpect(jsonPath("$.mensagem").value(
							"Acesso negado: a venda " + daMaria + " pertence a outro vendedor."));
			mvc.perform(patch("/vendas/" + daMaria + "/cancelar").with(joao())).andExpect(status().isForbidden());
			mvc.perform(get("/vendas").with(joao()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$[*].vendedor.nome", everyItem(is("João Vendedor"))));
			mvc.perform(get("/vendas/" + daMaria).with(admin())).andExpect(status().isOk());
			mvc.perform(get("/vendas").with(admin()))
					.andExpect(jsonPath("$[*].vendedor.nome", hasItem("Maria Vendedora")))
					.andExpect(jsonPath("$[*].vendedor.nome", hasItem("João Vendedor")));
		}

		@Test
		void somenteAdminExcluiVendaEEstoqueVolta() throws Exception {
			Produto a = novoProduto("A-7", "10.00", 10);
			Long id = criarVenda(joao(), "{\"formaPagamento\":\"PIX\",\"itens\":[{\"produtoId\":" + a.getId()
					+ ",\"quantidade\":5}]}");

			mvc.perform(delete("/vendas/" + id).with(joao())).andExpect(status().isForbidden());
			mvc.perform(delete("/vendas/" + id).with(admin())).andExpect(status().isNoContent());
			assertThat(estoqueDe(a.getId())).isEqualTo(10);
			mvc.perform(get("/vendas/" + id).with(admin())).andExpect(status().isNotFound());
		}
	}

	// =====================================================================
	@Nested
	class Usuarios {

		@Test
		void cadastroGuardaSenhaComBCryptENaoExpoeSenha() throws Exception {
			mvc.perform(post("/usuarios").with(admin()).contentType(MediaType.APPLICATION_JSON).content("""
					{"nome":"Ana Souza","email":"ANA@Vendas.com","senha":"segredo1","perfil":"VENDEDOR"}"""))
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.email").value("ana@vendas.com"))
					.andExpect(jsonPath("$.senha").doesNotExist());

			String hash = usuarioRepository.findByEmailIgnoreCase("ana@vendas.com").orElseThrow().getSenha();
			assertThat(hash).startsWith("$2a$").isNotEqualTo("segredo1");

			// O usuário novo consegue entrar com a senha cadastrada
			mvc.perform(get("/usuarios/me").with(httpBasic("ana@vendas.com", "segredo1")))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.perfil").value("VENDEDOR"));

			mvc.perform(get("/usuarios").with(admin()))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$[0].senha").doesNotExist());
		}

		@Test
		void emailDuplicadoEInvalido() throws Exception {
			mvc.perform(post("/usuarios").with(admin()).contentType(MediaType.APPLICATION_JSON).content("""
					{"nome":"Outro João","email":"joao@vendas.com","senha":"123456","perfil":"VENDEDOR"}"""))
					.andExpect(status().isUnprocessableContent());
			mvc.perform(post("/usuarios").with(admin()).contentType(MediaType.APPLICATION_JSON).content("""
					{"nome":"Fulano","email":"nao-e-email","senha":"123","perfil":null}"""))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.campos.length()").value(3));
		}

		@Test
		void usuarioDesativadoNaoEntra() throws Exception {
			Long idMaria = usuarioRepository.findByEmailIgnoreCase("maria@vendas.com").orElseThrow().getId();
			mvc.perform(patch("/usuarios/" + idMaria).with(admin()).contentType(MediaType.APPLICATION_JSON)
					.content("{\"ativo\": false}"))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.ativo").value(false))
					.andExpect(jsonPath("$.nome").value("Maria Vendedora"));
			mvc.perform(get("/usuarios/me").with(maria())).andExpect(status().isUnauthorized());
		}

		@Test
		void adminNaoExcluiNemRebaixaASiMesmo() throws Exception {
			Long idAdmin = usuarioRepository.findByEmailIgnoreCase("admin@vendas.com").orElseThrow().getId();
			mvc.perform(delete("/usuarios/" + idAdmin).with(admin())).andExpect(status().isUnprocessableContent());
			mvc.perform(patch("/usuarios/" + idAdmin).with(admin()).contentType(MediaType.APPLICATION_JSON)
					.content("{\"perfil\":\"VENDEDOR\"}"))
					.andExpect(status().isUnprocessableContent());
		}

		@Test
		void usuarioComVendasNaoPodeSerExcluido() throws Exception {
			Produto a = novoProduto("A-8", "10.00", 10);
			criarVenda(joao(), "{\"formaPagamento\":\"PIX\",\"itens\":[{\"produtoId\":" + a.getId()
					+ ",\"quantidade\":1}]}");
			Long idJoao = usuarioRepository.findByEmailIgnoreCase("joao@vendas.com").orElseThrow().getId();
			mvc.perform(delete("/usuarios/" + idJoao).with(admin())).andExpect(status().isUnprocessableContent());
		}

		@Test
		void putEDeleteDeUsuario() throws Exception {
			String criado = mvc.perform(post("/usuarios").with(admin()).contentType(MediaType.APPLICATION_JSON)
					.content("""
							{"nome":"Temp","email":"temp@vendas.com","senha":"123456","perfil":"VENDEDOR"}"""))
					.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
			Long id = ((Number) JsonPath.read(criado, "$.id")).longValue();

			mvc.perform(put("/usuarios/" + id).with(admin()).contentType(MediaType.APPLICATION_JSON).content("""
					{"nome":"Temp Admin","email":"temp@vendas.com","senha":"novasenha","perfil":"ADMIN"}"""))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.perfil").value("ADMIN"));
			mvc.perform(get("/usuarios").with(httpBasic("temp@vendas.com", "novasenha"))).andExpect(status().isOk());

			mvc.perform(delete("/usuarios/" + id).with(admin())).andExpect(status().isNoContent());
			mvc.perform(get("/usuarios/" + id).with(admin())).andExpect(status().isNotFound());
		}
	}
}
