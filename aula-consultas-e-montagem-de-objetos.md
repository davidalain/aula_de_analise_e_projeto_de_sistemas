---
marp: true
theme: default
paginate: true
size: 16:9
header: 'Análise e Projeto de Sistemas — Consultas e montagem de objetos'
footer: 'Consultas e montagem de objetos com DAO'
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

# Consultas e montagem de objetos
## Padrão DAO: JOIN × Consultas separadas × Consultas em lote

Material de apoio: `consultas-e-montagem-de-objetos.md`

---

<!-- _class: secao -->

## 🎯 Objetivos

Ao final da aula, você será capaz de:

- **Explicar** por que montar um agregado exige mais que um `SELECT`
- **Implementar** as três estratégias com JDBC e o padrão DAO
- **Reconhecer** o problema **N+1** no código e calcular quantas consultas ele gera
- **Escolher** a estratégia adequada a cada situação
- **Relacionar** o tema com o `LocacaoRepository` da locadora

---

<!-- assunto: introducao -->

## 🧩 O problema: tabelas planas × grafo de objetos

<div class="cols">
<div>

**No banco**

- Dados em **tabelas planas**
- Cada linha guarda uma **chave estrangeira** que aponta para o "dono"
- Não existe "lista de pedidos" dentro de um cliente

</div>
<div>

**Em Java**

- Dados em um **grafo de objetos**
- `Cliente` tem `List<Pedido>`; `Pedido` tem `List<ItemPedido>`
- Um objeto com coleções de outros objetos é um **agregado**

</div>
</div>

O **DAO** faz a ponte: executa o SQL, lê o `ResultSet` e cria os objetos.

<div class="dica">

💡 A pergunta da aula: **como buscar e montar o agregado inteiro**, com o menor custo e o código mais claro?

</div>

---

<!-- assunto: introducao -->

## 🗺️ Três estratégias, um mesmo resultado

| Estratégia | Ideia | Consultas |
|---|---|---|
| **A. JOIN único** | Um DAO busca tudo de uma vez e desmonta as linhas repetidas | **1** |
| **B. Consultas separadas** | Cada DAO busca a sua tabela; um laço busca os filhos de **cada** pai | **1 + C + P** |
| **C. Consultas em lote** | Cada DAO busca a sua tabela, mas para **todos** os pais de uma vez (`IN`) | **1 por nível** |

C = número de clientes · P = número de pedidos

Todas produzem **a mesma árvore de objetos**. Mudam o número de idas ao banco, a complexidade do código e o desempenho.

---

<!-- assunto: introducao -->

## 🚗 E na locadora?

`LocacaoRepository.completar()` usa a **Abordagem B**:

- O `LocacaoDao` lê **só** a tabela `locacao` e devolve `Cliente` e `Veiculo` com apenas o `id`
- O Repository busca o cliente e o veículo de **cada** locação com os outros DAOs

| Operação | Consultas |
|---|---|
| Listar N locações | 1 |
| Completar cliente de cada uma | N |
| Completar veículo de cada uma | N |
| **Total** | **1 + 2N** |

<div class="alerta">

⚠️ Com 1.000 locações: **2.001 consultas** para montar uma única listagem.

</div>

---

<!-- _class: secao -->
<!-- _header: '' -->

# 1. O exemplo

## Cliente → Pedido → ItemPedido

---

<!-- assunto: exemplo -->

## 📐 Diagrama de classes

![Diagrama de classes com Cliente, Pedido e ItemPedido w:1060](img/dao-classes-pedido.svg)

- **Cliente → Pedido:** associação navegável, `1` para `0..*`; o papel `pedidos` vira `List<Pedido>`
- **Pedido ◆→ ItemPedido:** composição; o item só existe dentro do seu pedido

---

<!-- assunto: exemplo -->

## 🗄️ Tabelas do banco

![Tabelas clientes, pedidos e itens_pedido w:1060](img/dao-tabelas.svg)

- Cada classe vira uma **tabela**; cada associação vira uma **FK do lado "muitos"**
- As listas `pedidos` e `itens` **não viram colunas**: são **reconstruídas** a partir das FKs

