---
marp: true
theme: default
paginate: true
size: 16:9
header: 'Análise e Projeto de Sistemas — Dos requisitos ao código'
footer: 'Parte 1: Requisitos · Casos de uso · Classes · Código · Rastreabilidade'
style: |
  /* Slides de conteúdo: fundo branco + texto quase preto (contraste ~15:1) */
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
  /* Slides de seção e capa: fundo azul escuro sólido + texto branco (contraste ≥ 8:1) */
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
  /* Caixas de destaque: fundo claro + texto escuro */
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
## Parte 1: Requisitos · Casos de uso · Classes · Código · Rastreabilidade

Estudo de caso: **Sistema Locadora de Veículos**

---

<!-- _class: secao -->

## 🎯 Objetivos

Ao final da aula, você será capaz de:

- **Extrair** classes, atributos e operações a partir do texto dos requisitos
- **Mapear** cada elemento do diagrama de casos de uso para o código
- **Traduzir** cada elemento do diagrama de classes para Java
- **Localizar** no código onde cada regra de negócio é garantida
- **Rastrear** um requisito até o método e o teste que o comprovam

---

<!-- assunto: introducao -->

## 🧭 O caminho que vamos percorrer

![Caminho dos requisitos ao código w:1000](img/caminho-requisitos-codigo.png)

- Cada etapa **refina** a anterior; nenhuma substitui a outra
- **Rastreabilidade** é poder ir e voltar nesse caminho

<div class="dica">

💡 Duas perguntas que você deve conseguir responder sempre: *"por que este método existe?"* e *"onde este requisito foi implementado?"*

</div>

---

<!-- assunto: introducao -->

## 🚗 O estudo de caso

**Sistema Locadora de Veículos** — o Atendente:

- mantém o cadastro de **clientes** e **veículos**
- registra o **aluguel** de um veículo e sua **devolução**
- o sistema **calcula o valor** a pagar

| Artefato | Arquivo no repositório |
|---|---|
| Requisitos | `documento-de-requisitos.md` |
| Casos de uso | `diagrama_caso_de_uso.drawio` |
| Classes | `diagrama-classes.drawio` |
| Código | `locadora-veiculos/src/main/java/br/com/locadora/` |

---

<!-- _class: secao -->
<!-- _header: '' -->

# 1. Requisitos

## O que o sistema deve fazer e quais regras deve respeitar

---

<!-- assunto: requisitos -->

## 📋 Três tipos de requisito, três destinos no código

| Tipo | Pergunta | Exemplo da locadora | Vira no código... |
|---|---|---|---|
| **RF** — funcional | *O que o sistema faz?* | RF15: alugar um veículo | um **método** de caso de uso |
| **RN** — regra de negócio | *Que restrição vale?* | RN10: veículo com locação ATIVA não pode ser alugado | uma **validação** ou uma **consulta** |
| **RNF** — não funcional | *Com que qualidade?* | RNF02: SQL explícito nos DAOs | uma **decisão de arquitetura** |

<div class="dica">

💡 Um **RF** diz **o que** fazer; as **RNs** dizem **quando não** fazer; os **RNFs** dizem **como** construir.

</div>

---

<!-- assunto: requisitos -->

## 🔍 Análise textual: substantivos e verbos

Leia o requisito procurando **substantivos** (negrito) e *verbos* (itálico):

> **RF15** — O sistema deve permitir *alugar* um **veículo**, *identificando* o **cliente** pelo **CPF** e o **veículo** pela **placa** e *informando* a **data de início** e a **data prevista de devolução**.

| Encontrado | Candidato a... | No projeto |
|---|---|---|
| veículo, cliente | **classe** | `Veiculo`, `Cliente` |
| CPF, placa, data de início, data prevista | **atributo** | `cpf`, `placa`, `dataInicio`, `dataPrevistaDevolucao` |
| *alugar* | **operação / caso de uso** | `alugarVeiculo(...)` |

---

<!-- assunto: requisitos -->

## 🕵️ Classes "escondidas" no texto

Nem toda classe aparece como palavra explícita:

- "**alugar** um veículo" → o **ato** de alugar precisa ser registrado → classe **`Locacao`**
- "locação **ATIVA**" / "**FINALIZADA**" (RN12, RN13) → conjunto fixo de valores → **`enum`**

```java
public enum StatusLocacao {
    ATIVA,
    FINALIZADA
}
```

<div class="dica">

💡 Quando um **verbo** gera dados que precisam ser lembrados depois (data, valor, situação), ele costuma virar uma **classe**.

</div>

---

<!-- assunto: requisitos -->

## 🧱 De onde vêm os atributos e seus tipos

