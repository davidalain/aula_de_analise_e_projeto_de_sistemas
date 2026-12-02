"""Gera os diagramas SVG da parte 2 (padrões) e da notação de casos de uso.

Os diagramas de classes da parte 1 agora são desenhados em draw.io: veja img/drawio/ e img/exportar_drawio.py.

Uso (na raiz do repositório):  python3 img/gerar_diagramas.py
Cada diagrama é um arquivo img/<nome>.svg. Para exportar um PNG, veja o CLAUDE.md.
"""
import html
import pathlib

DEST = pathlib.Path(__file__).resolve().parent

TXT = "#1f2937"
CINZA_TXT = "#4b5563"
NAVY = "#1e3a8a"
AZUL = "#1e40af"
AZUL_CLARO = "#e0e7ff"
AMBAR = "#f59e0b"
AMBAR_ESC = "#b45309"
AMBAR_CLARO = "#fef3c7"
CINZA = "#f3f4f6"
BORDA = "#d1d5db"
VERDE, VERDE_CLARO = "#00897b", "#e0f2f1"
VERMELHO, VERMELHO_CLARO = "#c62828", "#fdecea"
ROXO, ROXO_CLARO = "#7e22ce", "#f3e8ff"
SANS = "Noto Sans, DejaVu Sans, Arial, sans-serif"
MONO = "DejaVu Sans Mono, Liberation Mono, monospace"


def esc(t):
    return html.escape(t, quote=True)


def largura_texto(texto, tam, mono=False):
    return len(texto) * tam * (0.61 if mono else 0.56)


