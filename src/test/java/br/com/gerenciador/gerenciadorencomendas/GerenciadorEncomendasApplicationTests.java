package br.com.gerenciador.gerenciadorencomendas;

import br.com.gerenciador.gerenciadorencomendas.internal.cliente.entity.Cliente;
import br.com.gerenciador.gerenciadorencomendas.internal.cliente.repository.ClienteRepository;
import br.com.gerenciador.gerenciadorencomendas.internal.encomenda.repository.EncomendaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GerenciadorEncomendasApplicationTests {

	@Autowired
	private ClienteRepository clientes;
	@Autowired
	private EncomendaRepository encomendas;
	@Autowired
	private MockMvc mvc;
	@Autowired
	private JdbcTemplate jdbc;

	private Long clienteId;

	@BeforeEach
	void cadastrarCliente() {
		clienteId = clientes.save(new Cliente("Ana", "85999990000", null)).getId();
	}

	@Test
	void contextLoads() {
	}

	@Test
	void cadastraConsultaERecebePagamentosPelasRotasExistentes() throws Exception {
		mvc.perform(post("/api/encomendas").contentType(APPLICATION_JSON).content("""
				{
				  "clienteId": %d,
				  "prazoEntrega": "2027-01-10",
				  "responsavel": "José Neto",
				  "itens": [{"nomeProduto": "Caneca", "quantidade": 2, "valorUnitario": 25.00}]
				}
				""".formatted(clienteId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.valorTotal").value(50))
				.andExpect(jsonPath("$.status").value("RECEBIDA"));

		Long id = encomendas.findByCliente_Id(clienteId).getFirst().getId();
		mvc.perform(get("/api/encomendas/{id}", id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id));
		mvc.perform(get("/api/encomendas/cliente/{clienteId}", clienteId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(id));
		mvc.perform(get("/api/encomendas"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.id == " + id + ")]").isNotEmpty());

		String pagamentos = "/encomendas/{encomendaId}/pagamentos";
		mvc.perform(post(pagamentos, id).contentType(APPLICATION_JSON)
						.content("""
								{"valor":20,"formaPagamento":"PIX","responsavel":"Luciano Braga"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber());
		mvc.perform(get(pagamentos, id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalPago").value(20))
				.andExpect(jsonPath("$.saldoRestante").value(30))
				.andExpect(jsonPath("$.quitada").value(false));
		mvc.perform(post(pagamentos, id).contentType(APPLICATION_JSON)
						.content("""
								{"valor":31,"formaPagamento":"PIX"}
								"""))
				.andExpect(status().isBadRequest());
		mvc.perform(post(pagamentos, id).contentType(APPLICATION_JSON)
						.content("""
								{"valor":30,"formaPagamento":"DINHEIRO"}
								"""))
				.andExpect(status().isCreated());
		mvc.perform(get(pagamentos, id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.saldoRestante").value(0))
				.andExpect(jsonPath("$.quitada").value(true))
				.andExpect(jsonPath("$.pagamentos.length()").value(2));

		assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM itens_encomenda WHERE encomenda_id = ?",
				Integer.class, id));
		assertEquals(3, jdbc.queryForObject("""
				SELECT COUNT(*) FROM alteracoes_encomenda
				WHERE encomenda_id = ? AND data_alteracao IS NOT NULL
				""", Integer.class, id));
		assertEquals("Luciano Braga", jdbc.queryForObject("""
				SELECT responsavel FROM alteracoes_encomenda WHERE encomenda_id = ? AND descricao LIKE 'Pagamento de R$ 20%'
				""", String.class, id));
	}

	@Test
	void preservaCadastroSemItensERejeitaCadastroInvalido() throws Exception {
		mvc.perform(post("/api/encomendas").contentType(APPLICATION_JSON).content("""
				{"clienteId":%d,"prazoEntrega":"2027-01-10","observacoes":"Confirmar a arte."}
				""".formatted(clienteId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.valorTotal").value(0));

		mvc.perform(post("/api/encomendas").contentType(APPLICATION_JSON).content("""
				{"clienteId":%d,"prazoEntrega":"2027-01-10","responsavel":"José Neto",
				"itens":[{"nomeProduto":"Caneca","quantidade":0,"valorUnitario":10}]}
				""".formatted(clienteId)))
				.andExpect(status().isBadRequest());
		assertEquals(1, encomendas.findByCliente_Id(clienteId).size());
	}
}
