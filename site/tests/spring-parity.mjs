/*
 * The Springs page says the explorer runs the same spring the library does.
 * This test samples both and fails when the curves part company.
 *
 * The explorer's curve comes from site/js/spring-math.js, the same file the page
 * loads. The library's curve is the analytic solution of the same equation,
 * written out here from the parameters Compose takes: stiffness k = (2 pi / T)^2
 * and damping c = 2 zeta sqrt(k), with x(0) = -1 and v(0) = 0.
 */
import { createRequire } from "node:module";
import { fileURLToPath } from "node:url";
import path from "node:path";

const require = createRequire(import.meta.url);
const here = path.dirname(fileURLToPath(import.meta.url));
const math = require(path.join(here, "..", "js", "spring-math.js"));

const TOLERANCE = 0.01; // of the travel from 0 to 1
const RESPONSES = [0.15, 0.2, 0.3, 0.4, 0.5, 0.65, 0.8, 1.0];
const RATIOS = [0.2, 0.3, 0.45, 0.6, 0.7, 0.85, 0.86, 1.0, 1.1, 1.4];
const PRESETS = {
  Smooth: [0.5, 1.0],
  Snappy: [0.5, 0.85],
  Bouncy: [0.5, 0.7],
  Soft: [0.8, 1.0],
  Elastic: [0.55, 0.45],
  Interactive: [0.15, 0.86],
};

function reference(response, zeta, step, count) {
  const omega = (2 * Math.PI) / response;
  const x0 = -1;
  const v0 = 0;
  const out = new Array(count + 1);
  for (let i = 0; i <= count; i++) {
    const t = i * step;
    let x;
    if (zeta < 1) {
      const wd = omega * Math.sqrt(1 - zeta * zeta);
      x =
        Math.exp(-zeta * omega * t) *
        (x0 * Math.cos(wd * t) + ((v0 + zeta * omega * x0) / wd) * Math.sin(wd * t));
    } else if (Math.abs(zeta - 1) < 1e-9) {
      x = (x0 + (v0 + omega * x0) * t) * Math.exp(-omega * t);
    } else {
      const s = omega * Math.sqrt(zeta * zeta - 1);
      const r1 = -zeta * omega + s;
      const r2 = -zeta * omega - s;
      const a = (v0 - r2 * x0) / (r1 - r2);
      const b = x0 - a;
      x = a * Math.exp(r1 * t) + b * Math.exp(r2 * t);
    }
    out[i] = 1 + x;
  }
  return out;
}

function compare(response, zeta) {
  const run = math.simulate(response, zeta);
  const ref = reference(response, zeta, run.step, run.positions.length - 1);
  let worst = 0;
  let at = 0;
  for (let i = 0; i < run.positions.length; i++) {
    const d = Math.abs(run.positions[i] - ref[i]);
    if (d > worst) {
      worst = d;
      at = i * run.step;
    }
  }
  return { worst, at, samples: run.positions.length };
}

let failures = 0;
let worstOverall = 0;
let worstCase = "";

const rows = [];
for (const response of RESPONSES) {
  for (const zeta of RATIOS) {
    const r = compare(response, zeta);
    if (r.worst > worstOverall) {
      worstOverall = r.worst;
      worstCase = `response ${response}, ratio ${zeta}`;
    }
    if (r.worst > TOLERANCE) {
      failures++;
      rows.push(`FAIL response ${response} ratio ${zeta}: ${r.worst.toFixed(4)} at ${r.at.toFixed(2)}s`);
    }
  }
}

for (const [name, [response, zeta]] of Object.entries(PRESETS)) {
  const m = math.model(response, zeta);
  const k = Math.pow((2 * Math.PI) / response, 2);
  const c = 2 * zeta * Math.sqrt(k);
  if (Math.abs(m.stiffness - k) > 1e-6 || Math.abs(m.damping - c) > 1e-6) {
    failures++;
    rows.push(`FAIL ${name}: stiffness ${m.stiffness} vs ${k}, damping ${m.damping} vs ${c}`);
  }
  const r = compare(response, zeta);
  if (r.worst > worstOverall) {
    worstOverall = r.worst;
    worstCase = `${name} preset`;
  }
  if (r.worst > TOLERANCE) {
    failures++;
    rows.push(`FAIL ${name} preset: ${r.worst.toFixed(4)} at ${r.at.toFixed(2)}s`);
  }
}

console.log(
  `spring parity: ${RESPONSES.length * RATIOS.length + Object.keys(PRESETS).length} cases, ` +
    `worst divergence ${worstOverall.toFixed(5)} of travel (${worstCase}), tolerance ${TOLERANCE}`
);
for (const row of rows) console.log(row);
if (failures > 0) {
  console.log(`${failures} case(s) outside tolerance`);
  process.exit(1);
}
