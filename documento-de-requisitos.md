# Documento de Requisitos — Sistema Locadora de Veículos

| Campo | Valor |
|---|---|
| Versão | 1.4 |
| Data | 02/12/2026 |
| Referências | [Diagrama de casos de uso](diagrama_caso_de_uso.drawio), [Diagrama de classes](diagrama-classes.drawio), [projeto `locadora-veiculos`](locadora-veiculos/README.md) |

## Histórico de revisões

| Versão | Data | Descrição |
|---|---|---|
| 1.0 | 27/10/2026 | Versão inicial, derivada do diagrama de casos de uso. |
| 1.1 | 27/10/2026 | «include» Calcular valor total passa a partir de Alugar, Atualizar locação e Devolver (não mais de Consultar locações), conforme o diagrama corrigido. Referência ao diagrama de classes. |
| 1.2 | 27/10/2026 | RNF03: o CRUD genérico passa a ser definido só por interfaces; cada serviço implementa `Service<T>` diretamente. |
| 1.3 | 01/12/2026 | RF13 removido (listar só os veículos disponíveis): a disponibilidade é informada na consulta de veículos (RF11). RF11 com a ordenação por marca e modelo; UC03 com a exceção de locação inexistente; matriz de rastreabilidade e referência ao projeto `locadora-veiculos` atualizadas. |
| 1.4 | 02/12/2026 | «include» Verificar disponibilidade do veículo passa a partir também de Consultar veículos, que informa a disponibilidade de cada veículo (RF11, RF24, RN16). |

---

## 1. Introdução

### 1.1. Propósito

Este documento descreve os requisitos do **Sistema Locadora de Veículos**: o que o sistema deve fazer
(requisitos funcionais), as regras de negócio que deve respeitar e as restrições de qualidade e de
arquitetura (requisitos não funcionais). Serve de referência para o desenvolvimento, os testes e a
validação com o cliente.

### 1.2. Escopo

O sistema apoia o atendimento de uma locadora de veículos, permitindo:

- manter o cadastro de **clientes** e de **veículos**;
- registrar o **aluguel** de veículos, sua **devolução** e o **cálculo do valor** a pagar;
- consultar clientes, veículos (com a indicação de disponibilidade) e locações.

Nesta versão o sistema **não possui interface com o usuário**: as funcionalidades são expostas por uma
camada de serviço de alto nível (Facade), que poderá ser usada futuramente por uma interface web,
desktop ou API.

### 1.3. Definições, siglas e abreviações

| Termo | Definição |
|---|---|
| Atendente | Funcionário da locadora que opera o sistema. |
| Locação | Registro do aluguel de um veículo por um cliente, num período. |
| Locação ATIVA | Locação em andamento: o veículo ainda não foi devolvido. |
| Locação FINALIZADA | Locação cujo veículo já foi devolvido. |
| Diária | Período de um dia de aluguel; unidade de cobrança. |
| CPF | Cadastro de Pessoas Físicas: 11 dígitos, sendo os 2 últimos verificadores. |
| Placa Mercosul | Formato de placa `AAA9A99` (ex.: `BRA2E19`). |
| Placa antiga | Formato de placa `AAA9999` (ex.: `ABC1234`). |
| RF / RN / RNF | Requisito Funcional / Regra de Negócio / Requisito Não Funcional. |
| DAO | *Data Access Object*: camada que contém o SQL de acesso ao banco. |
| DTO | *Data Transfer Object*: objeto usado para trocar dados com a Facade. |

---

## 2. Descrição geral

### 2.1. Perspectiva do produto

Sistema independente, organizado em camadas:

```
[Futura UI]  →  Facade  →  Service  →  Repository  →  DAO  →  Banco de dados relacional
```

### 2.2. Atores

| Ator | Descrição |
|---|---|
| **Atendente** | Único ator. Cadastra e mantém clientes e veículos, registra aluguéis e devoluções e faz consultas. |

### 2.3. Restrições gerais

- Linguagem Java 21 ou superior.
- Persistência em banco relacional via JDBC, com SQL explícito.
- Sem interface gráfica nesta versão.

### 2.4. Premissas

