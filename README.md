# Sistema de Gerenciamento de Encomendas

API interna para uma pequena empresa de produtos personalizados. A empresa continua recebendo pedidos pelo WhatsApp, Instagram e presencialmente. O sistema centraliza clientes, encomendas, itens, alterações, prazos e pagamentos para reduzir a perda de informações, o retrabalho e os atrasos.

## Equipe

- José Neto
- Luciano Braga
- Thyago Câmara
- Luiz Gabriel
- Wagner

## Escopo desta versão

- Cadastro de encomendas para clientes existentes, com prazo, observações e itens opcionais.
- Consulta de todas as encomendas, por ID ou por cliente.
- Registro de pagamentos parciais e consulta do total pago, do saldo e da quitação.
- Regras de personalização, reagendamento, produção e entrega implementadas nas entidades. A entrega exige produção concluída e saldo zerado.
- Histórico com descrição, data e responsável para inclusão de itens, personalização, reagendamento, produção, pagamentos e entrega.

O cliente é persistido pelo repositório e pode ser inserido por SQL para a demonstração. As operações de produção, alteração e entrega estão disponíveis no código Java. Nesta versão, a API expõe somente as rotas listadas abaixo. Integração com canais de venda, interface gráfica, autenticação e estoque ficam fora do escopo.

## Arquitetura

A aplicação é um monólito Spring Boot organizado em camadas dentro de cada funcionalidade. Os controllers recebem requisições HTTP, os DTOs definem os dados trocados pela API, os services coordenam as operações e as transações, e os repositories acessam o banco via Spring Data JPA. As entidades concentram as regras de negócio e o mapeamento JPA. Os enums definem os estados da encomenda e as formas de pagamento.

Um único projeto e um único banco simplificam a execução e a manutenção para uma pequena empresa. Separar o código por funcionalidade permite que quatro alunos dividam o trabalho e encontrem os componentes de cada fluxo ao revisar e apresentar o projeto.

```text
src/main/java/br/com/gerenciador/gerenciadorencomendas/
├── GerenciadorEncomendasApplication.java
├── domain/
│   └── enums/ (FormaPagamento, StatusEncomenda)
└── internal/
    ├── cliente/
    │   ├── entity/
    │   └── repository/
    ├── encomenda/
    │   ├── controller/
    │   ├── dto/
    │   ├── entity/
    │   ├── repository/
    │   └── service/
    └── pagamento/
        ├── controller/
        ├── dto/
        ├── entity/
        ├── repository/
        └── service/

src/main/resources/
├── application.properties
└── db/migration/V1__criar_tabelas.sql
src/test/
├── java/
└── resources/application-test.properties
```

## Modelo de domínio

| Entidade | Responsabilidade |
| --- | --- |
| `Cliente` | Guarda nome, telefone, e-mail opcional e data de cadastro. Cada cliente pode ter várias encomendas. |
| `Encomenda` | Pertence a um cliente e reúne os itens, o prazo, o status, o valor total, os pagamentos e o histórico. |
| `ItemEncomenda` | Pertence a uma encomenda e representa um produto, sua personalização, quantidade e preço unitário. |
| `Pagamento` | Pertence a uma encomenda e registra valor, forma, data e observação opcional. |
| `AlteracaoEncomenda` | Pertence a uma encomenda e registra descrição, responsável e data de uma mudança. |

Por exemplo, Ana pode fazer várias encomendas. Em uma delas, duas canecas a R$ 25,00 somam R$ 50,00. Um pagamento de R$ 20,00 deixa R$ 30,00 em aberto. A encomenda pode ser entregue quando a produção estiver concluída e o restante tiver sido pago. Se o prazo mudar, o histórico guarda o prazo anterior, o novo prazo e quem fez a mudança.

O projeto usa `BigDecimal` para valores monetários com duas casas decimais, `LocalDate` para o prazo e `LocalDateTime` para os registros de data e hora. Como ainda não há cadastro de funcionários, o campo `responsavel` guarda o nome ou identificador informado pelo operador. No cadastro com itens, informe o responsável. O pagamento também aceita esse campo e, se omitido por um cliente antigo da API, o histórico guarda `Não informado (API)`.

[Diagrama UML atualizado](docs/diagrama-classes.md)

## Execução

Use JDK 21 e MySQL 8. O Maven Wrapper resolve a distribuição do Maven e as dependências no primeiro uso. Quem já tem Maven instalado pode usar `mvn` nos mesmos comandos.

Crie um banco vazio e use uma conta MySQL com permissões para criar tabelas e ler e gravar dados nesse banco. O Flyway aplica a migração na inicialização.

```sql
CREATE DATABASE gerenciador_encomendas CHARACTER SET utf8mb4;
```

No PowerShell, na raiz do projeto:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/gerenciador_encomendas"
$env:DB_USER = "seu_usuario"
$env:DB_PASSWORD = "sua_senha"
.\mvnw.cmd spring-boot:run
```

No Linux ou macOS, exporte as mesmas variáveis de ambiente e execute `sh mvnw spring-boot:run`. A API inicia em `http://localhost:8080`.

Para a demonstração, insira um cliente no banco depois de iniciar a aplicação e use o ID gerado nas requisições.

```sql
INSERT INTO clientes (nome, telefone, data_cadastro)
VALUES ('Ana', '85999990000', CURRENT_TIMESTAMP);
SELECT LAST_INSERT_ID() AS cliente_id;
```

| Método e rota | Operação |
| --- | --- |
| `POST /api/encomendas` | Cadastra uma encomenda. |
| `GET /api/encomendas` | Lista as encomendas. |
| `GET /api/encomendas/{id}` | Consulta uma encomenda. |
| `GET /api/encomendas/cliente/{clienteId}` | Consulta as encomendas do cliente. |
| `POST /encomendas/{encomendaId}/pagamentos` | Registra um pagamento. |
| `GET /encomendas/{encomendaId}/pagamentos` | Consulta pagamentos, saldo e quitação. |

Exemplo de corpo JSON para cadastrar a encomenda. Use o ID gerado para o cliente.

```json
{
  "clienteId": 1,
  "prazoEntrega": "2027-01-10",
  "observacoes": "Confirmar a arte.",
  "responsavel": "José Neto",
  "itens": [
    {
      "nomeProduto": "Caneca",
      "descricaoPersonalizacao": "Azul com nome",
      "quantidade": 2,
      "valorUnitario": 25.00
    }
  ]
}
```

Use o ID da encomenda retornado pelo cadastro na rota de pagamentos.

```json
{
  "valor": 20.00,
  "formaPagamento": "PIX",
  "responsavel": "Luciano Braga"
}
```

## Compilação e testes

No PowerShell:

```powershell
.\mvnw.cmd clean compile
.\mvnw.cmd test
```

No Linux ou macOS:

```bash
sh mvnw clean compile
sh mvnw test
```

Os testes unitários verificam as regras do domínio. Os testes de integração carregam a aplicação, aplicam a migração em H2 em memória no modo MySQL e exercitam as rotas com MockMvc. A suíte dispensa um servidor MySQL.