class Svg:
    def __init__(self, w, h):
        self.w, self.h, self.partes = w, h, []

    def add(self, s):
        self.partes.append(s)

    # ------------------------------------------------------------ primitivas
    def rect(self, x, y, w, h, fill="#fff", stroke=TXT, sw=1.5, rx=0, dash=None, sombra=False):
        if sombra:
            self.add(f'<rect x="{x + 3}" y="{y + 4}" width="{w}" height="{h}" rx="{rx}" fill="#000" opacity="0.07"/>')
        d = f' stroke-dasharray="{dash}"' if dash else ""
        self.add(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}" fill="{fill}" stroke="{stroke}" '
                 f'stroke-width="{sw}"{d}/>')

    def text(self, x, y, s, tam=16, peso="normal", anchor="middle", fill=TXT, mono=False, italico=False,
             sublinhado=False, fundo=None, rot=None):
        fam = MONO if mono else SANS
        if fundo:
            lg = largura_texto(s, tam, mono) + 10
            x0 = x - lg / 2 if anchor == "middle" else (x - lg + 5 if anchor == "end" else x - 5)
            self.add(f'<rect x="{x0:.1f}" y="{y - tam}" width="{lg:.1f}" height="{tam * 1.4:.1f}" rx="3" fill="{fundo}"/>')
        extra = (' font-style="italic"' if italico else "") + (' text-decoration="underline"' if sublinhado else "")
        if rot is not None:
            extra += f' transform="rotate({rot} {x} {y})"'
        self.add(f'<text x="{x}" y="{y}" font-family="{fam}" font-size="{tam}" font-weight="{peso}" '
                 f'text-anchor="{anchor}" fill="{fill}"{extra}>{esc(s)}</text>')

    def linhas(self, x, y, linhas, tam=16, dy=None, **kw):
        dy = dy or tam * 1.35
        for i, l in enumerate(linhas):
            self.text(x, y + i * dy, l, tam=tam, **kw)

    def line(self, x1, y1, x2, y2, stroke=TXT, sw=1.7, dash=None, fim=None, inicio=None):
        d = f' stroke-dasharray="{dash}"' if dash else ""
        m = (f' marker-end="url(#{fim})"' if fim else "") + (f' marker-start="url(#{inicio})"' if inicio else "")
        self.add(f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{stroke}" stroke-width="{sw}"{d}{m}/>')

    def path(self, d, stroke=TXT, sw=1.7, dash=None, fim=None, fill="none"):
        da = f' stroke-dasharray="{dash}"' if dash else ""
        m = f' marker-end="url(#{fim})"' if fim else ""
        self.add(f'<path d="{d}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}"{da}{m}/>')

    def losango(self, x, y, direcao, cheio):
        """Losango de agregação/composição com a ponta em (x, y), apontando para `direcao` ('e' ou 'd')."""
        s = -1 if direcao == "e" else 1
        pts = f"{x},{y} {x - s * 13},{y - 7} {x - s * 26},{y} {x - s * 13},{y + 7}"
        self.add(f'<polygon points="{pts}" fill="{TXT if cheio else "#fff"}" stroke="{TXT}" stroke-width="1.6"/>')

    def caixa(self, x, y, w, h, titulo, sub=None, fill=AZUL_CLARO, stroke=NAVY, tam=18, tam_sub=14, mono_sub=False):
        self.rect(x, y, w, h, fill=fill, stroke=stroke, sw=2, rx=10, sombra=True)
        if sub:
            self.text(x + w / 2, y + h / 2 - 3, titulo, tam=tam, peso="bold", fill=stroke if stroke != NAVY else NAVY)
            self.text(x + w / 2, y + h / 2 + tam_sub + 3, sub, tam=tam_sub, fill=CINZA_TXT, mono=mono_sub)
        else:
            self.text(x + w / 2, y + h / 2 + tam * 0.35, titulo, tam=tam, peso="bold", fill=NAVY)

    def cilindro(self, x, y, w, h, rotulo, tam=15, sub=None):
        ry = 9
        self.add(f'<path d="M{x},{y + ry} V{y + h - ry} A{w / 2},{ry} 0 0 0 {x + w},{y + h - ry} V{y + ry}" '
                 f'fill="{CINZA}" stroke="{CINZA_TXT}" stroke-width="1.6"/>')
        self.add(f'<ellipse cx="{x + w / 2}" cy="{y + ry}" rx="{w / 2}" ry="{ry}" fill="#fff" stroke="{CINZA_TXT}" stroke-width="1.6"/>')
        if sub:
            self.text(x + w / 2, y + h / 2 + ry - 2, rotulo, tam=tam, peso="bold")
            self.text(x + w / 2, y + h / 2 + ry + 15, sub, tam=12, mono=True, fill=CINZA_TXT)
        else:
            self.text(x + w / 2, y + h / 2 + ry, rotulo, tam=tam, mono=True)

    def banco(self, x, y, w, h):
        """Banco de dados: cilindro com o rótulo "BD" centralizado no corpo."""
        self.cilindro(x, y, w, h, "")
        self.text(x + w / 2, y + (h + 9) / 2 + 6, "BD", tam=18, peso="bold")

    def nota(self, x, y, w, h, linhas, tam=14, mono=False):
        d = 14
        self.path(f"M{x},{y} H{x + w - d} L{x + w},{y + d} V{y + h} H{x} Z", fill="#fffbeb", stroke=AMBAR_ESC, sw=1.4)
        self.path(f"M{x + w - d},{y} V{y + d} H{x + w}", stroke=AMBAR_ESC, sw=1.4)
        self.linhas(x + 12, y + 22, linhas, tam=tam, anchor="start", mono=mono, dy=tam * 1.4)

    def classe(self, x, y, w, nome, attrs=None, metodos=None, estereotipo=None, italico=False, generico=None,
               cor=NAVY, fill=AZUL_CLARO, tam=15, sublinhados=(), italicos=()):
        """Caixa UML. attrs/metodos=None omite o compartimento. Devolve a altura."""
        lh = tam * 1.45
        h_nome = 34 + (20 if estereotipo else 0)
        h = h_nome + sum(len(b) * lh + 12 for b in (attrs, metodos) if b is not None)
        self.rect(x, y, w, h, fill="#fff", stroke=cor, sw=1.8, sombra=True)
        self.rect(x, y, w, h_nome, fill=fill, stroke=cor, sw=1.8)
        yy = y + 22
        if estereotipo:
            self.text(x + w / 2, yy, estereotipo, tam=14)
            yy += 20
        self.text(x + w / 2, yy + 2, nome, tam=17, peso="bold", italico=italico)
        yy = y + h_nome
        for bloco in (attrs, metodos):
            if bloco is None:
                continue
            for i, l in enumerate(bloco):
                self.text(x + 10, yy + 6 + (i + 0.85) * lh, l, tam=tam, anchor="start", mono=True,
                          sublinhado=l in sublinhados, italico=l in italicos)
            alt = len(bloco) * lh + 12
            if bloco is attrs and metodos is not None:
                self.line(x, yy + alt, x + w, yy + alt, stroke=cor, sw=1.4)
            yy += alt
        if generico:
            self.rect(x + w - 34, y - 12, 44, 26, fill="#fff", stroke=cor, sw=1.2, dash="4 3")
            self.text(x + w - 12, y + 6, generico, tam=14, mono=True)
        return h

    def pacote(self, x, y, w, h, nome, conteudo, papel=None, cor=NAVY, fill=AZUL_CLARO):
        aba = len(nome) * 8.6 + 24
        self.rect(x, y, aba, 26, fill=fill, stroke=cor, sw=1.6)
        self.text(x + 12, y + 18, nome, tam=15, peso="bold", anchor="start", mono=True, fill=cor)
        self.rect(x, y + 26, w, h - 26, fill="#fff", stroke=cor, sw=1.8, sombra=True)
        self.linhas(x + 16, y + 56, conteudo, tam=15, anchor="start", mono=True)
        if papel:
            self.text(x + w - 14, y + 18, papel, tam=15, anchor="end", fill=AMBAR_ESC, italico=True)

    def ator(self, x, y, nome):
        self.add(f'<circle cx="{x}" cy="{y}" r="13" fill="#fff" stroke="{TXT}" stroke-width="2"/>')
        self.line(x, y + 13, x, y + 52, sw=2)
        self.line(x - 24, y + 28, x + 24, y + 28, sw=2)
        self.line(x, y + 52, x - 19, y + 82, sw=2)
        self.line(x, y + 52, x + 19, y + 82, sw=2)
        self.text(x, y + 104, nome, tam=16, peso="bold")

    def ator_mini(self, x, y, nome, tam=13):
        """Ator pequeno com a cabeça em (x, y); altura total ~ 62 px."""
        self.add(f'<circle cx="{x}" cy="{y}" r="8" fill="#fff" stroke="{TXT}" stroke-width="1.8"/>')
        self.line(x, y + 8, x, y + 32, sw=1.8)
        self.line(x - 15, y + 17, x + 15, y + 17, sw=1.8)
        self.line(x, y + 32, x - 12, y + 50, sw=1.8)
        self.line(x, y + 32, x + 12, y + 50, sw=1.8)
        self.text(x, y + 64, nome, tam=tam, peso="bold")

    def caso(self, cx, cy, rx, ry, rotulo, tam=14, fill=AZUL_CLARO, stroke=AZUL):
        self.add(f'<ellipse cx="{cx}" cy="{cy}" rx="{rx}" ry="{ry}" fill="{fill}" stroke="{stroke}" stroke-width="1.7"/>')
        linhas = rotulo.split("\n")
        y0 = cy - (len(linhas) - 1) * tam * 0.65 + tam * 0.35
        self.linhas(cx, y0, linhas, tam=tam, dy=tam * 1.3)

    def marcador(self, x, y, n):
        self.add(f'<circle cx="{x}" cy="{y}" r="13" fill="{AMBAR_ESC}"/>')
        self.text(x, y + 5, str(n), tam=14, peso="bold", fill="#fff")

    def salvar(self, nome):
        defs = f"""<defs>
  <marker id="aberta" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="12" markerHeight="12" orient="auto-start-reverse" markerUnits="userSpaceOnUse">
    <path d="M1,1 L11,6 L1,11" fill="none" stroke="{TXT}" stroke-width="1.7"/></marker>
  <marker id="aberta_amb" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="12" markerHeight="12" orient="auto-start-reverse" markerUnits="userSpaceOnUse">
    <path d="M1,1 L11,6 L1,11" fill="none" stroke="{AMBAR_ESC}" stroke-width="1.9"/></marker>
  <marker id="aberta_navy" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="12" markerHeight="12" orient="auto-start-reverse" markerUnits="userSpaceOnUse">
    <path d="M1,1 L11,6 L1,11" fill="none" stroke="{NAVY}" stroke-width="1.9"/></marker>
  <marker id="cheia" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="12" markerHeight="12" orient="auto-start-reverse" markerUnits="userSpaceOnUse">
    <path d="M1,1 L11,6 L1,11 Z" fill="{TXT}" stroke="{TXT}" stroke-width="1"/></marker>
  <marker id="grossa" viewBox="0 0 12 12" refX="10" refY="6" markerWidth="16" markerHeight="16" orient="auto-start-reverse" markerUnits="userSpaceOnUse">
    <path d="M1,1 L11,6 L1,11 Z" fill="{AMBAR}" stroke="{AMBAR}"/></marker>
  <marker id="triangulo" viewBox="0 0 18 18" refX="17" refY="9" markerWidth="18" markerHeight="18" orient="auto-start-reverse" markerUnits="userSpaceOnUse">
    <path d="M1,1 L17,9 L1,17 Z" fill="#fff" stroke="{TXT}" stroke-width="1.6"/></marker>
</defs>"""
        svg = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{self.w}" height="{self.h}" '
               f'viewBox="0 0 {self.w} {self.h}">\n{defs}\n<rect width="100%" height="100%" fill="#ffffff"/>\n'
               + "\n".join(self.partes) + "\n</svg>\n")
        (DEST / f"{nome}.svg").write_text(svg, encoding="utf-8")
        print(f"{nome} {self.w} {self.h}")


