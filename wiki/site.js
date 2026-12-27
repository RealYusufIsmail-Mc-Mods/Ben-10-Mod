const search = document.querySelector("#item-search");

if (search) {
  const rows = [...document.querySelectorAll("[data-item-row]")];
  const count = document.querySelector("#item-count");
  const emptyState = document.querySelector("#item-empty");

  function filterItems() {
    const query = search.value.trim().toLocaleLowerCase();
    let visible = 0;

    for (const row of rows) {
      const matches = row.dataset.search.includes(query);
      row.hidden = !matches;
      visible += Number(matches);
    }

    count.textContent = `${visible} of ${rows.length} entries`;
    emptyState.hidden = visible !== 0;
  }

  search.addEventListener("input", filterItems);
  filterItems();
}

// Alien clip viewers: the tabs swap the animated WebP. Without JavaScript they are plain links to the files.
// Under prefers-reduced-motion the viewer only ever shows stills, so nothing animates.
const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)");

for (const viewer of document.querySelectorAll("[data-clip-viewer]")) {
  const image = viewer.querySelector(".clip-image");
  const tabs = [...viewer.querySelectorAll(".clip-tab")];

  function show(tab) {
    for (const other of tabs) {
      if (other === tab) other.setAttribute("aria-current", "true");
      else other.removeAttribute("aria-current");
    }
    // A <source> inside <picture> would keep overriding img.src, so drop it once a tab is picked.
    for (const source of viewer.querySelectorAll("picture > source")) source.remove();
    image.src = reducedMotion.matches ? tab.dataset.still : tab.dataset.src;
    image.alt = tab.dataset.alt;
  }

  for (const tab of tabs) {
    tab.setAttribute("role", "button");
    tab.addEventListener("click", (event) => {
      event.preventDefault();
      show(tab);
    });
    tab.addEventListener("keydown", (event) => {
      if (event.key === " ") {
        event.preventDefault();
        show(tab);
      }
    });
  }
}

// Menu: the button opens the drawer on phones, and the Reference menu closes on outside click or Escape.
const navToggle = document.querySelector(".nav-toggle");
const siteNav = document.querySelector("#site-nav");
const navMore = document.querySelector(".nav-more");

if (navToggle && siteNav) {
  navToggle.addEventListener("click", () => {
    const open = siteNav.classList.toggle("is-open");
    navToggle.setAttribute("aria-expanded", String(open));
    if (open && navMore) navMore.open = true;
  });
}

if (navMore) {
  document.addEventListener("click", (event) => {
    if (!navMore.contains(event.target) && !window.matchMedia("(max-width: 767px)").matches) navMore.open = false;
  });
  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && navMore.open) {
      navMore.open = false;
      navMore.querySelector("summary").focus();
    }
  });
}