---

<!-- assunto: exemplo -->

## 🔄 Da classe para a tabela

| Classe | Tabela | Atributo → coluna |
|---|---|---|
| `Cliente` | `clientes` | `id` → `id` (PK) · `nome` → `nome` |
| `Pedido` | `pedidos` | `id` → `id` (PK) · `clienteId` → `cliente_id` (FK) · `total` → `total` |
| `ItemPedido` | `itens_pedido` | `id` → `id` (PK) · `pedidoId` → `pedido_id` (FK) · `produto` · `quantidade` |

<div class="dica">

💡 `clienteId` e `pedidoId` guardam, no objeto, o valor da FK. É com eles que as Abordagens A e C **encaixam cada objeto no seu dono**.

</div>

---

<!-- assunto: exemplo -->

<style scoped>table { font-size: 0.68em; }</style>

## 📊 Dados usados em todos os exemplos

<div class="cols3">
<div>

**`clientes`**

| id | nome |
|---:|---|
| 1 | Ana |
| 2 | Bruno |
| 3 | Carla |

</div>
<div>

**`pedidos`**

| id | cliente_id | total |
|---:|---:|---:|
| 101 | 1 | 250.00 |
| 102 | 1 | 180.00 |
| 103 | 2 | 90.00 |

</div>
<div>

**`itens_pedido`**

| id | pedido_id | produto | qtd |
|---:|---:|---|---:|
| 1001 | 101 | Teclado | 1 |
| 1002 | 101 | Mouse | 2 |
| 1003 | 102 | Webcam | 1 |
| 1004 | 103 | Headset | 1 |

</div>
</div>

**Carla não tem pedidos de propósito:** veremos como cada abordagem trata um pai sem filhos.

---

<!-- assunto: exemplo -->

## 🌳 O que queremos montar em memória

<div class="cols">
<div>

- **Cliente 1 · Ana**
  - Pedido 101: Teclado × 1, Mouse × 2
  - Pedido 102: Webcam × 1
- **Cliente 2 · Bruno**
  - Pedido 103: Headset × 1
- **Cliente 3 · Carla**: sem pedidos

</div>
<div>

```java
// Percorre a árvore: cliente → pedidos → itens
for (Cliente c : clientes) {
    System.out.println(c.getNome());
    for (Pedido p : c.getPedidos()) {
        System.out.println("  " + p.getId());
        for (ItemPedido i : p.getItens()) {
            // produto e quantidade do item
            System.out.println("    " + i.getProduto()
                + " x " + i.getQuantidade());
        }
    }
}
```

</div>
</div>

As três abordagens devem produzir **exatamente** essa saída.

---

<!-- assunto: exemplo -->

## 💻 Uma classe do modelo: `Pedido`

```java
/** Pedido de um cliente. Corresponde à tabela "pedidos". */
public class Pedido {

    private Long id;                                    // coluna id (PK)
    private Long clienteId;                             // coluna cliente_id (FK): identifica o dono
    private BigDecimal total;                           // coluna total; BigDecimal evita erro de arredondamento
    private List<ItemPedido> itens = new ArrayList<>(); // não é coluna: montada a partir de itens_pedido

    public Long getClienteId() { return clienteId; }
    public List<ItemPedido> getItens() { return itens; }
    // ... demais getters e setters
}
```

- `Cliente` e `ItemPedido` seguem o mesmo molde
- As listas **já nascem vazias**: o código de montagem só precisa chamar `add`

---

<!-- _class: secao -->
<!-- _header: '' -->

# 2. Abordagem A

## Um JOIN para montar os objetos

---

<!-- assunto: join -->

## 🖼️ A ideia em uma figura

![Abordagem A: consulta com JOIN, resultado com repetições e árvore montada w:1080](img/dao-abordagem-join.svg)

Uma consulta → um resultado **plano e repetitivo** → o DAO "dobra" as linhas de volta na árvore.

---

<!-- assunto: join -->

## 🔎 A consulta