def seta_rotulo(s, x1, y1, x2, y2, rotulo, cor=TXT, dash=None, fim="aberta", dx=0, dy=-8, tam=14, mono=False):
    s.line(x1, y1, x2, y2, stroke=cor, dash=dash, fim=fim)
    if rotulo:
        s.text((x1 + x2) / 2 + dx, (y1 + y2) / 2 + dy, rotulo, tam=tam, fill=cor, fundo="#fff", mono=mono)


# =================================================================== arquitetura em camadas
def arquitetura_camadas():
    s = Svg(1160, 470)
    cx, w, h = 470, 330, 50
    pilha = [("Aplicacao", "consumidor dos casos de uso"), ("LocadoraFacade", "um método por caso de uso"),
             ("ClienteService · VeiculoService · LocacaoService", "regras de negócio"),
             ("ClienteRepository · VeiculoRepository · LocacaoRepository", "montagem dos objetos"),
             ("ClienteDao · VeiculoDao · LocacaoDao", "SQL explícito (JDBC)")]
    ys = [12 + i * 78 for i in range(len(pilha))]
    larg = [260, 300, 470, 520, 400]
    for (t, sub), y, lw in zip(pilha, ys, larg):
        s.caixa(cx - lw / 2, y, lw, h + 6, t, sub, tam=16, tam_sub=13)
    for i in range(1, len(ys)):
        s.line(cx, ys[i - 1] + h + 6, cx, ys[i] - 2, sw=2, fim="aberta")
    ydb = ys[-1] + 82
    s.banco(cx - 80, ydb, 160, 64)
    s.line(cx, ys[-1] + h + 6, cx, ydb - 2, sw=2, fim="aberta")
    s.text(cx + 10, ys[-1] + h + 30, "SQL", tam=13, anchor="start", fill=CINZA_TXT)
    # ConnectionFactory ao lado dos DAOs
    s.caixa(820, ys[-1] - 2, 230, 60, "ConnectionFactory", "abre conexões JDBC", fill=VERDE_CLARO, stroke=VERDE,
            tam=16, tam_sub=13)
    s.line(cx + 200, ys[-1] + 28, 818, ys[-1] + 28, dash="7 5", fim="aberta")
    s.text(745, ys[-1] + 20, "getConnection()", tam=13, fill=CINZA_TXT, mono=True, fundo="#fff")
    s.path(f"M935,{ys[-1] + 58} V{ydb + 32} H{cx + 82}", dash="7 5", fim="aberta")
    s.text(940, ydb + 52, "DriverManager", tam=13, fill=CINZA_TXT, mono=True, anchor="start")
    # DTO ao lado da Facade; model ao lado das camadas internas
    s.caixa(40, ys[1] - 2, 190, 60, "DTOs", "ClienteDTO, LocacaoDTO...", fill=AMBAR_CLARO, stroke=AMBAR_ESC,
            tam=16, tam_sub=12)
    s.line(232, ys[1] + 28, cx - 152, ys[1] + 28, stroke=AMBAR_ESC, dash="7 5", inicio="aberta_amb", fim="aberta_amb")
    s.rect(40, ys[2] - 4, 150, 3 * 78 - 10, fill=CINZA, stroke=CINZA_TXT, rx=10)
    s.linhas(115, ys[2] + 60, ["model", "Cliente", "Veiculo", "Locacao"], tam=14, fill=CINZA_TXT)
    s.text(115, ys[2] + 2 * 78 + 40, "entidades", tam=13, fill=CINZA_TXT, italico=True)
    # nota da raiz de composição
    s.nota(820, ys[0] + 6, 300, 112, ["LocadoraFacade também monta", "as camadas: no construtor,",
                                       "cria ConnectionFactory, DAOs,", "repositórios e serviços."], tam=14)
    s.line(820, ys[1] + 28, cx + 152, ys[1] + 28, stroke=AMBAR_ESC, dash="4 4")
    s.salvar("arquitetura-camadas")


