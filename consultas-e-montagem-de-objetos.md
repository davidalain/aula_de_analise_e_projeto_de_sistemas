Ajustei o documento Markdown para que todos os exemplos tenham identificadores de linguagem corretos: blocos Java com `java` e consultas SQL independentes com `sql`. Os comandos SQL que aparecem dentro de strings Java permanecem nos blocos Java, para preservar a sintaxe do código.

Writing

# Padrão DAO em Java: JOIN vs. Consultas Separadas vs. Consultas em Lote

## 1\. Introdução

Ao utilizar o padrão **DAO (Data Access Object)** em Java, existem diferentes estratégias para consultar o banco de dados e montar objetos agregados.

Neste documento, utilizaremos três entidades:

- `Cliente`: representa um cliente.
- `Pedido`: representa um pedido pertencente a um cliente.
- `ItemPedido`: representa um item de um pedido.

O objetivo é montar uma estrutura de objetos como:

```
Cliente
 ├── Pedido 101
 │    ├── Teclado
 │    └── Mouse
 └── Pedido 102
      └── Webcam
```

Serão apresentadas três estratégias:

1. Um único `JOIN` para recuperar os dados relacionados.
2. Consultas separadas executadas por cada DAO.
3. Consultas em lote (_batch loading_), preservando a separação dos DAOs e evitando o problema N+1.

Os exemplos utilizam Java com JDBC puro e podem ser adaptados para MySQL, PostgreSQL e H2.

---

## 2\. Modelo de objetos

### 2.1. Cliente.java

```java
import java.util.ArrayList;
import java.util.List;

public class Cliente {

    private Long id;
    private String nome;
    private List<Pedido> pedidos = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public List<Pedido> getPedidos() {
        return pedidos;
    }

    public void setPedidos(List<Pedido> pedidos) {
        this.pedidos = pedidos;
    }
}
```

### 2.2. Pedido.java

```java
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class Pedido {

    private Long id;
    private Long clienteId;
    private BigDecimal total;
    private List<ItemPedido> itens = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public List<ItemPedido> getItens() {
        return itens;
    }

    public void setItens(List<ItemPedido> itens) {
        this.itens = itens;
    }
}
```

### 2.3. ItemPedido.java

```java
public class ItemPedido {

    private Long id;
    private Long pedidoId;
    private String produto;
    private Integer quantidade;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPedidoId() {
        return pedidoId;
    }

    public void setPedidoId(Long pedidoId) {
        this.pedidoId = pedidoId;
    }

    public String getProduto() {
        return produto;
    }

    public void setProduto(String produto) {
        this.produto = produto;
    }

    public Integer getQuantidade() {
        return quantidade;
    }

    public void setQuantidade(Integer quantidade) {
        this.quantidade = quantidade;
    }
}
```

### 2.4. Estrutura das tabelas

```SQL
CREATE TABLE clientes (
    id BIGINT PRIMARY KEY,
    nome VARCHAR(100) NOT NULL
);

CREATE TABLE pedidos (
    id BIGINT PRIMARY KEY,
    cliente_id BIGINT NOT NULL,
    total DECIMAL(12, 2),
    FOREIGN KEY (cliente_id) REFERENCES clientes(id)
);

CREATE TABLE itens_pedido (
    id BIGINT PRIMARY KEY,
    pedido_id BIGINT NOT NULL,
    produto VARCHAR(100) NOT NULL,
    quantidade INTEGER NOT NULL,
    FOREIGN KEY (pedido_id) REFERENCES pedidos(id)
);
```

---

## 3\. Abordagem A: um JOIN para montar os objetos

Nesta abordagem, um único DAO executa uma consulta SQL que recupera clientes, pedidos e itens.

### 3.1. Consulta SQL

```SQL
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
LEFT JOIN pedidos p
    ON p.cliente_id = c.id
LEFT JOIN itens_pedido i
    ON i.pedido_id = p.id
ORDER BY c.id, p.id, i.id;
```

### 3.2. Implementação do ClienteDAO

