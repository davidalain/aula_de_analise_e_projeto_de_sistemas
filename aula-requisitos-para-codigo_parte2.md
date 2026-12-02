---
marp: true
theme: default
paginate: true
size: 16:9
header: 'Análise e Projeto de Sistemas — Dos requisitos ao código'
footer: 'Parte 2: Padrões de projeto e padrões arquiteturais'
style: |
  /* Slides de conteúdo: fundo branco + texto quase preto */
  section {
    font-size: 26px;
    padding: 50px 60px;
    background: #ffffff;
    color: #1f2937;
  }
  header, footer, section::after { color: #4b5563; }
  h1 { color: #1e3a8a; }
  h2 { color: #1e40af; border-bottom: 3px solid #f59e0b; padding-bottom: 6px; }
  strong { color: #111827; }
  pre { font-size: 0.72em; line-height: 1.35; border-radius: 8px; background: #f3f4f6; color: #1f2937; }
  code { font-family: 'Fira Code', 'JetBrains Mono', Consolas, monospace; }
  :not(pre) > code { background: #e5e7eb; color: #111827; }
  table { font-size: 0.8em; }
  th { background: #1e3a8a; color: #ffffff; }
  td { background: #ffffff; color: #1f2937; }
  tr:nth-child(2n) td { background: #f3f4f6; }
  /* Slides de seção e capa */
  section.secao {
    background: linear-gradient(135deg, #172554 0%, #1e3a8a 100%);
    color: #ffffff;
    justify-content: center;
  }
  section.secao h1, section.secao h2 { color: #ffffff; border: none; }
  section.secao h2 { color: #fde68a; }
  section.capa {
    background: linear-gradient(135deg, #1e3a8a 0%, #172554 100%);
    color: #ffffff;
    justify-content: center;
    text-align: center;
  }
  section.capa h1 { color: #ffd43b; font-size: 2.2em; }
  section.capa h2 { color: #ffffff; border: none; }
  section.capa p { color: #e5e7eb; font-size: 0.9em; }
  section.secao strong, section.capa strong { color: #ffffff; }
  section.secao header, section.secao footer, section.secao::after,
  section.capa header, section.capa footer, section.capa::after { color: #e5e7eb; }
  section.secao :not(pre) > code, section.capa :not(pre) > code { background: rgba(255, 255, 255, 0.2); color: #ffffff; }
  /* Caixas de destaque */
  .dica { background: #fef3c7; color: #1f2937; border-left: 6px solid #b45309; padding: 10px 16px; border-radius: 6px; font-size: 0.85em; }
  .alerta { background: #fee2e2; color: #1f2937; border-left: 6px solid #b91c1c; padding: 10px 16px; border-radius: 6px; font-size: 0.85em; }
  .cols { display: grid; grid-template-columns: 1fr 1fr; gap: 24px; }
  .cols3 { display: grid; grid-template-columns: 1fr 1fr 1fr; gap: 16px; }
---

<!-- _class: capa -->
<!-- _header: '' -->
<!-- _footer: '' -->
<!-- _paginate: false -->

Prof. David Alain do Nascimento

Análise e Desenvolvimento de Sistemas - IFPE Campus Paulista

## Análise e Projeto de Sistemas

# Dos requisitos ao código
## Parte 2: Padrões de projeto e padrões arquiteturais

Estudo de caso: **Sistema Locadora de Veículos**

---

<!-- _class: secao -->

# Padrões de projeto e arquiteturais

Ao final, você deverá ser capaz de:

- Identificar os padrões presentes em um sistema Java.
- Explicar o problema que cada padrão resolve.
- Reconhecer os padrões no código da locadora.
- Avaliar benefícios e custos das escolhas arquiteturais.

---

## O projeto analisado (Locadora de Veículos)

O sistema gerencia três conceitos principais:

- **Cliente:** dados cadastrais e CPF.
- **Veículo:** placa, marca, modelo e diária.
- **Locação:** associa cliente e veículo, datas, valor e situação.

A aplicação não possui interface gráfica. Os casos de uso são demonstrados pela classe `Aplicacao`.

---

## Visão geral da arquitetura

![Visão geral da arquitetura em camadas da locadora w:1060](img/arquitetura-camadas.svg)

Cada camada tem uma responsabilidade predominante.

---

## Quais padrões foram identificados?

| Elemento | Classificação |
|---|---|
| Facade | Padrão GoF estrutural |
| DAO | Padrão de acesso a dados |
| Repository | Padrão arquitetural de persistência |
| Service Layer | Padrão arquitetural/corporativo |
| DTO | Padrão de transferência de dados |
| Injeção de dependência | Técnica/princípio de projeto |
| ConnectionFactory | Fábrica simples, não GoF Factory Method |

> DAO, Repository, Service Layer e DTO não fazem parte dos 23 padrões GoF (Gang of Four)*.

*Livro: **Design Patterns: Elements of Reusable Object-Oriented Software.** Autores: _Erich Gamma, Richard Helm, Ralph Johnson e John Vlissides._ Publicado em 1994 · Addison-Wesley

---

<!-- _class: secao -->

# 1. Facade

## O problema: complexidade para o cliente

Imagine que a interface de atendimento precise alugar um veículo.

Sem uma fachada, ela teria que conhecer e coordenar:

- Serviço de clientes;
- Serviço de veículos;
- Serviço de locações;
- Regras de negócio;
- Conversões entre entidades e DTOs.

Isso acopla a interface a várias partes internas do sistema.

---

## Facade: a ideia

**Facade** fornece uma interface simplificada para um conjunto de subsistemas.

A fachada:

- Oculta detalhes internos;
- Centraliza operações de alto nível;
- Coordena chamadas a diferentes componentes;
- Reduz o acoplamento entre o cliente e os subsistemas.

**Categoria GoF:** estrutural.

---

## Facade na locadora

A classe `LocadoraFacade` é a porta de entrada dos casos de uso.

```java
public class LocadoraFacade {

    private final ClienteService clienteService;
    private final VeiculoService veiculoService;
    private final LocacaoService locacaoService;

    // métodos de alto nível...
}
```

O código externo não precisa instanciar nem coordenar os três serviços.

---

## Exemplo real: alugar um veículo

```java
public LocacaoDTO alugarVeiculo(
        String cpf,
        String placa,
        LocalDate dataInicio,
        LocalDate dataPrevista) {

    Cliente cliente = clienteService.buscarPorCpf(cpf);
    Veiculo veiculo = veiculoService.buscarPorPlaca(placa);

    return paraDto(
        locacaoService.alugarVeiculo(
            cliente, veiculo, dataInicio, dataPrevista
        )
    );
}
```

Um único método coordena a busca do cliente, a busca do veículo e a criação da locação.

---

## Fluxo simplificado do Facade

![Diagrama de sequência simplificado de alugarVeiculo na Facade w:1060](img/fluxo-facade-alugar.svg)

A fachada coordena o caso de uso; as regras continuam nos serviços.

---

## O que o Facade não deve fazer?

A fachada não deve absorver toda a lógica do sistema.

**Boa divisão no projeto:**

- `LocadoraFacade`: coordena o caso de uso e converte DTOs.
- `LocacaoService`: valida datas, disponibilidade e calcula valores.
- `LocacaoRepository`: recupera e organiza os dados da locação.
- `LocacaoDao`: executa SQL.

Se as regras de negócio fossem transferidas para a fachada, ela se tornaria uma classe excessivamente complexa.

---

## Benefícios e custos do Facade

**Benefícios**

- Interface de uso mais simples;
- Menor acoplamento do código cliente;
- Um ponto de entrada para os casos de uso;
- Facilita testes de integração dos fluxos.

**Cuidados**

- Pode virar uma classe grande demais;
- Não deve duplicar regras dos serviços;
- Não substitui uma boa divisão de responsabilidades.

---

<!-- _class: secao -->

# 2. Data Access Object (DAO)

## O problema: misturar negócio e SQL

Considere uma operação de cadastro de cliente.

Se a regra de CPF, a validação de nome e o comando SQL estiverem no mesmo método, mudanças no banco podem afetar diretamente as regras de negócio.

O DAO separa a persistência do restante da aplicação.

---

## DAO: a ideia

**Data Access Object** encapsula o acesso a uma fonte de dados.

Responsabilidades típicas:

- Executar comandos SQL;
- Consultar registros;
- Converter linhas do banco em objetos;
- Isolar detalhes de JDBC e SQL.

O restante da aplicação utiliza métodos Java, sem precisar conhecer os comandos SQL.

---

## Interface genérica DAO

O projeto define um contrato comum:

```java
public interface DAO<T> {
    void inserir(T entidade);

    Optional<T> buscarPorId(Long id);

    List<T> listarTodos();

    boolean atualizar(T entidade);

    boolean remover(Long id);
}
```

O tipo genérico `T` permite reutilizar o contrato para Cliente, Veículo e Locação.

---

## Implementação: ClienteDao

```java
public class ClienteDao implements DAO<Cliente> {

    private final ConnectionFactory connectionFactory;

    public ClienteDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    // operações SQL de Cliente
}
```

`ClienteDao` conhece a tabela `cliente`, os comandos SQL e a conversão dos resultados.

---

## Exemplo real de persistência

```java
String sql = """
    INSERT INTO cliente (nome, cpf, telefone, email)
    VALUES (?, ?, ?, ?)
    """;

try (Connection con = connectionFactory.getConnection();
     PreparedStatement ps =
         con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

    ps.setString(1, cliente.getNome());
    ps.setString(2, cliente.getCpf());
    ps.setString(3, cliente.getTelefone());
    ps.setString(4, cliente.getEmail());

    ps.executeUpdate();
}
```

O DAO trata os detalhes de JDBC e de execução do comando.

---

## Um DAO para cada entidade persistida

![Interface DAO genérica realizada por um DAO para cada tabela w:950](img/dao-por-entidade.svg)

Cada implementação conhece o SQL da sua tabela.

A interface comum padroniza as operações CRUD, enquanto métodos específicos atendem consultas particulares.

---

## Tratamento de erros no DAO

O projeto encapsula exceções JDBC em uma exceção própria:

```java
catch (SQLException e) {
    throw new DataAccessException(
        "Erro ao inserir cliente", e
    );
}
```

Assim, as camadas superiores não precisam tratar diretamente `SQLException`.

A exceção original é preservada como causa.

---

## Benefícios e custos do DAO

**Benefícios**

- Isola SQL e JDBC;
- Facilita trocar detalhes de persistência;
- Evita duplicação de operações comuns;
- Facilita testes com substitutos da camada de dados.

**Cuidados**

- DAOs podem acumular consultas muito específicas;
- SQL repetido entre classes pode exigir refatoração;
- O DAO não deve concentrar regras de negócio.

---

<!-- _class: secao -->

# 3. Repository

## O problema: pensar apenas em tabelas

O DAO costuma organizar o acesso em torno de tabelas e comandos SQL.

Mas o domínio da aplicação trabalha com objetos e relações:

- Uma locação pertence a um cliente;
- Uma locação utiliza um veículo;
- O caso de uso precisa receber uma locação completa.

O Repository oferece uma visão de coleção de objetos do domínio.

---

## Repository: a ideia

Um **Repository** intermedeia o domínio e a persistência.

Ele apresenta operações orientadas ao modelo de domínio, escondendo como os dados são recuperados.

Pode:

- Consultar e persistir agregados ou entidades;
- Combinar fontes de dados;
- Montar objetos completos;
- Oferecer consultas com significado para o domínio.

---

## Repository no projeto

O projeto possui um contrato próprio:

```java
public interface Repository<T> {
    T inserir(T entidade);

    Optional<T> buscarPorId(Long id);

    List<T> listarTodos();

    boolean atualizar(T entidade);

    boolean remover(Long id);
}
```

Há repositórios concretos para Cliente, Veículo e Locação.

O contrato é parecido com o DAO, mas a intenção arquitetural é diferente.

---

## DAO e Repository: diferença de intenção

| DAO | Repository |
|---|---|
| Foco no acesso à fonte de dados | Foco na persistência de objetos do domínio |
| Conhece SQL/JDBC | Pode coordenar DAOs |
| Normalmente organiza operações por tabela | Pode montar entidades relacionadas |
| Retorna dados mapeados | Entrega objetos prontos para o domínio |

No projeto, `LocacaoDao` lê a tabela `locacao`; `LocacaoRepository` completa as relações.

---

## Exemplo: LocacaoDao

O DAO recupera os identificadores das relações:

```java
l.setCliente(new Cliente(
    rs.getLong("cliente_id"), null, null, null, null
));

l.setVeiculo(new Veiculo(
    rs.getLong("veiculo_id"), null, null, null, 0, null
));
```

Ele não carrega todos os dados de cliente e veículo.

Essa decisão está documentada no próprio código.

---

## Exemplo: LocacaoRepository

O Repository completa o objeto:

```java
private Locacao completar(Locacao locacao) {
    locacao.setCliente(
        clienteDao.buscarPorId(
            locacao.getCliente().getId()
        ).orElseThrow()
    );

    locacao.setVeiculo(
        veiculoDao.buscarPorId(
            locacao.getVeiculo().getId()
        ).orElseThrow()
    );

    return locacao;
}
```

O serviço recebe uma locação com cliente e veículo carregados.

---

## O Repository coordena mais de um DAO

![LocacaoRepository coordenando LocacaoDao, ClienteDao e VeiculoDao w:1000](img/repository-coordena-daos.svg)

Essa coordenação é uma evidência concreta de que `LocacaoRepository` não é apenas um encaminhador de chamadas.

Ele tem uma responsabilidade de montagem do objeto de domínio.

---

## Benefícios e cuidados do Repository

**Benefícios**

- Aproxima persistência e modelo de domínio;
- Esconde a composição dos dados;
- Centraliza consultas com significado para o domínio;
- Reduz conhecimento de persistência nos serviços.

**Ponto de atenção no projeto**

`listarTodos()` carrega cada locação e depois consulta cliente e veículo individualmente.

Isso pode gerar muitas consultas adicionais (problema conhecido como **N+1 queries**).

Uma consulta com `JOIN` ou uma estratégia de carregamento em lote pode melhorar o desempenho.

---

<!-- _class: secao -->

# 4. Service Layer

## O problema: onde ficam as regras de negócio?

Uma aplicação não deve espalhar regras entre:

- Interface;
- Fachada;
- DAO;
- Classes de persistência.

É necessário um lugar para representar operações e regras dos casos de uso.

A Service Layer cumpre esse papel.

---

## Service Layer: a ideia

A **camada de serviços** define operações que representam ações da aplicação.

Responsabilidades comuns:

- Executar casos de uso;
- Validar regras de negócio;
- Coordenar repositórios;
- Controlar o fluxo de operações;
- Aplicar políticas do domínio.

Ela não deve depender de detalhes de tela nem escrever SQL diretamente.

---

## Service Layer no projeto

Há uma interface genérica:

```java
public interface Service<T> {
    T inserir(T entidade);

    T buscarPorId(Long id);

    List<T> listarTodos();

    T atualizar(T entidade);

    void remover(Long id);
}
```

As classes `ClienteService`, `VeiculoService` e `LocacaoService` implementam esse contrato.

---

## Exemplo: validação de cliente

```java
private void validar(Cliente cliente) {
    if (cliente.getNome() == null ||
        cliente.getNome().isBlank()) {
        throw new RegraNegocioException(
            "Nome do cliente é obrigatório"
        );
    }

    if (!isCpfValido(cliente.getCpf())) {
        throw new RegraNegocioException(
            "CPF inválido: " + cliente.getCpf()
        );
    }

    cliente.setCpf(somenteDigitos(cliente.getCpf()));
}
```

A regra de validação está no serviço, não no DAO nem na fachada.

---

## Exemplo: regra de disponibilidade

```java
if (locacaoRepository.existeLocacaoAtivaDoVeiculo(
        veiculo.getId(), locacao.getId())) {

    throw new RegraNegocioException(
        "Veículo já possui locação ativa"
    );
}
```

A regra de negócio consulta o Repository para saber se o veículo pode ser alugado.

---

## Exemplo: cálculo do valor

```java
public BigDecimal calcularValorTotal(Locacao locacao) {
    LocalDate fim = locacao.getDataDevolucao() != null
        ? locacao.getDataDevolucao()
        : locacao.getDataPrevistaDevolucao();

    long diarias = Math.max(
        1,
        ChronoUnit.DAYS.between(
            locacao.getDataInicio(), fim
        )
    );

    return locacao.getVeiculo().getValorDiaria()
        .multiply(BigDecimal.valueOf(diarias));
}
```

O cálculo é parte da regra do caso de uso de locação.

---

## Separação de responsabilidades

![Pergunta respondida por cada camada w:1060](img/separacao-responsabilidades.svg)

Cada camada responde a uma pergunta diferente.

---

## Benefícios e cuidados da Service Layer

**Benefícios**

- Regras de negócio centralizadas;
- Casos de uso explícitos;
- Reutilização entre diferentes interfaces;
- Testes mais focados;
- Menor dependência de JDBC.

**Cuidados**

- Evitar serviços que sejam apenas repassadores sem necessidade;
- Evitar serviços gigantes;
- Manter regras próximas ao domínio quando fizer sentido;
- Considerar transações em operações que alteram múltiplos dados.

---

<!-- _class: secao -->

# 5. Data Transfer Object (DTO)

## O problema: expor entidades diretamente

Uma entidade de domínio pode conter:

- Identificadores internos;
- Relações com outros objetos;
- Dados usados apenas internamente;
- Estado que não deve ser exposto ao cliente da API ou interface.

Expor diretamente essas entidades cria dependência entre a interface e o modelo interno.

---

## DTO: a ideia

**Data Transfer Object** é um objeto simples usado para transportar dados entre camadas ou fronteiras de comunicação.

Um DTO:

- Define quais dados serão enviados;
- Pode reunir informações de várias entidades;
- Evita expor diretamente o modelo interno;
- Pode representar dados de entrada ou saída.

DTO não deve ser confundido com entidade de domínio.

---

## DTO no projeto: ClienteDTO

```java
public record ClienteDTO(
    Long id,
    String nome,
    String cpf,
    String telefone,
    String email
) {}
```

O projeto utiliza `record`, recurso do Java adequado a objetos de dados imutáveis.

---

## DTO de locação

```java
public record LocacaoDTO(
    Long id,
    String clienteNome,
    String clienteCpf,
    String veiculoPlaca,
    LocalDate dataInicio,
    LocalDate dataPrevistaDevolucao,
    LocalDate dataDevolucao,
    BigDecimal valorTotal,
    String status
) {}
```

O DTO reúne dados de locação, cliente e veículo em uma estrutura voltada à transferência.

A interface não precisa receber o grafo completo de entidades.

---

## Conversão de entidade para DTO

Na fachada:

```java
private static LocacaoDTO paraDto(Locacao l) {
    return new LocacaoDTO(
        l.getId(),
        l.getCliente().getNome(),
        l.getCliente().getCpf(),
        l.getVeiculo().getPlaca(),
        l.getDataInicio(),
        l.getDataPrevistaDevolucao(),
        l.getDataDevolucao(),
        l.getValorTotal(),
        l.getStatus().name()
    );
}
```

A fachada transforma o objeto de domínio em uma representação apropriada para o consumidor.

---

## Entrada e saída usando DTO

![DTO na entrada e na saída da Facade w:1100](img/dto-entrada-saida.svg)

No retorno, o caminho é inverso: entidade → DTO → consumidor.

---

## Benefícios e cuidados do DTO

**Benefícios**

- Controla os dados expostos;
- Desacopla interface e entidades;
- Facilita versionamento de APIs;
- Evita serializar relações desnecessárias;
- Permite formatos diferentes para cada caso de uso.

**Cuidados**

- Exige conversões;
- Pode gerar muitas classes;
- Não deve concentrar regras de negócio;
- É importante diferenciar DTO de entidade.

---

<!-- _class: secao -->

# 6. Injeção de Dependência

## O problema: criar dependências dentro da classe

Se um serviço instancia diretamente seus repositórios, ele fica responsável por saber como construí-los.

Isso dificulta substituir implementações e testar o serviço isoladamente.

A Injeção de Dependência transfere a criação das dependências para outro componente.

---

## Injeção por construtor

No projeto, `ClienteService` recebe seus repositórios pelo construtor:

```java
public ClienteService(
        ClienteRepository clienteRepository,
        LocacaoRepository locacaoRepository) {

    this.clienteRepository = clienteRepository;
    this.locacaoRepository = locacaoRepository;
}
```

As dependências são armazenadas em campos `final`.

Isso deixa explícito o que a classe precisa para funcionar.

---

## Composition Root: montagem das dependências

A `LocadoraFacade` instancia os componentes e conecta as camadas:

```java
ClienteRepository clienteRepository =
    new ClienteRepository(clienteDao);

LocacaoRepository locacaoRepository =
    new LocacaoRepository(
        locacaoDao, clienteDao, veiculoDao
    );

this.clienteService =
    new ClienteService(
        clienteRepository, locacaoRepository
    );
```

A montagem ocorre em um ponto conhecido da aplicação.

---

## Benefícios da Injeção de Dependência

- Reduz acoplamento entre criação e uso;
- Torna dependências explícitas;
- Facilita testes com implementações substitutas;
- Permite trocar componentes sem reescrever a lógica do serviço.

**Atenção:** Injeção de Dependência é uma técnica/princípio de projeto, não um dos 23 padrões GoF.

---

<!-- _class: secao -->

# 7. ConnectionFactory: o que é e o que não é?

## A classe do projeto

```java
public class ConnectionFactory {

    private final String url;

    public ConnectionFactory(String url) {
        this.url = url;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, "sa", "");
    }
}
```

Ela centraliza a criação de conexões JDBC e evita repetir a chamada ao `DriverManager` em cada DAO.

---

## É o padrão GoF Factory Method?

**Não, na implementação atual.**

O Factory Method GoF define um método de criação que pode ser especializado por subclasses, delegando a decisão do tipo concreto criado.

A `ConnectionFactory` do projeto:

- Não possui subclasses criadoras;
- Não declara um método abstrato de fábrica;
- Não permite especialização polimórfica da criação;
- Encapsula uma chamada de criação em uma classe utilitária.

É adequado chamá-la de **fábrica simples de conexões** ou componente de criação.

---

<!-- _class: secao -->

# 8. O que não foi identificado?

A análise do código não encontrou evidência suficiente para afirmar o uso dos seguintes padrões GoF:

| Padrão | Por que não afirmar |
|---|---|
| Singleton | `ConnectionFactory` não controla instância única |
| Factory Method | Não há hierarquia de criadores |
| Abstract Factory | Não há famílias de objetos relacionados |
| Strategy | Não há conjunto de algoritmos intercambiáveis |
| Observer | Não há mecanismo de inscrição/notificação |
| Decorator | Não há composição dinâmica de responsabilidades |
| Adapter | Não há adaptação explícita de interfaces incompatíveis |

O nome de uma classe ou método, isoladamente, não comprova um padrão.

---

## Resumo: padrões e técnicas do projeto

| Padrão / técnica | Onde aparece |
|---|---|
| Facade | `LocadoraFacade` |
| DAO | `DAO<T>`, `ClienteDao`, `VeiculoDao`, `LocacaoDao` |
| Repository | `Repository<T>` e implementações |
| Service Layer | `Service<T>` e serviços concretos |
| DTO | `ClienteDTO`, `VeiculoDTO`, `LocacaoDTO` |
| Injeção de Dependência | Construtores dos serviços e repositórios |
| Fábrica simples | `ConnectionFactory` |

---

## Como os padrões trabalham juntos?

![Padrões de projeto e arquiteturais trabalhando juntos w:975](img/padroes-juntos.svg)

Os padrões não competem entre si: cada um resolve um problema em uma parte da arquitetura.

---

## Exercício de fixação

Considere o método `alugarVeiculo` da `LocadoraFacade`.

1. Qual padrão simplifica o acesso aos serviços?
2. Qual camada verifica a disponibilidade do veículo?
3. Qual componente executa o SQL?
4. Qual padrão permite entregar apenas os dados necessários ao consumidor?
5. Qual técnica permite fornecer repositórios ao serviço pelo construtor?

---

## Discussão

**Por que `LocacaoRepository` é mais do que um simples encaminhador?**

Considere o método `completar()`:

- O DAO recupera a locação e os identificadores relacionados;
- O Repository consulta outros DAOs;
- O Repository devolve uma locação com cliente e veículo completos.

Que vantagens essa divisão oferece? Que custo de desempenho pode surgir ao listar muitas locações?

---

## Conclusões

- O projeto implementa uma arquitetura em camadas.
- `Facade` é o padrão GoF identificado com clareza.
- DAO, Repository, Service Layer e DTO são padrões arquiteturais/corporativos.
- A Injeção de Dependência é aplicada por construtor.
- `ConnectionFactory` centraliza a criação de conexões, mas não é Factory Method GoF.

**A principal lição:** identificar um padrão exige observar a estrutura e a intenção do código, não apenas o nome das classes.

---

## Referências para aprofundamento

- Gamma, E. et al. *Design Patterns: Elements of Reusable Object-Oriented Software*. Addison-Wesley, 1994.
- Fowler, Martin. *Patterns of Enterprise Application Architecture*. Addison-Wesley, 2002.
- Oracle. *Java Documentation*: https://docs.oracle.com/en/java/
- Código-fonte analisado: Sistema Locadora de Veículos (Java 21).