# =================================================================== parte 2: fluxo do Facade (sequência)
def fluxo_facade():
    s = Svg(1160, 470)
    cols = [(":Aplicacao", 100), (":LocadoraFacade", 450), (":ClienteService", 660), (":VeiculoService", 860),
            (":LocacaoService", 1060)]
    X = dict(cols)
    fundo = 455
    for nome, x in cols:
        s.rect(x - 85, 14, 170, 40, fill=AZUL_CLARO, stroke=NAVY, sw=1.6)
        s.text(x, 40, nome, tam=15, peso="bold")
        s.line(x, 54, x, fundo, stroke="#9ca3af", sw=1.4, dash="6 5")
    s.rect(X[":LocadoraFacade"] - 7, 92, 14, 345, fill="#fff", stroke=NAVY, sw=1.4)
    for nome, y0, y1 in ((":ClienteService", 140, 172), (":VeiculoService", 212, 244), (":LocacaoService", 284, 316)):
        s.rect(X[nome] - 7, y0, 14, y1 - y0, fill="#fff", stroke=NAVY, sw=1.4)

    def msg(a, b, y, rotulo, ret=False):
        xa, xb = X[a], X[b]
        xa += 7 if xb > xa else -7
        xb += -7 if xb > xa else 7
        s.line(xa, y, xb, y, dash="7 5" if ret else None, fim="aberta" if ret else "cheia",
               stroke=CINZA_TXT if ret else TXT)
        s.text((xa + xb) / 2, y - 8, rotulo, tam=14, mono=not ret, italico=ret, fill=CINZA_TXT if ret else TXT)

    msg(":Aplicacao", ":LocadoraFacade", 96, "1: alugarVeiculo(cpf, placa, datas)")
    msg(":LocadoraFacade", ":ClienteService", 144, "2: buscarPorCpf(cpf)")
    msg(":ClienteService", ":LocadoraFacade", 170, "cliente", ret=True)
    msg(":LocadoraFacade", ":VeiculoService", 216, "3: buscarPorPlaca(placa)")
    msg(":VeiculoService", ":LocadoraFacade", 242, "veiculo", ret=True)
    msg(":LocadoraFacade", ":LocacaoService", 288, "4: alugarVeiculo(cliente, veiculo, datas)")
    msg(":LocacaoService", ":LocadoraFacade", 314, "locacao", ret=True)
    x = X[":LocadoraFacade"] + 7
    s.path(f"M{x},{354} H{x + 36} V{378} H{x + 2}", fim="cheia")
    s.text(x + 46, 362, "5: paraDto(locacao)", tam=14, anchor="start", mono=True)
    msg(":LocadoraFacade", ":Aplicacao", 428, "LocacaoDTO", ret=True)
    s.nota(710, 352, 420, 76, ["Os serviços não chamam uns aos outros:", "é a Facade que repassa cliente e veículo",
                               "ao LocacaoService."], tam=14)
    s.salvar("fluxo-facade-alugar")


