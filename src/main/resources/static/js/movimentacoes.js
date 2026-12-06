/* Gerenciar Estoque: lançamentos de entrada/saída, controle de nível (inventário) e rastreamento */
(function () {
  const T = window.TS;
  const { api, $, $$, esc, numero, icone, toast, comCarregamento, quandoPronto } = T;

  let produtos = [];
  let op = "entrada";
  let pagina = 0;
  let totalPaginas = 1;

  const ROTULOS = {
    entrada: ["down", "Entrada", "Registrar entrada", "btn-success"],
    saida: ["up", "Saída", "Registrar saída", "btn-danger"],
    ajuste: ["clipboard", "Ajuste de inventário", "Lançar ajuste", "btn-primary"],
  };
  $$("#abas .tab").forEach((t) => { const r = ROTULOS[t.dataset.op]; t.innerHTML = icone(r[0]) + r[1]; });
  $("#g-busca").insertAdjacentHTML("afterbegin", icone("search"));
  $("#btn-pdf").innerHTML = icone("pdf") + "Gerar PDF";
  $("#btn-excel").innerHTML = icone("excel") + "Gerar Excel";

  setInterval(() => {
    const agora = new Date().toLocaleString("pt-BR", { timeZone: "America/Sao_Paulo" }).replace(",", "");
    $("#texto-registro").innerHTML = icone("clock") + " Será gravado no banco em <b>" + agora + "</b>";
    $("#r-hora").textContent = agora;
  }, 1000);

  async function carregarBase() {
    try {
      produtos = await api("GET", "/api/produtos");
      const f = $("#form-mov");
      const atual = f.idProduto.value;
      f.idProduto.innerHTML = '<option value="">Selecione o produto...</option>' + produtos.filter((x) => x.ativo).map((x) =>
        '<option value="' + x.id + '">' + esc(x.nome) + "  (quantidade " + numero(x.quantidadeEstoque) + ")</option>").join("");
      f.idProduto.value = atual;
      const fp = $("#f-produto").value;
      $("#f-produto").innerHTML = '<option value="">Todos</option>' + produtos.map((x) => '<option value="' + x.id + '">' + esc(x.nome) + "</option>").join("");
      $("#f-produto").value = fp;
    } catch (e) {
      toast(e.message, "error");
    }
  }

  function trocarOperacao(nova) {
    op = nova;
    $$("#abas .tab").forEach((t) => t.classList.toggle("active", t.dataset.op === op));
    $("#form-mov").quantidade.min = op === "ajuste" ? "0" : "1";
    $("#rot-qtd").innerHTML = (op === "ajuste" ? "Quantidade contada" : "Quantidade") + ' <span class="req">*</span>';
    const r = ROTULOS[op];
    const btn = $("#btn-registrar");
    btn.className = "btn " + r[3];
    btn.innerHTML = icone(r[0]) + r[2];
    atualizarResumo();
  }
  $("#abas").addEventListener("click", (e) => { const t = e.target.closest(".tab"); if (t) trocarOperacao(t.dataset.op); });

  function produtoSelecionado() {
    const id = Number($("#form-mov").idProduto.value);
    return produtos.find((p) => p.id === id) || null;
  }

  function atualizarResumo() {
    const p = produtoSelecionado();
    const f = $("#form-mov");
    const q = Number(f.quantidade.value || 0);
    const alerta = $("#r-alerta");
    alerta.innerHTML = "";
    if (!p) {
      ["#r-atual", "#r-mov", "#r-apos", "#r-min", "#r-max", "#r-forn"].forEach((s) => ($(s).textContent = "—"));
      $("#resumo-produto").textContent = "Selecione um produto";
      return;
    }
    $("#resumo-produto").textContent = "#" + p.id + " — " + p.nome;
    $("#r-atual").textContent = numero(p.quantidadeEstoque);
    $("#r-min").textContent = numero(p.estoqueMinimo);
    $("#r-max").textContent = p.estoqueMaximo ? numero(p.estoqueMaximo) : "sem limite";
    $("#r-forn").textContent = p.fornecedorNome || "—";

    let apos, mov;
    if (op === "entrada") { mov = q; apos = p.quantidadeEstoque + q; }
    else if (op === "saida") { mov = -q; apos = p.quantidadeEstoque - q; }
    else { apos = f.quantidade.value === "" ? p.quantidadeEstoque : q; mov = apos - p.quantidadeEstoque; }
    $("#r-rot-mov").textContent = op === "ajuste" ? "Diferença" : op === "entrada" ? "Entrada" : "Saída";
    $("#r-mov").innerHTML = (!mov) ? "—" : '<span style="color:' + (mov > 0 ? "#059669" : "#dc2626") + '">' + (mov > 0 ? "+" : "−") + numero(Math.abs(mov)) + "</span>";
    $("#r-apos").textContent = numero(apos);

    if (apos < 0) {
      alerta.innerHTML = '<div class="alert alert-danger">' + icone("alert") + "<div>Estoque insuficiente: quantidade atual " + numero(p.quantidadeEstoque) + ".</div></div>";
    } else if (apos === 0 && mov) {
      alerta.innerHTML = '<div class="alert alert-warning">' + icone("alert") + "<div>O estoque deste produto vai ficar zerado.</div></div>";
    } else if (p.estoqueMinimo > 0 && apos <= p.estoqueMinimo) {
      alerta.innerHTML = '<div class="alert alert-warning">' + icone("alert") + "<div>Após a operação a quantidade ficará no mínimo ou abaixo (" + numero(p.estoqueMinimo) + ").</div></div>";
    } else if (p.estoqueMaximo > 0 && apos > p.estoqueMaximo) {
      alerta.innerHTML = '<div class="alert alert-info">' + icone("info") + "<div>Após a operação a quantidade passará do estoque máximo (" + numero(p.estoqueMaximo) + ").</div></div>";
    }
  }
  ["change", "input"].forEach((ev) => $("#form-mov").addEventListener(ev, atualizarResumo));

  $("#btn-limpar").addEventListener("click", () => { $("#form-mov").reset(); atualizarResumo(); });

  $("#btn-registrar").addEventListener("click", async (e) => {
    const f = $("#form-mov");
    const p = produtoSelecionado();
    if (!p) return toast("Selecione o produto.", "warning");
    if (f.quantidade.value === "") return toast("Informe a quantidade.", "warning");
    const q = Number(f.quantidade.value);
    if (!Number.isInteger(q) || q < (op === "ajuste" ? 0 : 1)) return toast("Quantidade inválida.", "warning");
    if (op === "saida" && q > p.quantidadeEstoque) return toast("Estoque insuficiente: quantidade atual " + p.quantidadeEstoque + ".", "error");
    const obs = f.observacao.value.trim() || null;
    const url = "/api/estoque/" + op;
    const corpo = op === "ajuste" ? { idProduto: p.id, quantidadeContada: q, observacao: obs } : { idProduto: p.id, quantidade: q, observacao: obs };
    try {
      const r = await comCarregamento(e.currentTarget, () => api("POST", url, corpo));
      const m = r.movimentacao;
      toast(m.tipoDescricao + " nº " + m.id + " de " + numero(m.quantidade) + " gravada em " + m.dataFormatada + ". Quantidade agora: " + numero(m.saldoPosterior) + ".", "success");
      if (r.alerta) toast(r.alerta, "warning");
      f.quantidade.value = "";
      f.observacao.value = "";
      await carregarBase();
      atualizarResumo();
      pagina = 0;
      carregarHistorico();
    } catch (err) {
      toast(err.message, "error");
    }
  });

  function filtros() {
    return { inicio: $("#f-inicio").value, fim: $("#f-fim").value, tipo: $("#f-tipo").value, idProduto: $("#f-produto").value, busca: $("#f-busca").value.trim() };
  }

  async function carregarHistorico() {
    const corpo = $("#historico");
    try {
      const r = await api("GET", "/api/estoque/movimentacoes" + T.query(Object.assign(filtros(), { pagina: pagina, tamanho: 20 })));
      totalPaginas = r.totalPaginas;
      corpo.innerHTML = r.itens.length ? r.itens.map((m) =>
        '<tr><td class="nowrap mono">' + esc(m.dataFormatada) + '</td><td class="mono muted">' + m.id + "</td>" +
        "<td>" + T.badgeTipo(m.tipo) + "</td>" +
        '<td class="cell-main">' + esc(m.nomeProduto) + "</td>" +
        '<td class="num"><b style="color:' + (m.tipo === "ENTRADA" ? "#059669" : "#dc2626") + '">' + (m.tipo === "ENTRADA" ? "+" : "−") + numero(m.quantidade) + "</b></td>" +
        '<td class="num">' + (m.saldoAnterior !== null ? '<span class="muted">' + numero(m.saldoAnterior) + " → </span>" : "") + "<b>" + numero(m.saldoPosterior) + "</b></td>" +
        "<td>" + esc(m.usuario) + '</td><td class="small">' + esc(m.observacao || "") + "</td></tr>").join("")
        : '<tr><td colspan="8"><div class="empty">' + icone("history") + "<b>Nenhuma movimentação encontrada</b>Altere a pesquisa, o período ou os filtros.</div></td></tr>";
      $("#pg-info").textContent = numero(r.totalItens) + " lançamento(s) • página " + (r.pagina + 1) + " de " + r.totalPaginas;
      $("#pg-ant").disabled = r.pagina <= 0;
      $("#pg-prox").disabled = r.pagina + 1 >= r.totalPaginas;
    } catch (e) {
      corpo.innerHTML = '<tr><td colspan="8"><div class="empty">' + icone("alert") + "<b>Não foi possível carregar</b>" + esc(e.message) + "</div></td></tr>";
    }
  }

  ["#f-inicio", "#f-fim", "#f-tipo", "#f-produto"].forEach((s) => $(s).addEventListener("change", () => { pagina = 0; carregarHistorico(); }));
  $("#f-busca").addEventListener("input", T.debounce(() => { pagina = 0; carregarHistorico(); }, 350));
  $("#pg-ant").addEventListener("click", () => { if (pagina > 0) { pagina--; carregarHistorico(); } });
  $("#pg-prox").addEventListener("click", () => { if (pagina + 1 < totalPaginas) { pagina++; carregarHistorico(); } });

  function exportar(formato, botao) {
    comCarregamento(botao, () => T.baixar("/api/relatorios/movimentacoes" + T.query(Object.assign(filtros(), { formato: formato })), "movimentacoes." + formato))
      .catch((err) => toast(err.message, "error"));
  }
  $("#btn-pdf").addEventListener("click", (e) => exportar("pdf", e.currentTarget));
  $("#btn-excel").addEventListener("click", (e) => exportar("xlsx", e.currentTarget));

  quandoPronto(async () => {
    $("#f-inicio").value = T.hojeISO(-29);
    $("#f-fim").value = T.hojeISO(0);
    await carregarBase();
    const qs = new URLSearchParams(location.search);
    trocarOperacao(ROTULOS[qs.get("op")] ? qs.get("op") : "entrada");
    if (qs.get("produto")) { $("#form-mov").idProduto.value = qs.get("produto"); atualizarResumo(); }
    carregarHistorico();
  });
})();
