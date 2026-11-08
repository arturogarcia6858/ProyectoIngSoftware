/**
 * MOTOR SPA CONTEXTUAL + MODALES DE SISTEMA + ADAPTACIÓN MÓVIL AUTOMÁTICA
 * (Offcanvas Sidebar + Transformación automática de Tablas a Tarjetas en Móvil)
 */
(function () {
  if (window.__HotelSpaInitialized) return;
  window.__HotelSpaInitialized = true;

  // =========================================================================
  // 1. CONTROL DEL MENÚ LATERAL DESLIZABLE (OFFCANVAS) EN MÓVIL
  // =========================================================================
// =========================================================================
  // 1. CONTROL DEL MENÚ HAMBURGUESA Y BOTÓN FLOTANTE FIJO EN ESQUINA INFERIOR
  // =========================================================================
  window.toggleMobileSidebar = function () {
    const sidebar = document.querySelector(".app-body > aside");
    const backdrop = document.getElementById("mobileSidebarBackdrop");
    if (!sidebar) return;

    const isOpen = sidebar.classList.toggle("mobile-open");
    if (backdrop) backdrop.classList.toggle("show", isOpen);
    document.body.classList.toggle("menu-movil-abierto", isOpen);
  };

  window.closeMobileSidebar = function () {
    const sidebar = document.querySelector(".app-body > aside");
    const backdrop = document.getElementById("mobileSidebarBackdrop");
    if (sidebar) sidebar.classList.remove("mobile-open");
    if (backdrop) backdrop.classList.remove("show");
    document.body.classList.remove("menu-movil-abierto");
  };

  window.anclarBotonChatEnEsquina = function () {
    const pathname = window.location.pathname;
    const esAdmin = pathname.startsWith("/administracion");
    const esRecepcion = pathname.startsWith("/recepcion");
    const esCliente = pathname.startsWith("/cliente");
    const esGerencia = pathname.startsWith("/gerencia");
    const enChat = pathname.includes("/asistente/chat");

    document.body.classList.toggle("en-vista-chat", enChat);

    document
      .querySelectorAll(".app-body .btn-ai-fullbot, .main-card .btn-ai-fullbot, .boton-luchito-pantalla")
      .forEach((btnInterno) => btnInterno.remove());

    if (!esAdmin && !esRecepcion && !esCliente &&!esGerencia) return;

    // 2. Crear o reutilizar el dibujo flotante puro directamente en el <body>
    let botonGlobal = document.getElementById("btnLuchitoGlobalBody");
    if (!botonGlobal) {
      botonGlobal = document.createElement("a");
      botonGlobal.id = "btnLuchitoGlobalBody";
      botonGlobal.className = "boton-luchito-fijo-global";
      botonGlobal.title = "Asistente IA Luchito";
      botonGlobal.setAttribute("aria-label", "Abrir asistente IA Luchito");

      botonGlobal.innerHTML = `
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 260 230" class="luchito-pure-svg" role="img" aria-hidden="true">
          <!-- 1. Sombra de levitación en el piso -->
          <ellipse class="bot-ground-shadow" cx="130" cy="212" rx="52" ry="9" />

          <!-- 2. Globo de mensaje izquierdo con puntos animados -->
          <g class="bot-chat-bubble">
            <path
              class="bubble-shape"
              d="M 28 78 H 66 A 14 14 0 0 1 80 92 V 108 A 14 14 0 0 1 66 122 H 58 L 70 135 L 44 122 H 28 A 14 14 0 0 1 14 108 V 92 A 14 14 0 0 1 28 78 Z"
            />
            <circle class="typing-dot dot-1" cx="33" cy="100" r="4" />
            <circle class="typing-dot dot-2" cx="47" cy="100" r="4" />
            <circle class="typing-dot dot-3" cx="61" cy="100" r="4" />
          </g>

          <!-- 3. Cuerpo completo del Robot (Levita suavemente) -->
          <g class="bot-character-body">
            <!-- Antena superior -->
            <line class="bot-stroke" x1="130" y1="54" x2="130" y2="30" />
            <circle class="bot-antenna-tip" cx="130" cy="22" r="9" />

            <!-- Orejeras laterales -->
            <rect class="bot-ear" x="72" y="84" width="14" height="34" rx="7" />
            <rect class="bot-ear" x="174" y="84" width="14" height="34" rx="7" />

            <!-- Brazos y manos -->
            <path class="bot-arm" d="M 96 142 C 74 150, 66 168, 74 182 C 80 190, 92 186, 95 174" />
            <circle class="bot-hand" cx="77" cy="179" r="9" />

            <path class="bot-arm" d="M 164 142 C 186 150, 194 168, 186 182 C 180 190, 168 186, 165 174" />
            <circle class="bot-hand" cx="183" cy="179" r="9" />

            <!-- Torso redondeado -->
            <path
              class="bot-torso"
              d="M 94 136 H 166 C 174 156, 172 186, 154 196 C 140 202, 120 202, 106 196 C 88 186, 86 156, 94 136 Z"
            />
            <!-- Placa del pecho -->
            <rect class="bot-chest-badge" x="113" y="156" width="34" height="14" rx="4" />

            <!-- Cabeza principal -->
            <rect class="bot-head-shell" x="82" y="54" width="96" height="82" rx="38" />

            <!-- Pantalla facial oscura -->
            <rect class="bot-visor" x="94" y="68" width="72" height="54" rx="24" />

            <!-- Ojos (Parpadean) y Sonrisa -->
            <circle class="bot-eye-glow" cx="114" cy="93" r="6.5" />
            <circle class="bot-eye-glow" cx="146" cy="93" r="6.5" />
            <path class="bot-mouth" d="M 122 106 Q 130 113 138 106" />
          </g>

          <!-- 4. Estrellitas de IA (Reemplazan al engrane en el lado derecho) -->
          <g class="bot-ai-sparkles">
            <!-- Estrella principal grande -->
            <path
              class="ai-star star-lg"
              d="M 214 114 C 218 131, 223 136, 240 140 C 223 144, 218 149, 214 166 C 210 149, 205 144, 188 140 C 205 136, 210 131, 214 114 Z"
            />
            <!-- Estrella mediana superior -->
            <path
              class="ai-star star-md"
              d="M 234 78 C 236 87, 239 90, 248 92 C 239 94, 236 97, 234 106 C 232 97, 229 94, 220 92 C 229 90, 232 87, 234 78 Z"
            />
            <!-- Estrella pequeña izquierda -->
            <path
              class="ai-star star-sm"
              d="M 198 86 C 199.5 92, 201.5 94, 208 95.5 C 201.5 97, 199.5 99, 198 105 C 196.5 99, 194.5 97, 188 95.5 C 194.5 94, 196.5 92, 198 86 Z"
            />
          </g>
        </svg>
      `;
      document.body.appendChild(botonGlobal);
    }

    botonGlobal.href = esAdmin
      ? "/administracion/asistente/chat"
      : esRecepcion
      ? "/recepcion/asistente/chat"
      :esGerencia
      ?"/gerencia/asistente/chat/"
      : "/cliente/asistente/chat";
  };

  // =========================================================================
  // 2. INYECTOR AUTOMÁTICO DE ETIQUETAS (data-label) PARA TABLAS → TARJETAS
  // =========================================================================
  window.prepararTablasResponsivas = function (root = document) {
    root.querySelectorAll("table.table").forEach((table) => {
      const headers = Array.from(table.querySelectorAll("thead th")).map((th) =>
        th.textContent.trim()
      );
      if (headers.length === 0) return;

      table.querySelectorAll("tbody tr").forEach((tr) => {
        const cells = tr.querySelectorAll("td");
        // Si es la fila de mensaje vacío (con colspan), la marcamos como tal
        if (cells.length === 1 && cells[0].hasAttribute("colspan")) {
          tr.classList.add("empty-table-row");
          return;
        }
        cells.forEach((td, idx) => {
          if (headers[idx] && !td.hasAttribute("data-label")) {
            td.setAttribute("data-label", headers[idx]);
          }
        });
      });
    });
  };

  // =========================================================================
  // 3. MODALES GLOBALES DEL SISTEMA (REEMPLAZA CONFIRM Y ALERT DEL NAVEGADOR)
  // =========================================================================
  window.confirmarSistema = function (mensaje, titulo = "Confirmar eliminación") {
    return new Promise((resolve) => {
      const modalEl = document.getElementById("systemConfirmModal");
      if (!modalEl || typeof bootstrap === "undefined") {
        resolve(window.confirm(mensaje));
        return;
      }

      document.getElementById("sysConfirmTitle").textContent = titulo;
      document.getElementById("sysConfirmMessage").textContent = mensaje;

      const acceptBtn = document.getElementById("sysConfirmAcceptBtn");
      const bsModal = bootstrap.Modal.getOrCreateInstance(modalEl);

      let resolved = false;

      const onAccept = () => {
        resolved = true;
        bsModal.hide();
        resolve(true);
      };

      const onHidden = () => {
        acceptBtn.removeEventListener("click", onAccept);
        modalEl.removeEventListener("hidden.bs.modal", onHidden);
        if (!resolved) resolve(false);
      };

      acceptBtn.addEventListener("click", onAccept, { once: true });
      modalEl.addEventListener("hidden.bs.modal", onHidden, { once: true });

      bsModal.show();
    });
  };

  window.alert = function (mensaje) {
    const modalEl = document.getElementById("systemAlertModal");
    if (!modalEl || typeof bootstrap === "undefined") return;
    document.getElementById("sysAlertMessage").textContent = mensaje;
    bootstrap.Modal.getOrCreateInstance(modalEl).show();
  };

  // CÓDIGO CORREGIDO EN spa-router.js
  function upgradeConfirmAttributes(root = document) {
    root.querySelectorAll("[onclick*='confirm(']").forEach((el) => {
      const rawOnclick = el.getAttribute("onclick") || "";
      // Soporta saltos de línea y la coma final (trailing comma) que agrega Prettier
      const match = rawOnclick.match(/confirm\(\s*['"]([^'"]+)['"]\s*,?\s*\)/);
      if (match && match[1]) {
        el.setAttribute("data-confirm-msg", match[1].trim());
        el.removeAttribute("onclick");
      }
    });
  }

  // =========================================================================
  // 4. NAVEGACIÓN FLUIDA SPA ENTRE VISTAS DEL MISMO ROL
  // =========================================================================
  let progressBar = document.getElementById("spaProgressBar");
  if (!progressBar) {
    progressBar = document.createElement("div");
    progressBar.id = "spaProgressBar";
    document.body.prepend(progressBar);
  }

  function startProgress() {
    progressBar.style.opacity = "1";
    progressBar.style.width = "65%";
  }

  function finishProgress() {
    progressBar.style.width = "100%";
    setTimeout(() => {
      progressBar.style.opacity = "0";
      setTimeout(() => (progressBar.style.width = "0%"), 250);
    }, 180);
  }

  function getContextPrefix(pathname) {
    if (pathname.startsWith("/administracion")) return "/administracion";
    if (pathname.startsWith("/recepcion")) return "/recepcion";
    if (pathname.startsWith("/cliente")) return "/cliente";
    if (pathname.startsWith("/gerencia")) return "/gerencia";
    return null;
  }

  function updateSidebarActiveState(targetUrl) {
    const urlObj = new URL(targetUrl, window.location.origin);
    const currentPath = urlObj.pathname;
    document.querySelectorAll("aside .nav-btn").forEach((link) => {
      const href = link.getAttribute("href");
      if (!href) return;
      const linkPath = new URL(href, window.location.origin).pathname;
      link.classList.toggle("active", currentPath === linkPath);
    });
  }

  function executeInlineScripts(container) {
    container.querySelectorAll("script").forEach((oldScript) => {
      if (
        oldScript.src &&
        (oldScript.src.includes("spa-router.js") ||
          oldScript.src.includes("bootstrap.bundle"))
      )
        return;
      const newScript = document.createElement("script");
      Array.from(oldScript.attributes).forEach((attr) =>
        newScript.setAttribute(attr.name, attr.value)
      );
      newScript.textContent = oldScript.textContent;
      oldScript.parentNode.replaceChild(newScript, oldScript);
    });
  }

  async function navigateWithinContext(url, options = {}, pushState = true) {
    try {
      document.querySelectorAll(".modal.show").forEach((m) => {
        if (typeof bootstrap !== "undefined") {
          const inst = bootstrap.Modal.getInstance(m);
          if (inst) inst.hide();
        }
        m.classList.remove("show");
      });
      document.querySelectorAll(".modal-backdrop").forEach((b) => b.remove());
      document.body.classList.remove("modal-open");
      document.body.style.removeProperty("overflow");
      document.body.style.removeProperty("padding-right");

      window.closeMobileSidebar();
      startProgress();
      window.closeMobileSidebar();
      startProgress();

      const response = await fetch(url, {
        ...options,
        headers: { "X-Requested-With": "HotelSPA", ...(options.headers || {}) },
      });

      if (response.redirected) {
        const finalUrl = new URL(response.url);
        if (
          getContextPrefix(window.location.pathname) !==
          getContextPrefix(finalUrl.pathname)
        ) {
          window.location.href = response.url;
          return;
        }
        url = response.url;
      }

      const htmlText = await response.text();
      const newDoc = new DOMParser().parseFromString(htmlText, "text/html");
      const newAppBody = newDoc.querySelector(".app-body");
      const currentAppBody = document.querySelector(".app-body");

      if (!newAppBody || !currentAppBody) {
        window.location.href = url;
        return;
      }

      if (newDoc.title) document.title = newDoc.title;

      const currentHasAdminSidebar =
        currentAppBody.querySelector("aside:not(.chat-sidebar)") !== null;
      const newHasAdminSidebar =
        newAppBody.querySelector("aside:not(.chat-sidebar)") !== null;

      if (currentHasAdminSidebar && newHasAdminSidebar) {
        const currentMainEl = currentAppBody.querySelector("main");
        const newMainEl = newAppBody.querySelector("main");
        currentMainEl.innerHTML = newMainEl.innerHTML;
        currentMainEl.className = newMainEl.className + " spa-view-enter";
      } else {
        currentAppBody.innerHTML = newAppBody.innerHTML;
      }

      if (pushState) window.history.pushState({ spaUrl: url }, "", url);

      updateSidebarActiveState(url);
      upgradeConfirmAttributes(currentAppBody);
      window.prepararTablasResponsivas(currentAppBody);
      window.prepararTablasResponsivas(currentAppBody);
      window.anclarBotonChatEnEsquina();
      

      newDoc.querySelectorAll("body > script").forEach((script) => {
        if (
          script.src &&
          (script.src.includes("bootstrap") || script.src.includes("spa-router"))
        )
          return;
        const s = document.createElement("script");
        s.textContent = script.textContent;
        document.body.appendChild(s);
        s.remove();
      });

      executeInlineScripts(currentAppBody);
      window.scrollTo({ top: 0, behavior: "smooth" });
      finishProgress();
    } catch (err) {
      window.location.href = url;
    }
  }

  document.addEventListener(
    "click",
    async function (e) {
      upgradeConfirmAttributes(document);

      // Si en móvil tocan una conversación de la barra lateral del chat, cerramos el drawer
      if (window.innerWidth < 992 && e.target.closest("#chatList .chat-history-item, .btn-nuevo-chat")) {
        setTimeout(() => window.closeMobileSidebar(), 150);
      }

      const link = e.target.closest("a[href]");
      if (!link) return;
      if (
        link.target === "_blank" ||
        link.hasAttribute("download") ||
        e.ctrlKey ||
        e.metaKey
      )
        return;

      const rawHref = link.getAttribute("href");
      if (!rawHref || rawHref.startsWith("#") || rawHref.startsWith("javascript:"))
        return;

      const confirmMsg = link.getAttribute("data-confirm-msg");
      if (confirmMsg) {
        e.preventDefault();
        e.stopPropagation();
        const aceptado = await window.confirmarSistema(confirmMsg);
        if (!aceptado) return;

        const targetUrl = new URL(rawHref, window.location.origin);
        const currentContext = getContextPrefix(window.location.pathname);
        const targetContext = getContextPrefix(targetUrl.pathname);

        if (currentContext && currentContext === targetContext) {
          navigateWithinContext(targetUrl.href);
        } else {
          window.location.href = targetUrl.href;
        }
        return;
      }

      const targetUrl = new URL(rawHref, window.location.origin);
      if (targetUrl.origin !== window.location.origin) return;

      const currentContext = getContextPrefix(window.location.pathname);
      const targetContext = getContextPrefix(targetUrl.pathname);

      if (currentContext && currentContext === targetContext) {
        e.preventDefault();
        navigateWithinContext(targetUrl.href);
      }
    },
    true
  );

  document.addEventListener("submit", function (e) {
    const form = e.target;
    if (!form || form.hasAttribute("data-no-spa")) return;

    const actionUrl = new URL(
      form.getAttribute("action") || window.location.href,
      window.location.origin
    );
    const currentContext = getContextPrefix(window.location.pathname);
    if (!currentContext) return;

    e.preventDefault();
    const method = (form.getAttribute("method") || "GET").toUpperCase();
    const formData = new FormData(form);

    if (method === "GET") {
      actionUrl.search = new URLSearchParams(formData).toString();
      navigateWithinContext(actionUrl.href, { method: "GET" });
    } else {
      navigateWithinContext(
        actionUrl.href,
        {
          method: method,
          body: new URLSearchParams(formData),
          headers: { "Content-Type": "application/x-www-form-urlencoded" },
        },
        true
      );
    }
  });

  window.addEventListener("popstate", function () {
    if (getContextPrefix(window.location.pathname)) {
      navigateWithinContext(window.location.href, {}, false);
    }
  });

  document.addEventListener("DOMContentLoaded", function () {
    upgradeConfirmAttributes(document);
    updateSidebarActiveState(window.location.href);
    window.prepararTablasResponsivas(document);
    if (typeof window.anclarBotonChatEnEsquina === "function") {
      window.anclarBotonChatEnEsquina();
    }
  });
})();