/* Gestão de usuários (somente administradores) */
(function () {
  const T = window.TS;
  const { api, $, esc, icone, toast, confirmar, abrirModal, fecharModal, comCarregamento, quandoPronto } = T;
  let lista = [];
  let editandoId = null;

  $("#g-busca").insertAdjacentHTML("afterbegin", icone("search"));
  $("#btn-novo").innerHTML = icone("plus") + "Novo usuário";
  $("#perfis").innerHTML = icone("shield") + "<div><b>Administrador:</b> acesso total — usuários, fornecedores, exclusão de produtos e estornos. " +
    "<b>Funcionário:</b> gerenciamento parcial de produtos (incluir e alterar), lançamento de entradas e saídas, controle de níveis e relatórios operacionais. " +
    "Somente o administrador adiciona ou remove funcionários, administradores e fornecedores.</div>";

  async function carregar() {
    try { lista = await api("GET", "/api/usuarios"); renderizar(); } catch (e) { toast(e.message, "error"); }
  }

  function chips() {
    const itens = [];
    if ($("#busca").value.trim()) itens.push(["#busca", "Pesquisa: " + $("#busca").value.trim()]);
    if ($("#f-perfil").value) itens.push(["#f-perfil", $("#f-perfil").selectedOptions[0].text]);
    if ($("#f-situacao").value) itens.push(["#f-situacao", $("#f-situacao").selectedOptions[0].text]);
    $("#chips").innerHTML = itens.map(([id, t]) => '<span class="chip">' + esc(t) + '<button data-limpar="' + id + '">✕</button></span>').join("") +
      (itens.length ? '<button class="link-btn" data-limpar="todos">Limpar filtros</button>' : "");
    $("#chips").style.paddingBottom = itens.length ? "10px" : "0";
  }
  $("#chips").addEventListener("click", (e) => {
    const b = e.target.closest("[data-limpar]");
    if (!b) return;
    (b.dataset.limpar === "todos" ? ["#busca", "#f-perfil", "#f-situacao"] : [b.dataset.limpar]).forEach((id) => ($(id).value = ""));
    renderizar();
  });

  function renderizar() {
    const eu = T.usuario();
    const perfil = $("#f-perfil").value, sit = $("#f-situacao").value;
    chips();
    const itens = lista.filter((u) => (!perfil || u.perfil === perfil) && (!sit || (sit === "ATIVO") === u.ativo) &&
      T.combina($("#busca").value, [u.codigo, u.nome]));
    $("#contador").textContent = itens.length + " de " + lista.length + " usuário(s) • " +
      lista.filter((u) => u.perfil === "ADMIN" && u.ativo).length + " administrador(es) ativo(s)";
    $("#tabela").innerHTML = itens.length ? itens.map((u) =>
      '<tr class="' + (u.ativo ? "" : "row-cinza") + '"><td><div class="cell-main">' + esc(u.nome) + (eu && eu.id === u.id ? ' <span class="tag">você</span>' : "") +
      '</div><div class="cell-sub mono">' + esc(u.codigo) + "</div></td>" +
      "<td>" + (u.perfil === "ADMIN" ? '<span class="badge b-blue">Administrador</span>' : '<span class="badge b-gray">Funcionário</span>') + "</td>" +
      "<td>" + (u.ativo ? '<span class="badge b-green">Ativo</span>' : '<span class="badge b-red">Desativado</span>') + "</td>" +
      '<td class="mono small">' + esc(u.criadoEm || "—") + '</td><td class="mono small">' + esc(u.ultimoAcesso || "Nunca") + "</td>" +
      '<td class="acoes"><button class="icon-btn" title="Editar" data-editar="' + u.id + '">' + icone("edit") + "</button>" +
      (eu && eu.id === u.id ? "" : '<button class="icon-btn danger" title="Excluir" data-excluir="' + u.id + '">' + icone("trash") + "</button>") + "</td></tr>").join("")
      : '<tr><td colspan="6"><div class="empty">' + icone("users") + "<b>Nenhum usuário encontrado</b></div></td></tr>";
  }
  $("#busca").addEventListener("input", T.debounce(renderizar, 150));
  $("#f-perfil").addEventListener("change", renderizar);
  $("#f-situacao").addEventListener("change", renderizar);

  function abrir(u) {
    editandoId = u ? u.id : null;
    const f = $("#form");
    f.reset();
    if (u) {
      f.codigo.value = u.codigo;
      f.nome.value = u.nome === u.codigo ? "" : u.nome;
      f.perfil.value = u.perfil;
      f.ativo.checked = u.ativo;
    }
    $("#titulo-modal").textContent = u ? "Editar usuário" : "Novo usuário";
    $("#rot-senha").innerHTML = u ? "Nova senha" : 'Senha <span class="req">*</span>';
    $("#hint-senha").textContent = u ? "Deixe em branco para manter a senha atual" : "Mínimo 6 caracteres, com letras e números";
    abrirModal("modal-usuario");
  }
  $("#btn-novo").addEventListener("click", () => abrir(null));

  $("#tabela").addEventListener("click", async (e) => {
    const b = e.target.closest("button");
    if (!b) return;
    if (b.dataset.editar) abrir(lista.find((u) => u.id === Number(b.dataset.editar)));
    if (b.dataset.excluir) {
      const u = lista.find((x) => x.id === Number(b.dataset.excluir));
      const ok = await confirmar({ titulo: "Excluir usuário", mensagem: "Excluir <b>" + esc(u.codigo) + "</b>? Se ele já registrou movimentações, será <b>inativado</b> para manter o histórico.", botao: "Excluir", perigo: true });
      if (!ok) return;
      try { const r = await api("DELETE", "/api/usuarios/" + u.id); toast(r.mensagem, "success"); carregar(); } catch (err) { toast(err.message, "error"); }
    }
  });

  $("#btn-salvar").addEventListener("click", async (e) => {
    const f = $("#form");
    if (f.senha.value !== f.confirma.value) return toast("A confirmação da senha não confere.", "warning");
    if (!editandoId && !f.senha.value) return toast("Informe a senha.", "warning");
    const dados = { codigo: f.codigo.value.trim(), nome: f.nome.value.trim() || null, senha: f.senha.value || null, perfil: f.perfil.value, ativo: f.ativo.checked };
    try {
      await comCarregamento(e.currentTarget, () => editandoId ? api("PUT", "/api/usuarios/" + editandoId, dados) : api("POST", "/api/usuarios", dados));
      toast(editandoId ? "Usuário atualizado." : "Usuário criado.", "success");
      fecharModal("modal-usuario");
      carregar();
    } catch (err) { toast(err.message, "error"); }
  });

  quandoPronto(carregar);
})();
