# Padrão DAO em Java: JOIN × Consultas Separadas × Consultas em Lote

## 1. Introdução

No banco relacional, os dados ficam em **tabelas planas**: cada linha guarda os próprios valores e uma
**chave estrangeira** que aponta para outra tabela. Em Java, os mesmos dados formam um **grafo de objetos**:
um `Cliente` guarda a lista dos seus `Pedido`s, e cada `Pedido` guarda a lista dos seus `ItemPedido`s.

Quem faz a ponte entre os dois mundos é o **DAO (Data Access Object)**. Ele executa o SQL, lê o `ResultSet` e
cria os objetos. Quando o objeto tem coleções de outros objetos (um **agregado**), surge a pergunta deste
material: **como buscar e montar o agregado inteiro?**

Existem três estratégias comuns. Todas produzem o mesmo resultado em memória, mas diferem no número de
consultas, na complexidade do código e no desempenho:

| Estratégia | Ideia em uma frase | Consultas no exemplo |
|---|---|---|
| **A. JOIN único** | Um DAO busca tudo de uma vez e desmonta as linhas repetidas. | 1 |
| **B. Consultas separadas** | Cada DAO busca a própria entidade; um laço busca os filhos de cada pai. | 1 + C + P (problema **N+1**) |
| **C. Consultas em lote** | Cada DAO busca a própria entidade, mas para **todos** os pais de uma vez (`IN`). | 3 |

Na tabela, C é o número de clientes e P o número de pedidos.

Os exemplos usam Java 21 com JDBC puro e rodam em H2, MySQL ou PostgreSQL.

> **Ligação com o projeto da locadora:** `LocacaoRepository.completar()` usa a **Abordagem B**. O `LocacaoDao` lê
> só a tabela `locacao`, e o repositório busca o `Cliente` e o `Veiculo` de cada locação com outros DAOs.
> Uma listagem de N locações faz, portanto, 1 + 2N consultas.

---

## 2. O exemplo

### 2.1. Diagrama de classes

O exemplo usa três entidades:

- `Cliente`: quem faz os pedidos.
- `Pedido`: pertence a exatamente um cliente.
- `ItemPedido`: uma linha do pedido (produto e quantidade) que pertence a exatamente um pedido.

![Diagrama de classes com Cliente, Pedido e ItemPedido](img/dao-classes-pedido.svg)

*Figura 1: diagrama de classes das entidades do exemplo.*

Como ler a Figura 1:

- **Cliente → Pedido** é uma associação navegável. Um cliente tem de 0 a muitos pedidos (`0..*`), e cada pedido
  pertence a 1 cliente. O papel `pedidos` vira o atributo `List<Pedido> pedidos` em `Cliente`.
- **Pedido ◆→ ItemPedido** é uma **composição** (losango cheio no todo). O item só existe dentro do seu pedido.
  O papel `itens` vira `List<ItemPedido> itens` em `Pedido`.
- `clienteId` e `pedidoId` repetem, no objeto, o valor da chave estrangeira. Assim, um pedido "sabe" de qual
  cliente é mesmo antes de entrar na lista dele. As Abordagens A e C usam esses campos para encaixar cada objeto
  no seu dono.

### 2.2. Tabelas do banco

Cada classe vira uma tabela, e cada associação vira uma **chave estrangeira** do lado "muitos":

![Tabelas clientes, pedidos e itens_pedido com chaves primárias e estrangeiras](img/dao-tabelas.svg)

*Figura 2: modelo físico. A seta com pé de galinha indica "muitos"; o traço duplo, "exatamente um".*

| Classe | Tabela | Atributo → coluna |
|---|---|---|
| `Cliente` | `clientes` | `id` → `id` (PK), `nome` → `nome` |
| `Pedido` | `pedidos` | `id` → `id` (PK), `clienteId` → `cliente_id` (FK), `total` → `total` |
| `ItemPedido` | `itens_pedido` | `id` → `id` (PK), `pedidoId` → `pedido_id` (FK), `produto` → `produto`, `quantidade` → `quantidade` |

As listas `pedidos` e `itens` **não viram colunas**. Elas são reconstruídas a partir das chaves estrangeiras, e
é exatamente essa reconstrução que as três abordagens fazem de formas diferentes.

#### Dados usados em todos os exemplos

**Tabela `clientes`**

| id | nome |
|---:|---|
| 1 | Ana |
| 2 | Bruno |
| 3 | Carla |

**Tabela `pedidos`**

| id | cliente_id | total |
|---:|---:|---:|
| 101 | 1 | 250.00 |
| 102 | 1 | 180.00 |
| 103 | 2 | 90.00 |

**Tabela `itens_pedido`**