- Cada locação envolve exatamente **um cliente** e **um veículo**.
- Não há controle de usuários/login nesta versão: considera-se que o Atendente já está autenticado.
- Pagamento, multas por atraso, seguros e reservas antecipadas estão fora do escopo (ver seção 8).

---

## 3. Requisitos funcionais

Prioridade: **Essencial** (sem ele o sistema não cumpre seu propósito), **Importante** ou **Desejável**.

### 3.1. Gestão de Clientes

| ID | Requisito | Caso de uso | Prioridade |
|---|---|---|---|
| RF01 | O sistema deve permitir **cadastrar** um cliente informando nome, CPF, telefone e e-mail. | Cadastrar cliente | Essencial |
| RF02 | O sistema deve permitir **atualizar** os dados de um cliente cadastrado. | Atualizar cliente | Essencial |
| RF03 | O sistema deve permitir **remover** um cliente. | Remover cliente | Importante |
| RF04 | O sistema deve permitir **consultar** todos os clientes, ordenados por nome. | Consultar clientes | Essencial |
| RF05 | O sistema deve permitir consultar um cliente pelo **CPF**. | Consultar clientes | Essencial |
| RF06 | O sistema deve permitir pesquisar clientes por **trecho do nome**, sem diferenciar maiúsculas de minúsculas. | Consultar clientes | Desejável |
| RF07 | Ao cadastrar ou atualizar um cliente, o sistema deve **validar os dados do cliente**, inclusive o CPF (RN01–RN03). | «include» Validar dados do cliente (CPF) | Essencial |

### 3.2. Gestão de Veículos

| ID | Requisito | Caso de uso | Prioridade |
|---|---|---|---|
| RF08 | O sistema deve permitir **cadastrar** um veículo informando placa, marca, modelo, ano e valor da diária. | Cadastrar veículo | Essencial |
| RF09 | O sistema deve permitir **atualizar** os dados de um veículo cadastrado. | Atualizar veículo | Essencial |
| RF10 | O sistema deve permitir **remover** um veículo. | Remover veículo | Importante |
| RF11 | O sistema deve permitir **consultar** todos os veículos, ordenados por marca e modelo, informando se cada um está disponível (RF24, RN16). | Consultar veículos | Essencial |
| RF12 | O sistema deve permitir consultar um veículo pela **placa**. | Consultar veículos | Essencial |
| RF13 | *Removido na versão 1.3.* A disponibilidade de cada veículo é informada na consulta de veículos (RF11). | — | — |
| RF14 | Ao cadastrar ou atualizar um veículo, o sistema deve **validar os dados do veículo**, inclusive a placa (RN04–RN06). | «include» Validar dados do veículo (placa) | Essencial |

### 3.3. Gestão de Locações

| ID | Requisito | Caso de uso | Prioridade |
|---|---|---|---|
| RF15 | O sistema deve permitir **alugar** um veículo, identificando o cliente pelo CPF e o veículo pela placa e informando a data de início e a data prevista de devolução. | Alugar veículo | Essencial |
| RF16 | O sistema deve permitir **atualizar** uma locação ativa (cliente, veículo e datas). | Atualizar locação | Importante |
| RF17 | O sistema deve permitir registrar a **devolução** de um veículo, informando a data efetiva da devolução. | Devolver veículo | Essencial |
| RF18 | O sistema deve permitir **remover** uma locação. | Remover locação | Desejável |
| RF19 | O sistema deve permitir **consultar** todas as locações, a mais recente primeiro. | Consultar locações | Essencial |
| RF20 | O sistema deve permitir consultar uma locação pelo seu identificador. | Consultar locações | Importante |
| RF21 | O sistema deve permitir consultar as locações de um cliente, informado pelo CPF. | Consultar locações | Importante |
| RF22 | O sistema deve permitir consultar apenas as locações **ativas**. | Consultar locações | Importante |
| RF23 | Ao alugar ou atualizar uma locação, o sistema deve **validar os dados da locação** (RN07–RN09). | «include» Validar dados da locação | Essencial |
| RF24 | Ao alugar ou atualizar uma locação e ao consultar veículos, o sistema deve **verificar a disponibilidade do veículo** (RN10, RN16). | «include» Verificar disponibilidade do veículo | Essencial |
| RF25 | O sistema deve **calcular o valor total** da locação (RN11) ao alugar, ao atualizar e ao devolver. As consultas exibem o valor gravado na última dessas operações. | «include» Calcular valor total da locação | Essencial |

