(function () {
  "use strict";

  var root = document.getElementById("explorer");
  if (!root) return;

  var canvas = document.getElementById("spring-canvas");
  var ctx = canvas.getContext("2d");
  var responseInput = document.getElementById("response");
  var dampingInput = document.getElementById("damping");
  var responseOut = document.getElementById("response-value");
  var dampingOut = document.getElementById("damping-value");
  var stiffnessOut = document.getElementById("out-stiffness");
  var dampingCoefOut = document.getElementById("out-damping");
  var overshootOut = document.getElementById("out-overshoot");
  var settleOut = document.getElementById("out-settle");
  var runBtn = document.getElementById("explorer-run");
  var scrubber = document.getElementById("explorer-scrubber");
  var summary = document.getElementById("explorer-summary");
  var presetButtons = Array.prototype.slice.call(document.querySelectorAll("[data-preset]"));
  var mqReduce = window.matchMedia("(prefers-reduced-motion: reduce)");

  var STEP = 1 / 240;
  var response = 0.5;
  var zeta = 0.85;
  var positions = [];
  var duration = 1.5;
  var cursor = 0;
  var playing = false;
  var raf = null;
  var lastFrame = 0;

  function model() {
    var omega = (2 * Math.PI) / response;
    return {
      omega: omega,
      stiffness: omega * omega,
      damping: 2 * zeta * omega,
    };
  }

  function analytic() {
    var m = model();
    var overshoot = zeta < 1 ? Math.exp((-zeta * Math.PI) / Math.sqrt(1 - zeta * zeta)) : 0;
    var settle;
    if (zeta < 1) settle = -Math.log(0.01) / (zeta * m.omega);
    else if (zeta === 1) settle = 6.64 / m.omega;
    else settle = 4.6 / (zeta * m.omega);
    return { overshoot: overshoot, settle: settle };
  }

  // x is the displacement from the target at 1.0, v its velocity.
  function simulate() {
    var m = model();
    var k = m.stiffness;
    var c = m.damping;
    var a = analytic();
    duration = Math.min(6, Math.max(1, a.settle * 1.4));
    var steps = Math.ceil(duration / STEP);
    positions = new Array(steps + 1);
    var x = -1;
    var v = 0;

    function accel(px, pv) {
      return -k * px - c * pv;
    }

    for (var i = 0; i <= steps; i++) {
      positions[i] = 1 + x;
      var k1x = v;
      var k1v = accel(x, v);
      var k2x = v + (STEP / 2) * k1v;
      var k2v = accel(x + (STEP / 2) * k1x, v + (STEP / 2) * k1v);
      var k3x = v + (STEP / 2) * k2v;
      var k3v = accel(x + (STEP / 2) * k2x, v + (STEP / 2) * k2v);
      var k4x = v + STEP * k3v;
      var k4v = accel(x + STEP * k3x, v + STEP * k3v);
      x += (STEP / 6) * (k1x + 2 * k2x + 2 * k3x + k4x);
      v += (STEP / 6) * (k1v + 2 * k2v + 2 * k3v + k4v);
    }
  }

  function colours() {
    var style = getComputedStyle(root);
    var read = function (name, fallback) {
      var value = style.getPropertyValue(name).trim();
      return value || fallback;
    };
    return {
      rule: read("--rule", "rgba(244,241,234,.14)"),
      strong: read("--rule-strong", "rgba(244,241,234,.3)"),
      muted: read("--muted", "rgba(244,241,234,.64)"),
      fg: read("--fg", "#f4f1ea"),
      coral: read("--coral", "#ff5a4e"),
      surface: read("--surface", "rgba(244,241,234,.045)"),
    };
  }

  function draw() {
    var dpr = window.devicePixelRatio || 1;
    var width = canvas.clientWidth || 560;
    var height = Math.max(220, Math.min(300, Math.round(width * 0.46)));
    canvas.width = Math.round(width * dpr);
    canvas.height = Math.round(height * dpr);
    canvas.style.height = height + "px";
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);

    var c = colours();
    var padLeft = 34;
    var padRight = 12;
    var padTop = 14;
    var trackY = height - 40;
    var plotBottom = trackY - 28;
    var low = -0.15;
    var high = 1.15;

    ctx.clearRect(0, 0, width, height);

    function yFor(value) {
      return padTop + ((high - value) / (high - low)) * (plotBottom - padTop);
    }

    function xFor(time) {
      return padLeft + (time / duration) * (width - padLeft - padRight);
    }

    ctx.lineWidth = 1;
    ctx.strokeStyle = c.rule;
    [0, 1].forEach(function (value) {
      ctx.beginPath();
      ctx.moveTo(padLeft, Math.round(yFor(value)) + 0.5);
      ctx.lineTo(width - padRight, Math.round(yFor(value)) + 0.5);
      ctx.stroke();
    });

    ctx.fillStyle = c.muted;
    ctx.font = "400 11px 'IBM Plex Mono', ui-monospace, monospace";
    ctx.textAlign = "right";
    ctx.textBaseline = "middle";
    ctx.fillText("1", padLeft - 8, yFor(1));
    ctx.fillText("0", padLeft - 8, yFor(0));

    if (!positions.length) return;

    ctx.strokeStyle = c.coral;
    ctx.lineWidth = 1.6;
    ctx.beginPath();
    for (var i = 0; i < positions.length; i++) {
      var px = xFor(i * STEP);
      var py = yFor(positions[i]);
      if (i === 0) ctx.moveTo(px, py);
      else ctx.lineTo(px, py);
    }
    ctx.stroke();

    var index = Math.min(positions.length - 1, Math.round(cursor / STEP));
    var markerX = xFor(index * STEP);
    var markerY = yFor(positions[index]);

    ctx.fillStyle = c.surface;
    ctx.strokeStyle = c.coral;
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.arc(markerX, markerY, 4.5, 0, Math.PI * 2);
    ctx.fill();
    ctx.stroke();

    var trackLeft = padLeft;
    var trackRight = width - padRight;
    ctx.strokeStyle = c.strong;
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.moveTo(trackLeft, trackY + 0.5);
    ctx.lineTo(trackRight, trackY + 0.5);
    ctx.stroke();

    var domain = 1.1;
    var ratio = Math.max(-0.1, Math.min(domain, positions[index]));
    var ballX = trackLeft + (ratio / domain) * (trackRight - trackLeft);
    ctx.fillStyle = c.coral;
    ctx.beginPath();
    ctx.arc(ballX, trackY, 7, 0, Math.PI * 2);
    ctx.fill();

    ctx.fillStyle = c.muted;
    ctx.textAlign = "left";
    ctx.fillText("0 s", padLeft, height - 12);
    ctx.textAlign = "right";
    ctx.fillText(duration.toFixed(2) + " s", width - padRight, height - 12);
  }

  function readouts() {
    var m = model();
    var a = analytic();
    responseOut.textContent = response.toFixed(2) + "\u00a0s";
    dampingOut.textContent = zeta.toFixed(2);
    stiffnessOut.textContent = m.stiffness.toFixed(1);
    dampingCoefOut.textContent = m.damping.toFixed(1);
    overshootOut.textContent = (a.overshoot * 100).toFixed(1) + "\u00a0%";
    settleOut.textContent = a.settle.toFixed(2) + "\u00a0s";
    responseInput.setAttribute("aria-valuetext", response.toFixed(2) + " seconds");
    dampingInput.setAttribute("aria-valuetext", zeta.toFixed(2));
    presetButtons.forEach(function (button) {
      var r = parseFloat(button.getAttribute("data-response"));
      var d = parseFloat(button.getAttribute("data-damping"));
      var on = Math.abs(r - response) < 0.001 && Math.abs(d - zeta) < 0.001;
      button.setAttribute("aria-pressed", on ? "true" : "false");
    });
    if (summary) {
      summary.textContent =
        "Response " + response.toFixed(2) + " seconds, damping ratio " + zeta.toFixed(2) +
        ", stiffness " + m.stiffness.toFixed(1) + ", damping coefficient " + m.damping.toFixed(1) +
        ", estimated overshoot " + (a.overshoot * 100).toFixed(1) + " percent, settling in about " +
        a.settle.toFixed(2) + " seconds.";
    }
    if (scrubber) {
      scrubber.max = String(duration);
      scrubber.value = String(Math.min(cursor, duration));
    }
  }

  function setCursor(seconds) {
    cursor = Math.max(0, Math.min(duration, seconds));
    if (scrubber) scrubber.value = String(cursor);
    draw();
  }

  function stop() {
    playing = false;
    if (raf) cancelAnimationFrame(raf);
    raf = null;
    if (runBtn) runBtn.textContent = "Run";
  }

  function tick(now) {
    if (!playing) return;
    var delta = lastFrame ? (now - lastFrame) / 1000 : 0;
    lastFrame = now;
    cursor += Math.min(delta, 0.05);
    if (cursor >= duration) {
      cursor = duration;
      draw();
      stop();
      return;
    }
    draw();
    raf = requestAnimationFrame(tick);
  }

  function run() {
    if (mqReduce.matches) return;
    stop();
    cursor = 0;
    playing = true;
    lastFrame = 0;
    if (runBtn) runBtn.textContent = "Replay";
    raf = requestAnimationFrame(tick);
  }

  function rebuild(keepCursor) {
    stop();
    simulate();
    if (!keepCursor) cursor = 0;
    cursor = Math.min(cursor, duration);
    readouts();
    draw();
  }

  responseInput.addEventListener("input", function () {
    response = parseFloat(responseInput.value);
    rebuild(false);
  });

  dampingInput.addEventListener("input", function () {
    zeta = parseFloat(dampingInput.value);
    rebuild(false);
  });

  presetButtons.forEach(function (button) {
    button.addEventListener("click", function () {
      response = parseFloat(button.getAttribute("data-response"));
      zeta = parseFloat(button.getAttribute("data-damping"));
      responseInput.value = String(response);
      dampingInput.value = String(zeta);
      rebuild(false);
    });
  });

  if (runBtn) {
    runBtn.addEventListener("click", run);
  }

  if (scrubber) {
    scrubber.addEventListener("input", function () {
      stop();
      setCursor(parseFloat(scrubber.value));
    });
  }

  var resizeTimer = null;
  window.addEventListener("resize", function () {
    if (resizeTimer) clearTimeout(resizeTimer);
    resizeTimer = setTimeout(draw, 120);
  });

  window.addEventListener("tactile:theme", draw);

  if (mqReduce.addEventListener) {
    mqReduce.addEventListener("change", function () {
      stop();
      draw();
    });
  }

  if (mqReduce.matches && runBtn) {
    runBtn.hidden = true;
  }

  simulate();
  readouts();
  setCursor(0);
})();