| id | pedido_id | produto | quantidade |
|---:|---:|---|---:|
| 1001 | 101 | Teclado | 1 |
| 1002 | 101 | Mouse | 2 |
| 1003 | 102 | Webcam | 1 |
| 1004 | 103 | Headset | 1 |

Carla não tem pedidos de propósito: assim os exemplos mostram como cada abordagem trata um pai sem filhos.

Depois da montagem, a estrutura em memória deve ficar assim (é a árvore que aparece à direita nas Figuras 3 e 5):

- **Cliente 1, Ana**
  - Pedido 101: Teclado × 1, Mouse × 2
  - Pedido 102: Webcam × 1
- **Cliente 2, Bruno**
  - Pedido 103: Headset × 1
- **Cliente 3, Carla**: lista de pedidos vazia

### 2.3. Script do banco

```sql
-- Tabela "um": cada linha é um cliente.
CREATE TABLE clientes (
    id   BIGINT PRIMARY KEY,          -- identificador do cliente
    nome VARCHAR(100) NOT NULL        -- nome obrigatório
);

-- Tabela "muitos" de clientes: cada pedido aponta para o seu cliente.
CREATE TABLE pedidos (
    id         BIGINT PRIMARY KEY,
    cliente_id BIGINT NOT NULL,       -- FK: a qual cliente o pedido pertence
    total      DECIMAL(12, 2),        -- valor total do pedido
    FOREIGN KEY (cliente_id) REFERENCES clientes(id)
);

-- Tabela "muitos" de pedidos: cada item aponta para o seu pedido.
CREATE TABLE itens_pedido (
    id         BIGINT PRIMARY KEY,
    pedido_id  BIGINT NOT NULL,       -- FK: a qual pedido o item pertence
    produto    VARCHAR(100) NOT NULL,
    quantidade INTEGER NOT NULL,
    FOREIGN KEY (pedido_id) REFERENCES pedidos(id)
);

-- Índices nas chaves estrangeiras: todas as abordagens filtram ou juntam por essas colunas.
-- (MySQL e H2 criam esse índice sozinhos ao declarar a FK; o PostgreSQL, não.)
CREATE INDEX idx_pedidos_cliente ON pedidos(cliente_id);
CREATE INDEX idx_itens_pedido    ON itens_pedido(pedido_id);

-- Dados de exemplo (os mesmos das tabelas acima).
INSERT INTO clientes (id, nome) VALUES (1, 'Ana'), (2, 'Bruno'), (3, 'Carla');

INSERT INTO pedidos (id, cliente_id, total) VALUES
    (101, 1, 250.00),                 -- dois pedidos da Ana
    (102, 1, 180.00),
    (103, 2,  90.00);                 -- um pedido do Bruno; Carla não tem pedidos

INSERT INTO itens_pedido (id, pedido_id, produto, quantidade) VALUES
    (1001, 101, 'Teclado', 1),
    (1002, 101, 'Mouse',   2),
    (1003, 102, 'Webcam',  1),
    (1004, 103, 'Headset', 1);
```

### 2.4. Classes do modelo

As classes são POJOs simples: atributos privados, getters e setters. As listas já nascem vazias para que o código
de montagem só precise chamar `add`.

```java
import java.util.ArrayList;
import java.util.List;

/** Cliente: a raiz do agregado. Corresponde à tabela "clientes". */
public class Cliente {

    private Long id;                                  // coluna id (PK)
    private String nome;                              // coluna nome
    private List<Pedido> pedidos = new ArrayList<>(); // não é coluna: montada a partir de pedidos.cliente_id

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public List<Pedido> getPedidos() { return pedidos; }
    public void setPedidos(List<Pedido> pedidos) { this.pedidos = pedidos; }
}
```

```java
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Pedido de um cliente. Corresponde à tabela "pedidos". */
public class Pedido {

    private Long id;                                    // coluna id (PK)
    private Long clienteId;                             // coluna cliente_id (FK): identifica o dono
    private BigDecimal total;                           // coluna total; BigDecimal evita erro de arredondamento
    private List<ItemPedido> itens = new ArrayList<>(); // não é coluna: montada a partir de itens_pedido.pedido_id

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getClienteId() { return clienteId; }
    public void setClienteId(Long clienteId) { this.clienteId = clienteId; }

    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }

    public List<ItemPedido> getItens() { return itens; }
    public void setItens(List<ItemPedido> itens) { this.itens = itens; }
}
```

```java
/** Item de um pedido. Corresponde à tabela "itens_pedido". */
public class ItemPedido {

    private Long id;             // coluna id (PK)
    private Long pedidoId;       // coluna pedido_id (FK): identifica o pedido dono
    private String produto;      // coluna produto
    private Integer quantidade;  // coluna quantidade

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getPedidoId() { return pedidoId; }
    public void setPedidoId(Long pedidoId) { this.pedidoId = pedidoId; }

    public String getProduto() { return produto; }
    public void setProduto(String produto) { this.produto = produto; }

    public Integer getQuantidade() { return quantidade; }
    public void setQuantidade(Integer quantidade) { this.quantidade = quantidade; }
}
```

