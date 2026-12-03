
package br.com.gerenciador.gerenciadorencomendas.internal.cliente.entity;

import br.com.gerenciador.gerenciadorencomendas.internal.encomenda.entity.Encomenda;
import jakarta.persistence.*;
import lombok.Getter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "clientes")
@Getter
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private String telefone;

    private String email;

    @Column(nullable = false)
    private LocalDateTime dataCadastro;

    @OneToMany(mappedBy = "cliente")
    private List<Encomenda> encomendas = new ArrayList<>();

    protected Cliente() {
    }

    public Cliente(String nome, String telefone, String email) {
        this.nome = validarContatoObrigatorio(nome, "Nome");
        atualizarTelefone(telefone);
        atualizarEmail(email);
        this.dataCadastro = LocalDateTime.now();
    }

    public void atualizarTelefone(String telefone) {
        this.telefone = validarContatoObrigatorio(telefone, "Telefone");
    }

    public void atualizarEmail(String email) {
        if (email != null && email.length() > 255) {
            throw new IllegalArgumentException("O e-mail deve ter até 255 caracteres.");
        }
        this.email = email == null || email.isBlank() ? null : email.strip();
    }

    public List<Encomenda> getEncomendas() {
        return List.copyOf(encomendas);
    }

    public void registrarEncomenda(Encomenda encomenda) {
        Cliente titular = encomenda == null ? null : encomenda.getCliente();
        if (titular == null || (titular != this && (id == null || !id.equals(titular.getId())))) {
            throw new IllegalArgumentException("A encomenda deve pertencer a este cliente.");
        }
        if (!encomendas.contains(encomenda)) {
            encomendas.add(encomenda);
        }
    }

    private static String validarContatoObrigatorio(String valor, String campo) {
        if (valor == null || valor.isBlank() || valor.strip().length() > 255) {
            throw new IllegalArgumentException(campo + " é obrigatório e deve ter até 255 caracteres.");
        }
        return valor.strip();
    }
}
