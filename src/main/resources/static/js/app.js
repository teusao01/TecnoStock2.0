/* =====================================================================
   TecnoStock — núcleo do frontend (login, API, layout, componentes)
   Todas as páginas carregam este arquivo antes do script próprio.
   ===================================================================== */
(function () {
  "use strict";

  const CHAVE_TOKEN = "ts_token";
  const CHAVE_USUARIO = "ts_usuario";

  // ------------------------------------------------------------------ ícones (traços estilo "lucide")
  const ICONES = {
    dashboard: '<rect x="3" y="3" width="7" height="9" rx="1.5"/><rect x="14" y="3" width="7" height="5" rx="1.5"/><rect x="14" y="12" width="7" height="9" rx="1.5"/><rect x="3" y="16" width="7" height="5" rx="1.5"/>',
    box: '<path d="M21 8l-9-5-9 5 9 5 9-5z"/><path d="M3 8v8l9 5 9-5V8"/><path d="M12 13v8"/>',
    swap: '<path d="M7 4L3 8l4 4"/><path d="M3 8h13a5 5 0 0 1 0 10h-2"/><path d="M17 20l4-4-4-4" opacity="0"/>',
    move: '<path d="M8 3L4 7l4 4"/><path d="M4 7h16"/><path d="M16 21l4-4-4-4"/><path d="M20 17H4"/>',
    truck: '<path d="M10 17h4V5H2v12h3"/><path d="M14 8h4l4 4v5h-3"/><circle cx="7.5" cy="17.5" r="2.5"/><circle cx="16.5" cy="17.5" r="2.5"/>',
    chart: '<path d="M3 3v18h18"/><path d="M7 15l4-4 3 3 5-6"/>',
    user: '<circle cx="12" cy="8" r="4"/><path d="M4 21v-1a7 7 0 0 1 7-7h2a7 7 0 0 1 7 7v1"/>',
    badge: '<rect x="3" y="5" width="18" height="15" rx="2"/><circle cx="9" cy="11" r="2.5"/><path d="M5.5 17a3.5 3.5 0 0 1 7 0"/><path d="M15 10h4M15 14h3"/><path d="M9 5V3h6v2"/>',
    users: '<circle cx="9" cy="8" r="4"/><path d="M2 21v-1a6 6 0 0 1 6-6h2a6 6 0 0 1 6 6v1"/><path d="M16 3.5a4 4 0 0 1 0 7.5"/><path d="M22 21v-1a5 5 0 0 0-3.5-4.8"/>',
    plus: '<path d="M12 5v14M5 12h14"/>',
    edit: '<path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4 12.5-12.5z"/>',
    trash: '<path d="M3 6h18"/><path d="M8 6V4h8v2"/><path d="M19 6l-1 14H6L5 6"/>',
    search: '<circle cx="11" cy="11" r="7"/><path d="M21 21l-4.3-4.3"/>',
    x: '<path d="M18 6L6 18M6 6l12 12"/>',
    check: '<path d="M20 6L9 17l-5-5"/>',
    alert: '<path d="M10.3 3.9L1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z"/><path d="M12 9v4M12 17h.01"/>',
    info: '<circle cx="12" cy="12" r="10"/><path d="M12 16v-4M12 8h.01"/>',
    logout: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="M16 17l5-5-5-5"/><path d="M21 12H9"/>',
    key: '<circle cx="7.5" cy="15.5" r="4.5"/><path d="M10.7 12.3L21 2M17 6l3 3M15 8l2 2"/>',
    menu: '<path d="M3 6h18M3 12h18M3 18h18"/>',
    down: '<path d="M12 5v14"/><path d="M19 12l-7 7-7-7"/>',
    up: '<path d="M12 19V5"/><path d="M5 12l7-7 7 7"/>',
    clipboard: '<rect x="8" y="2" width="8" height="4" rx="1"/><path d="M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2"/><path d="M9 12l2 2 4-4"/>',
    undo: '<path d="M9 14L4 9l5-5"/><path d="M4 9h11a5 5 0 0 1 0 10h-3"/>',
    file: '<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6"/>',
    pdf: '<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6"/><path d="M8 13h2a1.5 1.5 0 0 1 0 3H8v-5M14 11v5h1a2 2 0 0 0 2-2v-1a2 2 0 0 0-2-2h-1"/>',
    excel: '<rect x="3" y="3" width="18" height="18" rx="2"/><path d="M3 9h18M3 15h18M9 3v18"/>',
    refresh: '<path d="M21 12a9 9 0 1 1-2.6-6.4"/><path d="M21 3v6h-6"/>',
    money: '<rect x="2" y="6" width="20" height="12" rx="2"/><circle cx="12" cy="12" r="3"/><path d="M6 12h.01M18 12h.01"/>',
    layers: '<path d="M12 2l10 5-10 5L2 7l10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/>',
    history: '<path d="M3 3v5h5"/><path d="M3.05 13A9 9 0 1 0 6 5.3L3 8"/><path d="M12 7v5l4 2"/>',
    eye: '<path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8S1 12 1 12z"/><circle cx="12" cy="12" r="3"/>',
    shield: '<path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/><path d="M9 12l2 2 4-4"/>',
    clock: '<circle cx="12" cy="12" r="10"/><path d="M12 6v6l4 2"/>',
    abc: '<path d="M4 20V10l3-6 3 6v10M4 15h6"/><path d="M14 4h4a3 3 0 0 1 0 6h-4zM14 10h5a3 3 0 0 1 0 6h-5z"/>',
  };
  function icone(nome, cls) {
    return '<svg class="ic ' + (cls || "") + '" viewBox="0 0 24 24" aria-hidden="true">' + (ICONES[nome] || "") + "</svg>";
  }

  // ------------------------------------------------------------------ utilidades
  function esc(v) {
    if (v === null || v === undefined) return "";
    return String(v).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  }
  const fmtNum = new Intl.NumberFormat("pt-BR");
  function numero(v) { return v === null || v === undefined || v === "" ? "—" : fmtNum.format(Number(v)); }
  function hojeISO(deslocDias) {
    const d = new Date(new Date().toLocaleString("en-US", { timeZone: "America/Sao_Paulo" }));
    d.setDate(d.getDate() + (deslocDias || 0));
    return d.getFullYear() + "-" + String(d.getMonth() + 1).padStart(2, "0") + "-" + String(d.getDate()).padStart(2, "0");
  }
  function debounce(fn, ms) {
    let t;
    return function () { const a = arguments; clearTimeout(t); t = setTimeout(() => fn.apply(this, a), ms || 300); };
  }
  function $(sel, ctx) { return (ctx || document).querySelector(sel); }
  function $$(sel, ctx) { return Array.from((ctx || document).querySelectorAll(sel)); }
  /** Normaliza texto para busca: minúsculas e sem acentos ("Tecido Algodão" casa com "algodao"). */
  function normalizar(v) {
    return String(v === null || v === undefined ? "" : v).toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");
  }
  /** true se TODAS as palavras digitadas aparecem em algum dos campos. */
  function combina(termo, campos) {
    const palavras = normalizar(termo).split(/\s+/).filter(Boolean);
    if (!palavras.length) return true;
    const alvo = campos.map(normalizar).join(" ");
    return palavras.every((p) => alvo.includes(p));
  }

  function badgeSituacao(s) {
    const mapa = { OK: ["b-green", "Normal"], BAIXO: ["b-amber", "Estoque baixo"], ZERADO: ["b-red", "Zerado"], ACIMA: ["b-blue", "Acima do máximo"], INATIVO: ["b-gray", "Inativo"] };
    const [c, t] = mapa[s] || ["b-gray", s || "—"];
    return '<span class="badge ' + c + '">' + t + "</span>";
  }
  function badgeTipo(t) {
    return t === "ENTRADA"
      ? '<span class="badge b-green">Entrada</span>'
      : '<span class="badge b-red">Saída</span>';
  }

  // ------------------------------------------------------------------ sessão
  function token() { return localStorage.getItem(CHAVE_TOKEN); }
  function usuario() {
    try { return JSON.parse(localStorage.getItem(CHAVE_USUARIO) || "null"); } catch (e) { return null; }
  }
  function salvarSessao(t, u) {
    localStorage.setItem(CHAVE_TOKEN, t);
    localStorage.setItem(CHAVE_USUARIO, JSON.stringify(u));
  }
  function limparSessao() {
    localStorage.removeItem(CHAVE_TOKEN);
    localStorage.removeItem(CHAVE_USUARIO);
    localStorage.removeItem("usuario"); // chave da versão antiga
  }
  function isAdmin() { const u = usuario(); return !!u && (u.perfil || u.tipo) === "ADMIN"; }
  function irParaLogin(motivo) {
    limparSessao();
    location.href = "login.html" + (motivo ? "?motivo=" + motivo : "");
  }

  // ------------------------------------------------------------------ API
  async function api(metodo, url, corpo) {
    const op = { method: metodo, headers: { Accept: "application/json" } };
    const t = token();
    if (t) op.headers.Authorization = "Bearer " + t;
    if (corpo !== undefined) {
      op.headers["Content-Type"] = "application/json";
      op.body = JSON.stringify(corpo);
    }
    let resp;
    try {
      resp = await fetch(url, op);
    } catch (e) {
      throw new Error("Sem conexão com o servidor. Verifique a internet e tente de novo.");
    }
    if (resp.status === 401 && !url.includes("/api/auth/login")) {
      irParaLogin("expirou");
      throw new Error("Sessão expirada.");
    }
    const texto = await resp.text();
    let dados = null;
    if (texto) { try { dados = JSON.parse(texto); } catch (e) { dados = { mensagem: texto }; } }
    if (!resp.ok) {
      const msg = (dados && (dados.erro || dados.message)) || "Erro " + resp.status + " ao processar a requisição.";
      const err = new Error(msg);
      err.status = resp.status;
      throw err;
    }
    return dados;
  }

  /** Baixa um arquivo (PDF/Excel) autenticado e dispara o download no navegador. */
  async function baixar(url, nomePadrao) {
    const resp = await fetch(url, { headers: { Authorization: "Bearer " + token() } });
    if (resp.status === 401) { irParaLogin("expirou"); return; }
    if (!resp.ok) {
      let msg = "Erro ao gerar o arquivo.";
      try { msg = (await resp.json()).erro || msg; } catch (e) { /* sem corpo */ }
      throw new Error(msg);
    }
    const blob = await resp.blob();
    let nome = nomePadrao;
    const cd = resp.headers.get("Content-Disposition") || "";
    const m = /filename\*=UTF-8''([^;]+)/i.exec(cd) || /filename="?([^";]+)"?/i.exec(cd);
    if (m) nome = decodeURIComponent(m[1]);
    const link = document.createElement("a");
    link.href = URL.createObjectURL(blob);
    link.download = nome;
    document.body.appendChild(link);
    link.click();
    setTimeout(() => { URL.revokeObjectURL(link.href); link.remove(); }, 1500);
  }

  function query(obj) {
    const p = new URLSearchParams();
    Object.keys(obj).forEach((k) => {
      const v = obj[k];
      if (v !== null && v !== undefined && v !== "" && v !== false) p.append(k, v);
    });
    const s = p.toString();
    return s ? "?" + s : "";
  }

  // ------------------------------------------------------------------ toasts
  function toast(msg, tipo) {
    let box = $(".toasts");
    if (!box) { box = document.createElement("div"); box.className = "toasts"; document.body.appendChild(box); }
    const el = document.createElement("div");
    const t = tipo || "info";
    el.className = "toast " + t;
    const ic = { success: "check", error: "alert", warning: "alert", info: "info" }[t] || "info";
    el.innerHTML = icone(ic) + "<div>" + esc(msg) + "</div>";
    box.appendChild(el);
    setTimeout(() => { el.style.transition = "opacity .3s"; el.style.opacity = "0"; setTimeout(() => el.remove(), 320); }, t === "error" ? 6500 : 4200);
  }

  // ------------------------------------------------------------------ modais
  function abrirModal(id) {
    const m = document.getElementById(id);
    if (!m) return;
    m.classList.add("open");
    const foco = m.querySelector("input:not([type=hidden]):not([disabled]), select, textarea");
    if (foco) setTimeout(() => foco.focus(), 60);
  }
  function fecharModal(id) {
    const m = document.getElementById(id);
    if (m) m.classList.remove("open");
  }
  document.addEventListener("click", (e) => {
    const f = e.target.closest("[data-fechar]");
    if (f) fecharModal(f.closest(".modal-back").id);
    if (e.target.classList && e.target.classList.contains("modal-back")) e.target.classList.remove("open");
  });
  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") $$(".modal-back.open").forEach((m) => m.classList.remove("open"));
  });

  /** Diálogo de confirmação. Com opcoes.campo pede um texto (ex.: justificativa). Resolve false se cancelar. */
  function confirmar(opcoes) {
    return new Promise((resolve) => {
      const o = Object.assign({ titulo: "Confirmar", mensagem: "", botao: "Confirmar", perigo: false, campo: null }, opcoes);
      let back = document.getElementById("modal-confirmar");
      if (!back) {
        back = document.createElement("div");
        back.className = "modal-back";
        back.id = "modal-confirmar";
        document.body.appendChild(back);
      }
      back.innerHTML =
        '<div class="modal sm"><div class="modal-head"><div><h3>' + esc(o.titulo) + '</h3></div></div>' +
        '<div class="modal-body"><p style="margin:0 0 ' + (o.campo ? "14px" : "0") + '" class="muted">' + o.mensagem + "</p>" +
        (o.campo ? '<div class="field"><label>' + esc(o.campo) + '</label><textarea class="input" id="confirmar-texto" maxlength="200"></textarea></div>' : "") +
        '</div><div class="modal-foot"><button class="btn" data-acao="nao">Cancelar</button>' +
        '<button class="btn ' + (o.perigo ? "btn-danger" : "btn-primary") + '" data-acao="sim">' + esc(o.botao) + "</button></div></div>";
      back.classList.add("open");
      const txt = back.querySelector("#confirmar-texto");
      setTimeout(() => (txt || back.querySelector('[data-acao="sim"]')).focus(), 50);
      const fim = (valor) => { back.classList.remove("open"); back.onclick = null; resolve(valor); };
      back.onclick = (e) => {
        const a = e.target.closest("[data-acao]");
        if (e.target === back) return fim(false);
        if (!a) return;
        if (a.dataset.acao === "nao") return fim(false);
        if (txt) {
          if (txt.value.trim().length < 5) { toast("Escreva pelo menos 5 caracteres.", "warning"); txt.focus(); return; }
          return fim(txt.value.trim());
        }
        fim(true);
      };
    });
  }

  /** Coloca o botão em estado "carregando" durante a ação. */
  async function comCarregamento(botao, acao) {
    const original = botao ? botao.innerHTML : null;
    if (botao) { botao.disabled = true; botao.innerHTML = '<span class="spinner" style="width:15px;height:15px;border-width:2px"></span> Aguarde...'; }
    try { return await acao(); } finally {
      if (botao) { botao.disabled = false; botao.innerHTML = original; }
    }
  }

  // ------------------------------------------------------------------ layout
  const MENU = [
    { grupo: "Operação" },
    { id: "dashboard", rotulo: "Painel", icone: "dashboard", href: "dashboard.html" },
    { id: "movimentacoes", rotulo: "Movimentações", icone: "move", href: "movimentacoes.html" },
    { id: "produtos", rotulo: "Produtos", icone: "box", href: "produtos.html" },
    { id: "fornecedores", rotulo: "Fornecedores", icone: "truck", href: "fornecedores.html" },
    { id: "relatorios", rotulo: "Relatórios", icone: "chart", href: "relatorios.html" },
    { grupo: "Administração", admin: true },
    { id: "usuarios", rotulo: "Usuários", icone: "users", href: "usuarios.html", admin: true },
  ];

  function montarLayout() {
    const body = document.body;
    const pagina = body.dataset.page;
    const u = usuario();
    const conteudo = $(".page-content");

    const nav = MENU.filter((i) => !i.admin || isAdmin()).map((i) =>
      i.grupo ? '<div class="nav-title">' + i.grupo + "</div>"
        : '<a href="' + i.href + '" class="' + (i.id === pagina ? "active" : "") + '">' + icone(i.icone) + "<span>" + i.rotulo + "</span></a>"
    ).join("");

    const iniciais = (u && (u.nome || u.codigo) || "?").split(/[\s._-]+/).filter(Boolean).slice(0, 2).map((p) => p[0].toUpperCase()).join("");

    const app = document.createElement("div");
    app.className = "app";
    app.innerHTML =
      '<aside class="sidebar"><div class="brand"><div class="brand-logo">TS</div><div><b>TecnoStock</b><span>Gestão de estoque</span></div></div>' +
      '<nav class="nav">' + nav + '</nav><div class="sidebar-foot">TecnoStock v2.0<br>Horário de Brasília</div></aside>' +
      '<div class="main"><header class="topbar">' +
      '<button class="icon-btn menu-btn" id="btn-menu" aria-label="Menu">' + icone("menu") + "</button>" +
      '<div class="topbar-title"><h1>' + esc(body.dataset.titulo || "") + "</h1><p>" + esc(body.dataset.subtitulo || "") + "</p></div>" +
      '<div class="topbar-right"><div class="clock"><b id="relogio-hora">--:--:--</b><span id="relogio-data"></span></div>' +
      '<div class="user-btn" id="btn-usuario" role="button" tabindex="0"><div class="avatar">' + esc(iniciais) + '</div><div class="who"><b>' +
      esc(u ? u.nome || u.codigo : "") + "</b><span>" + esc(u ? u.perfilDescricao || u.perfil : "") + "</span></div>" +
      '<div class="dropdown" id="menu-usuario"><button data-acao="senha">' + icone("key") + "Alterar minha senha</button>" +
      '<button data-acao="sair" class="danger">' + icone("logout") + "Sair do sistema</button></div></button></div></header>" +
      '<main class="content"></main></div>';
    body.insertBefore(app, body.firstChild);
    $(".content", app).appendChild(conteudo);

    $("#btn-menu").addEventListener("click", () => body.classList.toggle("menu-open"));
    $("#btn-usuario").addEventListener("click", (e) => {
      const menu = $("#menu-usuario");
      const a = e.target.closest("[data-acao]");
      if (a) {
        menu.classList.remove("open");
        if (a.dataset.acao === "sair") sair();
        if (a.dataset.acao === "senha") alterarSenha();
        return;
      }
      menu.classList.toggle("open");
    });
    document.addEventListener("click", (e) => {
      if (!e.target.closest("#btn-usuario")) $("#menu-usuario").classList.remove("open");
      if (!e.target.closest(".sidebar") && !e.target.closest("#btn-menu")) body.classList.remove("menu-open");
    });

    const relogio = () => {
      const agora = new Date();
      $("#relogio-hora").textContent = agora.toLocaleTimeString("pt-BR", { timeZone: "America/Sao_Paulo" });
      $("#relogio-data").textContent = agora.toLocaleDateString("pt-BR", { timeZone: "America/Sao_Paulo", weekday: "short", day: "2-digit", month: "short", year: "numeric" });
    };
    relogio();
    setInterval(relogio, 1000);
  }

  async function sair() {
    try { await api("POST", "/api/auth/logout"); } catch (e) { /* já expirada */ }
    irParaLogin("saiu");
  }

  function alterarSenha() {
    let back = document.getElementById("modal-senha");
    if (!back) {
      back = document.createElement("div");
      back.className = "modal-back";
      back.id = "modal-senha";
      back.innerHTML =
        '<div class="modal sm"><div class="modal-head"><div><h3>Alterar minha senha</h3><p>Mínimo de 6 caracteres, com letras e números.</p></div>' +
        '<button class="icon-btn" data-fechar>' + icone("x") + "</button></div>" +
        '<form class="modal-body" id="form-senha"><div class="field" style="margin-bottom:14px"><label>Senha atual</label><input type="password" class="input" name="atual" autocomplete="current-password" required></div>' +
        '<div class="field" style="margin-bottom:14px"><label>Nova senha</label><input type="password" class="input" name="nova" autocomplete="new-password" required></div>' +
        '<div class="field"><label>Confirmar nova senha</label><input type="password" class="input" name="confirma" autocomplete="new-password" required></div></form>' +
        '<div class="modal-foot"><button class="btn" data-fechar>Cancelar</button><button class="btn btn-primary" id="btn-salvar-senha">Salvar senha</button></div></div>';
      document.body.appendChild(back);
      $("#btn-salvar-senha").addEventListener("click", async (e) => {
        const f = $("#form-senha");
        if (f.nova.value !== f.confirma.value) return toast("A confirmação não confere com a nova senha.", "warning");
        try {
          await comCarregamento(e.currentTarget, () => api("PUT", "/api/auth/senha", { senhaAtual: f.atual.value, novaSenha: f.nova.value }));
          toast("Senha alterada. Entre novamente.", "success");
          setTimeout(() => irParaLogin("senha"), 1200);
        } catch (err) { toast(err.message, "error"); }
      });
    }
    $("#form-senha").reset();
    abrirModal("modal-senha");
  }

  // ------------------------------------------------------------------ inicialização
  const filaProntos = [];
  let pronto = false;
  function quandoPronto(fn) { if (pronto) fn(); else filaProntos.push(fn); }

  async function iniciar() {
    const body = document.body;
    if (body.dataset.page === "login") return;
    if (!token()) return irParaLogin();
    if (body.dataset.admin === "true" && !isAdmin()) { location.href = "dashboard.html"; return; }
    montarLayout();
    try {
      const eu = await api("GET", "/api/auth/eu"); // valida o token e atualiza nome/perfil
      localStorage.setItem(CHAVE_USUARIO, JSON.stringify(eu));
    } catch (e) { if (e.status === 401) return; }
    pronto = true;
    filaProntos.forEach((fn) => { try { fn(); } catch (e) { console.error(e); } });
  }
  document.addEventListener("DOMContentLoaded", iniciar);

  window.TS = {
    api, baixar, query, toast, confirmar, abrirModal, fecharModal, comCarregamento, quandoPronto,
    esc, numero, normalizar, combina, hojeISO, debounce, icone, badgeSituacao, badgeTipo, $, $$,
    usuario, isAdmin, salvarSessao, limparSessao,
  };
})();