### 2.5. De onde vem o `DataSource`

Todos os DAOs recebem um `javax.sql.DataSource` no construtor e pedem a ele uma conexão a cada consulta.
Com H2, basta:

```java
import org.h2.jdbcx.JdbcDataSource;
import javax.sql.DataSource;

/** Cria o DataSource de um banco H2 em memória que vive enquanto a JVM estiver rodando. */
public class DataSourceConfig {

    public static DataSource criar() {
        JdbcDataSource ds = new JdbcDataSource();
        // DB_CLOSE_DELAY=-1 mantém o banco vivo mesmo depois que a última conexão é fechada
        ds.setURL("jdbc:h2:mem:pedidos;DB_CLOSE_DELAY=-1");
        ds.setUser("sa");
        return ds;
    }
}
```

---

## 3. Abordagem A: um JOIN para montar os objetos

**Ideia:** um único DAO executa **uma consulta** que junta as três tabelas. O banco devolve uma linha por
combinação cliente × pedido × item, e o código Java percorre essas linhas e as "dobra" de volta na árvore de
objetos.

![Abordagem A: uma consulta com JOIN, o ResultSet com dados repetidos e a árvore de objetos montada](img/dao-abordagem-join.svg)

*Figura 3: a consulta (①) gera um resultado plano com dados repetidos (②), e o DAO monta os objetos (③).*

### 3.1. A consulta SQL

```sql
SELECT
    c.id         AS cliente_id,        -- apelidos (AS) evitam conflito: as três tabelas têm "id"
    c.nome       AS cliente_nome,
    p.id         AS pedido_id,
    p.cliente_id AS pedido_cliente_id,
    p.total      AS pedido_total,
    i.id         AS item_id,
    i.pedido_id  AS item_pedido_id,
    i.produto    AS item_produto,
    i.quantidade AS item_quantidade
FROM clientes c
LEFT JOIN pedidos p                    -- LEFT: mantém o cliente mesmo sem pedidos (Carla)
    ON p.cliente_id = c.id
LEFT JOIN itens_pedido i               -- LEFT: mantém o pedido mesmo sem itens
    ON i.pedido_id = p.id
ORDER BY c.id, p.id, i.id;             -- agrupa as linhas de um mesmo cliente e pedido
```

### 3.2. O resultado que o banco devolve

Com os dados de exemplo, a consulta devolve **5 linhas** (algumas colunas foram omitidas):

| cliente_id | cliente_nome | pedido_id | pedido_total | item_id | item_produto | item_quantidade |
|---:|---|---:|---:|---:|---|---:|
| 1 | Ana | 101 | 250.00 | 1001 | Teclado | 1 |
| 1 | Ana | 101 | 250.00 | 1002 | Mouse | 2 |
| 1 | Ana | 102 | 180.00 | 1003 | Webcam | 1 |
| 2 | Bruno | 103 | 90.00 | 1004 | Headset | 1 |
| 3 | Carla | NULL | NULL | NULL | NULL | NULL |

Três pontos explicam o código a seguir:

1. **Repetição:** Ana aparece em 3 linhas, e o pedido 101 em 2. O código não pode criar um `Cliente` novo a cada
   linha. Ele guarda os objetos já criados num `Map` indexado pelo id e os reaproveita.
2. **NULL:** Carla vem com as colunas de pedido e item nulas. `rs.getLong()` devolve `0` para NULL, então é
   preciso perguntar a `rs.wasNull()` se o valor lido era nulo.
3. **Uma linha por item:** como há um único caminho de coleções (cliente → pedidos → itens), cada item aparece
   exatamente uma vez e pode ser criado direto.

### 3.3. Implementação do `ClienteDAO`

