
package br.com.gerenciador.gerenciadorencomendas.internal.encomenda.entity;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity
@Table(name = "alteracoes_encomenda")
@Getter
public class AlteracaoEncomenda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 1000)
    private String descricao;

    @Column(nullable = false)
    private LocalDateTime dataAlteracao;

    @Column(nullable = false)
    private String responsavel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "encomenda_id", nullable = false)
    private Encomenda encomenda;

    protected AlteracaoEncomenda() {
    }

    AlteracaoEncomenda(Encomenda encomenda, String descricao, String responsavel) {
        if (descricao == null || descricao.isBlank() || descricao.length() > 1000) {
            throw new IllegalArgumentException("A descrição é obrigatória e deve ter até 1000 caracteres.");
        }
        if (responsavel == null || responsavel.isBlank() || responsavel.strip().length() > 255) {
            throw new IllegalArgumentException("O responsável é obrigatório e deve ter até 255 caracteres.");
        }
        this.encomenda = encomenda;
        this.descricao = descricao;
        this.responsavel = responsavel.strip();
        this.dataAlteracao = LocalDateTime.now();
    }
}