```sql
SELECT
    c.id AS cliente_id,   c.nome AS cliente_nome,       -- AS: as três tabelas têm "id"
    p.id AS pedido_id,    p.cliente_id AS pedido_cliente_id,
    p.total AS pedido_total,
    i.id AS item_id,      i.pedido_id AS item_pedido_id,
    i.produto AS item_produto, i.quantidade AS item_quantidade
FROM clientes c
LEFT JOIN pedidos p      ON p.cliente_id = c.id         -- LEFT: mantém cliente sem pedidos
LEFT JOIN itens_pedido i ON i.pedido_id  = p.id         -- LEFT: mantém pedido sem itens
ORDER BY c.id, p.id, i.id;                              -- agrupa as linhas de cada cliente e pedido
```

<div class="alerta">

⚠️ Com `INNER JOIN`, a **Carla sumiria** do resultado, porque não tem pedidos.

</div>

---

<!-- assunto: join -->

<style scoped>table { font-size: 0.7em; }</style>

## 📋 O que o banco devolve

| cliente_id | cliente_nome | pedido_id | pedido_total | item_id | item_produto | qtd |
|---:|---|---:|---:|---:|---|---:|
| 1 | Ana | 101 | 250.00 | 1001 | Teclado | 1 |
| 1 | Ana | 101 | 250.00 | 1002 | Mouse | 2 |
| 1 | Ana | 102 | 180.00 | 1003 | Webcam | 1 |
| 2 | Bruno | 103 | 90.00 | 1004 | Headset | 1 |
| 3 | Carla | NULL | NULL | NULL | NULL | NULL |

1. **Repetição:** Ana aparece 3 vezes; o pedido 101, 2 vezes → guardar os objetos num `Map` pelo id
2. **NULL:** `rs.getLong()` devolve `0` para NULL → perguntar a `rs.wasNull()`
3. **Uma linha por item:** com um só caminho de coleções, cada item aparece uma vez

---

<!-- assunto: join -->

<style scoped>pre { font-size: 0.62em; }</style>

## 💻 O DAO (1/2): preparar e ler o cliente

```java
public List<Cliente> buscarTodosComPedidosEItens() throws SQLException {
    String sql = """
        SELECT ... (a consulta do slide anterior)
        """;
    // Objetos já criados, indexados pelo id; LinkedHashMap preserva a ordem do ORDER BY
    Map<Long, Cliente> clientes = new LinkedHashMap<>();
    Map<Long, Pedido> pedidos = new HashMap<>();

    // try-with-resources fecha ResultSet, PreparedStatement e Connection, mesmo com erro
    try (Connection con = dataSource.getConnection();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {                               // uma volta por linha do resultado
            // 1. Cliente: cria na primeira vez que o id aparece; nas outras, reaproveita
            long clienteId = rs.getLong("cliente_id");
            Cliente cliente = clientes.get(clienteId);
            if (cliente == null) {
                cliente = new Cliente();
                cliente.setId(clienteId);
                cliente.setNome(rs.getString("cliente_nome"));
                clientes.put(clienteId, cliente);
            }
            // ... continua no próximo slide
```

---

<!-- assunto: join -->

<style scoped>pre { font-size: 0.62em; }</style>

## 💻 O DAO (2/2): pedido e item

```java
            // 2. A linha tem pedido? wasNull() diz se o último valor lido era NULL
            long pedidoId = rs.getLong("pedido_id");
            if (rs.wasNull()) continue;                   // cliente sem pedidos (Carla)

            // 3. Pedido: mesma lógica do cliente; ao ser criado, entra na lista do cliente
            Pedido pedido = pedidos.get(pedidoId);
            if (pedido == null) {
                pedido = new Pedido();
                pedido.setId(pedidoId);
                pedido.setClienteId(rs.getLong("pedido_cliente_id"));
                pedido.setTotal(rs.getBigDecimal("pedido_total"));
                pedidos.put(pedidoId, pedido);
                cliente.getPedidos().add(pedido);
            }

            // 4. A linha tem item? Pedido sem itens também vem com NULL
            long itemId = rs.getLong("item_id");
            if (rs.wasNull()) continue;

            // 5. Item: aparece uma única vez, então é criado direto e ligado ao pedido
            ItemPedido item = new ItemPedido();
            item.setId(itemId);
            item.setProduto(rs.getString("item_produto"));   // (demais campos iguais)
            pedido.getItens().add(item);
        }
    }
    return new ArrayList<>(clientes.values());            // clientes já com pedidos e itens
}
```