```java
import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

/** DAO que monta o agregado Cliente → Pedidos → Itens com uma única consulta (Abordagem A). */
public class ClienteDAO {

    private final DataSource dataSource;

    public ClienteDAO(DataSource dataSource) {
        this.dataSource = dataSource;     // a fonte de conexões vem de fora (injeção pelo construtor)
    }

    public List<Cliente> buscarTodosComPedidosEItens() throws SQLException {

        // Mesma consulta da seção 3.1, em text block ("""), dentro do método que a usa.
        String sql = """
            SELECT
                c.id AS cliente_id,
                c.nome AS cliente_nome,
                p.id AS pedido_id,
                p.cliente_id AS pedido_cliente_id,
                p.total AS pedido_total,
                i.id AS item_id,
                i.pedido_id AS item_pedido_id,
                i.produto AS item_produto,
                i.quantidade AS item_quantidade
            FROM clientes c
            LEFT JOIN pedidos p ON p.cliente_id = c.id
            LEFT JOIN itens_pedido i ON i.pedido_id = p.id
            ORDER BY c.id, p.id, i.id
            """;

        // Objetos já criados, indexados pelo id, para reaproveitar quando o id se repete.
        // LinkedHashMap preserva a ordem de inserção, ou seja, a ordem do ORDER BY.
        Map<Long, Cliente> clientes = new LinkedHashMap<>();
        Map<Long, Pedido> pedidos = new HashMap<>();

        // try-with-resources fecha ResultSet, PreparedStatement e Connection, nessa ordem, mesmo se houver erro.
        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {                       // cada volta processa uma linha do resultado

                // 1. Cliente: cria na primeira vez que o id aparece; nas outras, reaproveita.
                long clienteId = rs.getLong("cliente_id");
                Cliente cliente = clientes.get(clienteId);
                if (cliente == null) {
                    cliente = new Cliente();
                    cliente.setId(clienteId);
                    cliente.setNome(rs.getString("cliente_nome"));
                    clientes.put(clienteId, cliente);
                }

                // 2. A linha tem pedido? getLong devolve 0 para NULL; wasNull() diz se o valor era nulo.
                long pedidoId = rs.getLong("pedido_id");
                if (rs.wasNull()) {
                    continue;                         // cliente sem pedidos (Carla): nada mais nesta linha
                }

                // 3. Pedido: mesma lógica do cliente. Ao ser criado, entra na lista do seu cliente.
                Pedido pedido = pedidos.get(pedidoId);
                if (pedido == null) {
                    pedido = new Pedido();
                    pedido.setId(pedidoId);
                    pedido.setClienteId(rs.getLong("pedido_cliente_id"));
                    pedido.setTotal(rs.getBigDecimal("pedido_total"));
                    pedidos.put(pedidoId, pedido);
                    cliente.getPedidos().add(pedido);
                }

                // 4. A linha tem item? Pedido sem itens também vem com as colunas de item nulas.
                long itemId = rs.getLong("item_id");
                if (rs.wasNull()) {
                    continue;
                }

                // 5. Item: aparece uma única vez no resultado, então é criado direto e ligado ao pedido.
                ItemPedido item = new ItemPedido();
                item.setId(itemId);
                item.setPedidoId(rs.getLong("item_pedido_id"));
                item.setProduto(rs.getString("item_produto"));
                item.setQuantidade(rs.getInt("item_quantidade"));
                pedido.getItens().add(item);
            }
        }

        // Os valores do mapa são os clientes já com pedidos e itens, na ordem da consulta.
        return new ArrayList<>(clientes.values());
    }
}
```

> **Cuidado com dois JOINs de coleções no mesmo nível.** Se `Pedido` tivesse também uma lista de pagamentos e a
> consulta fizesse `LEFT JOIN itens_pedido` **e** `LEFT JOIN pagamentos`, o banco devolveria o **produto
> cartesiano**: um pedido com 3 itens e 2 pagamentos geraria 3 × 2 = 6 linhas, e cada item apareceria duas vezes.
> Nesse caso, o código precisaria de um `Set<Long>` de ids já vistos para cada coleção. A saída mais comum, porém,
> é não juntar as duas coleções na mesma consulta.

### 3.4. Utilização

```java
// Cria o DAO com a fonte de conexões e pede o agregado completo: uma única ida ao banco.
ClienteDAO clienteDAO = new ClienteDAO(DataSourceConfig.criar());
List<Cliente> clientes = clienteDAO.buscarTodosComPedidosEItens();

// Percorre a árvore montada: cliente → pedidos → itens.
for (Cliente cliente : clientes) {
    System.out.println("Cliente: " + cliente.getNome());
    for (Pedido pedido : cliente.getPedidos()) {
        System.out.println("  Pedido: " + pedido.getId());
        for (ItemPedido item : pedido.getItens()) {
            System.out.println("    " + item.getProduto() + " x " + item.getQuantidade());
        }
    }
}
```

Saída com os dados de exemplo:

```text
Cliente: Ana
  Pedido: 101
    Teclado x 1
    Mouse x 2
  Pedido: 102
    Webcam x 1
Cliente: Bruno
  Pedido: 103
    Headset x 1
Cliente: Carla
```

### 3.5. Vantagens e desvantagens

| Vantagens | Desvantagens |
|---|---|
| Uma única ida ao banco para o agregado inteiro. | O mapeamento no DAO é mais complexo (mapas, `wasNull`). |
| Não há risco de N+1 nesta operação. | Os dados do pai se repetem em cada linha do filho (tráfego e memória). |
| O banco otimiza o JOIN com índices. | JOINs de duas coleções no mesmo nível multiplicam as linhas (produto cartesiano). |
| Boa para consultas específicas e relatórios. | A consulta fica acoplada ao formato do agregado; o `ClienteDAO` passa a conhecer pedidos e itens. |

