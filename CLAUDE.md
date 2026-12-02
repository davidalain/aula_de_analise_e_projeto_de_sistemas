# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Visão geral

Material da disciplina **Análise e Projeto de Sistemas** (Prof. David Alain do Nascimento, ADS – IFPE Campus Paulista).
O repositório reúne a modelagem de uma **locadora de veículos** e a implementação em Java que a realiza.
Tudo — código, identificadores, documentos e slides — é escrito em **português do Brasil**; mantenha esse padrão.

| Item | Papel |
|---|---|
| `locadora-veiculos/` | Projeto Maven (Java 21, H2, JUnit 5). Sem interface: a camada mais alta é a `LocadoraFacade`. |
| `documento-de-requisitos.md` | Fonte dos identificadores **RF01–RF25, RN01–RN16, RNF01–RNF10**, citados no código, nos testes e nos slides. |
| `diagrama_caso_de_uso.drawio`, `diagrama-classes.drawio` | Diagramas UML; devem refletir o código atual. |
| `aula-requisitos-para-codigo_parte1.md` / `_parte2.md` | Slides **Marp** (parte 1: requisitos → código; parte 2: padrões de projeto). PDFs exportados ao lado. |
| `img/` | Diagramas dos slides. Os da seção de classes da parte 1 vêm do draw.io (`img/drawio/*.drawio` → `img/<nome>.svg`); os da parte 2 e da notação de casos de uso, de `img/gerar_diagramas.py`; os mais antigos da parte 1 são PNG exportados do SVG de mesmo nome. |
| `.claude/agents/uml-drawio.md` | Agente que desenha UML em draw.io no padrão visual dos slides (notação, estilo, processo e checklist). |
| `consultas-e-montagem-de-objetos.md` | Material de apoio sobre DAO: JOIN × consultas separadas × consultas em lote (N+1). Exemplo próprio (Cliente/Pedido/ItemPedido), não a locadora; figuras `img/dao-*.svg` vêm de `img/drawio/dao-*.drawio`. O código dos blocos foi compilado e executado contra H2. |
| `aula-consultas-e-montagem-de-objetos.md` | Slides **Marp** sobre o material acima (mesmo estilo da parte 1), com PDF ao lado. |
| `modelo-documento-de-requisitos.docx` | Modelo Word de documento de requisitos para os alunos. |

## Comandos

Execute a partir de `locadora-veiculos/`:

```bash
mvn test                                         # todos os testes
mvn test -Dtest=LocadoraFacadeTest               # uma classe
mvn test -Dtest=LocadoraFacadeTest#fluxoDeLocacao  # um método
mvn exec:java                                    # demonstração: br.com.locadora.Aplicacao
```

Neste computador o `java` do sistema é **só JRE** (sem `javac`) e `mvn` não está no `PATH`. Use:

```bash
JAVA_HOME=~/.jdks/corretto-24.0.2 ~/.m2/wrapper/dists/apache-maven-3.9.9-bin/*/apache-maven-3.9.9/bin/mvn -q test
```

Também não há `node`, `npm`, `pip` nem `venv`. Para gerar os slides, use o `marp-cli` que vem na extensão do VS Code,
rodando o Electron do VS Code como Node. O `--html` é obrigatório porque os slides usam `<div class="dica">`,
`<div class="alerta">` e `<div class="cols">`:

```bash
ELECTRON_RUN_AS_NODE=1 /usr/share/code/code \
  ~/.vscode/extensions/marp-team.marp-vscode-*/node_modules/@marp-team/marp-cli/marp-cli.js \
  --html aula-requisitos-para-codigo_parte1.md -o saida.html   # ou --pdf
```

Para PDF, acrescente `--pdf --allow-local-files` (sem `--allow-local-files` as imagens de `img/` não entram) e
`CHROME_PATH=/usr/bin/google-chrome`.

Diagramas UML da seção de classes (anatomia, classificadores, relacionamentos, multiplicidade, `card-*`, herança,
pacotes): edite `img/drawio/<nome>.drawio` (no draw.io/VS Code ou à mão; XML não comprimido) e exporte com
`python3 img/exportar_drawio.py --png <nome>`, que grava `img/<nome>.svg` e uma prévia em `img/drawio/previa/`
(ignorada pelo git). O exportador usa o viewer da extensão `hediet.vscode-drawio` no Chrome headless. Para desenhar
diagramas novos, siga `.claude/agents/uml-drawio.md`.
Os da parte 2 e da notação de casos de uso: edite e rode `python3 img/gerar_diagramas.py`.
Os demais SVGs (`caminho-requisitos-codigo`, `casos-de-uso-alugar`, `extend-multa`, `classe-veiculo`, `associacao-locacao`)
são editados à mão. Para exportar um SVG em PNG (resolução dobrada, `W`/`H` = `width`/`height` do SVG):