---

## 4. Regras de negócio

| ID | Regra | Requisitos |
|---|---|---|
| RN01 | O **nome** do cliente é obrigatório. | RF01, RF02 |
| RN02 | O **CPF** deve ter 11 dígitos, não pode ter todos os dígitos iguais e os 2 dígitos verificadores devem ser válidos (módulo 11). O CPF pode ser informado com ou sem pontuação e é armazenado apenas com os dígitos. | RF01, RF02, RF07 |
| RN03 | Não pode haver dois clientes com o **mesmo CPF**. | RF01, RF02 |
| RN04 | A **placa** deve seguir o formato antigo (`AAA9999`) ou o Mercosul (`AAA9A99`). Pode ser informada em minúsculas e com hífen e é armazenada em maiúsculas, sem hífen. | RF08, RF09, RF14 |
| RN05 | Não pode haver dois veículos com a **mesma placa**. | RF08, RF09 |
| RN06 | **Marca** e **modelo** são obrigatórios, e o **valor da diária** deve ser maior que zero. | RF08, RF09 |
| RN07 | Cliente e veículo da locação devem estar **cadastrados**. | RF15, RF16 |
| RN08 | A **data de início** e a **data prevista de devolução** são obrigatórias. | RF15, RF16 |
| RN09 | A data prevista de devolução **não pode ser anterior** à data de início. | RF15, RF16 |
| RN10 | Um veículo com locação **ATIVA** não pode ser alugado novamente. Ao atualizar uma locação, ela própria não conta nessa verificação. | RF15, RF16, RF24 |
| RN11 | **Valor total** = número de diárias × valor da diária do veículo. O número de diárias é a quantidade de dias entre a data de início e a data de devolução efetiva (ou a prevista, se o veículo ainda não foi devolvido), com **no mínimo 1 diária**. | RF25 |
| RN12 | Toda locação é criada com status **ATIVA**. | RF15 |
| RN13 | A **devolução** só é permitida para locação ATIVA, e a data de devolução não pode ser anterior à data de início. A devolução muda o status para **FINALIZADA**, libera o veículo e recalcula o valor total pela data efetiva. | RF17 |
| RN14 | Uma locação **FINALIZADA não pode ser alterada**. | RF16 |
| RN15 | Um cliente ou veículo que **possua locações** (ativas ou finalizadas) não pode ser removido, para preservar o histórico. | RF03, RF10 |
| RN16 | Um veículo está **disponível** quando não possui locação ATIVA. | RF11, RF24 |

---

## 5. Requisitos não funcionais

| ID | Categoria | Requisito |
|---|---|---|
| RNF01 | Arquitetura | O sistema deve ser organizado nas camadas **DAO**, **Repository**, **Service** e **Facade**, sendo a Facade a camada mais alta. |
| RNF02 | Arquitetura | Todo o SQL deve ser **explícito** e ficar dentro dos métodos dos DAOs, em blocos de texto (`"""`). |
| RNF03 | Arquitetura | O CRUD deve ser definido de forma genérica pelas interfaces `DAO<T>`, `Repository<T>` e `Service<T>`, implementadas por cada classe concreta. As operações adicionais devem ter nomes próprios. |
| RNF04 | Arquitetura | As regras de negócio devem ficar na camada **Service**. A Facade apenas orquestra os serviços e converte entre entidades e DTOs. |
| RNF05 | Interoperabilidade | A Facade deve receber e devolver apenas **DTOs**, sem expor entidades do domínio. |
| RNF06 | Plataforma | Java 21 ou superior, com build e dependências gerenciados pelo Maven. |
| RNF07 | Persistência | Banco relacional acessado via JDBC (H2 nesta versão), com integridade referencial entre locação, cliente e veículo. |
| RNF08 | Segurança | As consultas SQL devem usar parâmetros (`PreparedStatement`), nunca concatenar valores informados pelo usuário, para evitar SQL Injection. |
| RNF09 | Usabilidade | Violações de regras de negócio devem gerar mensagens claras em português (ex.: "CPF inválido", "Veículo ABC1234 já possui locação ativa"). |
| RNF10 | Manutenibilidade | Deve haver testes automatizados (JUnit) cobrindo as validações e o fluxo completo de cada grupo de casos de uso. |