**Quando usar:** consultas pontuais e bem definidas, com poucos níveis e no máximo uma coleção por nível.

---

## 4. Abordagem B: consultas separadas por DAO

**Ideia:** cada DAO conhece **só a sua tabela** e oferece uma busca simples pela chave estrangeira. Quem monta o
agregado é uma camada acima, o **Service**, que chama os DAOs dentro de laços: para cada cliente busca os pedidos,
e para cada pedido busca os itens.

![Abordagem B: sete consultas, uma para os clientes e uma para cada cliente e cada pedido](img/dao-abordagem-separadas.svg)

*Figura 4: cada número é uma ida ao banco. Os quadros `loop` mostram as consultas feitas dentro dos laços.*

### 4.1. ClienteDAO

```java
import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

/** DAO de clientes: conhece apenas a tabela "clientes". */
public class ClienteDAO {

    private final DataSource dataSource;

    public ClienteDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /** Busca todos os clientes, sem pedidos (as listas voltam vazias). */
    public List<Cliente> buscarTodos() throws SQLException {
        String sql = """
            SELECT id, nome
            FROM clientes
            ORDER BY id
            """;

        List<Cliente> clientes = new ArrayList<>();

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {                       // uma linha = um cliente
                Cliente cliente = new Cliente();
                cliente.setId(rs.getLong("id"));
                cliente.setNome(rs.getString("nome"));
                clientes.add(cliente);
            }
        }
        return clientes;
    }
}
```

### 4.2. PedidoDAO

```java
import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

/** DAO de pedidos: conhece apenas a tabela "pedidos". */
public class PedidoDAO {

    private final DataSource dataSource;

    public PedidoDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /** Busca os pedidos de UM cliente (filtra pela chave estrangeira cliente_id). */
    public List<Pedido> buscarPorCliente(Long clienteId) throws SQLException {
        String sql = """
            SELECT id, cliente_id, total
            FROM pedidos
            WHERE cliente_id = ?
            ORDER BY id
            """;

        List<Pedido> pedidos = new ArrayList<>();

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, clienteId);   // preenche o 1º "?": o valor vai como parâmetro, nunca concatenado

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {                   // uma linha = um pedido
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
}
```

### 4.3. ItemPedidoDAO

```java
import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

/** DAO de itens: conhece apenas a tabela "itens_pedido". */
public class ItemPedidoDAO {

    private final DataSource dataSource;

    public ItemPedidoDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /** Busca os itens de UM pedido (filtra pela chave estrangeira pedido_id). */
    public List<ItemPedido> buscarPorPedido(Long pedidoId) throws SQLException {
        String sql = """
            SELECT id, pedido_id, produto, quantidade
            FROM itens_pedido
            WHERE pedido_id = ?
            ORDER BY id
            """;

        List<ItemPedido> itens = new ArrayList<>();

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, pedidoId);                  // valor do "?" da cláusula WHERE

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {                   // uma linha = um item
                    ItemPedido item = new ItemPedido();
                    item.setId(rs.getLong("id"));
                    item.setPedidoId(rs.getLong("pedido_id"));
                    item.setProduto(rs.getString("produto"));
                    item.setQuantidade(rs.getInt("quantidade"));
                    itens.add(item);
                }
            }
        }
        return itens;
    }
}
```

### 4.4. Serviço que monta o agregado

```java
import java.sql.SQLException;
import java.util.List;

/** Monta o agregado chamando cada DAO dentro de laços (Abordagem B). */
public class ClienteService {

    private final ClienteDAO clienteDAO;
    private final PedidoDAO pedidoDAO;
    private final ItemPedidoDAO itemPedidoDAO;

    // Os três DAOs chegam prontos pelo construtor; o Service só coordena.
    public ClienteService(ClienteDAO clienteDAO, PedidoDAO pedidoDAO, ItemPedidoDAO itemPedidoDAO) {
        this.clienteDAO = clienteDAO;
        this.pedidoDAO = pedidoDAO;
        this.itemPedidoDAO = itemPedidoDAO;
    }

    public List<Cliente> buscarClientesComPedidosEItens() throws SQLException {

        List<Cliente> clientes = clienteDAO.buscarTodos();                      // 1 consulta

        for (Cliente cliente : clientes) {                                      // C voltas...
            List<Pedido> pedidos = pedidoDAO.buscarPorCliente(cliente.getId()); // ...1 consulta cada
            cliente.setPedidos(pedidos);

            for (Pedido pedido : pedidos) {                                     // P voltas no total...
                List<ItemPedido> itens = itemPedidoDAO.buscarPorPedido(pedido.getId()); // ...1 consulta cada
                pedido.setItens(itens);
            }
        }
        return clientes;                                                        // total: 1 + C + P consultas
    }
}
```

