# Sistema Locadora de Veículos

Projeto da disciplina de **Análise e Projeto de Sistemas**: a modelagem de uma locadora de veículos
(casos de uso, classes e requisitos) e sua implementação em Java organizada nas camadas
**DAO**, **Repository**, **Service** e **Facade**.

O sistema ainda não tem interface com o usuário. A camada mais alta é a `LocadoraFacade`, que expõe um
método por caso de uso.

## Conteúdo do repositório

| Arquivo / pasta | Descrição |
|---|---|
| [`documento-de-requisitos.md`](documento-de-requisitos.md) | Requisitos funcionais, regras de negócio, requisitos não funcionais, casos de uso detalhados e matriz de rastreabilidade. |
| [`diagrama_caso_de_uso.drawio`](diagrama_caso_de_uso.drawio) | Diagrama de casos de uso: ator Atendente, 13 casos de uso e os «include». |
| [`diagrama-classes.drawio`](diagrama-classes.drawio) | Diagrama de classes da implementação, organizado por pacote. |
| [`consultas-e-montagem-de-objetos.md`](consultas-e-montagem-de-objetos.md) | Material de apoio sobre o padrão DAO: JOIN, consultas separadas e consultas em lote. |
| [`locadora-veiculos/`](locadora-veiculos/) | Código-fonte Java (projeto Maven). Detalhes da arquitetura em [`locadora-veiculos/README.md`](locadora-veiculos/README.md). |

Os arquivos `.drawio` abrem em [diagrams.net](https://app.diagrams.net) ou no VS Code com a extensão
*Draw.io Integration*.

## Funcionalidades

O ator **Atendente** pode:

- **Clientes:** cadastrar, atualizar, remover e consultar (todos, por CPF ou por trecho do nome).
- **Veículos:** cadastrar, atualizar, remover e consultar (todos ou por placa), com a indicação de disponibilidade.
- **Locações:** alugar um veículo, atualizar a locação, devolver o veículo, remover e consultar
  (todas, por id, por cliente ou só as ativas).

Principais regras de negócio:

- O CPF é validado pelos dígitos verificadores e não pode se repetir.
- A placa deve estar no formato antigo (`ABC1234`) ou no Mercosul (`ABC1D23`) e não pode se repetir.
- Um veículo com locação ativa não pode ser alugado de novo.
- Valor total = diárias × valor da diária, com no mínimo 1 diária. É calculado ao alugar, ao atualizar
  e ao devolver (neste caso, pela data efetiva de devolução).
- Uma locação finalizada não pode ser alterada.
- Cliente ou veículo com locações não pode ser removido.

A lista completa (RF01–RF25, RN01–RN16) está no [documento de requisitos](documento-de-requisitos.md).

## Arquitetura

```
LocadoraFacade  →  Service  →  Repository  →  DAO  →  banco H2 (JDBC)
   (DTOs)          (regras)    (agregados)    (SQL)
```

| Camada | Responsabilidade |
|---|---|
| **Facade** | Um método por caso de uso. Recebe e devolve DTOs e combina serviços. Por exemplo, *Alugar veículo* busca o cliente pelo CPF e o veículo pela placa antes de criar a locação. |
| **Service** | Regras de negócio e validações. Cada serviço implementa `Service<T>` e valida os dados ao inserir e ao atualizar. |
| **Repository** | Monta os objetos do domínio. O `LocacaoRepository` completa a locação com o cliente e o veículo usando os três DAOs. |
| **DAO** | Acesso ao banco com **SQL explícito**, escrito em text blocks (`"""`) dentro de cada método. |

O CRUD é genérico nas três camadas inferiores: `DAO<T>`, `Repository<T>` e `Service<T>` definem `inserir`,
`buscarPorId`, `listarTodos`, `atualizar` e `remover`. As operações adicionais têm nomes próprios, como
`buscarPorCpf`, `buscarPorPlaca`, `alugarVeiculo` e `devolverVeiculo`.

```
locadora-veiculos/src/main/java/br/com/locadora/
├── Aplicacao.java   demonstração dos casos de uso
├── facade/          LocadoraFacade
├── dto/             ClienteDTO, VeiculoDTO, LocacaoDTO
├── service/         Service<T>, Cliente/Veiculo/LocacaoService
├── repository/      Repository<T>, Cliente/Veiculo/LocacaoRepository
├── dao/             DAO<T>, Cliente/Veiculo/LocacaoDao
├── conn/            ConnectionFactory
├── exception/       RegraNegocioException, DataAccessException
└── model/           Cliente, Veiculo, Locacao, StatusLocacao
```

## Como executar

### Pré-requisitos

- **JDK 21 ou superior.** O JDK é necessário porque o JRE não traz o compilador `javac`. Para conferir, rode
  `javac -version`.
- **Maven 3.9 ou superior.** Na primeira execução, o Maven baixa o banco H2 e o JUnit.

O banco é um H2 **em memória**: as tabelas são criadas automaticamente quando a `LocadoraFacade` é
instanciada, e os dados se perdem quando o programa termina.

### Testes

```bash
cd locadora
mvn test
```

Os testes ficam em `locadora-veiculos/src/test`. O `LocadoraFacadeTest` percorre todas as camadas sobre um banco H2
novo a cada teste. O `ValidacaoTest` cobre as regras de CPF e de placa.

### Demonstração

```bash
cd locadora
mvn exec:java
```

A demonstração cadastra um cliente e dois veículos, aluga um deles, mostra a recusa ao tentar alugá-lo de
novo, lista a disponibilidade e registra a devolução com o valor recalculado.

### Uso da Facade

```java
LocadoraFacade locadora = new LocadoraFacade();   // H2 em memória

locadora.cadastrarCliente(new ClienteDTO(null, "Ana Souza", "529.982.247-25", "81 99999-0000", "ana@email.com"));
locadora.cadastrarVeiculo(new VeiculoDTO(null, "ABC-1234", "Fiat", "Uno", 2020, new BigDecimal("120.00"), true));

LocalDate hoje = LocalDate.now();
LocacaoDTO locacao = locadora.alugarVeiculo("52998224725", "ABC1234", hoje, hoje.plusDays(3));   // 360.00
LocacaoDTO devolvida = locadora.devolverVeiculo(locacao.id(), hoje.plusDays(5));                 // 600.00
```

Uma regra de negócio violada lança `RegraNegocioException`, com uma mensagem em português.

## Fora do escopo desta versão

Interface com o usuário, autenticação, pagamento, multas por atraso, reservas e controle de transações.
Veja a seção 8 do [documento de requisitos](documento-de-requisitos.md).