```SQL
import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

public class ClienteDAO {

    private final DataSource dataSource;

    public ClienteDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<Cliente> buscarTodosComPedidosEItens()
            throws SQLException {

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
            LEFT JOIN pedidos p
                ON p.cliente_id = c.id
            LEFT JOIN itens_pedido i
                ON i.pedido_id = p.id
            ORDER BY c.id, p.id, i.id
            """;

        Map<Long, Cliente> clientes = new LinkedHashMap<>();
        Map<Long, Pedido> pedidos = new HashMap<>();
        Map<Long, Set<Long>> itensPorPedido = new HashMap<>();

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                // 1. Criar ou reutilizar o cliente
                long clienteId = rs.getLong("cliente_id");

                Cliente cliente = clientes.get(clienteId);

                if (cliente == null) {
                    cliente = new Cliente();
                    cliente.setId(clienteId);
                    cliente.setNome(
                        rs.getString("cliente_nome")
                    );

                    clientes.put(clienteId, cliente);
                }

                // 2. Verificar se existe pedido
                long pedidoId = rs.getLong("pedido_id");

                if (rs.wasNull()) {
                    continue;
                }

                // 3. Criar ou reutilizar o pedido
                Pedido pedido = pedidos.get(pedidoId);

                if (pedido == null) {
                    pedido = new Pedido();
                    pedido.setId(pedidoId);
                    pedido.setClienteId(
                        rs.getLong("pedido_cliente_id")
                    );
                    pedido.setTotal(
                        rs.getBigDecimal("pedido_total")
                    );

                    pedidos.put(pedidoId, pedido);
                    cliente.getPedidos().add(pedido);
                }

                // 4. Verificar se existe item
                long itemId = rs.getLong("item_id");

                if (rs.wasNull()) {
                    continue;
                }

                // 5. Evitar adicionar o mesmo item duas vezes
                Set<Long> ids = itensPorPedido.computeIfAbsent(
                    pedidoId, k -> new HashSet<>()
                );

                if (ids.add(itemId)) {
                    ItemPedido item = new ItemPedido();

                    item.setId(itemId);
                    item.setPedidoId(
                        rs.getLong("item_pedido_id")
                    );
                    item.setProduto(
                        rs.getString("item_produto")
                    );
                    item.setQuantidade(
                        rs.getInt("item_quantidade")
                    );

                    pedido.getItens().add(item);
                }
            }
        }

        return new ArrayList<>(clientes.values());
    }
}
```

Os mapas evitam a criação de objetos duplicados quando o mesmo cliente ou pedido aparece em várias linhas.

### 3.3. Utilização

```Java
ClienteDAO clienteDAO = new ClienteDAO(dataSource);

List<Cliente> clientes =
    clienteDAO.buscarTodosComPedidosEItens();

for (Cliente cliente : clientes) {
    System.out.println("Cliente: " + cliente.getNome());

    for (Pedido pedido : cliente.getPedidos()) {
        System.out.println("Pedido: " + pedido.getId());

        for (ItemPedido item : pedido.getItens()) {
            System.out.println(
                "Produto: " + item.getProduto()
                + ", Quantidade: " + item.getQuantidade()
            );
        }
    }
}
```

### 3.4. Vantagens e desvantagens

**Vantagens:**

- Uma única chamada ao banco para recuperar o agregado.
- Menor risco de N+1 nesta operação.
- Boa opção para consultas específicas.

**Desvantagens:**

- O DAO contém um mapeamento mais complexo.
- Dados do cliente e do pedido são repetidos nas linhas.
- JOINs entre várias coleções podem aumentar muito o resultado.
- A consulta fica mais acoplada à estrutura do agregado.

---

## 4\. Abordagem B: consultas separadas por DAO

Cada DAO é responsável por buscar sua própria entidade. A montagem do agregado ocorre em uma camada de serviço.

### 4.1. ClienteDAO

```Java
import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

public class ClienteDAO {

    private final DataSource dataSource;

    public ClienteDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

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

            while (rs.next()) {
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

```Java
import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

public class PedidoDAO {

    private final DataSource dataSource;

    public PedidoDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<Pedido> buscarPorCliente(Long clienteId)
            throws SQLException {

        String sql = """
            SELECT id, cliente_id, total
            FROM pedidos
            WHERE cliente_id = ?
            ORDER BY id
            """;

        List<Pedido> pedidos = new ArrayList<>();

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, clienteId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pedido pedido = new Pedido();

                    pedido.setId(rs.getLong("id"));
                    pedido.setClienteId(
                        rs.getLong("cliente_id")
                    );
                    pedido.setTotal(
                        rs.getBigDecimal("total")
                    );

                    pedidos.add(pedido);
                }
            }
        }

        return pedidos;
    }
}
```

### 4.3. ItemPedidoDAO

```Java
import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

public class ItemPedidoDAO {

    private final DataSource dataSource;

    public ItemPedidoDAO(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<ItemPedido> buscarPorPedido(Long pedidoId)
            throws SQLException {

        String sql = """
            SELECT id, pedido_id, produto, quantidade
            FROM itens_pedido
            WHERE pedido_id = ?
            ORDER BY id
            """;

        List<ItemPedido> itens = new ArrayList<>();

        try (Connection con = dataSource.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, pedidoId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ItemPedido item = new ItemPedido();

                    item.setId(rs.getLong("id"));
                    item.setPedidoId(
                        rs.getLong("pedido_id")
                    );
                    item.setProduto(rs.getString("produto"));
                    item.setQuantidade(
                        rs.getInt("quantidade")
                    );

                    itens.add(item);
                }
            }
        }

