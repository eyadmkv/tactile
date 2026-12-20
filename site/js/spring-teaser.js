(function () {
  "use strict";

  var root = document.getElementById("spring-teaser");
  if (!root) return;

  var math = window.TactileSpringMath;
  var canvas = document.getElementById("teaser-canvas");
  var damping = document.getElementById("teaser-damping");
  var output = document.getElementById("teaser-damping-value");
  var run = document.getElementById("teaser-run");
  var ctx = canvas.getContext("2d");
  var mqReduce = window.matchMedia("(prefers-reduced-motion: reduce)");

  var RESPONSE = 0.5;
  var frame = null;
  var start = 0;
  var run_data = null;
  var resting = 0;

  function colours() {
    var styles = getComputedStyle(document.documentElement);
    var read = function (name, fallback) {
      var value = styles.getPropertyValue(name);
      return value && value.trim() ? value.trim() : fallback;
    };
    return {
      fg: read("--fg", "#f4f1ea"),
      rule: read("--rule", "rgba(244,241,234,0.14)"),
      coral: read("--coral-ink", read("--coral", "#ff5a4e")),
      muted: read("--muted", "rgba(244,241,234,0.64)"),
    };
  }

  function size() {
    var dpr = window.devicePixelRatio || 1;
    var width = canvas.clientWidth || 640;
    var height = canvas.clientHeight || 120;
    canvas.width = Math.round(width * dpr);
    canvas.height = Math.round(height * dpr);
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    return { width: width, height: height };
  }

  function draw(value) {
    var box = size();
    var c = colours();
    var pad = 28;
    var track = box.width - pad * 2;
    var y = box.height / 2 + 6;

    ctx.clearRect(0, 0, box.width, box.height);
    ctx.strokeStyle = c.rule;
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.moveTo(pad, y);
    ctx.lineTo(pad + track, y);
    ctx.stroke();

    ctx.strokeStyle = c.muted;
    ctx.beginPath();
    ctx.moveTo(pad + track, y - 16);
    ctx.lineTo(pad + track, y + 16);
    ctx.stroke();

    var x = pad + Math.max(-0.35, Math.min(1.6, value)) * track;
    ctx.fillStyle = c.coral;
    ctx.beginPath();
    ctx.arc(x, y, 10, 0, Math.PI * 2);
    ctx.fill();
  }

  function settle() {
    if (frame) cancelAnimationFrame(frame);
    frame = null;
    draw(1);
  }

  function tick(now) {
    var elapsed = (now - start) / 1000;
    var index = Math.round(elapsed / run_data.step);
    if (index >= run_data.positions.length - 1) {
      resting = 1;
      settle();
      return;
    }
    draw(run_data.positions[index]);
    frame = requestAnimationFrame(tick);
  }

  function play() {
    run_data = math.simulate(RESPONSE, parseFloat(damping.value));
    if (mqReduce.matches) {
      settle();
      return;
    }
    if (frame) cancelAnimationFrame(frame);
    start = performance.now();
    frame = requestAnimationFrame(tick);
  }

  function label() {
    var value = parseFloat(damping.value);
    output.textContent = value.toFixed(2);
  }

  damping.addEventListener("input", function () {
    label();
    play();
  });

  run.addEventListener("click", play);
  window.addEventListener("resize", function () {
    draw(resting);
  });

  label();
  play();
})();