# =================================================================== parte 2: um DAO por entidade
def dao_por_entidade():
    s = Svg(1160, 470)
    h = s.classe(400, 18, 360, "DAO<T>", None,
                 ["+ inserir(entidade: T): void", "+ buscarPorId(id: Long): Optional<T>", "+ listarTodos(): List<T>",
                  "+ atualizar(entidade: T): boolean", "+ remover(id: Long): boolean"],
                 estereotipo="«interface»", generico="T")
    filhos = [("ClienteDao", ["+ buscarPorCpf(cpf)", "+ buscarPorNome(trecho)"], "cliente", "Cliente"),
              ("VeiculoDao", ["+ buscarPorPlaca(placa)"], "veiculo", "Veiculo"),
              ("LocacaoDao", ["+ listarPorCliente(clienteId)", "+ contarAtivasDoVeiculo(...)"], "locacao", "Locacao")]
    y = 18 + h + 70
    xs = [40, 420, 800]
    for (nome, mets, tabela, t), x in zip(filhos, xs):
        hc = s.classe(x, y, 320, nome, None, mets)
        xt = 580 + (x - 420) * 0.35
        s.line(x + 160, y, xt, 18 + h, dash="8 6", fim="triangulo")
        s.text((x + 160 + xt) / 2, (y + 18 + h) / 2 + 5, f"«bind» T → {t}", tam=13, fill=NAVY, mono=True, fundo="#fff")
        s.cilindro(x + 100, y + hc + 36, 120, 56, tabela, tam=14)
        s.line(x + 160, y + hc, x + 160, y + hc + 34, dash="5 4", fim="aberta")
        s.text(x + 170, y + hc + 24, "SQL", tam=13, anchor="start", fill=CINZA_TXT)
    s.salvar("dao-por-entidade")


