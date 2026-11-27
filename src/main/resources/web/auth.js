/** Agenda: mostra o usuário logado e trata o botão Sair. */
(() => {
  "use strict";
  const label = document.getElementById("auth-user");
  const logout = document.getElementById("logout");

  fetch("/api/auth/me", { cache: "no-store" })
    .then(async (response) => {
      if (response.status === 401) { window.location.replace("/login.html"); return; }
      if (response.ok) label.textContent = `● ${(await response.json()).nome}`;
    })
    .catch(() => {});

  logout.addEventListener("click", async () => {
    try { await fetch("/api/auth/logout", { method: "POST", cache: "no-store" }); }
    finally { window.location.replace("/login.html"); }
  });
})();
