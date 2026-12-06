/* RF03 — Gerenciar produtos: incluir, alterar, inativar, excluir e pesquisar */
(function () {
  const T = window.TS;
  const { api, $, esc, numero, icone, toast, confirmar, abrirModal, fecharModal, comCarregamento, badgeSituacao, quandoPronto } = T;

  let produtos = [];
  let fornecedores = [];
  let editandoId = null;

  $("#g-busca").insertAdjacentHTML("afterbegin", icone("search"));
  $("#btn-novo").innerHTML = icone("plus") + "Novo produto";

  async function carregar() {
    try {
      const [p, f] = await Promise.all([api("GET", "/api/produtos"), api("GET", "/api/fornecedores")]);
      produtos = p;
      fornecedores = f;
      const sel = $("#f-fornecedor").value;
      $("#f-fornecedor").innerHTML = '<option value="">Todos</option><option value="SEM">Sem fornecedor</option>' +
        f.map((x) => '<option value="' + x.id + '">' + esc(x.nome) + "</option>").join("");
      $("#f-fornecedor").value = sel;
      renderizar();
    } catch (e) {
      toast(e.message, "error");
    }
  }

  function filtrados() {
    const forn = $("#f-fornecedor").value, sit = $("#f-situacao").value;
    return produtos.filter((p) => {
      if (sit === "" && !p.ativo) return false;
      if (sit && sit !== "TODOS" && p.situacao !== sit) return false;
      if (forn === "SEM" && p.idFornecedor) return false;
      if (forn && forn !== "SEM" && String(p.idFornecedor) !== forn) return false;
      return T.combina($("#busca").value, [p.nome, p.descricao, p.fornecedorNome, "#" + p.id]);
    });
  }

  function chips() {
    const l = [];
    if ($("#busca").value.trim()) l.push(["#busca", "Pesquisa: " + $("#busca").value.trim()]);
    if ($("#f-fornecedor").value) l.push(["#f-fornecedor", "Fornecedor: " + $("#f-fornecedor").selectedOptions[0].text]);
    if ($("#f-situacao").value) l.push(["#f-situacao", "Situação: " + $("#f-situacao").selectedOptions[0].text]);
    $("#chips").innerHTML = l.map(([id, t]) => '<span class="chip">' + esc(t) + '<button data-limpar="' + id + '" title="Remover filtro">✕</button></span>').join("") +
      (l.length ? '<button class="link-btn" data-limpar="todos">Limpar filtros</button>' : "");
    $("#chips").style.paddingBottom = l.length ? "10px" : "0";
  }
  $("#chips").addEventListener("click", (e) => {
    const b = e.target.closest("[data-limpar]");
    if (!b) return;
    (b.dataset.limpar === "todos" ? ["#busca", "#f-fornecedor", "#f-situacao"] : [b.dataset.limpar]).forEach((s) => ($(s).value = ""));
    renderizar();
  });

  function renderizar() {
    const lista = filtrados();
    const admin = T.isAdmin();
    chips();
    $("#tabela").innerHTML = lista.length ? lista.map((p) =>
      '<tr class="' + (!p.ativo ? "row-cinza" : "") + '"><td><div class="cell-main">' + esc(p.nome) + ' <span class="muted small mono">#' + p.id + "</span></div>" +
      (p.descricao ? '<div class="cell-sub">' + esc(p.descricao) + "</div>" : "") + "</td>" +
      "<td>" + esc(p.fornecedorNome || "—") + "</td>" +
      '<td class="num"><b>' + numero(p.quantidadeEstoque) + "</b></td>" +
      '<td class="num">' + numero(p.estoqueMinimo) + '</td><td class="num">' + (p.estoqueMaximo ? numero(p.estoqueMaximo) : '<span class="muted">—</span>') + "</td>" +
      "<td>" + badgeSituacao(p.situacao) + "</td>" +
      '<td class="acoes">' +
      (p.ativo ? '<a class="icon-btn ok" title="Registrar entrada" href="movimentacoes.html?op=entrada&produto=' + p.id + '">' + icone("down") + "</a>" +
        '<a class="icon-btn danger" title="Registrar saída" href="movimentacoes.html?op=saida&produto=' + p.id + '">' + icone("up") + "</a>" : "") +
      '<button class="icon-btn" title="Movimentações do produto" data-historico="' + p.id + '">' + icone("history") + "</button>" +
      '<button class="icon-btn" title="Alterar" data-editar="' + p.id + '">' + icone("edit") + "</button>" +
      (admin ? '<button class="icon-btn danger" title="Excluir (administrador)" data-excluir="' + p.id + '">' + icone("trash") + "</button>" : "") +
      "</td></tr>").join("")
      : '<tr><td colspan="7"><div class="empty">' + icone("box") + "<b>Nenhum produto encontrado</b>Ajuste a pesquisa ou os filtros.</div></td></tr>";
    const unidades = lista.reduce((s, p) => s + p.quantidadeEstoque, 0);
    const repor = lista.filter((p) => p.situacao === "BAIXO" || p.situacao === "ZERADO").length;
    $("#contador").textContent = lista.length + " de " + produtos.length + " produto(s)";
    $("#totais").innerHTML = "<b>" + numero(unidades) + "</b><span class='muted'>unidades</span><span>•</span><b>" + repor + "</b><span class='muted'>para repor</span>";
  }

  $("#busca").addEventListener("input", T.debounce(renderizar, 150));
  ["#f-fornecedor", "#f-situacao"].forEach((s) => $(s).addEventListener("change", renderizar));

  $("#tabela").addEventListener("click", (e) => {
    const b = e.target.closest("button");
    if (!b) return;
    if (b.dataset.editar) editar(Number(b.dataset.editar));
    if (b.dataset.excluir) excluir(Number(b.dataset.excluir));
    if (b.dataset.historico) historico(Number(b.dataset.historico));
  });

  function preencherFornecedores(idAtual) {
    $("#form-produto").idFornecedor.innerHTML = '<option value="">— Sem fornecedor —</option>' + fornecedores
      .filter((f) => f.ativo || f.id === idAtual)
      .map((f) => '<option value="' + f.id + '">' + esc(f.nome) + (f.ativo ? "" : " (inativo)") + "</option>").join("");
  }

  $("#btn-novo").addEventListener("click", () => {
    editandoId = null;
    $("#form-produto").reset();
    preencherFornecedores(null);
    $("#titulo-modal").textContent = "Novo produto";
    $("#bloco-inicial").classList.remove("hidden");
    $("#bloco-saldo").classList.add("hidden");
    abrirModal("modal-produto");
  });

  function editar(id) {
    const p = produtos.find((x) => x.id === id);
    if (!p) return;
    editandoId = id;
    const f = $("#form-produto");
    f.reset();
    preencherFornecedores(p.idFornecedor);
    f.nome.value = p.nome;
    f.descricao.value = p.descricao || "";
    f.idFornecedor.value = p.idFornecedor || "";
    f.estoqueMinimo.value = p.estoqueMinimo;
    f.estoqueMaximo.value = p.estoqueMaximo;
    f.ativo.checked = p.ativo;
    $("#info-saldo").textContent = numero(p.quantidadeEstoque);
    $("#info-min").textContent = numero(p.estoqueMinimo);
    $("#info-max").textContent = p.estoqueMaximo ? numero(p.estoqueMaximo) : "sem limite";
    $("#titulo-modal").textContent = "Alterar produto #" + p.id;
    $("#bloco-inicial").classList.add("hidden");
    $("#bloco-saldo").classList.remove("hidden");
    abrirModal("modal-produto");
  }

  $("#btn-salvar").addEventListener("click", async (e) => {
    const f = $("#form-produto");
    if (!f.nome.value.trim()) return toast("Informe o nome do produto.", "warning");
    const min = Number(f.estoqueMinimo.value || 0), max = Number(f.estoqueMaximo.value || 0);
    if (min < 0 || max < 0 || !Number.isInteger(min) || !Number.isInteger(max)) return toast("Mínimo e máximo devem ser números inteiros positivos.", "warning");
    if (max > 0 && max <= min) return toast("O estoque máximo deve ser maior que o mínimo (ou 0 para sem limite).", "warning");
    const dados = {
      nome: f.nome.value.trim(), descricao: f.descricao.value.trim() || null, estoqueMinimo: min, estoqueMaximo: max,
      idFornecedor: f.idFornecedor.value ? Number(f.idFornecedor.value) : null, ativo: f.ativo.checked,
    };
    if (!editandoId) dados.quantidadeInicial = Number(f.quantidadeInicial.value || 0);
    try {
      await comCarregamento(e.currentTarget, () =>
        editandoId ? api("PUT", "/api/produtos/" + editandoId, dados) : api("POST", "/api/produtos", dados));
      toast(editandoId ? "Produto alterado." : "Produto incluído.", "success");
      fecharModal("modal-produto");
      carregar();
    } catch (err) {
      toast(err.message, "error");
    }
  });

  async function excluir(id) {
    const p = produtos.find((x) => x.id === id);
    const ok = await confirmar({
      titulo: "Excluir produto",
      mensagem: "Excluir <b>" + esc(p.nome) + "</b>? Se o produto tiver movimentações, ele será <b>inativado</b> para preservar o histórico.",
      botao: "Excluir", perigo: true,
    });
    if (!ok) return;
    try {
      const r = await api("DELETE", "/api/produtos/" + id);
      toast(r.mensagem, "success");
      carregar();
    } catch (err) {
      toast(err.message, "error");
    }
  }

  async function historico(id) {
    const p = produtos.find((x) => x.id === id);
    $("#hist-titulo").textContent = "Movimentações — " + p.nome;
    $("#hist-sub").textContent = "Quantidade atual " + numero(p.quantidadeEstoque) + " • mínimo " + numero(p.estoqueMinimo) + (p.estoqueMaximo ? " • máximo " + numero(p.estoqueMaximo) : "");
    $("#hist-pdf").innerHTML = icone("pdf") + "Gerar PDF";
    $("#hist-xlsx").innerHTML = icone("excel") + "Gerar Excel";
    const baixar = (formato, btn) => comCarregamento(btn, () =>
      T.baixar("/api/relatorios/ficha-produto" + T.query({ formato: formato, idProduto: id, inicio: T.hojeISO(-730) }), "ficha-produto." + formato)
        .catch((err) => toast(err.message, "error")));
    $("#hist-pdf").onclick = (e) => baixar("pdf", e.currentTarget);
    $("#hist-xlsx").onclick = (e) => baixar("xlsx", e.currentTarget);
    $("#hist-corpo").innerHTML = '<tr class="loading-row"><td colspan="6"><span class="spinner"></span></td></tr>';
    abrirModal("modal-historico");
    try {
      const lista = await api("GET", "/api/estoque/produto/" + id + "/historico");
      $("#hist-corpo").innerHTML = lista.length ? lista.slice().reverse().map((m) =>
        '<tr><td class="nowrap mono">' + esc(m.dataFormatada) + "</td><td>" + T.badgeTipo(m.tipo) + "</td>" +
        '<td class="num" style="color:' + (m.tipo === "ENTRADA" ? "#059669" : "#dc2626") + '"><b>' + (m.tipo === "ENTRADA" ? "+" : "−") + numero(m.quantidade) + "</b></td>" +
        '<td class="num">' + numero(m.saldoPosterior) + "</td><td>" + esc(m.usuario) + '</td><td class="small">' + esc(m.observacao || "") + "</td></tr>").join("")
        : '<tr><td colspan="6"><div class="empty">' + icone("history") + "<b>Sem movimentações</b>Este produto ainda não teve entradas ou saídas.</div></td></tr>";
    } catch (err) {
      toast(err.message, "error");
    }
  }

  quandoPronto(carregar);
})();
