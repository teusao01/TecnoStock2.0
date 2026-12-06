/* Fornecedores — cadastrar, alterar e remover: somente administrador */
(function () {
  const T = window.TS;
  const { api, $, esc, numero, icone, toast, confirmar, abrirModal, fecharModal, comCarregamento, quandoPronto } = T;
  let lista = [];
  let editandoId = null;

  $("#g-busca").insertAdjacentHTML("afterbegin", icone("search"));
  $("#btn-novo").innerHTML = icone("plus") + "Novo fornecedor";

  $("#form").cnpj.addEventListener("input", (e) => {
    const d = e.target.value.replace(/\D/g, "").slice(0, 14);
    e.target.value = d.replace(/^(\d{2})(\d)/, "$1.$2").replace(/^(\d{2})\.(\d{3})(\d)/, "$1.$2.$3")
      .replace(/\.(\d{3})(\d)/, ".$1/$2").replace(/(\d{4})(\d)/, "$1-$2");
  });
  $("#form").telefone.addEventListener("input", (e) => {
    const d = e.target.value.replace(/\D/g, "").slice(0, 11);
    e.target.value = d.length > 10 ? d.replace(/^(\d{2})(\d{5})(\d{0,4})/, "($1) $2-$3")
      : d.replace(/^(\d{2})(\d{4})(\d{0,4})/, "($1) $2-$3").replace(/^(\d{2})(\d{0,4})$/, "($1) $2");
  });

  async function carregar() {
    try { lista = await api("GET", "/api/fornecedores"); renderizar(); } catch (e) { toast(e.message, "error"); }
  }

  function chips() {
    const itens = [];
    if ($("#busca").value.trim()) itens.push(["#busca", "Pesquisa: " + $("#busca").value.trim()]);
    if ($("#f-vinculo").value) itens.push(["#f-vinculo", $("#f-vinculo").selectedOptions[0].text]);
    if ($("#f-situacao").value !== "ATIVOS") itens.push(["#f-situacao", "Situação: " + $("#f-situacao").selectedOptions[0].text]);
    $("#chips").innerHTML = itens.map(([id, t]) => '<span class="chip">' + esc(t) + '<button data-limpar="' + id + '">✕</button></span>').join("") +
      (itens.length ? '<button class="link-btn" data-limpar="todos">Limpar filtros</button>' : "");
    $("#chips").style.paddingBottom = itens.length ? "10px" : "0";
  }
  $("#chips").addEventListener("click", (e) => {
    const b = e.target.closest("[data-limpar]");
    if (!b) return;
    const limpar = (id) => ($(id).value = id === "#f-situacao" ? "ATIVOS" : "");
    if (b.dataset.limpar === "todos") ["#busca", "#f-vinculo", "#f-situacao"].forEach(limpar); else limpar(b.dataset.limpar);
    renderizar();
  });

  function renderizar() {
    const sit = $("#f-situacao").value, vin = $("#f-vinculo").value;
    const admin = T.isAdmin();
    chips();
    const itens = lista.filter((f) => (sit === "ATIVOS" ? f.ativo : sit === "INATIVOS" ? !f.ativo : true) &&
      (vin === "COM" ? f.totalProdutos > 0 : vin === "SEM" ? f.totalProdutos === 0 : true) &&
      T.combina($("#busca").value, [f.nome, f.cnpj, (f.cnpj || "").replace(/\D/g, ""), f.telefone, f.email, f.endereco]));
    $("#tabela").innerHTML = itens.length ? itens.map((f) =>
      '<tr class="' + (f.ativo ? "" : "row-cinza") + '"><td><div class="cell-main">' + esc(f.nome) + '</div><div class="cell-sub">' + esc(f.email || "") + "</div></td>" +
      '<td class="mono">' + esc(f.cnpj || "—") + "</td><td>" + esc(f.telefone || "—") + "</td>" +
      '<td class="small">' + esc(f.endereco || "—") + "</td>" +
      '<td class="num"><a href="produtos.html" class="tag" title="Produtos deste fornecedor">' + numero(f.totalProdutos) + "</a></td>" +
      "<td>" + (f.ativo ? '<span class="badge b-green">Ativo</span>' : '<span class="badge b-gray">Desativado</span>') + "</td>" +
      '<td class="acoes">' + (admin ? '<button class="icon-btn" title="Editar" data-editar="' + f.id + '">' + icone("edit") + "</button>" +
        '<button class="icon-btn danger" title="Remover" data-excluir="' + f.id + '">' + icone("trash") + "</button>" : "") + "</td></tr>").join("")
      : '<tr><td colspan="7"><div class="empty">' + icone("truck") + "<b>Nenhum fornecedor encontrado</b>Ajuste a pesquisa ou os filtros.</div></td></tr>";
    $("#contador").textContent = itens.length + " de " + lista.length + " fornecedor(es)";
  }
  $("#busca").addEventListener("input", T.debounce(renderizar, 150));
  $("#f-situacao").addEventListener("change", renderizar);
  $("#f-vinculo").addEventListener("change", renderizar);

  $("#btn-novo").addEventListener("click", () => {
    editandoId = null;
    $("#form").reset();
    $("#titulo-modal").textContent = "Novo fornecedor";
    abrirModal("modal-fornecedor");
  });

  $("#tabela").addEventListener("click", async (e) => {
    const b = e.target.closest("button");
    if (!b) return;
    if (b.dataset.editar) {
      const f = lista.find((x) => x.id === Number(b.dataset.editar));
      editandoId = f.id;
      const form = $("#form");
      form.reset();
      ["nome", "cnpj", "telefone", "email", "endereco"].forEach((c) => (form[c].value = f[c] || ""));
      form.ativo.checked = f.ativo;
      $("#titulo-modal").textContent = "Editar fornecedor";
      abrirModal("modal-fornecedor");
    }
    if (b.dataset.excluir) {
      const f = lista.find((x) => x.id === Number(b.dataset.excluir));
      const ok = await confirmar({
        titulo: "Remover fornecedor",
        mensagem: "Remover <b>" + esc(f.nome) + "</b>?" + (f.totalProdutos > 0 ? " Ele tem " + f.totalProdutos + " produto(s) vinculado(s), então será <b>desativado</b>." : ""),
        botao: "Remover", perigo: true,
      });
      if (!ok) return;
      try { const r = await api("DELETE", "/api/fornecedores/" + f.id); toast(r.mensagem, "success"); carregar(); } catch (err) { toast(err.message, "error"); }
    }
  });

  $("#btn-salvar").addEventListener("click", async (e) => {
    const f = $("#form");
    const dados = {
      nome: f.nome.value.trim(), cnpj: f.cnpj.value.trim() || null, telefone: f.telefone.value.trim() || null,
      email: f.email.value.trim() || null, endereco: f.endereco.value.trim() || null, ativo: f.ativo.checked,
    };
    if (!dados.nome) return toast("Informe o nome do fornecedor.", "warning");
    try {
      await comCarregamento(e.currentTarget, () => editandoId ? api("PUT", "/api/fornecedores/" + editandoId, dados) : api("POST", "/api/fornecedores", dados));
      toast(editandoId ? "Fornecedor atualizado." : "Fornecedor cadastrado.", "success");
      fecharModal("modal-fornecedor");
      carregar();
    } catch (err) { toast(err.message, "error"); }
  });

  quandoPronto(() => {
    if (!T.isAdmin()) {
      T.$$(".admin-only").forEach((el) => el.classList.add("hidden"));
      const a = $("#aviso-perfil");
      a.innerHTML = icone("shield") + "<div>Somente o <b>administrador</b> pode cadastrar, alterar ou remover fornecedores. Você pode pesquisar e consultar.</div>";
      a.classList.remove("hidden");
    }
    carregar();
  });
})();