# =================================================================== parte 2: Repository coordena DAOs
def repository_daos():
    s = Svg(1160, 400)
    h = s.classe(370, 14, 420, "LocacaoRepository", ["- locacaoDao: LocacaoDao", "- clienteDao: ClienteDao",
                                                     "- veiculoDao: VeiculoDao"],
                 ["+ buscarPorId(id: Long): Optional<Locacao>", "- completar(locacao: Locacao): Locacao"])
    yb = 14 + h + 80
    daos = [("LocacaoDao", "locacao", "1. lê a locação", "(cliente e veículo só com id)"),
            ("ClienteDao", "cliente", "2. completa o cliente", "buscarPorId(clienteId)"),
            ("VeiculoDao", "veiculo", "3. completa o veículo", "buscarPorId(veiculoId)")]
    for i, (nome, tab, r1, r2) in enumerate(daos):
        x = 60 + i * 370
        s.classe(x, yb, 300, nome)
        s.line(580 + (i - 1) * 120, 14 + h, x + 150, yb, fim="aberta")
        lx = (580 + (i - 1) * 120 + x + 150) / 2
        s.text(lx + (-60 if i == 0 else (60 if i == 2 else 0)), yb - 46, r1, tam=14, peso="bold", fill=NAVY, fundo="#fff")
        s.text(lx + (-60 if i == 0 else (60 if i == 2 else 0)), yb - 26, r2, tam=13, fill=CINZA_TXT, fundo="#fff",
               mono=i > 0)
        s.cilindro(x + 95, yb + 70, 110, 52, tab, tam=14)
        s.line(x + 150, yb + 34, x + 150, yb + 68, dash="5 4", fim="aberta")
    s.salvar("repository-coordena-daos")


# =================================================================== parte 2: separação de responsabilidades
def separacao():
    s = Svg(1160, 450)
    itens = [("LocadoraFacade", "Facade", "Qual operação o atendente solicitou?"),
             ("LocacaoService", "Service", "A locação é válida? Qual é o valor?"),
             ("LocacaoRepository", "Repository", "Como obter e montar a locação completa?"),
             ("LocacaoDao", "DAO", "Qual SQL executa a operação?")]
    for i, (cls, camada, pergunta) in enumerate(itens):
        y = 14 + i * 108
        s.caixa(120, y, 340, 70, cls, camada, tam=19, tam_sub=14)
        if i:
            s.line(290, y - 36, 290, y - 2, sw=2, fim="aberta")
        bx, bw = 560, 560
        s.path(f"M{bx},{y + 14} Q{bx},{y} {bx + 14},{y} H{bx + bw - 14} Q{bx + bw},{y} {bx + bw},{y + 14} "
               f"V{y + 56} Q{bx + bw},{y + 70} {bx + bw - 14},{y + 70} H{bx + 14} Q{bx},{y + 70} {bx},{y + 56} "
               f"V{y + 46} L{bx - 26},{y + 35} L{bx},{y + 24} Z", fill=AMBAR_CLARO, stroke=AMBAR_ESC, sw=1.6)
        s.text(bx + bw / 2, y + 42, f"“{pergunta}”", tam=19, italico=True)
    s.salvar("separacao-responsabilidades")


# =================================================================== parte 2: DTO na entrada e na saída
def dto_fluxo():
    s = Svg(1160, 360)
    w, h = 160, 64
    xs = [30, 275, 520, 765, 1015]
    ent = ["Aplicacao", "LocadoraFacade", "ClienteService", "Repository / DAO", "Banco"]
    sub_e = ["consumidor", "converte DTO → entidade", "valida as regras", "grava (SQL)", ""]
    sai = ["Aplicacao", "LocadoraFacade", "LocacaoService", "Repository / DAO", "Banco"]
    sub_s = ["consumidor", "paraDto(locacao)", "regras do caso de uso", "lê e monta", ""]
    for linha, (nomes, subs, y, rotulos, titulo) in enumerate((
            (ent, sub_e, 58, ["ClienteDTO", "Cliente", "Cliente", "INSERT"], "Entrada"),
            (sai, sub_s, 236, ["LocacaoDTO", "Locacao", "Locacao", "SELECT"], "Saída"))):
        s.text(40, y - 18, titulo, tam=18, peso="bold", anchor="start", fill=NAVY)
        for i, (n, sb) in enumerate(zip(nomes, subs)):
            if n == "Banco":
                s.banco(xs[i] - 10, y - 4, 150, h + 10)
            else:
                fill, stroke = (AMBAR_CLARO, AMBAR_ESC) if n == "Aplicacao" else (AZUL_CLARO, NAVY)
                s.caixa(xs[i], y, w, h, n, sb, fill=fill, stroke=stroke, tam=16, tam_sub=12)
        for i, rot in enumerate(rotulos):
            dto = i == 0
            cor, fim = (AMBAR_ESC, "aberta_amb") if dto else (NAVY, "aberta_navy")
            if linha == 0:
                x1, x2 = xs[i] + w + 2, xs[i + 1] - 4 - (8 if i == 3 else 0)
            else:
                x1, x2 = xs[i + 1] - 4 - (8 if i == 3 else 0), xs[i] + w + 2
            s.line(x1, y + h / 2, x2, y + h / 2, stroke=cor, sw=2.2, fim=fim)
            s.text((x1 + x2) / 2, y + h / 2 - 10, rot, tam=13, peso="bold", fill=cor, mono=True, fundo="#fff")
    s.rect(40, 330, 16, 12, fill=AMBAR_CLARO, stroke=AMBAR_ESC)
    s.text(64, 341, "DTO: cruza a fronteira do sistema", tam=14, anchor="start")
    s.rect(380, 330, 16, 12, fill=AZUL_CLARO, stroke=NAVY)
    s.text(404, 341, "entidade: circula só dentro das camadas", tam=14, anchor="start")
    s.salvar("dto-entrada-saida")


