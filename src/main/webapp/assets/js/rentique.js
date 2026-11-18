
/**
 * Rentique — Shared Frontend JavaScript
 * Assignment 3: Fleet UI Foundation
 *
 * Handles presentation-only interactions.
 * No authentication, reservation, or database logic.
 */

document.addEventListener("DOMContentLoaded", function () {
    const menuButton = document.querySelector(".mobile-menu-toggle");
    const mobileNavigation = document.getElementById("mobile-navigation");

    if (!menuButton || !mobileNavigation) {
        return;
    }

    function closeMenu() {
        mobileNavigation.hidden = true;
        menuButton.setAttribute("aria-expanded", "false");
        menuButton.setAttribute(
            "aria-label",
            "Open navigation menu"
        );
    }

    function openMenu() {
        mobileNavigation.hidden = false;
        menuButton.setAttribute("aria-expanded", "true");
        menuButton.setAttribute(
            "aria-label",
            "Close navigation menu"
        );
    }

    menuButton.addEventListener("click", function () {
        const isExpanded =
            menuButton.getAttribute("aria-expanded") === "true";

        if (isExpanded) {
            closeMenu();
        } else {
            openMenu();
        }
    });

    mobileNavigation.querySelectorAll("a").forEach(function (link) {
        link.addEventListener("click", closeMenu);
    });

    document.addEventListener("keydown", function (event) {
        if (event.key === "Escape" &&
            menuButton.getAttribute("aria-expanded") === "true") {

            closeMenu();
            menuButton.focus();
        }
    });

    document.addEventListener("click", function (event) {
        const clickedInsideMenu = mobileNavigation.contains(event.target);
        const clickedToggle = menuButton.contains(event.target);

        if (!clickedInsideMenu && !clickedToggle) {
            closeMenu();
        }
    });

    window.addEventListener("resize", function () {
        if (window.innerWidth > 768) {
            closeMenu();
        }
    });

    closeMenu();
});

// Keep the static demo footer year current without Java code in JSP.
document.addEventListener("DOMContentLoaded", function () {
    const year = document.getElementById("rentique-copyright-year");
    if (year) {
        year.textContent = String(new Date().getFullYear());
    }
});