O código é o mais simples das três abordagens. Cada DAO é pequeno, testável e reaproveitável, e o Service
lê como a frase "para cada cliente, busque os pedidos; para cada pedido, busque os itens".

### 4.5. O problema N+1

O nome vem da primeira consulta, que traz **N** registros. Depois dela, o código dispara **mais uma consulta para
cada um**: são N + 1 idas ao banco para montar um único nível. Com dois níveis, o efeito se soma:

| Operação | Dados de exemplo | 100 clientes com 5 pedidos cada |
|---|---:|---:|
| Buscar clientes | 1 | 1 |
| Buscar pedidos de cada cliente | 3 | 100 |
| Buscar itens de cada pedido | 3 | 500 |
| **Total** | **7** | **601** |

Cada consulta paga a latência de rede, a abertura da conexão (sem pool) e o processamento no banco. Mesmo que cada
uma leve só 2 ms, 601 consultas somam mais de 1 segundo, contra poucos milissegundos das outras abordagens. O
problema é traiçoeiro porque não aparece no desenvolvimento, com 3 clientes, e só surge em produção.

**Quando usar:** quando a lista de pais é pequena e limitada (por exemplo, os pedidos de **um** cliente, numa tela
de detalhe), ou quando os filhos são carregados sob demanda, só para o pai que o usuário abriu.

---

## 5. Abordagem C: consultas em lote (*batch loading*)

**Ideia:** manter os DAOs separados da Abordagem B, mas buscar os filhos de **todos os pais de uma vez**, com
`WHERE ... IN (...)`. Fica uma consulta por nível do agregado, qualquer que seja a quantidade de registros:

1. Buscar todos os clientes.
2. Juntar os ids dos clientes e buscar todos os pedidos desses clientes.
3. Juntar os ids dos pedidos e buscar todos os itens desses pedidos.
4. Em memória, encaixar cada pedido no seu cliente e cada item no seu pedido, usando `clienteId` e `pedidoId`.

![Abordagem C: três consultas com IN e a montagem em memória pelos ids](img/dao-abordagem-lote.svg)

*Figura 5: os ids de cada consulta (①, ②) alimentam o `IN` da próxima; no fim, o Service monta a árvore (④).*

### 5.1. Método de consulta em lote no `PedidoDAO`

O método abaixo é **acrescentado** ao `PedidoDAO` da seção 4.2. Ele também usa `java.util.Collection` e
`java.util.Collections`, já cobertos pelo `import java.util.*;` daquela classe.

```java
    /** Busca os pedidos de VÁRIOS clientes em uma única consulta (Abordagem C). */
    public List<Pedido> buscarPorClientes(Collection<Long> clienteIds) throws SQLException {

        // "IN ()" vazio é SQL inválido; sem ids, não há o que buscar.
        if (clienteIds.isEmpty()) {
            return Collections.emptyList();
        }

        // Um "?" para cada id: 3 ids geram "?,?,?". Só os marcadores entram no texto do SQL.
        String placeholders = String.join(",", Collections.nCopies(clienteIds.size(), "?"));

        // formatted() troca o %s pelos marcadores: ... WHERE cliente_id IN (?,?,?)
        String sql = """
            SELECT id, cliente_id, total
            FROM pedidos
            WHERE cliente_id IN (%s)
            ORDER BY id
            """.formatted(placeholders);

        List<Pedido> pedidos = new ArrayList<>();

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            // Os valores entram como parâmetros, um por "?", na ordem: 1º id no 1º "?", e assim por diante.
            int indice = 1;
            for (Long id : clienteIds) {
                ps.setLong(indice++, id);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {                   // pedidos de todos os clientes, misturados
                    Pedido pedido = new Pedido();
                    pedido.setId(rs.getLong("id"));
                    pedido.setClienteId(rs.getLong("cliente_id"));  // é este campo que diz de quem é o pedido
                    pedido.setTotal(rs.getBigDecimal("total"));
                    pedidos.add(pedido);
                }
            }
        }
        return pedidos;
    }
```

### 5.2. Método de consulta em lote no `ItemPedidoDAO`

Este método é acrescentado ao `ItemPedidoDAO` da seção 4.3 e segue o mesmo raciocínio, um nível abaixo.