---

<!-- assunto: join -->

## ⚠️ Cuidado: duas coleções no mesmo nível

E se `Pedido` tivesse também uma lista de **pagamentos**?

```sql
-- Dois JOINs de coleções a partir do mesmo pedido:
FROM pedidos p
LEFT JOIN itens_pedido i ON i.pedido_id = p.id   -- 3 itens
LEFT JOIN pagamentos   g ON g.pedido_id = p.id   -- 2 pagamentos
-- resultado: 3 × 2 = 6 linhas para um único pedido
```

- É o **produto cartesiano**: cada item aparece **duas vezes**, e cada pagamento, **três**
- O DAO precisaria de um `Set<Long>` de ids já vistos para **cada** coleção

<div class="dica">

💡 A saída mais comum: **não juntar duas coleções na mesma consulta**. Busque cada uma separadamente, por exemplo com a Abordagem C.

</div>

---

<!-- assunto: join -->

## ⚖️ Abordagem A: vantagens e desvantagens

| ✅ Vantagens | ❌ Desvantagens |
|---|---|
| **Uma** ida ao banco para o agregado inteiro | Mapeamento mais complexo (mapas, `wasNull`) |
| Sem risco de N+1 | Dados do pai **repetidos** em cada linha do filho |
| O banco otimiza o JOIN com índices | Duas coleções no mesmo nível → produto cartesiano |
| Boa para consultas específicas e relatórios | `ClienteDAO` passa a conhecer pedidos e itens |

**Quando usar:** consultas pontuais e bem definidas, com poucos níveis e **no máximo uma coleção por nível**.

---

<!-- _class: secao -->
<!-- _header: '' -->

# 3. Abordagem B

## Consultas separadas por DAO

---

<!-- assunto: separadas -->

## 🖼️ A ideia em uma figura

![Abordagem B: sete consultas dentro de laços w:960](img/dao-abordagem-separadas.svg)

---

<!-- assunto: separadas -->

<style scoped>pre { font-size: 0.58em; }</style>

## 💻 Cada DAO conhece só a sua tabela

```java
/** Busca os pedidos de UM cliente (filtra pela FK cliente_id). */
public List<Pedido> buscarPorCliente(Long clienteId) throws SQLException {
    String sql = """
        SELECT id, cliente_id, total FROM pedidos
        WHERE cliente_id = ? ORDER BY id
        """;
    List<Pedido> pedidos = new ArrayList<>();
    try (Connection con = dataSource.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {
        ps.setLong(1, clienteId);              // 1º "?": valor como parâmetro, nunca concatenado
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {                // uma linha = um pedido
                Pedido pedido = new Pedido();
                pedido.setId(rs.getLong("id"));
                pedido.setClienteId(rs.getLong("cliente_id"));
                pedido.setTotal(rs.getBigDecimal("total"));
                pedidos.add(pedido);
            }
        }
    }
    return pedidos;
}
// ClienteDAO.buscarTodos() e ItemPedidoDAO.buscarPorPedido(pedidoId) seguem o mesmo molde
```

---

<!-- assunto: separadas -->

## 💻 O Service monta o agregado com laços

```java
public List<Cliente> buscarClientesComPedidosEItens() throws SQLException {
    List<Cliente> clientes = clienteDAO.buscarTodos();                      // 1 consulta
    for (Cliente cliente : clientes) {                                      // C voltas...
        List<Pedido> pedidos = pedidoDAO.buscarPorCliente(cliente.getId()); // ...1 consulta cada
        cliente.setPedidos(pedidos);
        for (Pedido pedido : pedidos) {                                     // P voltas no total...
            List<ItemPedido> itens =
                itemPedidoDAO.buscarPorPedido(pedido.getId());              // ...1 consulta cada
            pedido.setItens(itens);
        }
    }
    return clientes;                                                        // total: 1 + C + P
}
```

