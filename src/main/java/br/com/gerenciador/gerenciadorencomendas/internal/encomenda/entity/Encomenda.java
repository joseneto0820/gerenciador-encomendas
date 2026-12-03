package br.com.gerenciador.gerenciadorencomendas.internal.encomenda.entity;

import br.com.gerenciador.gerenciadorencomendas.domain.enums.FormaPagamento;
import br.com.gerenciador.gerenciadorencomendas.domain.enums.StatusEncomenda;
import br.com.gerenciador.gerenciadorencomendas.internal.cliente.entity.Cliente;
import br.com.gerenciador.gerenciadorencomendas.internal.pagamento.entity.Pagamento;
import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "encomendas")
@Getter
public class Encomenda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime dataCriacao;

    @Column(nullable = false)
    private LocalDate prazoEntrega;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal valorTotal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusEncomenda status;

    @Column(length = 1000)
    private String observacoes;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @OneToMany(mappedBy = "encomenda", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemEncomenda> itens = new ArrayList<>();

    @OneToMany(mappedBy = "encomenda", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<AlteracaoEncomenda> alteracoes = new ArrayList<>();

    @OneToMany(mappedBy = "encomenda", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @OrderBy("id ASC")
    private List<Pagamento> pagamentos = new ArrayList<>();

    protected Encomenda() {
    }

    public Encomenda(Cliente cliente, LocalDate prazoEntrega, String observacoes) {
        if (cliente == null || prazoEntrega == null) {
            throw new IllegalArgumentException("O cliente e o prazo de entrega são obrigatórios.");
        }
        if (observacoes != null && observacoes.length() > 1000) {
            throw new IllegalArgumentException("As observações devem ter até 1000 caracteres.");
        }
        this.cliente = cliente;
        this.prazoEntrega = prazoEntrega;
        this.observacoes = observacoes;
        this.dataCriacao = LocalDateTime.now();
        this.valorTotal = BigDecimal.ZERO.setScale(2);
        this.status = StatusEncomenda.RECEBIDA;
        cliente.registrarEncomenda(this);
    }

    public List<ItemEncomenda> getItens() {
        return List.copyOf(itens);
    }

    public List<AlteracaoEncomenda> getAlteracoes() {
        return List.copyOf(alteracoes);
    }

    public List<Pagamento> getPagamentos() {
        return List.copyOf(pagamentos);
    }

    public void adicionarItem(ItemEncomenda item, String responsavel) {
        exigirProducaoNaoConcluida();
        if (item == null) {
            throw new IllegalArgumentException("O item é obrigatório.");
        }
        BigDecimal novoTotal = valorTotal.add(item.calcularSubtotal());
        if (novoTotal.precision() > 19) {
            throw new IllegalArgumentException("O total da encomenda excede o limite de 17 dígitos inteiros.");
        }
        var alteracao = new AlteracaoEncomenda(this, "Item adicionado: " + item.getNomeProduto(), responsavel);
        item.definirEncomenda(this);
        itens.add(item);
        valorTotal = novoTotal;
        alteracoes.add(alteracao);
    }

    public void alterarPersonalizacao(ItemEncomenda item, String descricao, String responsavel) {
        exigirProducaoNaoConcluida();
        if (!itens.contains(item)) {
            throw new IllegalArgumentException("O item deve pertencer à encomenda.");
        }
        String anterior = item.getDescricaoPersonalizacao();
        if (Objects.equals(anterior, descricao)) {
            return;
        }
        var alteracao = new AlteracaoEncomenda(this,
                "Personalização de " + item.getNomeProduto() + " alterada de “"
                        + Objects.toString(anterior, "sem personalização") + "” para “"
                        + Objects.toString(descricao, "sem personalização") + "”.", responsavel);
        item.alterarPersonalizacao(descricao);
        alteracoes.add(alteracao);
    }

    public void reagendarEntrega(LocalDate novoPrazo, String responsavel) {
        exigirEncomendaAberta();
        if (novoPrazo == null) {
            throw new IllegalArgumentException("O novo prazo é obrigatório.");
        }
        if (novoPrazo.equals(prazoEntrega)) {
            return;
        }
        registrarAlteracao("Prazo alterado de " + prazoEntrega + " para " + novoPrazo + ".", responsavel);
        prazoEntrega = novoPrazo;
    }

    public void iniciarProducao(String responsavel) {
        if (status != StatusEncomenda.RECEBIDA && status != StatusEncomenda.AGUARDANDO_MATERIAL
                && status != StatusEncomenda.EM_ANALISE) {
            throw new IllegalStateException("Não é possível iniciar a produção.");
        }
        if (itens.isEmpty()) {
            throw new IllegalStateException("A encomenda precisa ter pelo menos um item para iniciar a produção.");
        }
        registrarAlteracao("Produção iniciada.", responsavel);
        status = StatusEncomenda.EM_PRODUCAO;
    }

    public void marcarComoPronta(String responsavel) {
        if (status != StatusEncomenda.EM_PRODUCAO) {
            throw new IllegalStateException("A encomenda precisa estar em produção.");
        }
        registrarAlteracao("Produção concluída.", responsavel);
        status = StatusEncomenda.PRONTA;
    }

    public Pagamento registrarPagamento(BigDecimal valor, FormaPagamento formaPagamento,
                                        String observacao, String responsavel) {
        exigirEncomendaAberta();
        var pagamento = new Pagamento(this, valor, formaPagamento, observacao);
        if (pagamento.getValor().compareTo(getSaldoRestante()) > 0) {
            throw new IllegalArgumentException("O pagamento ultrapassa o saldo restante.");
        }
        registrarAlteracao("Pagamento de R$ " + pagamento.getValor().toPlainString()
                + " registrado (" + formaPagamento + ").", responsavel);
        pagamentos.add(pagamento);
        return pagamento;
    }

    public void entregar(String responsavel) {
        if (status != StatusEncomenda.PRONTA && status != StatusEncomenda.SAIU_PARA_ENTREGA) {
            throw new IllegalStateException("A encomenda precisa estar pronta para ser entregue.");
        }
        if (!estaQuitada()) {
            throw new IllegalStateException("A encomenda ainda tem pagamento pendente.");
        }
        registrarAlteracao("Encomenda entregue.", responsavel);
        status = StatusEncomenda.ENTREGUE;
    }

    public BigDecimal calcularTotalPago() {
        return pagamentos.stream()
                .map(Pagamento::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getSaldoRestante() {
        return valorTotal.subtract(calcularTotalPago());
    }

    public boolean estaQuitada() {
        return getSaldoRestante().signum() == 0;
    }

    private void registrarAlteracao(String descricao, String responsavel) {
        alteracoes.add(new AlteracaoEncomenda(this, descricao, responsavel));
    }

    private void exigirEncomendaAberta() {
        if (status == StatusEncomenda.ENTREGUE || status == StatusEncomenda.CANCELADA) {
            throw new IllegalStateException("A encomenda está encerrada.");
        }
    }

    private void exigirProducaoNaoConcluida() {
        exigirEncomendaAberta();
        if (status == StatusEncomenda.PRONTA || status == StatusEncomenda.SAIU_PARA_ENTREGA) {
            throw new IllegalStateException("A produção da encomenda já foi concluída.");
        }
    }
}