```java
    /** Busca os itens de VÁRIOS pedidos em uma única consulta (Abordagem C). */
    public List<ItemPedido> buscarPorPedidos(Collection<Long> pedidoIds) throws SQLException {

        if (pedidoIds.isEmpty()) {                    // evita o SQL inválido "IN ()"
            return Collections.emptyList();
        }

        // Um "?" por id de pedido.
        String placeholders = String.join(",", Collections.nCopies(pedidoIds.size(), "?"));

        String sql = """
            SELECT id, pedido_id, produto, quantidade
            FROM itens_pedido
            WHERE pedido_id IN (%s)
            ORDER BY id
            """.formatted(placeholders);

        List<ItemPedido> itens = new ArrayList<>();

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            int indice = 1;                           // os parâmetros JDBC começam em 1
            for (Long id : pedidoIds) {
                ps.setLong(indice++, id);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ItemPedido item = new ItemPedido();
                    item.setId(rs.getLong("id"));
                    item.setPedidoId(rs.getLong("pedido_id"));      // diz a qual pedido o item pertence
                    item.setProduto(rs.getString("produto"));
                    item.setQuantidade(rs.getInt("quantidade"));
                    itens.add(item);
                }
            }
        }
        return itens;
    }
```

**Por que não concatenar os ids no SQL?** Os marcadores `?` são gerados conforme a quantidade de ids, mas os
**valores** continuam indo como parâmetros JDBC (`setLong`). Montar `"IN (" + ids + ")"` com texto vindo de fora
abriria espaço para *SQL injection* e impediria o banco de reaproveitar o plano da consulta.

### 5.3. Serviço que monta o agregado

```java
import java.sql.SQLException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Monta o agregado com uma consulta por nível e associa os objetos em memória (Abordagem C). */
public class ClienteService {

    private final ClienteDAO clienteDAO;
    private final PedidoDAO pedidoDAO;
    private final ItemPedidoDAO itemPedidoDAO;

    public ClienteService(ClienteDAO clienteDAO, PedidoDAO pedidoDAO, ItemPedidoDAO itemPedidoDAO) {
        this.clienteDAO = clienteDAO;
        this.pedidoDAO = pedidoDAO;
        this.itemPedidoDAO = itemPedidoDAO;
    }

    public List<Cliente> buscarClientesComPedidosEItens() throws SQLException {

        // 1. Clientes (1ª consulta). Sem clientes, não há mais nada a buscar.
        List<Cliente> clientes = clienteDAO.buscarTodos();
        if (clientes.isEmpty()) {
            return clientes;
        }

        // Índice id → Cliente, para achar o dono de cada pedido sem percorrer a lista.
        // toMap(chave, valor): a chave é o id; o valor é o próprio cliente (Function.identity()).
        Map<Long, Cliente> clientesPorId = clientes.stream()
                .collect(Collectors.toMap(Cliente::getId, Function.identity()));

        // 2. Pedidos de todos os clientes (2ª consulta): os ids viram o IN.
        List<Pedido> pedidos = pedidoDAO.buscarPorClientes(clientesPorId.keySet());

        // Encaixa cada pedido no seu cliente e monta o índice id → Pedido para o próximo nível.
        Map<Long, Pedido> pedidosPorId = new HashMap<>();
        for (Pedido pedido : pedidos) {
            pedidosPorId.put(pedido.getId(), pedido);
            clientesPorId.get(pedido.getClienteId()).getPedidos().add(pedido);
        }

        // Nenhum cliente tem pedidos: a 3ª consulta seria desnecessária.
        if (pedidos.isEmpty()) {
            return clientes;
        }

        // 3. Itens de todos os pedidos (3ª consulta).
        List<ItemPedido> itens = itemPedidoDAO.buscarPorPedidos(pedidosPorId.keySet());

        // 4. Encaixa cada item no seu pedido.
        for (ItemPedido item : itens) {
            pedidosPorId.get(item.getPedidoId()).getItens().add(item);
        }

        return clientes;   // mesma ordem de buscarTodos(); cada lista mantém a ordem do ORDER BY
    }
}
```

Aqui `clientesPorId.get(...)` nunca devolve `null`: os pedidos foram buscados exatamente pelos ids desse mapa.
O mesmo vale para os itens e `pedidosPorId`.

### 5.4. Cuidado com listas muito grandes

Cada banco limita a quantidade de parâmetros por comando (o PostgreSQL aceita até 65.535; o Oracle limita a
lista do `IN` a 1.000 valores). Para muitos ids, divida-os em lotes e junte os resultados:

```java
// Divide os ids em blocos de até 1.000 e faz uma consulta por bloco.
List<Long> ids = new ArrayList<>(clientesPorId.keySet());
List<Pedido> pedidos = new ArrayList<>();
for (int inicio = 0; inicio < ids.size(); inicio += 1000) {
    int fim = Math.min(inicio + 1000, ids.size());                    // o último bloco pode ser menor
    pedidos.addAll(pedidoDAO.buscarPorClientes(ids.subList(inicio, fim)));
}
```

Com 10 mil clientes, isso dá 10 consultas de pedidos em vez de 10 mil.

### 5.5. Vantagens e desvantagens