Seção 7 do documento de requisitos (modelo de dados) → atributos Java:

| Requisito | Atributo | Tipo Java | Por quê |
|---|---|---|---|
| "valor da diária" | `valorDiaria` | `BigDecimal` | dinheiro: sem erro de arredondamento |
| "data de início" | `dataInicio` | `LocalDate` | data sem hora |
| "data de devolução" (opcional) | `dataDevolucao` | `LocalDate` (pode ser `null`) | só existe após devolver |
| "status ATIVA / FINALIZADA" | `status` | `StatusLocacao` | domínio fechado → `enum` |
| "identificador gerado pelo banco" | `id` | `Long` | `null` antes de inserir |

<div class="alerta">

⚠️ Nunca use `double` para dinheiro: `0.1 + 0.2` dá `0.30000000000000004`.

</div>

---

<!-- _class: secao -->
<!-- _header: '' -->

# 2. Diagrama de casos de uso → código

## Quem faz o quê, e onde isso aparece no programa

---

<!-- assunto: casosdeuso -->

## 📚 Notações de casos de uso (1/4): elementos

![Ator, fronteira, caso de uso, associação e ator não humano w:1080](img/notacao-uc-elementos.svg)

---

<!-- assunto: casosdeuso -->

## 📚 Notações de casos de uso (2/4): relacionamentos

![Associação, include, extend e generalizações de atores e de casos de uso w:1000](img/notacao-uc-relacoes.svg)

---

<!-- assunto: casosdeuso -->

<style scoped>table { font-size: 0.68em; } p { font-size: 0.85em; }</style>

## 📚 Notações de casos de uso (3/4): como nomear e delimitar

Pergunte sempre: **quem** usa o sistema e **para quê**? A resposta dá o ator e o nome do caso de uso.

| Elemento | Regra | ✅ Bom | ❌ Ruim |
|---|---|---|---|
| Ator | um **papel**, não uma pessoa nem um cargo específico | Atendente | Maria, Funcionário 1 |
| Caso de uso | **verbo no infinitivo + objeto**, do ponto de vista do ator | Alugar veículo | Aluguel, Tela de locação |
| Granularidade | um **objetivo completo** que gera valor para o ator | Devolver veículo | Clicar em salvar, Preencher data |
| Fronteira | retângulo com o **nome do sistema**; atores ficam **fora** | Sistema Locadora de Veículos | ator desenhado dentro |
| Ator não humano | **sistema externo** com que o nosso conversa | Sistema de Pagamento | o próprio banco de dados |

<div class="dica">

💡 O banco de dados da aplicação **não é ator**: ele faz parte do sistema. Ator é sempre algo **fora** da fronteira.

</div>

---

<!-- assunto: casosdeuso -->

## 🎭 O diagrama da locadora: "Alugar veículo"

![Diagrama de casos de uso de Alugar veículo w:1000](img/casos-de-uso-alugar.png)

O **Atendente** (fora da fronteira) aciona **Alugar veículo**, que **sempre** inclui três casos: validar os dados, verificar a disponibilidade e calcular o valor. Agora, cada peça vira código.

---

<!-- assunto: casosdeuso -->

## 🗺️ As regras de mapeamento

| No diagrama | No código |
|---|---|
| **Fronteira do sistema** | a aplicação; seu ponto de entrada é a **Facade** |
| **Ator** | quem **chama** a Facade (hoje: testes e `Aplicacao`; amanhã: a UI) |
| **Caso de uso** | **um método público** da `LocadoraFacade` |
| **Grupo** de casos de uso (Gestão de Clientes...) | **seção** da Facade e **um Service** |
| **«include»** | **método reutilizado** no Service, chamado em todos os casos de origem |
| **«extend»** | trecho **condicional** (`if`) que estende o caso base |

---

<!-- assunto: casosdeuso -->

## Caso de uso → método da Facade (1/2): clientes e veículos

| Caso de uso | Método da `LocadoraFacade` |
|---|---|
| Cadastrar / Atualizar cliente | `cadastrarCliente(ClienteDTO)`, `atualizarCliente(ClienteDTO)` |
| Remover cliente | `removerCliente(Long)` |
| Consultar clientes | `consultarClientes()`, `consultarClientePorCpf(String)`, `pesquisarClientesPorNome(String)` |
| Cadastrar / Atualizar veículo | `cadastrarVeiculo(VeiculoDTO)`, `atualizarVeiculo(VeiculoDTO)` |
| Remover veículo | `removerVeiculo(Long)` |
| Consultar veículos | `consultarVeiculos()`, `consultarVeiculoPorPlaca(String)` |

---

<!-- assunto: casosdeuso -->

