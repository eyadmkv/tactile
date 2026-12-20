(function () {
  "use strict";

  var root = document.documentElement;
  var mqLight = window.matchMedia("(prefers-color-scheme: light)");

  function effectiveTheme() {
    var set = root.getAttribute("data-theme");
    if (set === "light" || set === "dark") return set;
    return mqLight.matches ? "light" : "dark";
  }

  var themeBtn = document.querySelector(".theme-btn");
  if (themeBtn) {
    var label = function () {
      var next = effectiveTheme() === "dark" ? "light" : "dark";
      themeBtn.setAttribute("aria-label", "Switch to the " + next + " theme");
    };
    label();
    themeBtn.addEventListener("click", function () {
      var next = effectiveTheme() === "dark" ? "light" : "dark";
      root.setAttribute("data-theme", next);
      try {
        localStorage.setItem("tactile-theme", next);
      } catch (e) {}
      label();
      window.dispatchEvent(new CustomEvent("tactile:theme", { detail: next }));
    });
    if (mqLight.addEventListener) mqLight.addEventListener("change", label);
  }

  /* mobile navigation: a details element, closed after a link is followed */

  var mobileNav = document.querySelector(".mobile-nav");
  if (mobileNav) {
    mobileNav.addEventListener("click", function (event) {
      if (event.target.closest("a")) mobileNav.removeAttribute("open");
    });
    document.addEventListener("keydown", function (event) {
      if (event.key === "Escape" && mobileNav.hasAttribute("open")) {
        mobileNav.removeAttribute("open");
        var summary = mobileNav.querySelector("summary");
        if (summary) summary.focus();
      }
    });
  }

  /* copy buttons, with a spoken confirmation */

  var live = document.createElement("p");
  live.className = "visually-hidden";
  live.setAttribute("role", "status");
  live.setAttribute("aria-live", "polite");
  document.body.appendChild(live);

  function copyButton(source, idle, spoken) {
    var button = document.createElement("button");
    button.type = "button";
    button.className = "copy";
    button.textContent = idle;
    var timer = null;
    var flash = function (label, announcement) {
      button.textContent = label;
      button.setAttribute("data-copied", "true");
      live.textContent = announcement;
      if (timer) clearTimeout(timer);
      timer = setTimeout(function () {
        button.textContent = idle;
        button.removeAttribute("data-copied");
      }, 2000);
    };
    var read = function () {
      return source.tagName === "TEXTAREA" ? source.value : source.innerText;
    };
    button.addEventListener("click", function () {
      var text = read();
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(text).then(
          function () {
            flash("Copied", spoken + " copied to the clipboard");
          },
          function () {
            select(source, button, flash, spoken);
          }
        );
      } else {
        select(source, button, flash, spoken);
      }
    });
    return button;
  }

  function select(source, button, flash, spoken) {
    if (source.tagName === "TEXTAREA") {
      source.focus();
      source.select();
    } else {
      var range = document.createRange();
      range.selectNodeContents(source);
      var selection = window.getSelection();
      selection.removeAllRanges();
      selection.addRange(range);
    }
    try {
      document.execCommand("copy");
      flash("Copied", spoken + " copied to the clipboard");
    } catch (e) {
      flash("Selected", spoken + " selected, press copy on your keyboard");
    }
  }

  Array.prototype.forEach.call(document.querySelectorAll("figure.code"), function (figure) {
    var pre = figure.querySelector("pre");
    if (!pre) return;
    figure.appendChild(copyButton(pre, "Copy", "Code"));
  });

  Array.prototype.forEach.call(document.querySelectorAll(".prompt-block"), function (block) {
    var payload = block.querySelector(".prompt-payload");
    var actions = block.querySelector(".prompt-actions");
    if (!payload || !actions) return;
    var button = copyButton(payload, "Copy prompt for Claude Code", "Prompt");
    button.className = "copy copy-primary";
    actions.appendChild(button);
  });

  /* state selectors: swap the still frame and its accessible text */

  Array.prototype.forEach.call(document.querySelectorAll("[data-state]"), function (button) {
    button.addEventListener("click", function () {
      var group = button.closest("[role='group']");
      var media = button.closest(".preview-media");
      if (!group || !media) return;
      var image = media.querySelector(".phone img");
      var caption = media.querySelector(".phone figcaption");
      if (!image) return;
      Array.prototype.forEach.call(group.querySelectorAll("[data-state]"), function (other) {
        other.setAttribute("aria-pressed", other === button ? "true" : "false");
      });
      image.src = button.getAttribute("data-src");
      image.alt = button.getAttribute("data-alt") || "";
      if (caption) caption.textContent = button.getAttribute("data-caption") || "";
      var screen = image.closest(".screen");
      var video = media.querySelector("video");
      var clip = button.getAttribute("data-clip");
      if (clip && video) {
        var source = video.querySelector("source");
        if (source) source.setAttribute("src", clip);
        else video.setAttribute("src", clip);
        video.poster = button.getAttribute("data-src") || "";
        var clipLabel = button.getAttribute("data-clip-label");
        if (clipLabel) video.setAttribute("aria-label", clipLabel);
        video.load();
        if (screen && screen.getAttribute("data-watching") === "true") {
          var again = video.play();
          if (again && again.catch) again.catch(function () {});
        }
      } else if (screen) {
        screen.removeAttribute("data-watching");
      }
    });
  });

  Array.prototype.forEach.call(document.querySelectorAll("[data-watch]"), function (button) {
    button.addEventListener("click", function () {
      var media = button.closest(".preview-media");
      if (!media) return;
      var screen = media.querySelector(".screen");
      var video = media.querySelector("video");
      if (!screen || !video) return;
      screen.setAttribute("data-watching", "true");
      video.focus();
      var started = video.play();
      if (started && started.catch) started.catch(function () {});
    });
  });
})();
