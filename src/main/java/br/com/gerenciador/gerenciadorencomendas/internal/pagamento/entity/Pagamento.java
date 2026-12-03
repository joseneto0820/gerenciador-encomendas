package br.com.gerenciador.gerenciadorencomendas.internal.pagamento.entity;

import br.com.gerenciador.gerenciadorencomendas.domain.enums.FormaPagamento;
import br.com.gerenciador.gerenciadorencomendas.internal.encomenda.entity.Encomenda;
import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "pagamentos")
@Getter
public class Pagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false)
    private LocalDateTime dataPagamento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FormaPagamento formaPagamento;

    private String observacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "encomenda_id", nullable = false)
    private Encomenda encomenda;

    protected Pagamento() {
    }

    public Pagamento(Encomenda encomenda, BigDecimal valor,
                     FormaPagamento formaPagamento,
                     String observacao) {
        if (encomenda == null) {
            throw new IllegalArgumentException("A encomenda é obrigatória.");
        }
        if (valor == null || valor.signum() <= 0
                || (long) valor.precision() - valor.scale() > 17
                || valor.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("O pagamento deve ser positivo e ter até 17 dígitos inteiros e 2 decimais.");
        }
        if (formaPagamento == null) {
            throw new IllegalArgumentException("A forma de pagamento é obrigatória.");
        }
        if (observacao != null && observacao.length() > 255) {
            throw new IllegalArgumentException("A observação deve ter até 255 caracteres.");
        }
        this.encomenda = encomenda;
        this.valor = valor.setScale(2);
        this.formaPagamento = formaPagamento;
        this.observacao = observacao;
        this.dataPagamento = LocalDateTime.now();
    }
}