## Caso de uso → método da Facade (2/2): locações

| Caso de uso | Método da `LocadoraFacade` |
|---|---|
| **Alugar veículo** | `alugarVeiculo(cpf, placa, dataInicio, dataPrevista)` |
| Atualizar locação | `atualizarLocacao(id, cpf, placa, dataInicio, dataPrevista)` |
| Devolver veículo | `devolverVeiculo(id, dataDevolucao)` |
| Remover locação | `removerLocacao(Long)` |
| Consultar locações | `consultarLocacoes()`, `consultarLocacao(Long)`, `consultarLocacoesDoCliente(String)`, `consultarLocacoesAtivas()` |

<div class="dica">

💡 13 casos de uso → 13 grupos de métodos. **Um caso de uso pode ter vários métodos** (variações de consulta).

</div>

---

<!-- assunto: casosdeuso -->

## 🚗 "Alugar veículo" na Facade

```java
/** Camada mais alta: um método por caso de uso do ator Atendente. */
public class LocadoraFacade {

    public LocacaoDTO alugarVeiculo(String cpf, String placa,
                                    LocalDate dataInicio, LocalDate dataPrevista) {
        Cliente cliente = clienteService.buscarPorCpf(cpf);       // passo 2 do fluxo
        Veiculo veiculo = veiculoService.buscarPorPlaca(placa);   // passo 2 do fluxo
        return paraDto(locacaoService.alugarVeiculo(cliente, veiculo, dataInicio, dataPrevista));
    }
}
```

- Os **parâmetros** são o que o ator informa no **passo 1** do fluxo principal (UC01)
- A Facade **orquestra** vários serviços: um caso de uso pode atravessar várias entidades
- Devolve um **DTO**: o ator não enxerga as classes internas

---

<!-- assunto: casosdeuso -->

## 🔗 «include» → método sempre chamado

```java
public class LocacaoService implements Service<Locacao> {
    /** «include» Validar dados da locação e «include» Verificar disponibilidade do veículo. */
    private void validar(Locacao locacao) { ... }

    /** Alugar veículo. */
    @Override
    public Locacao inserir(Locacao locacao) {
        validar(locacao);                                   // «include» obrigatório
        locacao.setStatus(StatusLocacao.ATIVA);
        locacao.setDataDevolucao(null);
        locacao.setValorTotal(calcularValorTotal(locacao)); // «include» Calcular valor total
        return locacaoRepository.inserir(locacao);
    }
}
```

<div class="alerta">

⚠️ **Obrigatório** no diagrama = chamada **incondicional** no código. Um «include» nunca fica dentro de um `if`.

</div>

---

<!-- assunto: casosdeuso -->

<style scoped>table { font-size: 0.72em; }</style>

## ♻️ «include» compartilhado: o ponto é reaproveitar

| Caso incluído | Casos de origem | Método único |
|---|---|---|
| Validar dados do cliente (CPF) | Cadastrar e Atualizar cliente | `ClienteService.validar` |
| Validar dados do veículo (placa) | Cadastrar e Atualizar veículo | `VeiculoService.validar` |
| Validar dados da locação | Alugar e Atualizar locação | `LocacaoService.validar` |
| Verificar disponibilidade do veículo | Alugar, Atualizar locação e **Consultar veículos** | `LocacaoRepository.existeLocacaoAtivaDoVeiculo` |
| Calcular valor total | Alugar, Atualizar e Devolver | `LocacaoService.calcularValorTotal` |

```java
// ClienteService: o mesmo validar() serve para inserir E atualizar
public Cliente inserir(Cliente cliente)   { validar(cliente); return clienteRepository.inserir(cliente); }
public Cliente atualizar(Cliente cliente) { validar(cliente); ... }
```

---

<!-- assunto: casosdeuso -->

## 🧩 E o «extend»? (exemplo hipotético: a locadora não tem)

![Cobrar multa por atraso estende Devolver veículo w:900](img/extend-multa.png)

```java
public Locacao devolverVeiculo(Long locacaoId, LocalDate dataDevolucao) {
    ...
    locacao.setValorTotal(calcularValorTotal(locacao));
    if (dataDevolucao.isAfter(locacao.getDataPrevistaDevolucao())) {   // ponto de extensão
        cobrarMultaPorAtraso(locacao);                                  // «extend»
    }
    ...
}
```

<div class="dica">

💡 **«include»** → chamada direta, **sempre** · **«extend»** → chamada dentro de um `if`, **só quando a condição vale**

</div>

---

<!-- assunto: casosdeuso -->

<style scoped>table { font-size: 0.72em; }</style>

## 📚 Notações de casos de uso (4/4): erros comuns