---

## 6. Especificação dos casos de uso principais

### UC01 — Alugar veículo

| Item | Descrição |
|---|---|
| Ator | Atendente |
| Pré-condições | Cliente e veículo cadastrados. |
| Pós-condições | Locação registrada com status ATIVA e valor total calculado; veículo indisponível. |
| Inclui | Validar dados da locação; Verificar disponibilidade do veículo; Calcular valor total. |

**Fluxo principal**

1. O Atendente informa o CPF do cliente, a placa do veículo, a data de início e a data prevista de devolução.
2. O sistema localiza o cliente pelo CPF e o veículo pela placa.
3. O sistema valida os dados da locação (RN07–RN09).
4. O sistema verifica se o veículo está disponível (RN10).
5. O sistema calcula o valor total pela data prevista (RN11).
6. O sistema registra a locação com status ATIVA (RN12) e apresenta seus dados.

**Fluxos alternativos / exceções**

- **2a.** CPF ou placa não cadastrados: o sistema informa que o cliente ou o veículo não foi encontrado.
- **3a.** Datas ausentes, ou devolução prevista anterior ao início: o sistema rejeita a operação.
- **4a.** Veículo com locação ativa: o sistema informa que o veículo já possui locação ativa.

### UC02 — Devolver veículo

| Item | Descrição |
|---|---|
| Ator | Atendente |
| Pré-condições | Locação existente com status ATIVA. |
| Pós-condições | Locação FINALIZADA com o valor recalculado; veículo disponível. |
| Inclui | Calcular valor total. |

**Fluxo principal**

1. O Atendente informa a locação e a data efetiva da devolução.
2. O sistema verifica se a locação está ATIVA e se a data é válida (RN13).
3. O sistema recalcula o valor total pela data efetiva (RN11).
4. O sistema finaliza a locação, libera o veículo e apresenta o valor a pagar.

**Fluxos alternativos / exceções**

- **2a.** Locação inexistente ou já finalizada: o sistema rejeita a operação.
- **2b.** Data de devolução ausente ou anterior ao início: o sistema rejeita a operação.

### UC03 — Atualizar locação

| Item | Descrição |
|---|---|
| Ator | Atendente |
| Pré-condições | Locação existente com status ATIVA. |
| Pós-condições | Locação atualizada e valor total recalculado. Se o veículo foi trocado, o anterior fica disponível. |
| Inclui | Validar dados da locação; Verificar disponibilidade do veículo; Calcular valor total. |

**Fluxo principal**

1. O Atendente informa a locação e os novos dados (CPF, placa, datas).
2. O sistema verifica se a locação está ATIVA (RN14).
3. O sistema valida os dados e a disponibilidade do novo veículo, sem considerar a própria locação (RN07–RN10).
4. O sistema recalcula o valor e grava as alterações.

**Fluxos alternativos / exceções**

- **2a.** Locação inexistente: o sistema informa que ela não foi encontrada.
- **2b.** Locação finalizada: o sistema informa que ela não pode ser alterada.
- **3a.** Mesmas exceções de UC01 (passos 2a a 4a).

### UC04 — Cadastrar cliente

1. O Atendente informa nome, CPF, telefone e e-mail.
2. O sistema valida os dados do cliente (RN01, RN02) e a unicidade do CPF (RN03).
3. O sistema grava o cliente e apresenta o identificador gerado.

- **2a.** Dados inválidos ou CPF já cadastrado: o sistema rejeita e informa o motivo.

### UC05 — Cadastrar veículo

1. O Atendente informa placa, marca, modelo, ano e valor da diária.
2. O sistema valida os dados do veículo (RN04, RN06) e a unicidade da placa (RN05).
3. O sistema grava o veículo, que fica disponível para locação.