O código **mais simples** das três abordagens: lê como a frase *"para cada cliente, busque os pedidos; para cada pedido, busque os itens"*.

---

<!-- assunto: separadas -->

## 🐌 O problema N+1

A primeira consulta traz **N** registros; depois, **mais uma consulta para cada um**: N + 1 idas ao banco.

| Operação | Exemplo (3 clientes) | 100 clientes × 5 pedidos |
|---|---:|---:|
| Buscar clientes | 1 | 1 |
| Pedidos de cada cliente | 3 | 100 |
| Itens de cada pedido | 3 | 500 |
| **Total** | **7** | **601** |

<div class="alerta">

⚠️ Cada consulta paga **latência de rede + conexão + processamento**. A 2 ms cada, 601 consultas passam de **1 segundo**. O problema não aparece no desenvolvimento, com 3 clientes; só surge em produção.

</div>

---

<!-- assunto: separadas -->

## ⚖️ Abordagem B: quando ela é uma boa escolha

| ✅ Vantagens | ❌ Desvantagens |
|---|---|
| Código simples e fácil de ler | **N+1**: o número de consultas cresce com os dados |
| DAOs pequenos, testáveis e reaproveitáveis | Latência somada em listas grandes |
| Cada DAO conhece só a sua tabela | Muitas conexões abertas e fechadas |

**Quando usar:**

- A lista de pais é **pequena e limitada**: por exemplo, os pedidos de **um** cliente numa tela de detalhe
- Os filhos são carregados **sob demanda**, só para o pai que o usuário abriu

---

<!-- _class: secao -->
<!-- _header: '' -->

# 4. Abordagem C

## Consultas em lote (*batch loading*)

---

<!-- assunto: lote -->

## 🖼️ A ideia em uma figura

![Abordagem C: três consultas com IN e montagem em memória w:1000](img/dao-abordagem-lote.svg)

---

<!-- assunto: lote -->

<style scoped>pre { font-size: 0.64em; }</style>

## 💻 O DAO busca os filhos de **vários** pais

```java
/** Busca os pedidos de VÁRIOS clientes em uma única consulta. */
public List<Pedido> buscarPorClientes(Collection<Long> clienteIds) throws SQLException {
    if (clienteIds.isEmpty()) return Collections.emptyList();   // "IN ()" vazio é SQL inválido

    // Um "?" para cada id: 3 ids geram "?,?,?". Só os marcadores entram no texto do SQL
    String placeholders = String.join(",", Collections.nCopies(clienteIds.size(), "?"));
    String sql = """
        SELECT id, cliente_id, total
        FROM pedidos
        WHERE cliente_id IN (%s)
        ORDER BY id
        """.formatted(placeholders);                             // %s vira "?,?,?"

    List<Pedido> pedidos = new ArrayList<>();
    try (Connection con = dataSource.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {
        int indice = 1;                                          // parâmetros JDBC começam em 1
        for (Long id : clienteIds) ps.setLong(indice++, id);     // um valor por "?"
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {                                  // pedidos de todos os clientes
                Pedido pedido = new Pedido();
                pedido.setId(rs.getLong("id"));
                pedido.setClienteId(rs.getLong("cliente_id"));   // diz de quem é o pedido
                pedido.setTotal(rs.getBigDecimal("total"));
                pedidos.add(pedido);
            }
        }
    }
    return pedidos;
}
```

---

<!-- assunto: lote -->

## 🛡️ Por que não concatenar os ids?

```java
// ❌ Errado: valores colados no texto do SQL
String sql = "SELECT ... WHERE cliente_id IN (" + ids + ")";

// ✅ Certo: só os marcadores "?" são gerados; os valores vão como parâmetros
String sql = "SELECT ... WHERE cliente_id IN (?,?,?)";
ps.setLong(1, 1L);                                   // cada valor no seu "?"
```

