#!/usr/bin/env python3
"""Exporta diagramas draw.io (img/drawio/*.drawio) para SVG em img/<nome>.svg.

Usa o viewer do draw.io que vem na extensão do VS Code (hediet.vscode-drawio) rodando no Chrome headless,
então não precisa do draw.io desktop nem de Node.

Uso:
    python3 img/exportar_drawio.py                 # exporta todos os .drawio de img/drawio/
    python3 img/exportar_drawio.py nome1 nome2     # só os indicados (sem extensão)
    python3 img/exportar_drawio.py --png nome      # também gera uma prévia PNG em img/drawio/previa/
    python3 img/exportar_drawio.py caminho/arq.drawio   # outro .drawio: SVG e PNG só como prévia, em img/drawio/previa/
"""
import glob
import html
import json
import pathlib
import re
import subprocess
import sys
import tempfile

RAIZ = pathlib.Path(__file__).resolve().parent
ORIGEM = RAIZ / "drawio"
PREVIA = ORIGEM / "previa"
CHROME = "google-chrome"

viewers = sorted(glob.glob(str(pathlib.Path.home() / ".vscode/extensions/hediet.vscode-drawio-*"
                                / "drawio/src/main/webapp/js/viewer-static.min.js")))
if not viewers:
    sys.exit("viewer-static.min.js não encontrado: instale a extensão hediet.vscode-drawio no VS Code")
VIEWER = viewers[-1]

PAGINA = """<!doctype html><html><head><meta charset="utf-8">
<script src="file://%(viewer)s"></script></head><body><div id="d"></div>
<script>
const xml = %(xml)s;
const div = document.getElementById('d');
function terminar(texto) {
  document.body.innerHTML = '<textarea id="saida">' + texto.replace(/&/g, '&amp;').replace(/</g, '&lt;') + '</textarea>';
}
try {
  const viewer = new GraphViewer(div, mxUtils.parseXml(xml).documentElement, {highlight: 'none', nav: false});
  const graph = viewer.graph;
  // fundo branco, escala 1, borda de 12 px; os textos HTML viram <foreignObject> (o Chrome renderiza)
  const svg = graph.getSvg('#ffffff', 1, 12, false, null, true);
  svg.setAttribute('xmlns', 'http://www.w3.org/2000/svg');
  terminar('@@SVG@@' + mxUtils.getXml(svg) + '@@FIM@@');
} catch (e) {
  terminar('@@ERRO@@' + e + '\\n' + e.stack + '@@FIM@@');
}
</script></body></html>
"""


def exportar(nome, png=False):
    # um caminho para .drawio fora de img/drawio/ gera só a prévia (SVG + PNG em img/drawio/previa/)
    so_previa = nome.endswith(".drawio")
    origem = pathlib.Path(nome).resolve() if so_previa else ORIGEM / f"{nome}.drawio"
    if so_previa:
        nome, png = origem.stem, True
    xml = origem.read_text(encoding="utf-8")
    with tempfile.TemporaryDirectory() as tmp:
        pagina = pathlib.Path(tmp) / "exportar.html"
        pagina.write_text(PAGINA % {"viewer": VIEWER, "xml": json.dumps(xml)}, encoding="utf-8")
        saida = subprocess.run(
            [CHROME, "--headless=new", "--disable-gpu", "--allow-file-access-from-files",
             f"--user-data-dir={tmp}/perfil", "--virtual-time-budget=5000", "--dump-dom", pagina.as_uri()],
            capture_output=True, text=True, timeout=120).stdout
    m = re.search(r"@@(SVG|ERRO)@@(.*?)@@FIM@@", html.unescape(saida), re.S)
    if not m:
        sys.exit(f"{nome}: o Chrome não devolveu o SVG")
    if m.group(1) == "ERRO":
        sys.exit(f"{nome}: erro no viewer do draw.io:\n{m.group(2)}")
    svg = '<?xml version="1.0" encoding="UTF-8"?>\n' + m.group(2)
    if so_previa:
        PREVIA.mkdir(exist_ok=True)
    destino = (PREVIA if so_previa else RAIZ) / f"{nome}.svg"
    destino.write_text(svg, encoding="utf-8")
    w = int(float(re.search(r'width="([\d.]+)px"', svg).group(1)))
    h = int(float(re.search(r'height="([\d.]+)px"', svg).group(1)))
    print(f"{nome}: {w}x{h} -> {destino.relative_to(RAIZ.parent)}")
    if png:
        PREVIA.mkdir(exist_ok=True)
        with tempfile.TemporaryDirectory() as tmp:
            subprocess.run([CHROME, "--headless=new", "--hide-scrollbars", "--force-device-scale-factor=2",
                            f"--user-data-dir={tmp}/perfil", f"--window-size={w},{h}",
                            f"--screenshot={PREVIA / (nome + '.png')}", destino.as_uri()],
                           capture_output=True, timeout=120)
        print(f"  prévia: {(PREVIA / (nome + '.png')).relative_to(RAIZ.parent)}")


if __name__ == "__main__":
    args = sys.argv[1:]
    png = "--png" in args
    nomes = [a for a in args if a != "--png"] or sorted(p.stem for p in ORIGEM.glob("*.drawio"))
    for n in nomes:
        exportar(n, png)