| Erro comum | Por que está errado | Forma correta |
|---|---|---|
| Seta do «extend» apontando para a extensão | quem conhece o ponto de extensão é o caso **base** | seta do «extend» aponta para o **base** |
| «include» para algo opcional | «include» significa "sempre acontece" | opcional, com condição, é «extend» |
| Quebrar um caso de uso em passos com «include» | vira fluxograma e esconde o objetivo do ator | «include» só para comportamento **reaproveitado** |
| Linha cheia entre dois casos de uso | linha cheia é só entre ator e caso de uso | entre casos: «include», «extend» ou generalização |
| Desenhar a ordem dos passos | o diagrama mostra **o quê**, não **em que ordem** | a ordem fica nos **fluxos** da especificação |
| Seta na associação ator–caso de uso | a associação não tem direção | linha simples, **sem** seta |

---

<!-- _class: secao -->
<!-- _header: '' -->

# 3. Diagrama de classes → código

## Cada caixa, seta e marcador tem um equivalente em Java

---

<!-- assunto: classes -->

## 🧱 Classe (1/4): anatomia

![Anatomia de uma classe UML w:1080](img/notacao-classe.svg)

<div class="dica">

💡 Uma classe responde a três perguntas: **quem é** (nome), **o que sabe** (atributos) e **o que faz** (operações). Compartimentos vazios podem ser omitidos; o nome, nunca.

</div>

---

<!-- assunto: classes -->

<style scoped>table { font-size: 0.62em; } p { font-size: 0.8em; }</style>

## 🧱 Classe (2/4): da UML para o Java, linha a linha

**Atributo:** `visibilidade nome: Tipo [multiplicidade] = valorInicial {propriedades}` · **Operação:** `visibilidade nome(param: Tipo): Retorno`

| Na UML | Em Java | Como se lê |
|---|---|---|
| `- cpf: String` | `private String cpf;` | atributo privado `cpf`, do tipo `String` |
| `+ inserir(c: Cliente): Cliente` | `public Cliente inserir(Cliente c)` | operação pública que recebe e devolve um `Cliente` |
| `- dataDevolucao: LocalDate [0..1]` | `private LocalDate dataDevolucao;` | pode ficar vazio: em Java, `null` |
| `- telefones: String [0..*]` | `private List<String> telefones;` | zero ou mais valores: vira coleção |
| `- status: StatusLocacao = ATIVA` | `private StatusLocacao status = StatusLocacao.ATIVA;` | já começa com um valor |
| `- id: Long {readOnly}` | `private final Long id;` | não muda depois de criado |
| `/ idade: int` | `public int getIdade() { ... }` | derivado: vira método que calcula, não campo |

---

<!-- assunto: classes -->

## 🧱 Classe (3/4): visibilidade

| UML | Java | Quem enxerga | Exemplo no projeto |
|---|---|---|---|
| `+` público | `public` | todos | `+ alugarVeiculo(...)` na Facade |
| `-` privado | `private` | só a própria classe | `- connectionFactory: ConnectionFactory` nos DAOs |
| `#` protegido | `protected` | subclasses **e** o mesmo pacote | *não usado no projeto* |
| `~` pacote | *(sem modificador)* | o mesmo pacote | `~ isCpfValido(cpf): boolean` em `ClienteService` |

<div class="dica">

💡 Por que `~` em `isCpfValido`? Para o **teste**, no mesmo pacote, poder chamá-lo sem torná-lo público.

</div>

---

<!-- assunto: classes -->

## 🧱 Classe (4/4): classificadores e outros elementos

![Classe abstrata, interface, enumeração, classe genérica, membro estático, pacote e nota com o equivalente em Java w:1060](img/notacao-classificadores.svg)

---

<!-- assunto: classes -->

## 🔗 Relacionamentos (1/5): associação e dependência

![Associação e dependência, com a pergunta-chave e o código Java de cada uma w:1140](img/notacao-relacoes-associacao-dependencia.svg)

<div class="dica">

💡 A diferença está em **onde B aparece**: como **atributo** de A (associação, linha cheia) ou só **dentro de um método** (dependência, linha tracejada).

</div>

---

<!-- assunto: classes -->

## 🔗 Relacionamentos (2/5): agregação e composição

![Agregação e composição, com a pergunta-chave e o código Java de cada uma w:1080](img/notacao-relacoes-agregacao-composicao.svg)

<div class="dica">

💡 Losango **vazado**: a parte vem de fora e sobrevive ao todo. Losango **cheio**: o todo cria e destrói a parte. Na dúvida, use associação simples.

</div>

---

<!-- assunto: classes -->

## 🔗 Relacionamentos (3/5): generalização e realização