- Concatenar abre espaço para **SQL injection** quando o valor vem de fora
- Com parâmetros, o banco **reaproveita o plano** da consulta
- `ItemPedidoDAO.buscarPorPedidos(pedidoIds)` segue o mesmo molde, um nível abaixo

---

<!-- assunto: lote -->

<style scoped>pre { font-size: 0.62em; }</style>

## 💻 O Service encaixa cada objeto no dono

```java
public List<Cliente> buscarClientesComPedidosEItens() throws SQLException {
    // 1. Clientes (1ª consulta)
    List<Cliente> clientes = clienteDAO.buscarTodos();
    if (clientes.isEmpty()) return clientes;

    // Índice id → Cliente: acha o dono de cada pedido sem percorrer a lista
    Map<Long, Cliente> clientesPorId = clientes.stream()
            .collect(Collectors.toMap(Cliente::getId, Function.identity()));

    // 2. Pedidos de todos os clientes (2ª consulta): os ids viram o IN
    List<Pedido> pedidos = pedidoDAO.buscarPorClientes(clientesPorId.keySet());
    Map<Long, Pedido> pedidosPorId = new HashMap<>();
    for (Pedido pedido : pedidos) {
        pedidosPorId.put(pedido.getId(), pedido);                          // índice para o próximo nível
        clientesPorId.get(pedido.getClienteId()).getPedidos().add(pedido); // encaixa no cliente
    }
    if (pedidos.isEmpty()) return clientes;                                // ninguém tem pedidos

    // 3. Itens de todos os pedidos (3ª consulta)
    List<ItemPedido> itens = itemPedidoDAO.buscarPorPedidos(pedidosPorId.keySet());

    // 4. Encaixa cada item no seu pedido
    for (ItemPedido item : itens) {
        pedidosPorId.get(item.getPedidoId()).getItens().add(item);
    }
    return clientes;
}
```

---

<!-- assunto: lote -->

## 📦 E se forem milhares de ids?

Os bancos limitam os parâmetros por comando: o PostgreSQL aceita até 65.535, e o Oracle, 1.000 valores no `IN`.

```java
// Divide os ids em blocos de até 1.000 e faz uma consulta por bloco
List<Long> ids = new ArrayList<>(clientesPorId.keySet());
List<Pedido> pedidos = new ArrayList<>();
for (int inicio = 0; inicio < ids.size(); inicio += 1000) {
    int fim = Math.min(inicio + 1000, ids.size());       // o último bloco pode ser menor
    pedidos.addAll(pedidoDAO.buscarPorClientes(ids.subList(inicio, fim)));
}
```

Com 10 mil clientes: **10 consultas** de pedidos em vez de 10 mil.

---

<!-- assunto: lote -->

## ⚖️ Abordagem C: vantagens e desvantagens

| ✅ Vantagens | ❌ Desvantagens |
|---|---|
| Número **fixo** de consultas: uma por nível | Mais código no Service (mapas de índice) |
| DAOs simples; cada um conhece só a sua tabela | SQL gerado dinamicamente (quantidade de `?`) |
| Nenhum dado repetido no tráfego | Listas enormes exigem divisão em blocos |
| Várias coleções no mesmo nível sem produto cartesiano | Todos os objetos em memória até o fim |

**Quando usar:** listagens e relatórios com muitos pais e seus filhos. É a técnica usada por frameworks como o Hibernate (`@BatchSize`) e o DataLoader do GraphQL.

---

<!-- _class: secao -->
<!-- _header: '' -->

# 5. Comparação

## Qual estratégia usar?

---

<!-- assunto: comparacao -->

<style scoped>table { font-size: 0.66em; }</style>

## 📊 As três lado a lado

