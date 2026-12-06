/* Tela de login */
(function () {
  const { $, icone, api, salvarSessao, limparSessao, esc } = window.TS;

  $("#g-user").insertAdjacentHTML("afterbegin", icone("users"));
  $("#g-pass").insertAdjacentHTML("afterbegin", icone("key"));
  $("#beneficios").innerHTML = [
    ["shield", "Acesso por perfil: administrador e funcionário"],
    ["history", "Histórico imutável com estorno auditável"],
    ["chart", "Painel em tempo real com alertas de reposição"],
    ["pdf", "Relatórios do banco em PDF e Excel"],
  ].map(([i, t]) => "<li>" + icone(i) + esc(t) + "</li>").join("");

  const motivo = new URLSearchParams(location.search).get("motivo");
  const avisos = {
    expirou: ["alert-warning", "Sua sessão expirou. Entre novamente."],
    saiu: ["alert-info", "Você saiu do sistema com segurança."],
    senha: ["alert-info", "Senha alterada. Entre com a nova senha."],
  };
  if (avisos[motivo]) mostrarAviso(avisos[motivo][0], avisos[motivo][1]);

  // Já logado? vai direto para o painel
  if (localStorage.getItem("ts_token") && !motivo) {
    api("GET", "/api/auth/eu").then(() => (location.href = "dashboard.html")).catch(() => limparSessao());
  }

  function mostrarAviso(classe, texto) {
    $("#aviso").innerHTML = '<div class="alert ' + classe + '" style="margin-bottom:16px">' + icone("info") + "<div>" + esc(texto) + "</div></div>";
  }

  $("#form-login").addEventListener("submit", async (e) => {
    e.preventDefault();
    const btn = $("#btn-entrar");
    btn.disabled = true;
    btn.innerHTML = '<span class="spinner" style="width:16px;height:16px;border-width:2px;border-color:rgba(255,255,255,.35);border-top-color:#fff"></span> Entrando...';
    try {
      const r = await api("POST", "/api/auth/login", { codigo: $("#codigo").value.trim(), senha: $("#senha").value });
      salvarSessao(r.token, r.usuario);
      location.href = "dashboard.html";
    } catch (err) {
      mostrarAviso("alert-danger", err.message);
      $("#senha").value = "";
      $("#senha").focus();
      btn.disabled = false;
      btn.textContent = "Entrar";
    }
  });
})();
