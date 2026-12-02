# Sistema Locadora de Veículos

Implementação em Java 21 do [diagrama de casos de uso](../diagrama_caso_de_uso.drawio), sem UI.
A camada mais alta é a `LocadoraFacade`.

```
Facade  →  Service  →  Repository  →  DAO (SQL explícito)  →  H2
```

```
model/       Cliente, Veiculo, Locacao, StatusLocacao
dao/         DAO<T>, ClienteDao, VeiculoDao, LocacaoDao
conn/        ConnectionFactory
exception/   RegraNegocioException, DataAccessException
repository/  Repository<T>, ClienteRepository, VeiculoRepository, LocacaoRepository
service/     Service<T>, ClienteService, VeiculoService, LocacaoService
facade/      LocadoraFacade
dto/         ClienteDTO, VeiculoDTO, LocacaoDTO
```

## Por que cada camada existe

| Camada | Justificativa |
|---|---|
| **DAO** | `DAO<T>` define o CRUD; cada DAO (um por tabela) escreve seu SQL explícito em um text block `"""` dentro do próprio método. |
| **Repository** | A Locação envolve 3 tabelas: o `LocacaoDao` traz cliente e veículo só com o id e o `LocacaoRepository` os completa usando os outros DAOs. |
| **Service** | Regras de negócio: CPF, placa (antiga e Mercosul), disponibilidade e cálculo do valor. |
| **Facade** | Expõe só DTOs e combina serviços por caso de uso (ex.: *Alugar veículo* busca o cliente pelo CPF, o veículo pela placa e cria a locação). |

## Generics

- `DAO<T>`, `Repository<T>` e `Service<T>`: `inserir`, `buscarPorId`, `listarTodos`, `atualizar`, `remover`.
- Cada classe concreta implementa a interface da sua camada (por exemplo, `ClienteService implements Service<Cliente>`).
  Nos serviços, `inserir` e `atualizar` chamam um método privado `validar`, que concentra as regras da entidade.
- Os métodos adicionais têm outros nomes: `buscarPorCpf`, `buscarPorPlaca`, `estaDisponivel`,
  `alugarVeiculo`, `devolverVeiculo`, `calcularValorTotal`, ...

## Casos de uso

| Caso de uso | `LocadoraFacade` | «include» |
|---|---|---|
| Cadastrar / Atualizar cliente | `cadastrarCliente`, `atualizarCliente` | `ClienteService.validar` (CPF) |
| Cadastrar / Atualizar veículo | `cadastrarVeiculo`, `atualizarVeiculo` | `VeiculoService.validar` (placa) |
| Alugar veículo / Atualizar locação | `alugarVeiculo`, `atualizarLocacao` | `LocacaoService.validar` (dados + disponibilidade) e `calcularValorTotal` |
| Devolver veículo | `devolverVeiculo` | `calcularValorTotal` (pela data efetiva) |
| Remover / Consultar | `remover*`, `consultar*` | — |

O valor é `diárias × valor da diária` (mínimo 1 diária). Cliente ou veículo com locações não pode ser removido;
locação finalizada não pode ser alterada.

## Executar (requer JDK 21+)

```bash
mvn test
mvn exec:java
```