        return itens;
    }
}
```

### 4.4. Serviço para montar o agregado

```Java
import java.sql.SQLException;
import java.util.List;

public class ClienteService {

    private final ClienteDAO clienteDAO;
    private final PedidoDAO pedidoDAO;
    private final ItemPedidoDAO itemPedidoDAO;

    public ClienteService(
            ClienteDAO clienteDAO,
            PedidoDAO pedidoDAO,
            ItemPedidoDAO itemPedidoDAO) {

        this.clienteDAO = clienteDAO;
        this.pedidoDAO = pedidoDAO;
        this.itemPedidoDAO = itemPedidoDAO;
    }

    public List<Cliente> buscarClientesComPedidosEItens()
            throws SQLException {

        List<Cliente> clientes = clienteDAO.buscarTodos();

        for (Cliente cliente : clientes) {
            List<Pedido> pedidos =
                pedidoDAO.buscarPorCliente(cliente.getId());

            cliente.setPedidos(pedidos);

            for (Pedido pedido : pedidos) {
                List<ItemPedido> itens =
                    itemPedidoDAO.buscarPorPedido(pedido.getId());

                pedido.setItens(itens);
            }
        }

        return clientes;
    }
}
```

### 4.5. Problema de desempenho: N+1

Para 100 clientes com 5 pedidos por cliente:

| Operação | Consultas |
| --- | --- |
| Buscar clientes | 1 |
| Buscar pedidos de cada cliente | 100 |
| Buscar itens de cada pedido | 500 |
| **Total** | **601** |

A implementação é simples, mas pode ficar lenta quando a quantidade de registros aumenta.

---

## 5\. Abordagem C: consultas em lote (_batch loading_)

A estratégia em lote mantém os DAOs separados, mas busca os registros relacionados em grupos:

1. Buscar todos os clientes.
2. Buscar os pedidos de todos os clientes.
3. Buscar os itens de todos os pedidos.
4. Associar os objetos pelos identificadores.

### 5.1. Método de consulta em lote no PedidoDAO

```Java
public List<Pedido> buscarPorClientes(
        Collection<Long> clienteIds) throws SQLException {

    if (clienteIds.isEmpty()) {
        return Collections.emptyList();
    }

    String placeholders = String.join(
        ",", Collections.nCopies(clienteIds.size(), "?")
    );

    String sql = """
        SELECT id, cliente_id, total
        FROM pedidos
        WHERE cliente_id IN (%s)
        ORDER BY id
        """.formatted(placeholders);

    List<Pedido> pedidos = new ArrayList<>();

    try (Connection con = dataSource.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {

        int index = 1;

        for (Long id : clienteIds) {
            ps.setLong(index++, id);
        }

        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Pedido pedido = new Pedido();

                pedido.setId(rs.getLong("id"));
                pedido.setClienteId(
                    rs.getLong("cliente_id")
                );
                pedido.setTotal(rs.getBigDecimal("total"));

                pedidos.add(pedido);
            }
        }
    }

    return pedidos;
}
```

### 5.2. Método de consulta em lote no ItemPedidoDAO

```Java
public List<ItemPedido> buscarPorPedidos(
        Collection<Long> pedidoIds) throws SQLException {

    if (pedidoIds.isEmpty()) {
        return Collections.emptyList();
    }

    String placeholders = String.join(
        ",", Collections.nCopies(pedidoIds.size(), "?")
    );

    String sql = """
        SELECT id, pedido_id, produto, quantidade
        FROM itens_pedido
        WHERE pedido_id IN (%s)
        ORDER BY id
        """.formatted(placeholders);

    List<ItemPedido> itens = new ArrayList<>();

    try (Connection con = dataSource.getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {

        int index = 1;

        for (Long id : pedidoIds) {
            ps.setLong(index++, id);
        }

        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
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
```

Os placeholders são gerados conforme a quantidade de IDs, mas os valores continuam sendo vinculados por parâmetros JDBC. Isso evita concatenar valores externos diretamente no SQL.

### 5.3. Serviço para montar o agregado

```Java
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

public class ClienteService {

    private final ClienteDAO clienteDAO;
    private final PedidoDAO pedidoDAO;
    private final ItemPedidoDAO itemPedidoDAO;

    public ClienteService(
            ClienteDAO clienteDAO,
            PedidoDAO pedidoDAO,
            ItemPedidoDAO itemPedidoDAO) {

        this.clienteDAO = clienteDAO;
        this.pedidoDAO = pedidoDAO;
        this.itemPedidoDAO = itemPedidoDAO;
    }

    public List<Cliente> buscarClientesComPedidosEItens()
            throws SQLException {

        // 1. Buscar clientes
        List<Cliente> clientes = clienteDAO.buscarTodos();

        if (clientes.isEmpty()) {
            return clientes;
        }

        Map<Long, Cliente> clientesPorId = clientes.stream()
            .collect(Collectors.toMap(
                Cliente::getId,
                c -> c,
                (a, b) -> a,
                LinkedHashMap::new
            ));

        // 2. Buscar todos os pedidos
        List<Long> clienteIds = clientes.stream()
            .map(Cliente::getId)
            .toList();

        List<Pedido> pedidos =
            pedidoDAO.buscarPorClientes(clienteIds);

        Map<Long, Pedido> pedidosPorId = new HashMap<>();

        for (Pedido pedido : pedidos) {
            pedidosPorId.put(pedido.getId(), pedido);

            Cliente cliente =
                clientesPorId.get(pedido.getClienteId());

            if (cliente != null) {
                cliente.getPedidos().add(pedido);
            }
        }

        if (pedidos.isEmpty()) {
            return clientes;
        }

        // 3. Buscar todos os itens
        List<Long> pedidoIds = pedidos.stream()
            .map(Pedido::getId)
            .toList();

        List<ItemPedido> itens =
            itemPedidoDAO.buscarPorPedidos(pedidoIds);

        // 4. Associar cada item ao seu pedido
        for (ItemPedido item : itens) {
            Pedido pedido =
                pedidosPorId.get(item.getPedidoId());

            if (pedido != null) {
                pedido.getItens().add(item);
            }
        }

        return clientes;
    }
}
```

O exemplo utiliza `Stream.toList()`, disponível a partir do Java 16. Em versões anteriores, pode-se utilizar `collect(Collectors.toList())`.

Para grandes conjuntos de dados, considere dividir os IDs em lotes menores para respeitar os limites de parâmetros do banco e do driver.

---

## 6\. Comparação das implementações

| Critério | JOIN único | Consultas individuais | Consultas em lote |
| --- | --- | --- | --- |
| Chamadas ao banco | 1 | Pode chegar a centenas | Aproximadamente 3, sem contar lotes |
| Complexidade SQL | Maior | Geralmente baixa | Moderada |
| Mapeamento Java | Mais complexo | Simples por entidade | Moderado |
| Reutilização dos DAOs | Depende do projeto | Alta | Alta |
| Risco de N+1 | Baixo nessa consulta | Alto | Baixo |
| Repetição de dados no resultado | Pode ser alta | Baixa | Baixa |
| Adequação a listas grandes | Depende do volume | Ruim se causar N+1 | Frequentemente boa |
| Uso de memória na aplicação | Pode ser alto ao materializar todas as linhas e montar os objetos | Pode ser menor por consulta, mas depende dos objetos mantidos em memória | Pode ser moderado ou alto, pois mantém os resultados dos lotes para agregação | | Tempo de resposta | Pode ser baixo por reduzir viagens ao banco, mas depende do JOIN e do volume de dados | Pode ser alto devido à latência acumulada das múltiplas consultas | Geralmente favorável em listas grandes, por reduzir chamadas ao banco |

Nenhuma estratégia é sempre mais rápida. Índices, filtros, cardinalidade dos relacionamentos, volume de dados e plano de execução SQL influenciam o desempenho.

---

## 7\. Organização recomendada para o projeto

Uma estrutura possível:

```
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

Responsabilidades sugeridas:

- `ClienteDAO`: operações de persistência e consultas simples de clientes.
- `PedidoDAO`: operações de persistência e consultas de pedidos.
- `ItemPedidoDAO`: operações de persistência e consultas de itens.
- `ClienteConsultaDAO`: consultas específicas com JOIN ou projeções.
- `ClienteService`: coordenação da operação e regras de negócio.
- `DataSourceConfig`: configuração do acesso ao banco.

O `ClienteConsultaDAO` é opcional. Pode ser útil quando a aplicação possui consultas agregadas que não pertencem naturalmente a um DAO de entidade.

Para relatórios e consultas específicas, considere retornar DTOs em vez de carregar todo o agregado de entidades.

---

## 8\. Recomendações finais

Para um projeto Java com JDBC e DAO:

1. Utilize consultas simples quando precisar de apenas uma entidade.
2. Utilize JOINs para consultas pontuais com relacionamentos bem definidos.
3. Utilize consultas em lote quando precisar carregar muitos registros relacionados.
4. Evite consultas individuais dentro de laços quando isso provocar N+1.
5. Considere DTOs para relatórios e projeções específicas.
6. Verifique índices e planos de execução antes de otimizar consultas.
7. Avalie transações e isolamento quando várias consultas precisarem observar um estado consistente dos dados.

**Conclusão:** JOINs, consultas separadas e consultas em lote são estratégias complementares. Uma boa arquitetura utiliza cada uma conforme a necessidade, mantendo os DAOs organizados e evitando chamadas desnecessárias ao banco.