| Critério | A. JOIN único | B. Consultas separadas | C. Consultas em lote |
|---|---|---|---|
| Consultas ao banco | 1 | 1 + C + P | 1 por nível (+ blocos) |
| Complexidade do SQL | Maior | Baixa | Moderada (`IN` dinâmico) |
| Complexidade do Java | Maior (mapas, `wasNull`) | Baixa | Moderada (mapas de índice) |
| Onde o agregado é montado | No DAO | No Service | No Service |
| Reaproveitamento dos DAOs | Baixo | Alto | Alto |
| Risco de N+1 | Nenhum | **Alto** | Nenhum |
| Dados repetidos no resultado | Sim | Não | Não |
| Várias coleções no mesmo nível | Produto cartesiano | Sem problema | Sem problema |
| Listas grandes | Bom, se indexado | **Ruim** | Bom |

<div class="dica">

💡 Nenhuma é sempre a mais rápida: índices, volume e plano de execução influenciam. Na dúvida, **meça**: conte as consultas e cronometre com dados realistas.

</div>

---

<!-- assunto: comparacao -->

## 🗂️ Como organizar o projeto

<div class="cols">
<div>

```text
src/main/java/
├── model/
│   ├── Cliente.java
│   ├── Pedido.java
│   └── ItemPedido.java
├── dao/
│   ├── ClienteDAO.java
│   ├── PedidoDAO.java
│   ├── ItemPedidoDAO.java
│   └── ClienteConsultaDAO.java
├── service/
│   └── ClienteService.java
└── config/
    └── DataSourceConfig.java
```

</div>
<div>

- **DAOs de entidade:** cada um consulta **a sua tabela**, inclusive as buscas em lote
- **`ClienteConsultaDAO`** (opcional): concentra os JOINs que atravessam várias tabelas
- **`ClienteService`:** coordena os DAOs e monta o agregado (B ou C)
- **Relatórios:** devolva **DTOs** em vez do agregado inteiro

</div>
</div>

---

<!-- assunto: comparacao -->

## ✅ Recomendações

1. Uma única entidade → a consulta simples do seu DAO
2. Consulta pontual, uma coleção por nível → **JOIN** (A)
3. Lista de muitos registros com seus filhos → **lote** (C)
4. **DAO dentro de laço sobre outra consulta = N+1** (B): só com lista pequena e limitada
5. Índices nas colunas de **FK** e `EXPLAIN` antes de otimizar
6. Relatórios → **DTOs** e projeções, não agregados completos
7. Várias consultas que precisam de um estado consistente → **mesma conexão e transação**

---

<!-- assunto: exercicios -->

## 📝 Exercícios

1. Quantas consultas a Abordagem B faz para 50 clientes com 4 pedidos cada? E a C?
2. Troque os dois `LEFT JOIN` da Abordagem A por `INNER JOIN`. Quais linhas somem do resultado?
3. Por que a Abordagem A lê `pedido_id` com `getLong` e depois chama `wasNull()`?
4. Escreva `ItemPedidoDAO.buscarPorPedidos(Collection<Long> pedidoIds)` comentando cada passo.
5. **Locadora:** reescreva a listagem do `LocacaoRepository` com consultas em lote. Quantas consultas ela passa a fazer para N locações?

---

<!-- assunto: conclusao -->

## 🏁 Conclusão

- JOIN, consultas separadas e consultas em lote são **ferramentas complementares**, não rivais
- Duas perguntas guiam a escolha:
  - **quantas idas ao banco** a estratégia faz?
  - **onde** o agregado é montado: no DAO ou no Service?
- O **N+1** é o erro mais comum e mais caro: desconfie de **DAO dentro de laço**

<div class="dica">

💡 Material completo, com todas as classes comentadas e testadas em H2: `consultas-e-montagem-de-objetos.md`

</div>

---

## 📚 Referências

- Fowler, Martin. *Patterns of Enterprise Application Architecture*. Addison-Wesley, 2002 (*Lazy Load*, *Identity Map*).
- Oracle. *JDBC Basics*, The Java Tutorials: https://docs.oracle.com/javase/tutorial/jdbc/basics/
- Hibernate ORM. *Batch fetching* (`@BatchSize`): https://hibernate.org/orm/documentation/
- Material de apoio: `consultas-e-montagem-de-objetos.md`
