(function () {
  "use strict";

  var nav = document.querySelector(".topnav");
  if (!nav) return;

  var button = document.createElement("button");
  button.type = "button";
  button.className = "search-btn";
  button.setAttribute("aria-label", "Search the docs");
  button.innerHTML =
    '<svg viewBox="0 0 24 24" width="16" height="16" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="1.7"><circle cx="10.8" cy="10.8" r="6.2"/><path d="M15.4 15.4L21 21"/></svg>' +
    '<span class="search-key" aria-hidden="true">/</span>';
  nav.insertBefore(button, nav.firstChild);

  var dialog = document.createElement("dialog");
  dialog.className = "search-dialog";
  dialog.setAttribute("aria-label", "Search the docs");
  dialog.innerHTML =
    '<form class="search-form" role="search">' +
    '<input class="search-input" type="search" autocomplete="off" spellcheck="false" ' +
    'placeholder="Search the docs" aria-label="Search the docs" aria-controls="search-results">' +
    '<button class="search-close" type="button" aria-label="Close search">Esc</button>' +
    "</form>" +
    '<ul class="search-results" id="search-results" role="listbox" aria-label="Results"></ul>' +
    '<p class="search-empty" hidden>No page matches that.</p>';
  document.body.appendChild(dialog);

  var input = dialog.querySelector(".search-input");
  var list = dialog.querySelector(".search-results");
  var empty = dialog.querySelector(".search-empty");
  var close = dialog.querySelector(".search-close");
  var index = null;
  var loading = null;
  var active = -1;

  function load() {
    if (index) return Promise.resolve(index);
    if (!loading) {
      loading = fetch("./search-index.json")
        .then(function (r) { return r.json(); })
        .then(function (data) { index = data.pages; return index; })
        .catch(function () { index = []; return index; });
    }
    return loading;
  }

  function snippet(text, terms) {
    var lower = text.toLowerCase();
    var at = -1;
    for (var i = 0; i < terms.length; i++) {
      var p = lower.indexOf(terms[i]);
      if (p >= 0 && (at < 0 || p < at)) at = p;
    }
    if (at < 0) return text.slice(0, 120);
    var start = Math.max(0, at - 50);
    var end = Math.min(text.length, at + 110);
    return (start > 0 ? "…" : "") + text.slice(start, end).trim() + (end < text.length ? "…" : "");
  }

  function run(query) {
    var terms = query.toLowerCase().split(/\s+/).filter(Boolean);
    if (!terms.length || !index) {
      list.textContent = "";
      empty.hidden = true;
      return;
    }
    var hits = [];
    index.forEach(function (entry) {
      var title = entry.t.toLowerCase();
      var body = entry.x.toLowerCase();
      var score = 0;
      for (var i = 0; i < terms.length; i++) {
        var inTitle = title.indexOf(terms[i]) >= 0;
        var inBody = body.indexOf(terms[i]) >= 0;
        if (!inTitle && !inBody) return;
        if (inTitle) score += 6;
        if (inBody) score += 1;
      }
      hits.push({ entry: entry, score: score });
    });
    hits.sort(function (a, b) { return b.score - a.score; });
    list.textContent = "";
    hits.slice(0, 12).forEach(function (hit, i) {
      var e = hit.entry;
      var li = document.createElement("li");
      var a = document.createElement("a");
      a.href = "./" + e.u + (e.a || "");
      a.setAttribute("role", "option");
      a.setAttribute("aria-selected", i === 0 ? "true" : "false");
      a.innerHTML =
        '<span class="r-title"></span><span class="r-section"></span><span class="r-snippet"></span>';
      a.querySelector(".r-title").textContent = e.t;
      a.querySelector(".r-section").textContent = e.a ? e.a.slice(1).replace(/-/g, " ") : "top";
      a.querySelector(".r-snippet").textContent = snippet(e.x, terms);
      li.appendChild(a);
      list.appendChild(li);
    });
    active = hits.length ? 0 : -1;
    empty.hidden = hits.length > 0;
  }

  function move(step) {
    var links = list.querySelectorAll("a");
    if (!links.length) return;
    active = (active + step + links.length) % links.length;
    Array.prototype.forEach.call(links, function (link, i) {
      link.setAttribute("aria-selected", i === active ? "true" : "false");
    });
    links[active].scrollIntoView({ block: "nearest" });
  }

  function open() {
    if (typeof dialog.showModal === "function") {
      if (!dialog.open) dialog.showModal();
    } else {
      dialog.setAttribute("open", "");
    }
    input.focus();
    input.select();
    load().then(function () { run(input.value); });
  }

  function shut() {
    if (typeof dialog.close === "function" && dialog.open) dialog.close();
    dialog.removeAttribute("open");
  }

  button.addEventListener("click", open);
  close.addEventListener("click", shut);

  document.addEventListener("keydown", function (event) {
    var tag = (event.target.tagName || "").toLowerCase();
    var typing = tag === "input" || tag === "textarea" || event.target.isContentEditable;
    if ((event.key === "/" && !typing) || ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "k")) {
      event.preventDefault();
      open();
    }
  });

  input.addEventListener("input", function () {
    load().then(function () { run(input.value); });
  });

  input.addEventListener("keydown", function (event) {
    if (event.key === "ArrowDown") {
      event.preventDefault();
      move(1);
    } else if (event.key === "ArrowUp") {
      event.preventDefault();
      move(-1);
    } else if (event.key === "Enter") {
      var links = list.querySelectorAll("a");
      if (links.length) {
        event.preventDefault();
        (links[active] || links[0]).click();
      }
    }
  });

  dialog.addEventListener("click", function (event) {
    if (event.target === dialog) shut();
  });
})();