![Generalização e realização, com a pergunta-chave e o código Java de cada uma w:1140](img/notacao-relacoes-generalizacao-realizacao.svg)

<div class="dica">

💡 As duas usam o **mesmo triângulo vazado**; só a linha muda: **cheia** = `extends`, **tracejada** = `implements`.

</div>

---

<!-- assunto: classes -->

<style scoped>pre { font-size: 0.66em; }</style>

## 🔗 Relacionamentos (4/5): no projeto, com tipos genéricos

![Realização e generalização com tipos genéricos w:1000](img/heranca-realizacao.svg)

```java
class ClienteService        implements Service<Cliente>     // realização, T = Cliente
class ClienteRepository     implements Repository<Cliente>  // realização, T = Cliente
class RegraNegocioException extends RuntimeException        // generalização
```

<div class="dica">

💡 O rótulo `«bind» T → Cliente` vincula o **parâmetro genérico**: em Java, o `<Cliente>`.

</div>

---

<!-- assunto: classes -->

## 🔗 Relacionamentos (5/5): interface genérica, um contrato para várias tabelas

```java
/** CRUD genérico da camada DAO. Cada implementação escreve o SQL da sua tabela. */
public interface DAO<T> {
    void inserir(T entidade);
    Optional<T> buscarPorId(Long id);
    List<T> listarTodos();
    boolean atualizar(T entidade);
    boolean remover(Long id);
}
```

```java
public class VeiculoDao implements DAO<Veiculo> {
    @Override public void inserir(Veiculo veiculo) { ... }         // CRUD do contrato
    public Optional<Veiculo> buscarPorPlaca(String placa) { ... }  // operação adicional, com nome próprio
}
```

No diagrama, as operações **do contrato** e as **adicionais** aparecem juntas na classe concreta.

---

<!-- assunto: classes -->

<style scoped>pre { font-size: 0.74em; }</style>

## 🔢 Multiplicidade (1/8): papéis, multiplicidade e navegabilidade

![Multiplicidade, papéis e navegabilidade numa associação w:1000](img/notacao-multiplicidade.svg)

<div class="cols">
<div>

```java
public class Locacao {
    // papel "cliente"  → nome
    // multiplicidade 1 → um Cliente
    // seta sai daqui   → atributo aqui
    private Cliente cliente;
}
```

</div>
<div>

```java
public class Cliente {
    // papel "locacoes", 0..*
    // a seta não sai de Cliente:
    // nenhum atributo aqui
}
```

</div>
</div>

<div class="dica">

💡 O **papel** vira o **nome** do atributo; a **multiplicidade**, o **tipo**; a **seta**, a **classe** onde o atributo fica.

</div>

---

<!-- assunto: classes -->

## 🔢 Multiplicidade (2/8): com seta e sem seta

![Associação com seta e sem seta entre Locacao e Cliente, com o significado e o código Java w:1080](img/notacao-seta-sem-seta.svg)

<div class="dica">

💡 A seta **não muda o banco**: a FK continua em `locacao`. Na locadora, as locações de um cliente vêm por **consulta** (`listarPorCliente`); sem seta, o código teria de manter os **dois lados** em sincronia.

</div>

---

<!-- assunto: classes -->

<style scoped>table { font-size: 0.67em; } th, td { padding-top: 5px; padding-bottom: 5px; } p { font-size: 0.9em; }</style>

## 🔢 Multiplicidade (3/8): cada valor e o tipo em Java

Em `A — B`, o número **perto de B** diz **quantos B cada A tem** e define o **tipo do atributo em A**.

| Perto de B | Cada A tem… | Atributo em A | O que o código garante |
|---|---|---|---|
| `1` | exatamente um B | `private B b;` | nunca `null` (construtor ou `validar`) |
| `0..1` | zero ou um B | `private B b;` | pode ser `null`; getter com `Optional<B>` |
| `*` ou `0..*` | zero ou mais B | `List<B> bs = new ArrayList<>()` | começa vazia, nunca `null` |
| `1..*` | um ou mais B | `List<B> bs` | validar que não está vazia |
| `n..m` (ex.: `2..4`) | entre n e m B | `List<B> bs` | validar `size()` entre n e m |
| omitida | um B (padrão UML 2) | como `1` | como `1` |
| `{unique}` / `{ordered}` | sem repetir / em ordem | `Set<B>` / `List<B>` | o tipo da coleção |

<div class="dica">

💡 Nos próximos slides, as combinações mais comuns com o código Java **e** a tabela no banco.

</div>

---

<!-- assunto: classes -->

<style scoped>pre { font-size: 0.62em; }</style>

## 🔢 Multiplicidade (4/8): um para um (`1 — 1`)

