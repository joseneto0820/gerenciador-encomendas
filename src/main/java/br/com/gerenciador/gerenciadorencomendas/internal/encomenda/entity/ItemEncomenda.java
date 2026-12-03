
package br.com.gerenciador.gerenciadorencomendas.internal.encomenda.entity;

import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;

@Entity
@Table(name = "itens_encomenda")
@Getter
public class ItemEncomenda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nomeProduto;

    private String descricaoPersonalizacao;

    @Column(nullable = false)
    private Integer quantidade;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal valorUnitario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "encomenda_id", nullable = false)
    private Encomenda encomenda;

    protected ItemEncomenda() {
    }

    public ItemEncomenda(String nomeProduto,
                         String descricaoPersonalizacao,
                         Integer quantidade,
                         BigDecimal valorUnitario) {

        if (nomeProduto == null || nomeProduto.isBlank() || nomeProduto.strip().length() > 255) {
            throw new IllegalArgumentException("O nome do produto é obrigatório e deve ter até 255 caracteres.");
        }
        if (quantidade == null || quantidade <= 0) {
            throw new IllegalArgumentException("A quantidade deve ser maior que zero.");
        }
        if (valorUnitario == null || valorUnitario.signum() <= 0
                || (long) valorUnitario.precision() - valorUnitario.scale() > 17
                || valorUnitario.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("O valor unitário deve ser positivo e ter até 17 dígitos inteiros e 2 decimais.");
        }
        this.nomeProduto = nomeProduto.strip();
        this.quantidade = quantidade;
        this.valorUnitario = valorUnitario.setScale(2);
        alterarPersonalizacao(descricaoPersonalizacao);
    }

    void alterarPersonalizacao(String descricao) {
        if (descricao != null && descricao.length() > 255) {
            throw new IllegalArgumentException("A personalização deve ter até 255 caracteres.");
        }
        this.descricaoPersonalizacao = descricao;
    }

    public BigDecimal calcularSubtotal() {
        return valorUnitario.multiply(BigDecimal.valueOf(quantidade));
    }

    void definirEncomenda(Encomenda encomenda) {
        if (this.encomenda != null) {
            throw new IllegalStateException("O item já pertence a uma encomenda.");
        }
        this.encomenda = encomenda;
    }
}