- **2a.** Dados inválidos ou placa já cadastrada: o sistema rejeita e informa o motivo.

### UC06 — Remover cliente / veículo

1. O Atendente informa o cliente ou o veículo a remover.
2. O sistema verifica se há locações vinculadas (RN15).
3. O sistema remove o registro.

- **2a.** Há locações vinculadas: o sistema impede a remoção.
- **3a.** Registro inexistente: o sistema informa que não foi encontrado.

---

## 7. Modelo de dados

### 7.1. Entidades

**Cliente**

| Atributo | Tipo | Obrigatório | Observação |
|---|---|---|---|
| id | inteiro longo | sim | Gerado pelo banco. |
| nome | texto (120) | sim | |
| cpf | texto (11) | sim | Único; só dígitos. |
| telefone | texto (20) | não | |
| email | texto (120) | não | |

**Veículo**

| Atributo | Tipo | Obrigatório | Observação |
|---|---|---|---|
| id | inteiro longo | sim | Gerado pelo banco. |
| placa | texto (7) | sim | Única; maiúsculas, sem hífen. |
| marca | texto (60) | sim | |
| modelo | texto (60) | sim | |
| ano | inteiro | sim | |
| valorDiaria | decimal (10,2) | sim | Maior que zero. |

**Locação**

| Atributo | Tipo | Obrigatório | Observação |
|---|---|---|---|
| id | inteiro longo | sim | Gerado pelo banco. |
| cliente | referência a Cliente | sim | |
| veiculo | referência a Veículo | sim | |
| dataInicio | data | sim | |
| dataPrevistaDevolucao | data | sim | ≥ dataInicio |
| dataDevolucao | data | não | Preenchida na devolução. |
| valorTotal | decimal (10,2) | sim | Calculado pelo sistema (RN11). |
| status | ATIVA / FINALIZADA | sim | |

### 7.2. Relacionamentos

- Um **Cliente** possui zero ou muitas **Locações**; cada Locação pertence a um Cliente.
- Um **Veículo** possui zero ou muitas **Locações**; cada Locação refere-se a um Veículo.
- Em um dado momento, um Veículo possui **no máximo uma** Locação ATIVA (RN10).

---

## 8. Fora do escopo desta versão

- Interface com o usuário (web, desktop ou mobile).
- Autenticação, perfis de acesso e auditoria.
- Pagamento, emissão de recibos e notas fiscais.
- Multas por atraso, cobrança por quilometragem, seguros e acessórios.
- Reservas antecipadas e controle de manutenção da frota.
- Controle de concorrência entre atendentes (transações envolvendo vários passos).

---

## 9. Matriz de rastreabilidade

| Caso de uso | Requisitos | Regras | Método da `LocadoraFacade` |
|---|---|---|---|
| Cadastrar cliente | RF01, RF07 | RN01–RN03 | `cadastrarCliente` |
| Atualizar cliente | RF02, RF07 | RN01–RN03 | `atualizarCliente` |
| Remover cliente | RF03 | RN15 | `removerCliente` |
| Consultar clientes | RF04–RF06 | — | `consultarClientes`, `consultarClientePorCpf`, `pesquisarClientesPorNome` |
| Cadastrar veículo | RF08, RF14 | RN04–RN06 | `cadastrarVeiculo` |
| Atualizar veículo | RF09, RF14 | RN04–RN06 | `atualizarVeiculo` |
| Remover veículo | RF10 | RN15 | `removerVeiculo` |
| Consultar veículos | RF11, RF12, RF24 | RN16 | `consultarVeiculos`, `consultarVeiculoPorPlaca` |
| Alugar veículo | RF15, RF23–RF25 | RN07–RN12 | `alugarVeiculo` |
| Atualizar locação | RF16, RF23–RF25 | RN07–RN11, RN14 | `atualizarLocacao` |
| Devolver veículo | RF17, RF25 | RN11, RN13 | `devolverVeiculo` |
| Remover locação | RF18 | — | `removerLocacao` |
| Consultar locações | RF19–RF22 | — | `consultarLocacoes`, `consultarLocacao`, `consultarLocacoesDoCliente`, `consultarLocacoesAtivas` |
