/* Gerar Relatórios (caso de uso): gerenciais — produtos, estoque, fornecedores (administrador);
   operacionais — entradas e saídas, ficha do produto (todos). Saída em tela, PDF ou Excel. */
(function () {
  const T = window.TS;
  const { api, $, esc, icone, toast, comCarregamento, quandoPronto } = T;

  const RELATORIOS = {
    produtos: { grupo: "ger", icone: "box", titulo: "Produtos", desc: "Produtos cadastrados com descrição, fornecedor, níveis e situação.",
      filtros: ["busca", "idFornecedor", "situacaoProduto", "incluirInativos"] },
    estoque: { grupo: "ger", icone: "layers", titulo: "Estoque", desc: "Quantidade de cada produto, mínimo, máximo e o que precisa repor.",
      filtros: ["busca", "idFornecedor", "situacaoEstoque", "incluirInativos"] },
    fornecedores: { grupo: "ger", icone: "truck", titulo: "Fornecedores", desc: "Contato, produtos vinculados e unidades recebidas no período.",
      filtros: ["busca", "situacaoFornecedor", "inicio", "fim"] },
    movimentacoes: { grupo: "op", icone: "move", titulo: "Entradas e saídas", desc: "Cada lançamento com data e hora exatas, quantidade, saldo e usuário.",
      filtros: ["busca", "inicio", "fim", "tipo", "idProduto", "idFornecedor", "usuario"] },
    "ficha-produto": { grupo: "op", icone: "history", titulo: "Ficha do produto", desc: "Saldo inicial, cada entrada e saída e saldo final de um produto.",
      filtros: ["idProduto", "inicio", "fim", "tipo"] },
  };

  let atual = null;
  let produtos = [], fornecedores = [];

  function campo(nome) {
    const opt = (lista, vazio) => '<option value="">' + vazio + "</option>" + lista.map(([v, t]) => '<option value="' + esc(v) + '">' + esc(t) + "</option>").join("");
    switch (nome) {
      case "busca": return '<div class="field grow" style="min-width:240px"><label>Pesquisar</label><input class="input" name="busca" placeholder="' +
        (atual === "fornecedores" ? "Nome, CNPJ, e-mail ou endereço" : atual === "movimentacoes" ? "Produto ou observação" : "Nome ou descrição do produto") + '"></div>';
      case "inicio": return '<div class="field"><label>De</label><input class="input" type="date" name="inicio" value="' + T.hojeISO(-29) + '"></div>';
      case "fim": return '<div class="field"><label>Até</label><input class="input" type="date" name="fim" value="' + T.hojeISO(0) + '"></div>';
      case "tipo": return '<div class="field"><label>Tipo</label><select class="input" name="tipo">' + opt([["ENTRADA", "Entradas"], ["SAIDA", "Saídas"]], "Entradas e saídas") + "</select></div>";
      case "idProduto": return '<div class="field" style="min-width:230px"><label>Produto' + (atual === "ficha-produto" ? ' <span class="req">*</span>' : "") + '</label><select class="input" name="idProduto">' +
        opt(produtos.map((p) => [p.id, p.nome]), atual === "ficha-produto" ? "Selecione..." : "Todos") + "</select></div>";
      case "idFornecedor": return '<div class="field" style="min-width:200px"><label>Fornecedor</label><select class="input" name="idFornecedor">' + opt(fornecedores.map((f) => [f.id, f.nome]), "Todos") + "</select></div>";
      case "usuario": return '<div class="field"><label>Usuário (login)</label><input class="input" name="usuario" placeholder="Todos"></div>';
      case "situacaoProduto": return '<div class="field"><label>Situação</label><select class="input" name="situacao">' + opt([["INATIVO", "Somente inativos"]], "Ativos") + "</select></div>";
      case "situacaoEstoque": return '<div class="field"><label>Situação</label><select class="input" name="situacao">' +
        opt([["OK", "Normal"], ["CRITICO", "Precisa repor (baixo ou zerado)"], ["BAIXO", "Estoque baixo"], ["ZERADO", "Zerado"], ["ACIMA", "Acima do máximo"], ["INATIVO", "Inativos"]], "Todas") + "</select></div>";
      case "situacaoFornecedor": return '<div class="field"><label>Situação</label><select class="input" name="situacao">' + opt([["ATIVO", "Somente ativos"], ["INATIVO", "Somente inativos"]], "Todos") + "</select></div>";
      case "incluirInativos": return '<div class="field" style="display:flex;align-items:flex-end;height:61px"><label class="check"><input type="checkbox" name="incluirInativos" value="true"> Incluir inativos</label></div>';
      default: return "";
    }
  }

  function selecionar(nome, valores) {
    atual = nome;
    const r = RELATORIOS[nome];
    T.$$(".report-card").forEach((c) => c.classList.toggle("active", c.dataset.r === nome));
    $("#rel-titulo").textContent = r.titulo + (r.grupo === "ger" ? " (gerencial)" : " (operacional)");
    $("#rel-desc").textContent = r.desc;
    $("#filtros").innerHTML = r.filtros.map(campo).join("");
    if (valores) Object.keys(valores).forEach((k) => { const el = $("#filtros [name=" + k + "]"); if (el) el.value = valores[k]; });
    $("#preview").innerHTML = '<div class="empty">' + icone(r.icone) + "<b>" + esc(r.titulo) + '</b>Clique em "Visualizar" para conferir na tela, ou em "Gerar PDF" / "Gerar Excel".</div>';
  }

  function parametros(formato) {
    const p = { formato: formato };
    T.$$("#filtros [name]").forEach((el) => { p[el.name] = el.type === "checkbox" ? (el.checked ? "true" : "") : el.value.trim(); });
    return p;
  }

  function validar() {
    const p = parametros("json");
    if (atual === "ficha-produto" && !p.idProduto) { toast("Selecione o produto.", "warning"); return false; }
    if (p.inicio && p.fim && p.inicio > p.fim) { toast("A data inicial não pode ser maior que a final.", "warning"); return false; }
    return true;
  }

  async function visualizar(botao) {
    if (!validar()) return;
    const box = $("#preview");
    box.innerHTML = '<div class="empty"><span class="spinner"></span><b style="margin-top:10px">Consultando o banco de dados...</b></div>';
    try {
      const r = await comCarregamento(botao, () => api("GET", "/api/relatorios/" + atual + T.query(parametros("json"))));
      const destaque = { CINZA: "row-cinza", AMARELO: "row-amarelo", VERMELHO: "row-vermelho", VERDE: "row-verde", AZUL: "row-azul" };
      const alinh = (c) => (c.alinhamento === "DIREITA" ? "num" : c.alinhamento === "CENTRO" ? "center" : "");
      box.innerHTML =
        '<div class="card-head"><div><h2>' + esc(r.titulo) + "</h2><p>" + esc(r.subtitulo || "") + (r.filtros ? " • " + esc(r.filtros) : "") + "</p></div>" +
        '<div class="actions small muted">Emitido em ' + esc(r.emitidoEm) + "</div></div>" +
        (r.resumo.length ? '<div class="card-body" style="border-bottom:1px solid var(--border)"><div class="resumo-grid">' +
          r.resumo.map((x) => '<div class="resumo-item"><span>' + esc(x.rotulo) + "</span><b>" + esc(x.valor) + "</b></div>").join("") + "</div></div>" : "") +
        '<div class="table-wrap" style="max-height:65vh;overflow:auto"><table class="table"><thead><tr>' +
        r.colunas.map((c) => '<th class="' + alinh(c) + '">' + esc(c.titulo) + "</th>").join("") + "</tr></thead><tbody>" +
        (r.linhas.length ? r.linhas.map((l) => '<tr class="' + (destaque[l.destaque] || "") + '">' +
          l.valores.map((v, i) => '<td class="' + alinh(r.colunas[i]) + (r.colunas[i].tipo === "DATAHORA" ? " mono nowrap" : "") + '">' + esc(v) + "</td>").join("") + "</tr>").join("")
          : '<tr><td colspan="' + r.colunas.length + '"><div class="empty"><b>Nenhum registro encontrado</b>Altere os filtros.</div></td></tr>') +
        "</tbody>" + (r.totais ? "<tfoot><tr>" + r.totais.map((v, i) => '<td class="' + alinh(r.colunas[i]) + '">' + esc(v) + "</td>").join("") + "</tr></tfoot>" : "") +
        "</table></div>" +
        '<div class="pager"><span>' + r.totalLinhas + " linha(s)" + (r.truncado ? " — mostrando as primeiras 1.000; o PDF/Excel traz todas" : "") + "</span>" +
        (r.observacao ? '<span class="sp small">' + esc(r.observacao) + "</span>" : "") + "</div>";
    } catch (e) {
      box.innerHTML = '<div class="empty">' + icone("alert") + "<b>Não foi possível gerar</b>" + esc(e.message) + "</div>";
    }
  }

  function exportar(formato, botao) {
    if (!validar()) return;
    comCarregamento(botao, () => T.baixar("/api/relatorios/" + atual + T.query(parametros(formato)), "relatorio." + formato))
      .then(() => toast("Arquivo " + (formato === "pdf" ? "PDF" : "Excel") + " gerado.", "success"))
      .catch((e) => toast(e.message, "error"));
  }

  $("#btn-ver").innerHTML = icone("eye") + "Visualizar";
  $("#btn-pdf").innerHTML = icone("pdf") + "Gerar PDF";
  $("#btn-excel").innerHTML = icone("excel") + "Gerar Excel";
  $("#btn-ver").addEventListener("click", (e) => visualizar(e.currentTarget));
  $("#btn-pdf").addEventListener("click", (e) => exportar("pdf", e.currentTarget));
  $("#btn-excel").addEventListener("click", (e) => exportar("xlsx", e.currentTarget));

  function cartao(k) {
    const r = RELATORIOS[k];
    return '<button class="report-card" data-r="' + k + '"><span class="kpi-ic blue">' + icone(r.icone) + "</span><div><b>" + esc(r.titulo) + "</b><span>" + esc(r.desc) + "</span></div></button>";
  }
  document.addEventListener("click", (e) => { const c = e.target.closest(".report-card"); if (c) selecionar(c.dataset.r); });

  quandoPronto(async () => {
    const admin = T.isAdmin();
    $("#tipos-ger").innerHTML = admin ? Object.keys(RELATORIOS).filter((k) => RELATORIOS[k].grupo === "ger").map(cartao).join("") : "";
    $("#tipos-op").innerHTML = Object.keys(RELATORIOS).filter((k) => RELATORIOS[k].grupo === "op").map(cartao).join("");
    if (!admin) { $("#tipos-ger").classList.add("hidden"); $("#tit-ger").classList.add("hidden"); }
    try {
      [produtos, fornecedores] = await Promise.all([api("GET", "/api/produtos"), api("GET", "/api/fornecedores")]);
    } catch (e) { toast(e.message, "error"); }
    const qs = new URLSearchParams(location.search);
    let inicial = RELATORIOS[qs.get("r")] ? qs.get("r") : (admin ? "estoque" : "movimentacoes");
    if (RELATORIOS[inicial].grupo === "ger" && !admin) inicial = "movimentacoes";
    const valores = {};
    qs.forEach((v, k) => { if (k !== "r") valores[k] = v; });
    selecionar(inicial, valores);
    if (qs.get("r")) visualizar($("#btn-ver"));
  });
})();