| Vantagens | Desvantagens |
|---|---|
| Número fixo de consultas: uma por nível (3 no exemplo), seja qual for o volume. | Mais código no Service: mapas de índice e associação manual. |
| Os DAOs continuam simples e cada um conhece só a sua tabela. | O SQL é gerado dinamicamente (quantidade de `?`). |
| Nenhum dado é repetido no tráfego, ao contrário do JOIN. | Listas enormes exigem divisão em lotes. |
| Funciona bem com várias coleções no mesmo nível, sem produto cartesiano. | Todos os objetos ficam em memória até o fim da montagem. |

**Quando usar:** listagens e relatórios que carregam muitos pais com seus filhos. É também a técnica usada
internamente por frameworks como o Hibernate (`@BatchSize`) e o DataLoader do GraphQL.

---

## 6. Comparação das abordagens

| Critério | A. JOIN único | B. Consultas separadas | C. Consultas em lote |
|---|---|---|---|
| Consultas ao banco | 1 | 1 + C + P (601 no exemplo grande) | 1 por nível (3), mais os lotes se houver divisão |
| Complexidade do SQL | Maior (JOINs, apelidos) | Baixa | Moderada (`IN` dinâmico) |
| Complexidade do Java | Maior (mapas, `wasNull`) | Baixa | Moderada (mapas de índice) |
| Onde o agregado é montado | No DAO | No Service | No Service |
| Reaproveitamento dos DAOs | Baixo: consulta feita para um caso | Alto | Alto |
| Risco de N+1 | Nenhum | **Alto** | Nenhum |
| Dados repetidos no resultado | Sim (pai repetido em cada filho) | Não | Não |
| Várias coleções no mesmo nível | Produto cartesiano | Sem problema | Sem problema |
| Memória na aplicação | Linhas repetidas + objetos | Só os objetos | Só os objetos (todos de uma vez) |
| Tempo de resposta em listas grandes | Bom, se o JOIN for indexado | **Ruim**: latência somada | Bom |

Nenhuma estratégia é sempre a mais rápida. Índices, filtros, cardinalidade dos relacionamentos, volume de dados
e o plano de execução do banco influenciam o resultado. Na dúvida, **meça**: conte as consultas e cronometre com
dados de volume realista.

---

## 7. Organização recomendada para o projeto

```text
src/main/java/
├── model/
│   ├── Cliente.java
│   ├── Pedido.java
│   └── ItemPedido.java
├── dao/
│   ├── ClienteDAO.java          ← consultas simples de clientes
│   ├── PedidoDAO.java           ← buscarPorCliente e buscarPorClientes (lote)
│   ├── ItemPedidoDAO.java       ← buscarPorPedido e buscarPorPedidos (lote)
│   └── ClienteConsultaDAO.java  ← opcional: consultas com JOIN (Abordagem A)
├── service/
│   └── ClienteService.java      ← monta o agregado (Abordagem B ou C)
└── config/
    └── DataSourceConfig.java    ← cria o DataSource
```

Responsabilidades:

- **`ClienteDAO`, `PedidoDAO`, `ItemPedidoDAO`:** cada um persiste e consulta **a sua tabela**, incluindo as
  buscas em lote pela chave estrangeira.
- **`ClienteConsultaDAO`:** separa as consultas com JOIN que atravessam várias tabelas. Assim, o `ClienteDAO`
  continua conhecendo só `clientes`. É opcional e útil quando há consultas agregadas que não pertencem
  naturalmente a um DAO de entidade.
- **`ClienteService`:** coordena os DAOs, monta o agregado e aplica as regras de negócio.
- **`DataSourceConfig`:** configura o acesso ao banco em um único lugar.

Para relatórios e telas que só exibem dados, considere devolver **DTOs** (por exemplo, um `record` com nome do
cliente, número do pedido e total) em vez de carregar o agregado inteiro de entidades.

---

## 8. Recomendações finais

1. Para uma única entidade, use a consulta simples do seu DAO.
2. Para consultas pontuais com relacionamentos bem definidos e uma coleção por nível, use **JOIN** (A).
3. Para listas de muitos registros com seus filhos, use **consultas em lote** (C).
4. **Não chame um DAO dentro de um laço sobre o resultado de outra consulta** sem medir: esse é o N+1 (B).
5. Crie índices nas colunas de chave estrangeira e confira o plano de execução (`EXPLAIN`) antes de otimizar.
6. Para relatórios, prefira DTOs e projeções a agregados completos.
7. Se as várias consultas precisarem enxergar um estado consistente dos dados (B e C fazem mais de uma
   consulta), execute-as na mesma conexão e transação, com o nível de isolamento adequado.

**Conclusão:** JOIN, consultas separadas e consultas em lote são ferramentas complementares, não rivais. O ponto
central é saber **quantas idas ao banco** cada uma faz e **onde** o agregado é montado. Com isso, os DAOs ficam
organizados e as chamadas desnecessárias ao banco são evitadas.
