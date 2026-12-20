/*
 * The spring the explorer draws, as plain functions.
 *
 * Both the explorer and the parity test in site/tests load this, so the curve on
 * the page and the curve in the test are the same code.
 */
(function (root) {
  "use strict";

  var STEP = 1 / 240;

  function model(response, zeta) {
    var omega = (2 * Math.PI) / response;
    return {
      omega: omega,
      stiffness: omega * omega,
      damping: 2 * zeta * omega,
    };
  }

  function analytic(response, zeta) {
    var m = model(response, zeta);
    var overshoot = zeta < 1 ? Math.exp((-zeta * Math.PI) / Math.sqrt(1 - zeta * zeta)) : 0;
    var settle;
    if (zeta < 1) settle = -Math.log(0.01) / (zeta * m.omega);
    else if (zeta === 1) settle = 6.64 / m.omega;
    else settle = 4.6 / (zeta * m.omega);
    return { overshoot: overshoot, settle: settle };
  }

  /* Position over time, from 0 to 1, sampled every STEP seconds. x starts at -1. */
  function simulate(response, zeta) {
    var m = model(response, zeta);
    var k = m.stiffness;
    var c = m.damping;
    var a = analytic(response, zeta);
    var duration = Math.min(6, Math.max(1, a.settle * 1.4));
    var steps = Math.ceil(duration / STEP);
    var positions = new Array(steps + 1);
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
    return { positions: positions, duration: duration, step: STEP };
  }

  var api = { STEP: STEP, model: model, analytic: analytic, simulate: simulate };
  if (typeof module === "object" && module.exports) module.exports = api;
  else root.TactileSpringMath = api;
})(typeof globalThis !== "undefined" ? globalThis : this);
