/* =========================================================
   Glocery Inventory System - Welcome / Landing page behavior
   Location: src/main/resources/static/js/welcome.js
   ========================================================= */

(function () {
    "use strict";

    var header = document.querySelector(".site-header");
    var toggle = document.getElementById("navToggle");
    var links = document.getElementById("navLinks");

    if (!header || !toggle || !links) {
        return;
    }

    function closeMenu() {
        header.classList.remove("nav-open");
        toggle.setAttribute("aria-expanded", "false");
    }

    toggle.addEventListener("click", function () {
        var isOpen = header.classList.toggle("nav-open");
        toggle.setAttribute("aria-expanded", isOpen ? "true" : "false");
    });

    links.addEventListener("click", function (event) {
        if (event.target.tagName === "A") {
            closeMenu();
        }
    });

    document.addEventListener("keydown", function (event) {
        if (event.key === "Escape") {
            closeMenu();
        }
    });

    window.addEventListener("resize", function () {
        if (window.innerWidth > 860) {
            closeMenu();
        }
    });
})();