# =================================================================== parte 2: padrões trabalhando juntos
def padroes_juntos():
    s = Svg(1160, 528)
    cx, lw, h = 450, 330, 50
    pilha = [("Aplicacao", None, None), ("LocadoraFacade", "Facade", "GoF · estrutural"),
             ("Services", "Service Layer", "Fowler · PoEAA"), ("Repositories", "Repository", "Fowler · Evans (DDD)"),
             ("DAOs", "DAO", "Core J2EE Patterns"), ("ConnectionFactory", "fábrica simples", "não é Factory Method")]
    ys = [12 + i * 72 for i in range(len(pilha))]
    for (n, padrao, fonte), y in zip(pilha, ys):
        s.caixa(cx - lw / 2, y, lw, h, n, tam=17)
        if padrao:
            s.rect(cx + lw / 2 + 24, y + 6, 210, 38, fill=AMBAR_CLARO, stroke=AMBAR_ESC, rx=19)
            s.text(cx + lw / 2 + 129, y + 24, padrao, tam=15, peso="bold", fill=AMBAR_ESC)
            s.text(cx + lw / 2 + 129, y + 40, fonte, tam=11, fill=CINZA_TXT)
            s.line(cx + lw / 2, y + h / 2, cx + lw / 2 + 22, y + h / 2, stroke=AMBAR_ESC, sw=1.4)
    for i in range(1, len(ys)):
        s.line(cx, ys[i - 1] + h, cx, ys[i] - 2, sw=2, fim="aberta")
    ydb = ys[-1] + 74
    s.banco(cx - 80, ydb, 160, 62)
    s.line(cx, ys[-1] + h, cx, ydb - 2, sw=2, fim="aberta")
    # DTO
    s.caixa(40, ys[1], 190, h, "DTOs", "DTO · Fowler", fill=AMBAR_CLARO, stroke=AMBAR_ESC, tam=16, tam_sub=12)
    s.line(232, ys[1] + h / 2, cx - lw / 2 - 2, ys[1] + h / 2, stroke=AMBAR_ESC, dash="7 5",
           inicio="aberta_amb", fim="aberta_amb")
    # Injeção de dependência
    xb = 935
    s.path(f"M{xb},{ys[2] + 6} H{xb + 14} V{ys[4] + h - 6} H{xb}", stroke=AZUL, sw=2)
    s.linhas(xb + 24, ys[3] + 2, ["Injeção de", "dependência", "pelo construtor"], tam=14, anchor="start", fill=AZUL,
             peso="bold")
    s.path(f"M{cx - lw / 2},{ys[1] + h - 8} H{cx - lw / 2 - 40} V{ys[4] + h / 2} H{cx - lw / 2 - 2}",
           stroke=AZUL, dash="5 5", fim="aberta_navy")
    s.text(cx - lw / 2 - 52, ys[3], "monta as camadas", tam=13, fill=AZUL, rot=-90)
    s.salvar("padroes-juntos")


# =================================================================== notação: casos de uso — elementos
def notacao_uc_elementos():
    s = Svg(1160, 440)
    # fronteira do sistema
    s.rect(240, 20, 500, 400, fill="#fff", stroke=TXT, sw=2)
    s.text(490, 50, "Sistema Locadora de Veículos", tam=17, peso="bold")
    # ator humano
    s.ator(110, 70, "Atendente")
    # casos de uso
    s.caso(490, 130, 150, 40, "Alugar veículo", tam=17)
    s.caso(490, 300, 150, 40, "Devolver veículo", tam=17)
    # associações
    s.line(140, 112, 340, 130, sw=1.8)
    s.line(140, 122, 345, 290, sw=1.8)
    # ator sistema externo (exemplo hipotético)
    s.rect(30, 300, 170, 70, fill=CINZA, stroke=TXT, sw=1.6)
    s.text(115, 325, "«actor»", tam=13)
    s.text(115, 348, "Sistema de", tam=14, peso="bold")
    s.text(115, 365, "Pagamento", tam=14, peso="bold")
    s.line(200, 335, 342, 308, sw=1.8)
    # marcadores
    for n, x, y in ((1, 152, 70), (2, 262, 40), (3, 640, 110), (4, 225, 100), (5, 30, 300)):
        s.marcador(x, y, n)
    legenda = [
        ("Ator", "quem usa o sistema: um papel, não uma pessoa"),
        ("Fronteira", "a caixa separa o sistema do mundo externo"),
        ("Caso de uso", "um objetivo do ator: verbo + objeto"),
        ("Associação", "linha simples: este ator usa este caso"),
        ("Ator não humano", "outro sistema que conversa com o nosso"),
    ]
    for i, (t, d) in enumerate(legenda):
        y = 40 + i * 62
        s.marcador(785, y, i + 1)
        s.text(808, y + 1, t, tam=16, peso="bold", anchor="start", fill=NAVY)
        s.text(808, y + 23, d, tam=14, anchor="start")
    s.text(115, 400, "(exemplo hipotético)", tam=12, italico=True, fill=CINZA_TXT)
    s.salvar("notacao-uc-elementos")


