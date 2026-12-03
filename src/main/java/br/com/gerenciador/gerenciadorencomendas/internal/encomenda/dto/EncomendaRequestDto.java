package br.com.gerenciador.gerenciadorencomendas.internal.encomenda.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record EncomendaRequestDto(
        @NotNull @Positive Long clienteId,
        @NotNull LocalDate prazoEntrega,
        String observacoes,
        List<@NotNull ItemRequest> itens,
        String responsavel
) {
    public record ItemRequest(
            String nomeProduto,
            String descricaoPersonalizacao,
            Integer quantidade,
            BigDecimal valorUnitario
    ) {
    }
}