```bash
google-chrome --headless=new --hide-scrollbars --force-device-scale-factor=2 \
  --window-size=W,H --screenshot="$PWD/img/nome.png" "file://$PWD/img/nome.svg"
```

## Arquitetura do código

Pacote raiz `br.com.locadora`; camadas `facade → service → repository → dao`, mais `conn`, `exception`, `dto` e `model`.

- **A `LocadoraFacade` é também a raiz de composição.** O construtor `LocadoraFacade(String urlJdbc)` cria a
  `ConnectionFactory`, os três DAOs, chama `criarTabela()` em cada um (DDL `CREATE TABLE IF NOT EXISTS` dentro dos DAOs),
  cria os repositórios e os serviços. O construtor sem argumentos usa `jdbc:h2:mem:locadora;DB_CLOSE_DELAY=-1`.
  O banco H2 nasce na primeira conexão; não existe arquivo de schema nem migração.
- **Os testes** (`LocadoraFacadeTest`) criam uma Facade por teste com `jdbc:h2:mem:<UUID>`, ou seja, um banco isolado;
  são testes de integração que atravessam todas as camadas. `ValidacaoTest` testa `isCpfValido`/`isPlacaValida`,
  que são *package-private* justamente para isso.
- **Sem transações:** cada método de DAO abre e fecha a própria conexão (`ConnectionFactory.getConnection()` →
  `DriverManager`), com auto-commit. Verificações como disponibilidade do veículo e a inserção seguinte não são atômicas.
- **Agregado Locação:** `LocacaoDao` lê só a tabela `locacao` e devolve `Cliente`/`Veiculo` com apenas o `id`
  preenchido; `LocacaoRepository.completar()` carrega cada um pelos outros DAOs (1 + 2N consultas em listagens).
  É a justificativa da camada Repository; `ClienteRepository` e `VeiculoRepository` apenas repassam ao DAO.
- **Disponibilidade é derivada:** `Veiculo` não tem flag; um veículo está indisponível se existe locação `ATIVA`
  (`LocacaoDao.contarAtivasDoVeiculo`, usado por `LocacaoService.validar` e `VeiculoService.estaDisponivel`).
- **Serviços** implementam `Service<T>` diretamente e chamam um `private void validar(...)` em `inserir`/`atualizar`.
  `LocacaoService` monta status e `valorTotal` (`calcularValorTotal`: diárias × diária, mínimo 1) ao alugar,
  atualizar e devolver. Violações de regra lançam `RegraNegocioException`; `SQLException` vira `DataAccessException`.
- **Facade** recebe e devolve só DTOs (records em `dto/`) e converte nos métodos privados `paraDto`.
- As interfaces `DAO<T>`, `Repository<T>` e `Service<T>` só são implementadas; nenhuma classe depende delas como tipo.

## Convenções definidas para este projeto

- **SQL explícito dentro de cada método do DAO**, em text block `"""` (RNF02), sempre com `PreparedStatement` e `?`.
- **CRUD genérico com `<T>`** (`inserir`, `buscarPorId`, `listarTodos`, `atualizar`, `remover`); operações
  adicionais recebem **nomes próprios** (`buscarPorCpf`, `buscarPorPlaca`, `alugarVeiculo`...).
- Arquitetura **enxuta**: não reintroduzir classes base abstratas (o `AbstractService` foi removido a pedido),
  interfaces por implementação, gerenciadores de transação ou fábricas sem que isso seja pedido.
- Comentários acima de expressões regulares explicando o padrão.

## Manter documentos em sincronia

Uma mudança de comportamento no código normalmente exige atualizar, além dos testes: o `documento-de-requisitos.md`
(e seu histórico de revisões), os diagramas `.drawio`, os slides que citam o trecho alterado, os diagramas em `img/`
e os READMEs. Nos diagramas UML, use `«enumeration»` (UML 2), não `«enum»`. Os slides seguem o estilo de
`~/Documentos/aula_de_introducao_a_programacao/slides/parte0_introducao.md` (capa `capa`, seções `secao`,
títulos `##` com emoji, comentário `<!-- assunto: ... -->`, caixas `dica`/`alerta`); depois de editar,
gere o HTML e confira se nenhum slide transborda.