![Veiculo 1 para 1 Rastreador w:1000](img/card-1-1.svg)

<div class="cols">
<div>

**Java**

```java
public class Veiculo {
    private final Rastreador rastreador;   // 1

    public Veiculo(Rastreador r) {
        this.rastreador = Objects.requireNonNull(r);
    }
}
```

</div>
<div>

**Banco de dados**

```sql
CREATE TABLE veiculo (
    id            BIGINT PRIMARY KEY,
    rastreador_id BIGINT NOT NULL UNIQUE
                  REFERENCES rastreador (id)
);
```

</div>
</div>

<div class="dica">

💡 `NOT NULL` garante o **1** de um lado; `UNIQUE` garante o **1** do outro: nenhum rastreador em dois veículos.

</div>

---

<!-- assunto: classes -->

<style scoped>pre { font-size: 0.62em; }</style>

## 🔢 Multiplicidade (5/8): um para zero ou um (`1 — 0..1`)

![Cliente 1 para 0..1 CartaoFidelidade w:1000](img/card-1-01.svg)

<div class="cols">
<div>

**Java**

```java
public class Cliente {
    private CartaoFidelidade cartao;   // pode ser null

    public Optional<CartaoFidelidade> getCartao() {
        return Optional.ofNullable(cartao);
    }
}
```

</div>
<div>

**Banco de dados**

```sql
CREATE TABLE cartao_fidelidade (
    id         BIGINT PRIMARY KEY,
    cliente_id BIGINT NOT NULL UNIQUE
               REFERENCES cliente (id)
);
```

</div>
</div>

<div class="dica">

💡 No banco, a chave estrangeira vai para o lado que **pode faltar** (o cartão). Assim a tabela `cliente` não precisa de coluna vazia.

</div>

---

<!-- assunto: classes -->

<style scoped>pre { font-size: 0.62em; }</style>

## 🔢 Multiplicidade (6/8): um para muitos (`1 — 0..*`)

![Cliente 1 para 0..* Locacao, navegável de Locacao para Cliente w:1000](img/card-1-n.svg)

<div class="cols">
<div>

**Java (como está no projeto)**

```java
public class Locacao {
    private Cliente cliente;   // 1
}

// só se Cliente também navegasse até Locacao:
public class Cliente {
    private final List<Locacao> locacoes
            = new ArrayList<>();
}
```

</div>
<div>

**Banco de dados (como está no projeto)**

```sql
CREATE TABLE locacao (
    id         BIGINT PRIMARY KEY,
    cliente_id BIGINT NOT NULL
               REFERENCES cliente (id)
);
```

</div>
</div>

<div class="dica">

💡 A chave estrangeira fica **sempre no lado "muitos"**. Se fosse `0..1 — 0..*`, `cliente_id` aceitaria `NULL` e o atributo em Java poderia ser `null`.

</div>

---

<!-- assunto: classes -->

<style scoped>pre { font-size: 0.62em; }</style>

## 🔢 Multiplicidade (7/8): muitos para muitos (`0..* — 0..*`)

![Locacao 0..* para 0..* Acessorio w:1000](img/card-n-n.svg)

<div class="cols">
<div>

**Java**

```java
public class Locacao {
    private final Set<Acessorio> acessorios
            = new HashSet<>();

    public void adicionar(Acessorio acessorio) {
        acessorios.add(acessorio);
    }
}
```

</div>
<div>

**Banco de dados**

```sql
CREATE TABLE locacao_acessorio (
    locacao_id   BIGINT REFERENCES locacao (id),
    acessorio_id BIGINT REFERENCES acessorio (id),
    PRIMARY KEY (locacao_id, acessorio_id)
);
```

</div>
</div>

<div class="dica">

💡 Muitos para muitos **não cabe** numa chave estrangeira: o banco precisa de uma **tabela de junção**. Em Java, basta a coleção.

</div>

---

<!-- assunto: classes -->

<style scoped>pre { font-size: 0.62em; }</style>

## 🔢 Multiplicidade (8/8): quando a ligação tem dados

![Locacao 1 para 0..* ItemAcessorio 0..* para 1 Acessorio w:1060](img/card-classe-associacao.svg)

<div class="cols">
<div>

**Java**

```java
public class ItemAcessorio {
    private final Acessorio acessorio;   // 1
    private int quantidade;   // dado da ligação
}

public class Locacao {
    private final List<ItemAcessorio> itens
            = new ArrayList<>();
}
```

</div>
<div>

**Banco de dados**

```sql
CREATE TABLE item_acessorio (
    locacao_id   BIGINT NOT NULL REFERENCES locacao,
    acessorio_id BIGINT NOT NULL REFERENCES acessorio,
    quantidade   INT    NOT NULL,
    PRIMARY KEY (locacao_id, acessorio_id)
);
```

