/* Painel de controle — somente quantidades */
(function () {
  const { api, $, esc, numero, icone, toast, quandoPronto, usuario } = window.TS;
  let graficoSerie = null, graficoCategoria = null;

  $("#btn-atualizar").innerHTML = icone("refresh") + "Atualizar";
  $("#btn-atualizar").addEventListener("click", carregar);
  $("#h-entrada").innerHTML = icone("down") + "Registrar entrada";
  $("#h-saida").innerHTML = icone("up") + "Registrar saída";
  $("#h-rel").innerHTML = icone("pdf") + "Gerar relatório";

  function kpi(cor, ic, rotulo, valor, sub) {
    return '<div class="card kpi" style="color:' + ({ blue: "#1d4ed8", green: "#059669", amber: "#d97706", red: "#dc2626" }[cor]) + '">' +
      '<div class="kpi-ic ' + cor + '">' + icone(ic) + '</div><div style="color:var(--text)"><div class="kpi-label">' + rotulo +
      '</div><div class="kpi-value">' + valor + '</div><div class="kpi-sub">' + sub + "</div></div></div>";
  }
  function vazio(texto) {
    return '<li><div class="grow muted small" style="text-align:center;padding:14px 0">' + esc(texto) + "</div></li>";
  }

  async function carregar() {
    const btn = $("#btn-atualizar");
    btn.disabled = true;
    try {
      const d = await api("GET", "/api/dashboard");
      const i = d.indicadores;
      const alertas = i.estoqueBaixo + i.zerados;
      $("#hero-sub").textContent = alertas > 0
        ? alertas + " produto(s) precisam de reposição • " + numero(i.lancamentosHoje) + " lançamento(s) hoje"
        : "Estoque em dia • " + numero(i.lancamentosHoje) + " lançamento(s) hoje";
      $("#kpis").innerHTML =
        kpi("blue", "box", "Produtos ativos", numero(i.produtosAtivos), numero(i.unidades) + " unidades em estoque") +
        kpi(alertas > 0 ? "amber" : "green", "alert", "Precisam de reposição", numero(alertas),
          numero(i.estoqueBaixo) + " baixo(s) • " + numero(i.zerados) + " zerado(s)" + (i.acimaMaximo ? " • " + i.acimaMaximo + " acima do máx." : "")) +
        kpi("green", "down", "Entradas no mês", numero(i.entradasMes), "Hoje: +" + numero(i.entradasHoje) + " unidades") +
        kpi("red", "up", "Saídas no mês", numero(i.saidasMes), "Hoje: −" + numero(i.saidasHoje) + " unidades • " + numero(i.lancamentosMes) + " lançamentos");
      $("#atualizado").textContent = "Atualizado às " + d.atualizadoEm.split(" ")[1];

      desenharSerie(d.serie30Dias);
      desenharCategorias(d.unidadesPorFornecedor);

      $("#alertas").innerHTML = d.alertas.length ? d.alertas.map((p) => {
        const cor = p.situacao === "ZERADO" ? "#dc2626" : p.situacao === "ACIMA" ? "#2563eb" : "#d97706";
        const regra = p.situacao === "ACIMA" ? "máximo " + numero(p.estoqueMaximo) : "mínimo " + numero(p.estoqueMinimo);
        return '<li><span class="dot" style="background:' + cor + '"></span><div class="grow"><b>' + esc(p.nome) +
          '</b><span class="small muted">' + esc(p.fornecedorNome || "Sem fornecedor") + " • " + regra + '</span></div><div class="right"><b>' +
          numero(p.quantidadeEstoque) + '</b><div class="small muted">em estoque</div></div></li>';
      }).join("") : vazio("Nenhum produto fora dos níveis. Tudo certo!");

      const max = Math.max(1, ...d.maisMovimentados.map((r) => r.quantidade));
      $("#ranking").innerHTML = d.maisMovimentados.length ? d.maisMovimentados.map((r, idx) =>
        '<li><span class="tag">' + (idx + 1) + 'º</span><div class="grow"><b>' + esc(r.nome) + '</b><div style="height:6px;background:#eef2f7;border-radius:9px;margin-top:6px">' +
        '<div style="height:6px;border-radius:9px;background:linear-gradient(90deg,#60a5fa,#1d4ed8);width:' + Math.round((r.quantidade / max) * 100) + '%"></div></div></div>' +
        '<div class="right"><b>' + numero(r.quantidade) + '</b><div class="small muted">unidades</div></div></li>').join("")
        : vazio("Nenhuma saída registrada nos últimos 30 dias.");

      $("#ultimas").innerHTML = d.ultimas.length ? d.ultimas.slice(0, 7).map((m) =>
        '<li><span class="kpi-ic ' + (m.tipo === "ENTRADA" ? "green" : "red") + '" style="width:32px;height:32px;border-radius:9px">' +
        icone(m.tipo === "ENTRADA" ? "down" : "up") + '</span><div class="grow"><b>' + esc(m.nomeProduto) + '</b><span class="small muted">' +
        esc(m.dataFormatada) + " • " + esc(m.usuario) + '</span></div><div class="right"><b style="color:' + (m.tipo === "ENTRADA" ? "#059669" : "#dc2626") + '">' +
        (m.tipo === "ENTRADA" ? "+" : "−") + numero(m.quantidade) + '</b><div class="small muted">' + esc(m.tipoDescricao) + "</div></div></li>").join("")
        : vazio("Nenhuma movimentação registrada ainda.");
    } catch (e) {
      toast(e.message, "error");
    } finally {
      btn.disabled = false;
    }
  }

  const fonte = { family: "Inter, system-ui, sans-serif", size: 11.5 };

  function desenharSerie(serie) {
    if (typeof Chart === "undefined") return;
    const dados = {
      labels: serie.map((p) => p.dia),
      datasets: [
        { label: "Entradas", data: serie.map((p) => p.entradas), backgroundColor: "#10b981", borderRadius: 5, maxBarThickness: 14 },
        { label: "Saídas", data: serie.map((p) => p.saidas), backgroundColor: "#f43f5e", borderRadius: 5, maxBarThickness: 14 },
      ],
    };
    if (graficoSerie) { graficoSerie.data = dados; graficoSerie.update(); return; }
    graficoSerie = new Chart($("#grafico-serie"), {
      type: "bar", data: dados,
      options: {
        responsive: true, maintainAspectRatio: false, interaction: { mode: "index", intersect: false },
        plugins: { legend: { position: "top", align: "end", labels: { boxWidth: 10, boxHeight: 10, font: fonte } } },
        scales: {
          x: { grid: { display: false }, ticks: { font: fonte, maxRotation: 0, autoSkipPadding: 12 } },
          y: { beginAtZero: true, grid: { color: "#eef2f7" }, ticks: { font: fonte, precision: 0 } },
        },
      },
    });
  }

  function desenharCategorias(cats) {
    if (typeof Chart === "undefined") return;
    const cores = ["#1d4ed8", "#3b82f6", "#10b981", "#f59e0b", "#8b5cf6", "#ec4899", "#14b8a6", "#64748b"];
    const top = cats.slice(0, 7);
    const resto = cats.slice(7).reduce((s, c) => s + Number(c.quantidade), 0);
    if (resto > 0) top.push({ nome: "Outras", quantidade: resto });
    const dados = {
      labels: top.map((c) => c.nome),
      datasets: [{ data: top.map((c) => Number(c.quantidade)), backgroundColor: cores, borderWidth: 2, borderColor: "#fff" }],
    };
    if (graficoCategoria) { graficoCategoria.data = dados; graficoCategoria.update(); return; }
    graficoCategoria = new Chart($("#grafico-categoria"), {
      type: "doughnut", data: dados,
      options: {
        responsive: true, maintainAspectRatio: false, cutout: "64%",
        plugins: {
          legend: { position: "bottom", labels: { boxWidth: 10, boxHeight: 10, font: fonte, padding: 12 } },
          tooltip: { callbacks: { label: (c) => " " + c.label + ": " + numero(c.raw) + " unidades" } },
        },
      },
    });
  }

  quandoPronto(() => {
    const u = usuario();
    const h = Number(new Date().toLocaleString("en-US", { timeZone: "America/Sao_Paulo", hour: "numeric", hour12: false }));
    const nome = u ? (u.nome || u.codigo).split(" ")[0] : "";
    $("#saudacao").textContent = (h < 12 ? "Bom dia" : h < 18 ? "Boa tarde" : "Boa noite") + (nome ? ", " + nome : "") + "!";
    carregar();
    setInterval(carregar, 60000);
  });
})();
