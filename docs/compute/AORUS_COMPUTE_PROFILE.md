# Compute profile: the "aorus" workstation and SoftBox gliding-assay campaigns

Reference for deciding between cloud rental and buying more local machines. Measured 2026-12-11 unless noted.

## 1. The machine

| Part | Spec |
|---|---|
| CPU | Intel Core i9-9900K (2018), 8 physical cores / 16 threads, 3.6 GHz base, ~5 GHz boost |
| RAM | 32 GB (31 GB usable) |
| GPU | NVIDIA GeForce RTX 5070, 12 GB VRAM, 250 W power limit, driver 595.112 |
| Storage | 1 TB NVMe SSD (336 GB free) |
| OS / toolchain | Ubuntu 22.04, Java 21 (OpenJDK), TornadoVM 4.0.1-dev (Java to NVIDIA PTX GPU compiler) |

## 2. What the software is

SoftBox is a physics simulation of an in-vitro myosin gliding assay: about 400–1600 myosin motors per µm² on a
glass surface push a single actin filament (about 2 µm long, 24 flexible segments). Every motor and filament
segment is integrated each timestep with Brownian noise.

- **Timestep:** dt = 1.25e-7 s, so 8 million steps = 1 simulated second.
- **Data placement:** all state lives on the GPU. The CPU launches a fixed sequence of small GPU kernels every
  step and reads back a few numbers occasionally.
- **Precision:** single precision throughout.

## 3. Performance characteristics (the important part)

**The workload is limited by kernel launches, not by GPU arithmetic.** Each step launches many small GPU kernels,
each costing a fixed ~115–130 µs of host/driver overhead. Measured on a running job:

| Resource | Use per job |
|---|---|
| CPU | ~1 core at 100% (one host thread drives the GPU) |
| Host RAM | 1.3–4.9 GB resident (JVM capped at -Xmx6G; grows over a long run) |
| GPU memory | ~0.4 GB |
| GPU power | 62 W total for 2 jobs, out of a 250 W limit |
| GPU "utilization" | ~85% (kernels are resident most of the time but tiny; the GPU's capacity is mostly idle) |

Consequences:
- **A bigger GPU (RTX 5090, A100, H100) is not expected to help much.** Single-thread CPU speed, driver launch
  latency and PCIe latency matter more. This hasn't been benchmarked on other hardware yet.
- **Running jobs side by side on one GPU saturates quickly.** On this machine (d400, v6 model):

| Jobs at once | Per job (steps/s) | Total (steps/s) |
|---|---|---|
| 1 | ~143 | ~143 |
| 2 | ~126 | **~250 (best)** |
| 3 | ~65 | ~195 |
| 4+ | ~50–90 | flat or worse; host RAM ran out at 4 long jobs (one job killed) |

  The current canon v7 model at d400 runs 2 jobs at ~114 steps/s each (~228 total; 9 ms/step).
- **More machines scale linearly**, because campaign jobs are independent (one run = one motor lawn × one
  condition). A second identical machine doubles throughput.
- **A CPU-only fallback exists but is ~3–6× slower per job** (17–69 steps/s per core, depending on scene).
  It's used only for validation, but CPU jobs can use the otherwise-idle cores (one job = one core).

**Checkpointing:** long runs write `checkpoint.bin` and can `-resume`, but resuming rewrites some output files, so
they have to be backed up and stitched. This makes interruptible ("spot") cloud instances possible but fiddly.

**Reproducibility:** a 10k-step "canon gate" run is checked bit-for-bit against a stored golden trajectory on
*this* GPU and toolchain. A different GPU model needs its own golden recorded. Results across hardware agree
statistically, not bit-for-bit.

## 4. Typical campaign shape

Results must replicate across independent random motor lawns (usually 3 lawns: 02, 03, 04), and treatments are
compared on matched lawns. A campaign is therefore a queue of independent long runs, run 2 at a time.

| Run type | Steps | Simulated time | Wall time on aorus (2 at once) | Output |
|---|---|---|---|---|
| Standard (10 µM ATP) | 24M | 3 s | ~2.4 days | ~1 GB |
| Low ATP (5 µM) | 48M | 6 s | ~4.9 days | ~2 GB |
| Canon gate (after any code change) | 10k | — | ~1–2 min | small |

Recent campaigns:

| Campaign | Runs | Total steps | Wall time on aorus |
|---|---|---|---|
| CANON_V6_PAIR (Dec 4–9) | 4 × 24M | 96M | 5.3 days |
| LOWATP5_PAIR (planned Dec 3) | 6 × 48M | 288M | ~13 days |
| CANON_V7 (started Dec 9, running) | 9 × 24M + 3 × 48M | 360M | ~18 days |

**Machine-hours:** one 24M run ≈ 29 machine-hours of a whole aorus-class box (at 2 jobs per box). CANON_V7 ≈ 440
machine-hours.

Utilization has been near-continuous: one campaign queue finishes and the next starts. The bottleneck is time to
result, since each campaign gates the next modeling decision.

## 5. Cost comparison (estimates, December 2026 prices)

Assumes a rented or new machine matches aorus speed. That's unverified; benchmark first (§6).

**Cloud** (hourly; gaming-class GPUs are the right match, data-centre GPUs are wasted money here):

| Option | $/hr | 24M run | 48M run | 360M-step campaign |
|---|---|---|---|---|
| Vast.ai RTX 4090, typical | ~0.47 | ~$14 | ~$28 | ~$210 |
| Vast.ai RTX 5090, typical | ~0.67 | ~$20 | ~$40 | ~$295 |
| RunPod Secure RTX 4090 | ~0.89 | ~$26 | ~$52 | ~$390 |
| AWS g6.xlarge (L4, 4 vCPU) | ~0.80 | ≥$24 | ≥$47 | ≥$350 (likely slower) |
| Interruptible 4090 | 0.26–0.60 | $8–18 | $16–35 | $115–265 (needs resume handling) |

Cloud's real benefit is parallelism: renting 6–12 boxes runs a whole campaign at once (days instead of ~18) for
about the same total cost.

**Buying local** (Costco prebuilt gaming desktops, RTX 5070 / Ryzen 7 9800X3D or Core Ultra 7, 32 GB RAM):
~$1,400 on sale to ~$2,300 list. A newer CPU is likely *faster* than the i9-9900K for this launch-bound workload.

| Purchase price | Payoff vs ~$0.47/hr cloud | Payoff vs ~$0.89/hr cloud |
|---|---|---|
| $1,400 | ~5–6 months at 24/7 | ~3 months |
| $2,300 | ~9 months at 24/7 | ~4–5 months |

Half-time use doubles these. Electricity is ~0.35–0.45 kW per box under load; cost depends on solar/net-metering
terms. Buying the same GPU model (RTX 5070) probably lets the existing canon-gate golden be reused; an RTX 5080
probably adds little for its extra cost.

## 6. Open questions worth benchmarking before spending

1. Steps/s of one standard job, and of 2 jobs, on a newer CPU (Ryzen 9800X3D / Core Ultra) with an RTX 5070 or
   4090. Expectation: equal or faster than aorus. A ~1 hour cloud rental (~$1) answers this.
2. Whether a single machine with **two GPUs** gives ~2× (each GPU its own launch queue), a cheaper route than a
   second whole machine. Untested.
3. Whether the newer GPU generation changes launch overhead (CUDA graphs aren't used by TornadoVM here).
