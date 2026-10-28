/**
 * MOTOR SPA CONTEXTUAL + MODALES DE SISTEMA GLOBALES (SIN POPUPS DEL NAVEGADOR)
 */
(function () {
  if (window.__HotelSpaInitialized) return;
  window.__HotelSpaInitialized = true;

  // 1. Función global para mostrar confirmaciones con el Modal del Sistema (retorna Promise<boolean>)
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

  // 2. Reemplazar window.alert por el Modal del Sistema
  window.alert = function (mensaje) {
    const modalEl = document.getElementById("systemAlertModal");
    if (!modalEl || typeof bootstrap === "undefined") return;
    document.getElementById("sysAlertMessage").textContent = mensaje;
    bootstrap.Modal.getOrCreateInstance(modalEl).show();
  };

  // 3. Transformar automáticamente todos los onclick="return confirm('...')" en atributos data-confirm
  function upgradeConfirmAttributes(root = document) {
    root.querySelectorAll("[onclick*='confirm(']").forEach((el) => {
      const rawOnclick = el.getAttribute("onclick") || "";
      const match = rawOnclick.match(/confirm\(\s*['"]([^'"]+)['"]\s*\)/);
      if (match && match[1]) {
        el.setAttribute("data-confirm-msg", match[1]);
        el.removeAttribute("onclick");
      }
    });
  }

  // Barra de progreso superior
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
    if (pathname.startsWith("/cliente")) return "/cliente";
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
      if (oldScript.src && (oldScript.src.includes("spa-router.js") || oldScript.src.includes("bootstrap.bundle"))) return;
      const newScript = document.createElement("script");
      Array.from(oldScript.attributes).forEach((attr) => newScript.setAttribute(attr.name, attr.value));
      newScript.textContent = oldScript.textContent;
      oldScript.parentNode.replaceChild(newScript, oldScript);
    });
  }

  async function navigateWithinContext(url, options = {}, pushState = true) {
    try {
      startProgress();
      const response = await fetch(url, {
        ...options,
        headers: { "X-Requested-With": "HotelSPA", ...(options.headers || {}) },
      });

      if (response.redirected) {
        const finalUrl = new URL(response.url);
        if (getContextPrefix(window.location.pathname) !== getContextPrefix(finalUrl.pathname)) {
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

      const currentHasAdminSidebar = currentAppBody.querySelector("aside:not(.chat-sidebar)") !== null;
      const newHasAdminSidebar = newAppBody.querySelector("aside:not(.chat-sidebar)") !== null;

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

      newDoc.querySelectorAll("body > script").forEach((script) => {
        if (script.src && (script.src.includes("bootstrap") || script.src.includes("spa-router"))) return;
        const s = document.createElement("script");
        s.textContent = script.textContent;
        document.body.appendChild(s);
        s.remove();
      });

      executeInlineScripts(currentAppBody);
      finishProgress();
    } catch (err) {
      window.location.href = url;
    }
  }

  // Interceptar clics (incluyendo confirmación con modal del sistema si tiene data-confirm-msg)
  document.addEventListener("click", async function (e) {
    upgradeConfirmAttributes(document);

    const link = e.target.closest("a[href]");
    if (!link) return;
    if (link.target === "_blank" || link.hasAttribute("download") || e.ctrlKey || e.metaKey) return;

    const rawHref = link.getAttribute("href");
    if (!rawHref || rawHref.startsWith("#") || rawHref.startsWith("javascript:")) return;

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
  }, true);

  // Interceptar formularios
  document.addEventListener("submit", function (e) {
    const form = e.target;
    if (!form || form.hasAttribute("data-no-spa")) return;

    const actionUrl = new URL(form.getAttribute("action") || window.location.href, window.location.origin);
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
  });
})();