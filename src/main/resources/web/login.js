/** Tela de login/cadastro. Fala somente com /api/auth/*. */
(() => {
  "use strict";
  const $ = (id) => document.getElementById(id);
  let mode = "login";
  let busy = false;

  // Se já houver sessão válida, vai direto para a agenda.
  fetch("/api/auth/me", { cache: "no-store" })
    .then((r) => { if (r.ok) window.location.replace("/"); })
    .catch(() => {});

  function showError(message) {
    const box = $("auth-error");
    box.textContent = message || "";
    box.hidden = !message;
  }

  function setMode(next) {
    mode = next;
    document.querySelectorAll(".auth-tab").forEach((tab) =>
      tab.classList.toggle("active", tab.dataset.mode === mode));
    const cadastro = mode === "cadastro";
    $("nome-field").hidden = !cadastro;
    $("auth-hint").hidden = !cadastro;
    $("auth-submit").textContent = cadastro ? "Criar conta e entrar" : "Entrar";
    $("senha").autocomplete = cadastro ? "new-password" : "current-password";
    showError("");
  }

  document.querySelectorAll(".auth-tab").forEach((tab) =>
    tab.addEventListener("click", () => setMode(tab.dataset.mode)));

  $("auth-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    if (busy) return;
    busy = true;
    $("auth-submit").disabled = true;
    showError("");
    const body = new URLSearchParams({ login: $("login").value, senha: $("senha").value });
    if (mode === "cadastro") body.set("nome", $("nome").value);
    try {
      const response = await fetch(`/api/auth/${mode}`, { method: "POST", body, cache: "no-store" });
      let data = {};
      try { data = await response.json(); } catch { /* resposta sem corpo */ }
      if (!response.ok) throw new Error(data.mensagem || "Não foi possível concluir. Tente novamente.");
      window.location.replace("/");
    } catch (error) {
      showError(error instanceof TypeError
        ? "Não foi possível acessar o servidor. Verifique se o Java está executando."
        : error.message);
    } finally {
      busy = false;
      $("auth-submit").disabled = false;
    }
  });
})();