</div>
</div>

<div class="dica">

💡 Se a ligação tem **dados próprios** (quantidade, preço), ela vira uma classe. No UML ela pode ser desenhada como **classe de associação**: uma caixa ligada à linha por um tracejado.

</div>

---

<!-- assunto: classes -->

## 🗂️ Pacotes (1/2): `package` → camadas

![Diagrama de pacotes das camadas w:1040](img/pacotes-camadas.svg)

---

<!-- assunto: classes -->

## 🗂️ Pacotes (2/2): as regras

- Cada **pacote UML** é um **`package` Java** e uma **pasta**
- As dependências entre pacotes apontam **sempre para baixo**: a Facade usa o Service, nunca o contrário
- A exceção é a Facade, **raiz de composição**: ela só **cria** («create») os DAOs e a `ConnectionFactory` para montar as camadas

<div class="alerta">

⚠️ O `package` declarado no arquivo precisa bater com a **pasta** — senão a IDE acusa erro de import.

</div>

---

<!-- assunto: classes -->

<style scoped>table { font-size: 0.72em; }</style>

## ⚠️ Diagrama de classes: erros comuns

| Erro comum | Por que está errado | Forma correta |
|---|---|---|
| Triângulo da generalização na **subclasse** | o triângulo marca quem é **herdado** | triângulo na **superclasse** (ou na interface) |
| Losango na ponta da **parte** | o losango marca quem **contém** | losango no **todo**: `Pedido ◆── ItemPedido` |
| Multiplicidade perto da classe de partida | inverte a leitura | na ponta **oposta**: `1` perto de `Cliente` |
| Mesmo vínculo como atributo **e** associação | a informação aparece duas vezes | associação para classes do modelo; atributo para o resto |
| Caixa para `String`, `LocalDate`, `BigDecimal` | são tipos simples, não conceitos do domínio | viram **atributos** |
| `«enum»` | não existe no UML 2 | `«enumeration»` (em Java, `enum`) |
| Composição como "associação forte" | composição tem regra de ciclo de vida | só se a parte **não existe** sem o todo |

---

<!-- _class: secao -->
<!-- _header: '' -->

# 4. Regras de negócio (RN) e Requisitos Não Funcionais (RNF) no código

## Cada regra precisa de um endereço

---

<!-- assunto: regras -->

<style scoped>table { font-size: 0.72em; }</style>

## 🏠 Onde cada regra de negócio mora

| Regra | Código | Forma |
|---|---|---|
| RN02 — CPF válido (módulo 11) | `ClienteService.isCpfValido` | algoritmo |
| RN03 — CPF único | `ClienteService.validar` + `UNIQUE` na tabela | consulta + restrição |
| RN04 — placa antiga ou Mercosul | `VeiculoService.REGEX_PLACA` | expressão regular |
| RN09 — devolução prevista ≥ início | `LocacaoService.validar` | `if` + exceção |
| RN10 — veículo sem locação ATIVA | `LocacaoService.validar` → `contarAtivasDoVeiculo` | consulta SQL |
| RN11 — valor = diárias × diária | `LocacaoService.calcularValorTotal` | cálculo |
| RN14 — finalizada não muda | `LocacaoService.atualizar` | `if` + exceção |
| RN15 — não remover com histórico | `ClienteService.remover`, `VeiculoService.remover` | `if` + exceção |

<div class="dica">

💡 Toda RN deve ter **um lugar oficial** no código. Se aparece em dois lugares, um deles vai ficar desatualizado.

</div>

---

<!-- assunto: regras -->

## 🧮 RN11 em código: o cálculo do valor total

> **RN11** — Valor total = número de diárias × valor da diária. As diárias contam do início até a devolução efetiva (ou a prevista, se ainda não devolveu), com **no mínimo 1 diária**.

```java
/**
 * «include» Calcular valor total da locação: diárias × valor da diária, mínimo de 1 diária.
 * Usa a data de devolução, se houver; senão, a data prevista.
 */
public BigDecimal calcularValorTotal(Locacao locacao) {
    LocalDate fim = locacao.getDataDevolucao() != null           // "efetiva (ou a prevista)"
            ? locacao.getDataDevolucao()
            : locacao.getDataPrevistaDevolucao();
    long diarias = Math.max(1, ChronoUnit.DAYS.between(locacao.getDataInicio(), fim)); // "mínimo 1"
    return locacao.getVeiculo().getValorDiaria().multiply(BigDecimal.valueOf(diarias)); // "×"
}
```

<div class="dica">