# =================================================================== notação: casos de uso — relacionamentos
def notacao_uc_relacoes():
    s = Svg(1160, 560)
    s.rect(0, 0, 1160, 40, fill=NAVY, stroke=NAVY)
    for x, t in ((20, "Notação"), (520, "Pergunta-chave"), (860, "No código / dica")):
        s.text(x, 27, t, tam=17, peso="bold", anchor="start", fill="#fff")
    alt = 104
    linhas = [
        ("Associação", ["Este ator usa este caso de uso?", "linha simples, sem seta"],
         ["o ator chama um método", "da LocadoraFacade"]),
        ("«include»", ["Acontece SEMPRE dentro do outro?", "a seta aponta para o incluído"],
         ["chamada direta,", "sem if"]),
        ("«extend»", ["Acontece SÓ às vezes, sob condição?", "a seta aponta para o caso BASE"],
         ["chamada dentro de um if", "(ponto de extensão)"]),
        ("Generalização de atores", ["Um ator é tipo especial do outro?", "o filho herda os casos do pai"],
         ["ex.: Gerente herda os", "casos de uso do Atendente"]),
        ("Generalização de casos", ["Um caso é versão especial do outro?", "o triângulo fica no caso geral"],
         ["ex.: Pagar com Pix é um", "tipo de Pagar locação"]),
    ]
    for i, (nome, sig, dica) in enumerate(linhas):
        y = 40 + i * alt
        if i % 2:
            s.rect(0, y, 1160, alt, fill=CINZA, stroke=CINZA, sw=0)
        cy = y + alt / 2 + 8
        s.text(20, y + 20, nome, tam=15, peso="bold", fill=NAVY, anchor="start")
        if i == 0:
            s.ator_mini(70, y + 37, "Atendente", tam=12)
            s.line(95, y + 57, 300, y + 57, sw=1.7)
            s.caso(385, y + 57, 85, 22, "Alugar veículo", tam=13)
        elif i == 1:
            s.caso(95, cy, 78, 22, "Alugar veículo", tam=13)
            s.caso(385, cy, 85, 22, "Calcular valor", tam=13, fill=AMBAR_CLARO, stroke=AMBAR_ESC)
            s.line(173, cy, 298, cy, stroke=AMBAR_ESC, dash="7 5", fim="aberta_amb")
            s.text(236, cy - 8, "«include»", tam=13, fill=AMBAR_ESC, fundo="#fff" if i % 2 == 0 else CINZA)
        elif i == 2:
            s.caso(95, cy, 78, 22, "Cobrar multa", tam=13, fill=AMBAR_CLARO, stroke=AMBAR_ESC)
            s.caso(385, cy, 85, 22, "Devolver veículo", tam=13)
            s.line(173, cy, 298, cy, stroke=AMBAR_ESC, dash="7 5", fim="aberta_amb")
            s.text(236, cy - 8, "«extend»", tam=13, fill=AMBAR_ESC, fundo="#fff")
        elif i == 3:
            s.ator_mini(95, y + 37, "Gerente", tam=12)
            s.ator_mini(385, y + 37, "Atendente", tam=12)
            s.line(118, y + 57, 362, y + 57, fim="triangulo")
        else:
            s.caso(95, cy, 78, 22, "Pagar com Pix", tam=13)
            s.caso(385, cy, 85, 22, "Pagar locação", tam=13)
            s.line(173, cy, 298, cy, fim="triangulo")
        s.linhas(520, y + 50, sig, tam=15, anchor="start", dy=21)
        s.linhas(860, y + 50, dica, tam=14, anchor="start", dy=20)
    s.salvar("notacao-uc-relacoes")



if __name__ == "__main__":
    for f in (arquitetura_camadas, fluxo_facade, dao_por_entidade, repository_daos, separacao, dto_fluxo,
              padroes_juntos, notacao_uc_elementos, notacao_uc_relacoes):
        f()
