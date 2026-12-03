# Diagrama de classes

```mermaid
classDiagram
    Cliente "1" -- "0..*" Encomenda : realiza
    Encomenda "1" *-- "0..*" ItemEncomenda : contém
    Encomenda "1" *-- "0..*" AlteracaoEncomenda : registra
    Encomenda "1" -- "0..*" Pagamento : recebe
    Encomenda --> StatusEncomenda : status
    Pagamento --> FormaPagamento : formaPagamento

    class Cliente {
        -Long id
        -String nome
        -String telefone
        -String email
        -LocalDateTime dataCadastro
        +atualizarTelefone(telefone)
        +atualizarEmail(email)
    }
    class Encomenda {
        -Long id
        -LocalDateTime dataCriacao
        -LocalDate prazoEntrega
        -BigDecimal valorTotal
        -StatusEncomenda status
        -String observacoes
        +adicionarItem(item, responsavel)
        +alterarPersonalizacao(item, descricao, responsavel)
        +reagendarEntrega(novoPrazo, responsavel)
        +iniciarProducao(responsavel)
        +marcarComoPronta(responsavel)
        +registrarPagamento(valor, formaPagamento, observacao, responsavel) Pagamento
        +getSaldoRestante() BigDecimal
        +estaQuitada() boolean
        +entregar(responsavel)
    }
    class ItemEncomenda {
        -Long id
        -String nomeProduto
        -String descricaoPersonalizacao
        -Integer quantidade
        -BigDecimal valorUnitario
        +calcularSubtotal() BigDecimal
    }
    class AlteracaoEncomenda {
        -Long id
        -String descricao
        -LocalDateTime dataAlteracao
        -String responsavel
    }
    class Pagamento {
        -Long id
        -BigDecimal valor
        -LocalDateTime dataPagamento
        -FormaPagamento formaPagamento
        -String observacao
    }
    class StatusEncomenda {
        <<enumeration>>
        RECEBIDA
        EM_ANALISE
        AGUARDANDO_MATERIAL
        EM_PRODUCAO
        PRONTA
        SAIU_PARA_ENTREGA
        ENTREGUE
        CANCELADA
    }
    class FormaPagamento {
        <<enumeration>>
        PIX
        DINHEIRO
        CARTAO
        TRANSFERENCIA
    }
```
