const sidebar = document.querySelector("#navegacion-privada");
const menu = document.querySelector("#abrir-navegacion");
const mobile = window.matchMedia("(max-width: 56rem)");
const close = sidebar.querySelector(".workspace-close");

if (typeof sidebar.showPopover === "function") {
    sidebar.closest(".workspace").classList.add("workspace-menu-ready");

    sidebar.querySelectorAll('.private-nav-link[href^="#"]').forEach(link => {
        link.addEventListener("click", () => {
            if (sidebar.matches(":popover-open")) sidebar.hidePopover();
        });
    });

    sidebar.addEventListener("beforetoggle", ({ newState }) => {
        sidebar.classList.toggle("workspace-sidebar-open", newState === "open");
    });

    sidebar.addEventListener("toggle", ({ newState }) => {
        if (newState === "open") {
            close.focus();
        } else if (mobile.matches && document.activeElement === document.body) {
            menu.focus();
        }
    });

    mobile.addEventListener("change", ({ matches }) => {
        const focusNeedsTransfer = sidebar.contains(document.activeElement)
            || document.activeElement === document.body;
        if (matches && focusNeedsTransfer) {
            menu.focus();
        } else if (!matches && sidebar.classList.contains("workspace-sidebar-open")) {
            sidebar.hidePopover();
            if (focusNeedsTransfer) {
                sidebar.querySelector('[aria-current="page"]').focus();
            }
        }
    });
}
