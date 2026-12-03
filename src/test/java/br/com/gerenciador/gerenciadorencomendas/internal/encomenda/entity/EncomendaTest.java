package br.com.gerenciador.gerenciadorencomendas.internal.encomenda.entity;

import br.com.gerenciador.gerenciadorencomendas.domain.enums.FormaPagamento;
import br.com.gerenciador.gerenciadorencomendas.domain.enums.StatusEncomenda;
import br.com.gerenciador.gerenciadorencomendas.internal.cliente.entity.Cliente;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class EncomendaTest {

    private static final String RESPONSAVEL = "José Neto";
    private static final LocalDate PRAZO = LocalDate.of(2027, 1, 10);
    private Cliente cliente;
    private Encomenda encomenda;
    private ItemEncomenda item;

    @BeforeEach
    void prepararEncomenda() {
        cliente = new Cliente("Ana", "85999990000", null);
        encomenda = new Encomenda(cliente, PRAZO, null);
        item = new ItemEncomenda("Caneca", "Azul", 2, new BigDecimal("25.00"));
        encomenda.adicionarItem(item, RESPONSAVEL);
    }

    @Test
    void vinculaClienteEItemSemExporListasMutaveis() {
        assertSame(encomenda, cliente.getEncomendas().getFirst());
        assertSame(encomenda, item.getEncomenda());
        assertEquals(new BigDecimal("50.00"), encomenda.getValorTotal());
        assertThrows(UnsupportedOperationException.class, () -> encomenda.getItens().clear());
        assertThrows(UnsupportedOperationException.class, () -> encomenda.getPagamentos().clear());
        assertThrows(IllegalStateException.class, () -> encomenda.adicionarItem(item, RESPONSAVEL));
        assertEquals(new BigDecimal("50.00"), encomenda.getValorTotal());
        assertEquals(1, encomenda.getAlteracoes().size());
    }

    @Test
    void rejeitaQuantidadePrecoOuPagamentoInvalidos() {
        assertThrows(IllegalArgumentException.class,
                () -> new ItemEncomenda("Caneca", null, 0, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class,
                () -> new ItemEncomenda("Caneca", null, 1, BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new ItemEncomenda("Caneca", null, 1, new BigDecimal("0.001")));
        assertThrows(IllegalArgumentException.class, () -> pagar("-1"));
        assertThrows(IllegalArgumentException.class, () -> pagar("0"));
        assertThrows(IllegalArgumentException.class, () -> pagar("0.001"));
        assertTrue(encomenda.getPagamentos().isEmpty());
    }

    @Test
    void registraPagamentosParciaisERejeitaValorAcimaDoSaldo() {
        pagar("20");
        assertEquals(new BigDecimal("30.00"), encomenda.getSaldoRestante());
        assertFalse(encomenda.estaQuitada());
        assertThrows(IllegalArgumentException.class, () -> pagar("30.01"));
        assertEquals(1, encomenda.getPagamentos().size());
        pagar("30");
        assertEquals(new BigDecimal("50.00"), encomenda.calcularTotalPago());
        assertTrue(encomenda.estaQuitada());
        assertEquals(RESPONSAVEL, encomenda.getAlteracoes().getLast().getResponsavel());
    }

    @Test
    void exigeProducaoConcluidaESaldoQuitadoParaEntregar() {
        var outraEncomenda = new Encomenda(cliente, PRAZO, null);
        outraEncomenda.adicionarItem(new ItemEncomenda("Caneca", null, 1, new BigDecimal("25")), RESPONSAVEL);
        outraEncomenda.registrarPagamento(new BigDecimal("25"), FormaPagamento.PIX, null, RESPONSAVEL);
        assertThrows(IllegalStateException.class, () -> outraEncomenda.entregar(RESPONSAVEL));
        outraEncomenda.iniciarProducao(RESPONSAVEL);
        assertThrows(IllegalStateException.class, () -> outraEncomenda.entregar(RESPONSAVEL));

        encomenda.iniciarProducao(RESPONSAVEL);
        encomenda.marcarComoPronta(RESPONSAVEL);
        pagar("20");
        assertThrows(IllegalStateException.class, () -> encomenda.entregar(RESPONSAVEL));
        pagar("30");
        encomenda.entregar(RESPONSAVEL);
        assertEquals(StatusEncomenda.ENTREGUE, encomenda.getStatus());
        assertEquals("Encomenda entregue.", encomenda.getAlteracoes().getLast().getDescricao());
        assertThrows(IllegalStateException.class, () -> encomenda.reagendarEntrega(PRAZO.plusDays(1), RESPONSAVEL));
        assertThrows(IllegalStateException.class, () -> encomenda.entregar(RESPONSAVEL));
    }

    @Test
    void registraPersonalizacaoEPrazoComResponsavelEData() {
        var novoPrazo = PRAZO.plusDays(3);
        assertThrows(IllegalArgumentException.class, () -> encomenda.reagendarEntrega(novoPrazo, " "));
        assertEquals(PRAZO, encomenda.getPrazoEntrega());
        assertThrows(IllegalArgumentException.class,
                () -> encomenda.alterarPersonalizacao(item, "x".repeat(256), RESPONSAVEL));
        assertEquals("Azul", item.getDescricaoPersonalizacao());
        assertEquals(1, encomenda.getAlteracoes().size());

        encomenda.alterarPersonalizacao(item, "Verde", RESPONSAVEL);
        encomenda.reagendarEntrega(novoPrazo, "Luciano Braga");
        encomenda.reagendarEntrega(novoPrazo, "Luciano Braga");
        assertEquals("Verde", item.getDescricaoPersonalizacao());
        assertEquals(novoPrazo, encomenda.getPrazoEntrega());
        assertEquals(3, encomenda.getAlteracoes().size());
        var personalizacao = encomenda.getAlteracoes().get(1);
        assertTrue(personalizacao.getDescricao().contains("Azul"));
        assertTrue(personalizacao.getDescricao().contains("Verde"));
        var reagendamento = encomenda.getAlteracoes().getLast();
        assertEquals("Luciano Braga", reagendamento.getResponsavel());
        assertNotNull(reagendamento.getDataAlteracao());
        assertSame(encomenda, reagendamento.getEncomenda());
    }

    @Test
    void rejeitaProducaoSemItensEEdicaoDeItemComProducaoConcluida() {
        var encomendaVazia = new Encomenda(cliente, PRAZO, null);
        assertThrows(IllegalStateException.class, () -> encomendaVazia.iniciarProducao(RESPONSAVEL));
        assertThrows(IllegalArgumentException.class,
                () -> encomendaVazia.alterarPersonalizacao(item, "Verde", RESPONSAVEL));
        encomenda.iniciarProducao(RESPONSAVEL);
        encomenda.marcarComoPronta(RESPONSAVEL);
        assertThrows(IllegalStateException.class,
                () -> encomenda.alterarPersonalizacao(item, "Verde", RESPONSAVEL));
    }

    private void pagar(String valor) {
        encomenda.registrarPagamento(new BigDecimal(valor), FormaPagamento.PIX, null, RESPONSAVEL);
    }
}
