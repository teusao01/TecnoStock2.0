/* RF01 — Gerenciar pessoas (somente administrador) */
(function () {
  const T = window.TS;
  const { api, $, esc, icone, toast, confirmar, abrirModal, fecharModal, comCarregamento, quandoPronto } = T;
  let lista = [];
  let editandoId = null;

  $("#g-busca").insertAdjacentHTML("afterbegin", icone("search"));
  $("#btn-novo").innerHTML = icone("plus") + "Nova pessoa";

  $("#form").cpf.addEventListener("input", (e) => {
    const d = e.target.value.replace(/\D/g, "").slice(0, 11);
    e.target.value = d.replace(/^(\d{3})(\d)/, "$1.$2").replace(/^(\d{3})\.(\d{3})(\d)/, "$1.$2.$3").replace(/\.(\d{3})(\d{1,2})$/, ".$1-$2");
  });
  $("#form").telefone.addEventListener("input", (e) => {
    const d = e.target.value.replace(/\D/g, "").slice(0, 11);
    e.target.value = d.length > 10 ? d.replace(/^(\d{2})(\d{5})(\d{0,4})/, "($1) $2-$3")
      : d.replace(/^(\d{2})(\d{4})(\d{0,4})/, "($1) $2-$3").replace(/^(\d{2})(\d{0,4})$/, "($1) $2");
  });

  async function carregar() {
    try { lista = await api("GET", "/api/pessoas"); renderizar(); } catch (e) { toast(e.message, "error"); }
  }

  function chips() {
    const l = [];
    if ($("#busca").value.trim()) l.push(["#busca", "Pesquisa: " + $("#busca").value.trim()]);
    if ($("#f-situacao").value !== "ATIVO") l.push(["#f-situacao", "Situação: " + $("#f-situacao").selectedOptions[0].text]);
    if ($("#f-vendedor").value) l.push(["#f-vendedor", $("#f-vendedor").selectedOptions[0].text]);
    $("#chips").innerHTML = l.map(([id, t]) => '<span class="chip">' + esc(t) + '<button data-limpar="' + id + '">✕</button></span>').join("") +
      (l.length ? '<button class="link-btn" data-limpar="todos">Limpar filtros</button>' : "");
    $("#chips").style.paddingBottom = l.length ? "10px" : "0";
  }
  $("#chips").addEventListener("click", (e) => {
    const b = e.target.closest("[data-limpar]");
    if (!b) return;
    const limpar = (id) => ($(id).value = id === "#f-situacao" ? "ATIVO" : "");
    if (b.dataset.limpar === "todos") ["#busca", "#f-situacao", "#f-vendedor"].forEach(limpar); else limpar(b.dataset.limpar);
    renderizar();
  });

  function renderizar() {
    const sit = $("#f-situacao").value, vend = $("#f-vendedor").value;
    chips();
    const itens = lista.filter((p) => (sit === "ATIVO" ? p.ativo : sit === "INATIVO" ? !p.ativo : true) &&
      (vend === "SIM" ? p.vendedor : vend === "NAO" ? !p.vendedor : true) &&
      T.combina($("#busca").value, [p.nome, p.cpf, (p.cpf || "").replace(/\D/g, ""), p.telefone, p.email]));
    $("#tabela").innerHTML = itens.length ? itens.map((p) =>
      '<tr class="' + (p.ativo ? "" : "row-cinza") + '"><td class="cell-main">' + esc(p.nome) + "</td>" +
      '<td class="mono">' + esc(p.cpf || "—") + "</td><td>" + esc(p.telefone || "—") + "</td><td>" + esc(p.email || "—") + "</td>" +
      "<td>" + (p.vendedor ? '<a class="badge b-blue" href="vendedores.html">Vendedor</a>' : '<span class="muted">—</span>') + "</td>" +
      "<td>" + (p.ativo ? '<span class="badge b-green">Ativa</span>' : '<span class="badge b-gray">Inativa</span>') + "</td>" +
      '<td class="acoes"><button class="icon-btn" title="Alterar" data-editar="' + p.id + '">' + icone("edit") + "</button>" +
      '<button class="icon-btn danger" title="Excluir" data-excluir="' + p.id + '">' + icone("trash") + "</button></td></tr>").join("")
      : '<tr><td colspan="7"><div class="empty">' + icone("user") + "<b>Nenhuma pessoa encontrada</b>Ajuste a pesquisa ou os filtros.</div></td></tr>";
    $("#contador").textContent = itens.length + " de " + lista.length + " pessoa(s)";
  }
  $("#busca").addEventListener("input", T.debounce(renderizar, 150));
  $("#f-situacao").addEventListener("change", renderizar);
  $("#f-vendedor").addEventListener("change", renderizar);

  $("#btn-novo").addEventListener("click", () => {
    editandoId = null;
    $("#form").reset();
    $("#titulo-modal").textContent = "Nova pessoa";
    abrirModal("modal-pessoa");
  });

  $("#tabela").addEventListener("click", async (e) => {
    const b = e.target.closest("button");
    if (!b) return;
    if (b.dataset.editar) {
      const p = lista.find((x) => x.id === Number(b.dataset.editar));
      editandoId = p.id;
      const f = $("#form");
      f.reset();
      ["nome", "cpf", "telefone", "email"].forEach((c) => (f[c].value = p[c] || ""));
      f.ativo.checked = p.ativo;
      $("#titulo-modal").textContent = "Alterar pessoa";
      abrirModal("modal-pessoa");
    }
    if (b.dataset.excluir) {
      const p = lista.find((x) => x.id === Number(b.dataset.excluir));
      const ok = await confirmar({
        titulo: "Excluir pessoa",
        mensagem: "Excluir <b>" + esc(p.nome) + "</b>?" + (p.vendedor ? " Ela está cadastrada como vendedor, então será <b>inativada</b> (o vendedor também)." : ""),
        botao: "Excluir", perigo: true,
      });
      if (!ok) return;
      try { const r = await api("DELETE", "/api/pessoas/" + p.id); toast(r.mensagem, "success"); carregar(); } catch (err) { toast(err.message, "error"); }
    }
  });

  $("#btn-salvar").addEventListener("click", async (e) => {
    const f = $("#form");
    const dados = { nome: f.nome.value.trim(), cpf: f.cpf.value.trim() || null, telefone: f.telefone.value.trim() || null,
      email: f.email.value.trim() || null, ativo: f.ativo.checked };
    if (dados.nome.length < 3) return toast("Informe o nome completo.", "warning");
    try {
      await comCarregamento(e.currentTarget, () => editandoId ? api("PUT", "/api/pessoas/" + editandoId, dados) : api("POST", "/api/pessoas", dados));
      toast(editandoId ? "Pessoa alterada." : "Pessoa incluída.", "success");
      fecharModal("modal-pessoa");
      carregar();
    } catch (err) { toast(err.message, "error"); }
  });

  quandoPronto(carregar);
})();