💡 Cada trecho da frase do requisito corresponde a uma linha. **Isso é rastreabilidade fina.**

</div>

---

<!-- assunto: regras -->

## 🗄️ RN10: a regra vira consulta SQL

> **RN10** — Veículo com locação **ATIVA** não pode ser alugado de novo; ao atualizar, a própria locação não conta.

```java
// LocacaoService.validar
if (locacaoRepository.existeLocacaoAtivaDoVeiculo(veiculo.getId(), locacao.getId())) {
    throw new RegraNegocioException("Veículo " + veiculo.getPlaca() + " já possui locação ativa");
}

// LocacaoDao
public long contarAtivasDoVeiculo(Long veiculoId, Long locacaoIgnoradaId) {
    String sql = """
            SELECT COUNT(*) FROM locacao
             WHERE veiculo_id = ? AND status = 'ATIVA' AND id <> COALESCE(?, -1)
            """;
    return contar(sql, veiculoId, locacaoIgnoradaId);
}
```

`COALESCE(?, -1)` implementa *"a própria não conta"*: ao alugar, o id é `null`; ao atualizar, é o da locação.

---

<!-- assunto: regras -->

## 🏗️ RNF → decisões de arquitetura

| RNF | Decisão no código |
|---|---|
| RNF01 — camadas DAO, Repository, Service, Facade | um `package` por camada; dependências só para baixo |
| RNF02 — SQL explícito em text blocks | `String sql = """ ... """;` dentro de cada método do DAO |
| RNF03 — CRUD genérico | interfaces `DAO<T>`, `Repository<T>` e `Service<T>`, implementadas por cada classe |
| RNF04 — regras no Service | `validar` e as operações de negócio ficam em `*Service` |
| RNF05 — Facade só com DTOs | `ClienteDTO`, `VeiculoDTO`, `LocacaoDTO` (records) |
| RNF08 — evitar SQL Injection | `PreparedStatement` com `?`, nunca concatenação |

<div class="dica">

💡 Um RNF raramente vira **um** método: ele molda **todas** as classes de uma camada.

</div>

---

<!-- assunto: regras -->

## 🛡️ RNF02 e RNF08 juntos: um método de DAO

```java
@Override
public void inserir(Locacao l) {
    String sql = """
            INSERT INTO locacao (cliente_id, veiculo_id, data_inicio, data_prevista_devolucao,
                                 data_devolucao, valor_total, status)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;                                                         // RNF02: SQL explícito
    try (Connection con = connectionFactory.getConnection();
         PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
        ps.setLong(1, l.getCliente().getId());                           // RNF08: parâmetros
        ps.setLong(2, l.getVeiculo().getId());
        ...
        ps.executeUpdate();
        try (ResultSet chaves = ps.getGeneratedKeys()) {
            chaves.next();
            l.setId(chaves.getLong(1));                                  // id gerado pelo banco
        }
    } catch (SQLException e) {
        throw new DataAccessException("Erro ao inserir locação", e);
    }
}
```

---

<!-- _class: secao -->
<!-- _header: '' -->

# 6. Boas práticas

---

<!-- assunto: boaspraticas -->

## ☑️ Checklist de mapeamento

<div class="cols">
<div>

**Requisitos → modelo**
- [ ] Cada substantivo relevante virou classe ou atributo?
- [ ] Dinheiro em `BigDecimal`, datas em `LocalDate`, estados em `enum`?

**Casos de uso → código**
- [ ] Cada caso de uso tem ao menos um método na Facade?
- [ ] Cada «include» é um método único, chamado **sempre**?

</div>
<div>

**Classes → código**
- [ ] Visibilidade, `abstract`, `static`, interfaces e herança batem com o diagrama?
- [ ] Multiplicidade `1` → atributo; `*` → coleção?

**Regras → código → teste**
- [ ] Cada RN tem **um** lugar oficial no código?
- [ ] Cada RN tem **ao menos um** teste?

</div>
</div>

---

<!-- assunto: resumo -->

## 📝 Resumo

| Do... | ...para |
|---|---|
| caso de uso | método da Facade |
| «include» | método reutilizado, chamado **sempre** |
| «extend» | chamada dentro de um `if` |
| classe / atributo / operação | `class` / campo / método |
| associação `1` / `*` | atributo / coleção |
| generalização / realização | `extends` / `implements` |
| regra de negócio | validação, cálculo ou SQL — em **um** lugar |
| RNF | decisão de arquitetura |

<div class="dica">

💡 **Requisito** diz *o quê* · **caso de uso** diz *quem e para quê* · **classe** diz *como se organiza* · **código** diz *como funciona* · **teste** *prova*.

</div>
