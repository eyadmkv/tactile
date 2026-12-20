(function () {
  "use strict";

  var root = document.documentElement;
  var mqLight = window.matchMedia("(prefers-color-scheme: light)");
  var mqReduce = window.matchMedia("(prefers-reduced-motion: reduce)");

  function effectiveTheme() {
    var set = root.getAttribute("data-theme");
    if (set === "light" || set === "dark") return set;
    return mqLight.matches ? "light" : "dark";
  }

  function announceTheme() {
    window.dispatchEvent(new CustomEvent("tactile:theme", { detail: effectiveTheme() }));
  }

  var themeBtn = document.querySelector(".theme-btn");
  if (themeBtn) {
    themeBtn.addEventListener("click", function () {
      var next = effectiveTheme() === "dark" ? "light" : "dark";
      root.setAttribute("data-theme", next);
      try {
        localStorage.setItem("tactile-theme", next);
      } catch (e) {}
      themeBtn.setAttribute("aria-label", "Switch to " + (next === "dark" ? "light" : "dark") + " theme");
      announceTheme();
    });
    themeBtn.setAttribute(
      "aria-label",
      "Switch to " + (effectiveTheme() === "dark" ? "light" : "dark") + " theme"
    );
  }
  if (mqLight.addEventListener) mqLight.addEventListener("change", announceTheme);

  /* ---------- navigation drawer ---------- */

  var menuBtn = document.querySelector(".menu-btn");
  var sidebar = document.getElementById("sidebar");
  var backdrop = document.querySelector(".backdrop");
  var lastFocus = null;

  function drawerOpen() {
    return sidebar && sidebar.classList.contains("is-open");
  }

  function openDrawer() {
    if (!sidebar) return;
    lastFocus = document.activeElement;
    sidebar.classList.add("is-open");
    if (backdrop) backdrop.hidden = false;
    if (menuBtn) menuBtn.setAttribute("aria-expanded", "true");
    document.body.style.overflow = "hidden";
    var first = sidebar.querySelector("a, button");
    if (first) first.focus();
  }

  function closeDrawer() {
    if (!sidebar) return;
    sidebar.classList.remove("is-open");
    if (backdrop) backdrop.hidden = true;
    if (menuBtn) menuBtn.setAttribute("aria-expanded", "false");
    document.body.style.overflow = "";
    if (lastFocus && lastFocus.focus) lastFocus.focus();
  }

  var closeBtn = document.querySelector(".drawer-close");
  if (closeBtn) closeBtn.addEventListener("click", closeDrawer);

  if (menuBtn && sidebar) {
    menuBtn.addEventListener("click", function () {
      if (drawerOpen()) closeDrawer();
      else openDrawer();
    });
    if (backdrop) backdrop.addEventListener("click", closeDrawer);
    sidebar.addEventListener("click", function (event) {
      if (event.target.closest("a")) closeDrawer();
    });
    document.addEventListener("keydown", function (event) {
      if (!drawerOpen()) return;
      if (event.key === "Escape") {
        closeDrawer();
        return;
      }
      if (event.key !== "Tab") return;
      var focusable = sidebar.querySelectorAll("a[href], button:not([disabled])");
      if (!focusable.length) return;
      var first = focusable[0];
      var last = focusable[focusable.length - 1];
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault();
        last.focus();
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault();
        first.focus();
      }
    });
    var wide = window.matchMedia("(min-width: 1101px)");
    var onChange = function () {
      if (wide.matches && drawerOpen()) closeDrawer();
    };
    if (wide.addEventListener) wide.addEventListener("change", onChange);
  }

  /* ---------- copy buttons ---------- */

  Array.prototype.forEach.call(document.querySelectorAll("figure.code"), function (figure) {
    var pre = figure.querySelector("pre");
    if (!pre) return;
    var button = document.createElement("button");
    button.type = "button";
    button.className = "copy";
    button.textContent = "Copy";
    var reset = null;
    button.addEventListener("click", function () {
      var text = pre.innerText;
      var done = function () {
        button.textContent = "Copied";
        button.classList.add("done");
        if (reset) clearTimeout(reset);
        reset = setTimeout(function () {
          button.textContent = "Copy";
          button.classList.remove("done");
        }, 1600);
      };
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(text).then(done, function () {
          fallbackCopy(pre, done);
        });
      } else {
        fallbackCopy(pre, done);
      }
    });
    figure.appendChild(button);
  });

  function fallbackCopy(pre, done) {
    var range = document.createRange();
    range.selectNodeContents(pre);
    var selection = window.getSelection();
    selection.removeAllRanges();
    selection.addRange(range);
    try {
      document.execCommand("copy");
      done();
    } catch (e) {}
    selection.removeAllRanges();
  }

  /* ---------- clips ---------- */

  var clips = Array.prototype.slice.call(document.querySelectorAll(".phone[data-clip]"));

  clips.forEach(function (button) {
    var video = button.querySelector("video");
    var label = button.getAttribute("data-label") || "The clip";
    if (!video) return;
    var setPlaying = function (playing) {
      button.setAttribute("data-playing", playing ? "true" : "false");
      button.setAttribute("aria-label", label + (playing ? ". Pause the clip" : ". Play the clip"));
    };
    button.addEventListener("click", function () {
      if (video.paused) video.play();
      else video.pause();
    });
    video.addEventListener("play", function () {
      clips.forEach(function (other) {
        if (other === button) return;
        var otherVideo = other.querySelector("video");
        if (otherVideo) otherVideo.pause();
      });
      setPlaying(true);
    });
    video.addEventListener("pause", function () {
      setPlaying(false);
    });
  });

  Array.prototype.forEach.call(document.querySelectorAll(".phone[data-cycle]"), function (button) {
    button.addEventListener("click", function () {
      var media = button.closest(".split-media") || button.closest("figure");
      if (!media) return;
      var chips = media.querySelectorAll("[data-still-src]");
      if (!chips.length) return;
      var index = 0;
      Array.prototype.forEach.call(chips, function (chip, i) {
        if (chip.getAttribute("aria-pressed") === "true") index = i;
      });
      chips[(index + 1) % chips.length].click();
    });
  });

  Array.prototype.forEach.call(document.querySelectorAll("[data-time]"), function (chip) {
    chip.addEventListener("click", function () {
      var group = chip.closest("[role='group']");
      var scope = chip.closest(".split, .strip, section") || document;
      var video = scope.querySelector(".phone video");
      if (!video) return;
      Array.prototype.forEach.call(group.querySelectorAll("[data-time]"), function (other) {
        other.setAttribute("aria-pressed", other === chip ? "true" : "false");
      });
      video.pause();
      var seconds = parseFloat(chip.getAttribute("data-time"));
      var seek = function () {
        try {
          video.currentTime = seconds;
        } catch (e) {}
      };
      if (video.readyState >= 1) seek();
      else video.addEventListener("loadedmetadata", seek, { once: true });
    });
  });

  Array.prototype.forEach.call(document.querySelectorAll("[data-still-src]"), function (chip) {
    chip.addEventListener("click", function () {
      var group = chip.closest("[role='group']");
      var scope = chip.closest(".split, .strip, section") || document;
      var still = scope.querySelector(".phone .still");
      if (!still) return;
      Array.prototype.forEach.call(group.querySelectorAll("[data-still-src]"), function (other) {
        other.setAttribute("aria-pressed", other === chip ? "true" : "false");
      });
      still.src = chip.getAttribute("data-still-src");
      still.alt = chip.getAttribute("data-still-alt") || "";
    });
  });

  /* ---------- spring explorer ---------- */

  var explorer = document.getElementById("explorer");
  if (!explorer) return;

  var canvas = document.getElementById("spring-canvas");
  var ctx = canvas.getContext("2d");
  var responseInput = document.getElementById("response");
  var dampingInput = document.getElementById("damping");
  var responseOut = document.getElementById("response-value");
  var dampingOut = document.getElementById("damping-value");
  var stiffnessOut = document.getElementById("out-stiffness");
  var dampCoefOut = document.getElementById("out-damping");
  var overshootOut = document.getElementById("out-overshoot");
  var settleOut = document.getElementById("out-settle");
  var playBtn = document.getElementById("explorer-play");
  var presetButtons = Array.prototype.slice.call(document.querySelectorAll("[data-preset]"));

  var response = 0.5;
  var zeta = 0.85;
  var samples = [];
  var times = [];
  var settle = 1;
  var peak = 0;
  var tMax = 1.6;
  var clock = 0;
  var playing = false;
  var lastFrame = 0;
  var raf = null;

  function analyse(response, zeta) {
    var omega = (2 * Math.PI) / response;
    var stiffness = omega * omega;
    var damping = (4 * Math.PI * zeta) / response;
    var settleTime;
    if (zeta < 1) settleTime = -Math.log(0.01) / (zeta * omega);
    else if (zeta === 1) settleTime = 6.64 / omega;
    else settleTime = 4.6 / (zeta * omega);
    return { omega: omega, stiffness: stiffness, damping: damping, settleTime: settleTime };
  }

  function simulate() {
    var model = analyse(response, zeta);
    var duration = Math.min(6, Math.max(1.0, model.settleTime * 1.45));
    var dt = 1 / 480;
    var steps = Math.ceil(duration / dt);
    var x = -1;
    var v = 0;
    var k = model.stiffness;
    var c = model.damping;
    samples = new Float64Array(steps + 1);
    times = new Float64Array(steps + 1);
    var highest = 0;
    for (var i = 0; i <= steps; i++) {
      var position = 1 + x;
      samples[i] = position;
      times[i] = i * dt;
      if (position > highest) highest = position;
      var a = -k * x - c * v;
      v += a * dt;
      x += v * dt;
    }
    peak = highest - 1;
    var limit = 0.01;
    var lastOutside = 0;
    for (var j = samples.length - 1; j >= 0; j--) {
      if (Math.abs(1 - samples[j]) > limit) {
        lastOutside = times[j];
        break;
      }
    }
    settle = lastOutside;
    tMax = duration;
    draw();
  }

  function colours() {
    var style = getComputedStyle(root);
    return {
      line: style.getPropertyValue("--line").trim() || "rgba(244,241,234,0.13)",
      line2: style.getPropertyValue("--line-2").trim() || "rgba(244,241,234,0.26)",
      ink: style.getPropertyValue("--ink").trim() || "#f4f1ea",
      muted: style.getPropertyValue("--ink-3").trim() || "#8d9198",
      accent: style.getPropertyValue("--accent").trim() || "#ff5a4e",
      panel: style.getPropertyValue("--panel").trim() || "#15181e",
    };
  }

  function size() {
    var dpr = window.devicePixelRatio || 1;
    var width = canvas.clientWidth || 600;
    var height = Math.round(width * 0.5);
    height = Math.max(220, Math.min(320, height));
    canvas.width = Math.round(width * dpr);
    canvas.height = Math.round(height * dpr);
    canvas.style.height = height + "px";
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    return { width: width, height: height };
  }

  function draw() {
    var dims = size();
    var w = dims.width;
    var h = dims.height;
    var c = colours();
    var padLeft = 30;
    var padRight = 14;
    var padTop = 16;
    var trackY = h - 44;
    var plotBottom = trackY - 30;
    var plotHeight = plotBottom - padTop;
    var low = -0.12;
    var high = 1.18;

    ctx.clearRect(0, 0, w, h);

    function yFor(value) {
      return padTop + ((high - value) / (high - low)) * plotHeight;
    }
    function xFor(time) {
      return padLeft + (time / tMax) * (w - padLeft - padRight);
    }

    ctx.lineWidth = 1;
    ctx.strokeStyle = c.line;
    [0, 1].forEach(function (value) {
      ctx.beginPath();
      ctx.moveTo(padLeft, Math.round(yFor(value)) + 0.5);
      ctx.lineTo(w - padRight, Math.round(yFor(value)) + 0.5);
      ctx.stroke();
    });

    ctx.fillStyle = c.muted;
    ctx.font = "500 10px 'JetBrains Mono', ui-monospace, Menlo, monospace";
    ctx.textAlign = "right";
    ctx.textBaseline = "middle";
    ctx.fillText("1", padLeft - 8, yFor(1));
    ctx.fillText("0", padLeft - 8, yFor(0));

    if (samples.length) {
      ctx.strokeStyle = c.accent;
      ctx.lineWidth = 1.8;
      ctx.beginPath();
      for (var i = 0; i < samples.length; i++) {
        var px = xFor(times[i]);
        var py = yFor(samples[i]);
        if (i === 0) ctx.moveTo(px, py);
        else ctx.lineTo(px, py);
      }
      ctx.stroke();

      var current = Math.min(clock, tMax);
      var index = Math.min(samples.length - 1, Math.round((current / tMax) * (samples.length - 1)));
      var markerX = xFor(times[index]);
      var markerY = yFor(samples[index]);

      ctx.fillStyle = c.panel;
      ctx.strokeStyle = c.accent;
      ctx.lineWidth = 2;
      ctx.beginPath();
      ctx.arc(markerX, markerY, 4.5, 0, Math.PI * 2);
      ctx.fill();
      ctx.stroke();

      var trackLeft = padLeft;
      var trackRight = w - padRight;
      ctx.strokeStyle = c.line2;
      ctx.lineWidth = 1;
      ctx.beginPath();
      ctx.moveTo(trackLeft, trackY + 0.5);
      ctx.lineTo(trackRight, trackY + 0.5);
      ctx.stroke();

      var domain = 1.1;
      var ratio = Math.max(-0.08, Math.min(domain, samples[index]));
      var ballX = trackLeft + (ratio / domain) * (trackRight - trackLeft);
      ctx.fillStyle = c.accent;
      ctx.beginPath();
      ctx.arc(ballX, trackY, 7, 0, Math.PI * 2);
      ctx.fill();
      ctx.globalAlpha = 0.22;
      ctx.beginPath();
      ctx.arc(ballX, trackY, 13, 0, Math.PI * 2);
      ctx.fill();
      ctx.globalAlpha = 1;

      ctx.fillStyle = c.muted;
      ctx.textAlign = "left";
      ctx.fillText("0s", padLeft, h - 12);
      ctx.textAlign = "right";
      ctx.fillText(tMax.toFixed(2) + "s", w - padRight, h - 12);
    }
  }

  function readouts() {
    var model = analyse(response, zeta);
    var analyticOvershoot = 0;
    if (zeta < 1) analyticOvershoot = Math.exp((-zeta * Math.PI) / Math.sqrt(1 - zeta * zeta));
    responseOut.textContent = response.toFixed(2) + " s";
    dampingOut.textContent = zeta.toFixed(2);
    stiffnessOut.textContent = model.stiffness.toFixed(1);
    dampCoefOut.textContent = model.damping.toFixed(1);
    overshootOut.textContent = (analyticOvershoot * 100).toFixed(1) + "%";
    settleOut.textContent = model.settleTime.toFixed(2) + " s";
    responseInput.setAttribute("aria-valuetext", response.toFixed(2) + " seconds");
    dampingInput.setAttribute("aria-valuetext", zeta.toFixed(2));
    presetButtons.forEach(function (button) {
      var r = parseFloat(button.getAttribute("data-response"));
      var d = parseFloat(button.getAttribute("data-damping"));
      button.setAttribute(
        "aria-pressed",
        Math.abs(r - response) < 0.001 && Math.abs(d - zeta) < 0.001 ? "true" : "false"
      );
    });
  }

  function tick(now) {
    if (!playing) return;
    var delta = lastFrame ? (now - lastFrame) / 1000 : 0;
    lastFrame = now;
    clock += Math.min(delta, 0.05);
    if (clock > tMax + 0.45) {
      if (mqReduce.matches) {
        clock = tMax;
        stop();
        draw();
        return;
      }
      clock = 0;
    }
    draw();
    raf = requestAnimationFrame(tick);
  }

  function start() {
    if (playing) return;
    playing = true;
    lastFrame = 0;
    if (playBtn) playBtn.textContent = "Pause";
    raf = requestAnimationFrame(tick);
  }

  function stop() {
    playing = false;
    if (raf) cancelAnimationFrame(raf);
    raf = null;
    if (playBtn) playBtn.textContent = "Play";
  }

  function reset(play) {
    stop();
    clock = 0;
    draw();
    if (play) start();
  }

  function setResponse(value, play) {
    response = Math.max(0.1, Math.min(1.4, value));
    responseInput.value = String(response);
    simulate();
    readouts();
    if (play) start();
  }

  function setDamping(value, play) {
    zeta = Math.max(0.1, Math.min(1.6, value));
    dampingInput.value = String(zeta);
    simulate();
    readouts();
    if (play) start();
  }

  responseInput.addEventListener("input", function () {
    setResponse(parseFloat(responseInput.value), false);
    clock = 0;
    draw();
  });

  dampingInput.addEventListener("input", function () {
    setDamping(parseFloat(dampingInput.value), false);
    clock = 0;
    draw();
  });

  presetButtons.forEach(function (button) {
    button.addEventListener("click", function () {
      response = parseFloat(button.getAttribute("data-response"));
      zeta = parseFloat(button.getAttribute("data-damping"));
      responseInput.value = String(response);
      dampingInput.value = String(zeta);
      simulate();
      readouts();
      clock = 0;
      draw();
      if (!mqReduce.matches) start();
    });
  });

  if (playBtn) {
    playBtn.addEventListener("click", function () {
      if (playing) {
        stop();
      } else {
        if (clock >= tMax) clock = 0;
        start();
      }
    });
  }

  var resizeTimer = null;
  window.addEventListener("resize", function () {
    if (resizeTimer) clearTimeout(resizeTimer);
    resizeTimer = setTimeout(draw, 120);
  });

  window.addEventListener("tactile:theme", function () {
    draw();
  });

  if (mqReduce.addEventListener) {
    mqReduce.addEventListener("change", function () {
      if (mqReduce.matches) stop();
      draw();
    });
  }

  simulate();
  readouts();
  clock = 0;
  draw();
})();
