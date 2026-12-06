/* RF02 — Gerenciar vendedores (somente administrador). Cada vendedor é uma pessoa cadastrada. */
(function () {
  const T = window.TS;
  const { api, $, esc, icone, toast, confirmar, abrirModal, fecharModal, comCarregamento, quandoPronto } = T;
  let lista = [], pessoas = [];
  let editandoId = null;
  const brl = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
  const pct = new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 2 });
  const lerNumero = (t) => { let s = String(t || "").trim().replace(/[R$\s%]/g, ""); if (!s) return null; if (s.includes(",")) s = s.replace(/\./g, "").replace(",", "."); const n = Number(s); return isNaN(n) ? NaN : n; };

  $("#g-busca").insertAdjacentHTML("afterbegin", icone("search"));
  $("#btn-novo").innerHTML = icone("plus") + "Novo vendedor";

  async function carregar() {
    try {
      [lista, pessoas] = await Promise.all([api("GET", "/api/vendedores"), api("GET", "/api/pessoas")]);
      renderizar();
    } catch (e) { toast(e.message, "error"); }
  }

  function chips() {
    const l = [];
    if ($("#busca").value.trim()) l.push(["#busca", "Pesquisa: " + $("#busca").value.trim()]);
    if ($("#f-situacao").value !== "ATIVO") l.push(["#f-situacao", "Situação: " + $("#f-situacao").selectedOptions[0].text]);
    if ($("#f-comissao").value) l.push(["#f-comissao", $("#f-comissao").selectedOptions[0].text]);
    $("#chips").innerHTML = l.map(([id, t]) => '<span class="chip">' + esc(t) + '<button data-limpar="' + id + '">✕</button></span>').join("") +
      (l.length ? '<button class="link-btn" data-limpar="todos">Limpar filtros</button>' : "");
    $("#chips").style.paddingBottom = l.length ? "10px" : "0";
  }
  $("#chips").addEventListener("click", (e) => {
    const b = e.target.closest("[data-limpar]");
    if (!b) return;
    const limpar = (id) => ($(id).value = id === "#f-situacao" ? "ATIVO" : "");
    if (b.dataset.limpar === "todos") ["#busca", "#f-situacao", "#f-comissao"].forEach(limpar); else limpar(b.dataset.limpar);
    renderizar();
  });

  function renderizar() {
    const sit = $("#f-situacao").value, com = $("#f-comissao").value;
    chips();
    const itens = lista.filter((v) => (sit === "ATIVO" ? v.ativo : sit === "INATIVO" ? !v.ativo : true) &&
      (com === "COM" ? Number(v.comissao) > 0 : com === "SEM" ? !(Number(v.comissao) > 0) : true) &&
      T.combina($("#busca").value, [v.nome, v.cpf, (v.cpf || "").replace(/\D/g, ""), v.telefone, v.email]));
    $("#tabela").innerHTML = itens.length ? itens.map((v) =>
      '<tr class="' + (v.ativo ? "" : "row-cinza") + '"><td class="cell-main">' + esc(v.nome) + "</td>" +
      '<td class="mono">' + esc(v.cpf || "—") + "</td><td>" + esc(v.telefone || "—") + '<div class="cell-sub">' + esc(v.email || "") + "</div></td>" +
      '<td class="num">' + (v.salario !== null ? brl.format(v.salario) : "—") + '</td><td class="num">' + (v.comissao !== null ? pct.format(v.comissao) + "%" : "—") + "</td>" +
      "<td>" + (v.ativo ? '<span class="badge b-green">Ativo</span>' : '<span class="badge b-gray">Inativo</span>') + "</td>" +
      '<td class="acoes"><button class="icon-btn" title="Alterar" data-editar="' + v.id + '">' + icone("edit") + "</button>" +
      '<button class="icon-btn danger" title="Excluir" data-excluir="' + v.id + '">' + icone("trash") + "</button></td></tr>").join("")
      : '<tr><td colspan="7"><div class="empty">' + icone("badge") + "<b>Nenhum vendedor encontrado</b>Ajuste a pesquisa ou os filtros.</div></td></tr>";
    $("#contador").textContent = itens.length + " de " + lista.length + " vendedor(es)";
  }
  $("#busca").addEventListener("input", T.debounce(renderizar, 150));
  $("#f-situacao").addEventListener("change", renderizar);
  $("#f-comissao").addEventListener("change", renderizar);

  function opcoesPessoas(idAtual) {
    const usadas = new Set(lista.filter((v) => v.idPessoa !== idAtual).map((v) => v.idPessoa));
    const disp = pessoas.filter((p) => (p.ativo && !usadas.has(p.id)) || p.id === idAtual);
    $("#form").idPessoa.innerHTML = '<option value="">' + (disp.length ? "Selecione a pessoa..." : "Nenhuma pessoa disponível — cadastre em Pessoas") + "</option>" +
      disp.map((p) => '<option value="' + p.id + '">' + esc(p.nome) + (p.cpf ? " — " + esc(p.cpf) : "") + "</option>").join("");
  }

  $("#btn-novo").addEventListener("click", () => {
    editandoId = null;
    $("#form").reset();
    opcoesPessoas(null);
    $("#titulo-modal").textContent = "Novo vendedor";
    abrirModal("modal-vendedor");
  });

  $("#tabela").addEventListener("click", async (e) => {
    const b = e.target.closest("button");
    if (!b) return;
    if (b.dataset.editar) {
      const v = lista.find((x) => x.id === Number(b.dataset.editar));
      editandoId = v.id;
      const f = $("#form");
      f.reset();
      opcoesPessoas(v.idPessoa);
      f.idPessoa.value = v.idPessoa;
      f.salario.value = v.salario !== null ? String(v.salario).replace(".", ",") : "";
      f.comissao.value = v.comissao !== null ? String(v.comissao).replace(".", ",") : "";
      f.ativo.checked = v.ativo;
      $("#titulo-modal").textContent = "Alterar vendedor";
      abrirModal("modal-vendedor");
    }
    if (b.dataset.excluir) {
      const v = lista.find((x) => x.id === Number(b.dataset.excluir));
      const ok = await confirmar({ titulo: "Excluir vendedor", mensagem: "Excluir o vendedor <b>" + esc(v.nome) + "</b>? A pessoa continua cadastrada em Pessoas. " +
        "Se ele já tiver pedidos no banco, a exclusão será recusada — nesse caso, desmarque <b>Ativo</b> para inativar.", botao: "Excluir", perigo: true });
      if (!ok) return;
      try { const r = await api("DELETE", "/api/vendedores/" + v.id); toast(r.mensagem, "success"); carregar(); } catch (err) { toast(err.message, "error"); }
    }
  });

  $("#btn-salvar").addEventListener("click", async (e) => {
    const f = $("#form");
    if (!f.idPessoa.value) return toast("Selecione a pessoa.", "warning");
    const salario = lerNumero(f.salario.value), comissao = lerNumero(f.comissao.value);
    if (salario !== null && (isNaN(salario) || salario < 0)) return toast("Salário inválido.", "warning");
    if (comissao !== null && (isNaN(comissao) || comissao < 0 || comissao > 100)) return toast("A comissão deve ser entre 0 e 100%.", "warning");
    const dados = { idPessoa: Number(f.idPessoa.value), salario: salario, comissao: comissao, ativo: f.ativo.checked };
    try {
      await comCarregamento(e.currentTarget, () => editandoId ? api("PUT", "/api/vendedores/" + editandoId, dados) : api("POST", "/api/vendedores", dados));
      toast(editandoId ? "Vendedor alterado." : "Vendedor incluído.", "success");
      fecharModal("modal-vendedor");
      carregar();
    } catch (err) { toast(err.message, "error"); }
  });

  quandoPronto(carregar);
})();
