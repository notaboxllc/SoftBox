# Soft Box Project Journal

### 2026-12-10 — SPIKE LOG: spikes.tsv for the rare nN bond-force spikes (output only)

**Why.** Every low-ATP run (v5, v6) logs 1-12 bond-force spikes >200 pN per 3 s (peaks 0.5-10 nN), always on rigor
heads in long bonds (0.6 to >100 ms), lasting 1-2 steps; none at saturating ATP. Leading guess: with rupture off, a
long rigor bond is dragged until the S2 goes taut and the stiff axial mode overshoots at dt. Alternatives: a site /
segment hand-off jump, a z-slab wall kick.
**What.** `-spike-log-pn <pN>` (default 200; 0 = off), `-spike-max-rows` (default 5000). Each step whose largest bond
force exceeds the threshold writes a `spikes.tsv` row for that motor, plus one `after` row on the next step: force now
and previous step, axial/perpendicular to the segment, segment/site/arc now and previous step, S2 extension, max S2
link strain and the axial force it implies (ks, l0 per motor), lowest free S2 node above the floor, filament floor and
ceiling clearance. Uses only host data plus the lean demand pull the episode log already does.
**Checks.** v7 canon gate PASS (bit-identical). Functional run (lawn 02, 40k steps, threshold 8 pN): 266 spike + 208
after rows, columns consistent.

### 2026-12-09 — CANON_V6_PAIR finished; v7 merged; CANON_V7 started

**v6 psi+4, 10 uM, d400, 3 s, lawns 02-04 (turns/um, SE from 0.25 s blocks after a 5 ms burn):** -1.20 +- 0.73 /
-1.70 +- 0.60 / -2.16 +- 0.78; pooled -1.69 +- 0.41 (lawn spread 0.28). **Right-handed, opposite to Beausang
(+2.1 in our convention)**, and unchanged from v5 (-1.82 +- 0.39): the v6 energy roll joint did not move the twirl.
v 0.18-0.24 um/s, avgBound 55-57, 0 invalid on all lawns.
**Rigid rod (lawn 02, `-filsegs 1 -rigid-len-segs 24`):** -2.13 +- 0.36 turns/um, v 0.20, avgBound 53.4; minus flexible
lawn 02 = -0.94 +- 0.81 (1.2 sigma, one pair). Not dramatically different; jba is not pursuing rigid vs flexible.
**Then:** merged `dimer-canon` (v7 + attachment telemetry) into this tree, rebuilt, canon gate PASS (v7 bit-identical);
started `CANON_V7` park_queue (MAXJ 2) 2026-12-09 20:21: psi4 10 uM lawns 02/03 first. Runs confirmed canon v7, native
lattice, no deviations, telemetry columns present.

### 2026-12-08 — VILFAN REVISIT: the July "below Vilfan's threshold" occupancy conclusions are withdrawn

Analysis only, no run. Report `docs/twirl/VILFAN_REVISIT_2026-12-08.md`; data `RUN_LOGS/vilfan_revisit_2026-12-08/`
(`scripts/vilfan_axes_from_episodes.py`).
- **Two comparison errors.** D1 (`LOW_ATP_DENSITY_OCCUPANCY.md`) set raw N_b on a 2.11 um rod against thresholds from
  Vilfan's 5.5 um filament; per um the July d400 low-ATP point (14.4/um) is at his full-strength regime (14.3/um).
  T3 (branch `feature/vilfan-low-occupancy-brownian`, 04ecfe2) estimated "biological" occupancy from saturating-ATP
  duty, but twirling is a low-ATP assay. The thresholds of Vilfan's own model, the 96 % native-lattice target zones
  and the roll-noise survival all stand.
- **Canon v6 (psi4, 10 uM, d400, 3 lawns) on Vilfan's axes:** 12.6-13.6 bound/um (his full regime); duty 0.14-0.24
  (his operational 0.26); k_D 45-46 /s (his 50 /s at 10 uM); per-motor k_A 14.4-15.0 /s; k_D/k_A 3.1 (his ~1.9 at
  10 uM; July was ~18); bound time 86 % rigor. The one big difference is angular selectivity: alpha_eff ~0.4-0.5
  from bound azimuth 48-51/36/14-15 % lower/side/upper vs his alpha >= 3.7 (our dock is 5.4 kT/rad^2 but in series
  with hinge + swivel).
- **Tests for any current-model vs Vilfan comparison (report sec. 4):** attachment telemetry in v7 episodes.tsv before
  CANON_V7 starts; repeat the axes on the v7 baseline; run Vilfan's reduced model with our measured parameters (CPU);
  psi0 v7 arm (queued); lattice-mirror arm only if psi0 resolves a twirl.

### 2026-12-08 — ATTACHMENT TELEMETRY in episodes.tsv (output only; for the Vilfan comparison)

Six columns appended to `episodes.tsv` (`SiteNormalLongGlideHarness.attachTelemetry`), taken at the first episode
sample after binding: `site_id`, `site_az_deg` (site normal about the filament axis, 0 = facing the lawn, + = right-hand
about barbed u), `base_az_deg` (direction axis -> motor base E, same convention), `mismatch_deg` (wrapped site - base:
Vilfan's theta seen from the motor), `xi_nm` (site minus base along barbed u), `roll_rad` (whole-filament accumulated
roll). Why: lets CANON_V7 measure attachment-weighted angular selectivity and Vilfan's before/after zone bias from
the production runs (`docs/twirl/VILFAN_REVISIT_2026-12-08.md` in the main tree, sec. 4 item 1).
- **Gate:** `canon_gate.sh` (v7) PASS, trace identical to `fixtures/canon/v7_lawn02_10k.golden`. The 10k gate writes no
  episode rows, so a functional check ran: `RUN_LOGS/telemetry_check_20261208` (lawn 02, 60k steps, `-episodes 2000`):
  202 rows, 0 invalid; site azimuth by attachment 51/37/12 % lower/side/upper matches the time-weighted azClass
  occupancy 51/38/11 %; base_az agrees with the existing base_perp columns to 0.024 in cosine (filament tilt);
  mismatch |<60|/60-120/>120 = 65/28/7 % (alpha_eff ~0.7 seen from the motor; early transient, one lawn).
- **Caveat:** values are at the first sample after binding, so with canon_glide's `-episodes 10000` (1.25 ms) episodes
  shorter than one stride are not recorded at all (already true of every episodes.tsv column).

### 2026-12-07 — CANON V7: binding site on every actin subunit (native lattice); v6 psi0 + ATP series held for it

**Decision (jba).** The twirl campaign now tests Beausang 2008's proposed mechanisms, so the lattice should be the one
their reasoning assumes. Stride-vs-helix and target-zone (Vilfan 2009) selection both need the head to choose among the
real subunits; every4 two-strand offers half of them with an artificial 10.8 nm / +54 deg period (and weakens the
target-zone bias 2-4x, LATTICE_AUDIT_2026-11-05). Rigor drag is lattice-independent. Structure agrees: decorated actin
is 1:1, and the steric reason for dropping the same-strand infill was never valid in this model.

**Change.** SiteNormal `-site-lattice every4|native` (the native mode already existed; the harness could not select it).
Native turns off the +1-subunit two-strand partner (would duplicate the next site) and widens the bounded site search
+/-3 -> +/-5 sites (capture window at 2.75 nm rise). No kernel edit. Canon v7: preset `-site-lattice native`, row
`site_lattice` = `native every-subunit`. Checks (worktree build): `-site-lattice every4 -deviate site_lattice`
reproduces the v6 golden bit-for-bit (12 trace lines); v7 golden recorded and re-run PASS.

**First look (lawn 02, 10 uM, d400, 5 ms, same load):** native captures 28 / avgBound 14.4 vs every4 17 / 6.3; 0 invalid;
peak axial 9.6 pN. Cost per step identical (16-17 ms/step both, with 3 JVMs on the GPU): the "2.7x" seen first was
contention, not the lattice. Steady-state cost with more heads bound still to be read from the v7 baseline.
**Note:** a third GPU JVM slows the others ~2x (6-8 -> 16-17 ms/step); keep tests short while campaigns run.

**Torque bookkeeping (clarified).** v6 shrank the by-state torque vs measured-roll gap from 10x (v5 psi4) / 215x (v5 psi0)
to 3.5-4x (v6 psi4 lawns 02/03). Not closed: the net is ~2 % of two opposing ~120-turn terms (ADP right, rigor left),
so a missing channel of a few % (dock couple? wall torques, excluded by design) explains it. Measured roll is unaffected.

**Queue.** CANON_V6_PAIR psi0 x3 and ATP 5/20 uM x6 commented out (`#HOLD-v7`, backup `jobs.txt.bak_20261207`);
psi4_lawn04 + rigid_psi4_lawn02 keep running (v6 psi4 set + flexibility test, ~Dec 9). CANON_V7/jobs.txt prepared, not
started: v7 psi4 10 uM baseline -> 5 uM (6 s) -> psi0 -> 20 uM, lawns 02-04. Launch after the v6 jobs finish and the
main tree is rebuilt at v7. Pre-registered resolution ~+/-0.7 turns/um per lawn; paired ATP effect detectable ~1.5.
v5 partial 5 uM (1.7 s) gave -1.83/-2.21 vs 10 uM -1.76/-1.38 on lawns 02/03: no leftward shift so far.

### 2026-12-04 — CANON V6: energy-based roll-spring joint (the v5 joint turned torque dipoles into net roll)

**Finding.** The 10 uM ROLL AUDIT (CPU, 30k steps from the psi0 lawn02 checkpoint) closes only once the roll spring is
counted: bonds +0.189 turns, roll spring -0.142, Brownian -0.063, sum -0.016 vs transported roll -0.015. A spring
that is internal to the filament should contribute zero. Free-filament control `-roll-ctl T [-roll-ctl-stride k|-k]`
(no motors, 0.1 s): a zero-net dipole +T seg 0 / -T seg 23 spun the filament at ~-16 % of T/gamma (3 seeds; k=6/12/23
scale with separation; linear and odd in T; zero with the spring off). Single end-segment torque delivered 0.91.
Cause: torque applied about the owner (pointed-side) axis to both segments + projection twist; ~0.6 %/joint at the
0.11 rad bends. RollSpringNetTorqueProbe had seen spring -15 vs rigid -5.2 turns/um earlier but tested straight chains.
Also fixed: `-resume` jumped the roll accumulator (seedPrevY now after readState); affected LOWATP10_TORQUE x2, two
CANON_V4 pilots and one TWIRL_SWIVEL run.

**Fix (jba: adopt as canon v6).** `RollSpringSystem.transportTwist` + discrete-elastic-rod gradient torques
(rollParams[3] mode+10). Controls all pass (dipole 0.000, single-segment 1.000, spring term 0.0000, coupling and bend
unchanged). Canon v6: preset `-rollspring-energy`, row `40 energy`, kernel check, golden re-recorded, gate PASS.
`-rollspring-legacy -deviate roll_spring` = v5. CPU/GPU `-chain-equiv 5000` (new hot kernel; 5x0.6 um,
4800 motors, 24 segments, 10 uM): **0 boundSeg / nucleotide mismatches over 3565 bound motor-steps**; filament <= 3.8e-6
um (legacy-joint control, 1000 steps, same scene: 1.1e-6) -- float32-level, not bit-identical. Head frames decorrelate
by step 200 in BOTH joints (legacy max|dhc| 0.38 by t=1000), i.e. the documented chaotic free-roll mode in this scene,
not the new kernel. Logs `CANON_V6_PAIR/equiv_v6.log`, `equiv_legacy.log`.

**Campaigns.** LOWATP5_PAIR (v5) stopped by jba (psi4 lawns 02/03 partial, ~1 day in). New CANON_V6_PAIR: psi+4 lawns
02-04 at 10 uM, d400, 3 s (LOWATP10_PAIR conditions) + `rigid_psi4_lawn02` (`-filsegs 1 -rigid-len-segs 24`: one
rigid rod of the same 4.21 um contour; plain `-filsegs 1` gives 2.1 um). Two GPU jobs at a time. Every v5
flexible-chain twirl number (LOWATP10_PAIR -1.82 +- 0.39, psi0 null) is superseded pending these.

### 2026-12-02 (pm) — Independent review in; swing-tilt sign mapping checked end to end (structure + model): no sign error

ChatGPT's review (`docs/twirl/SIGN_AUDIT_INDEPENDENT_REVIEW_2026-12-02.md`, merged from main) found no sign error in
the actin helix, site frame or read-out; the weakest link was the psi mapping. Done today
(`docs/twirl/SIGN_AUDIT_FOLLOWUP_2026-12-02.md`):
- **Structure** (`scripts/structure_swing_handedness.py`, 8R9V -> 8RBF, CA only): actin -166.7 deg / 28 A (left-handed),
  strands +26.5 deg (right-handed); polarity from SD2->SD3 and from the lever tip agree; the swing is RIGHT-handed for
  the lever tip, lever helix and converter (psi_struct +1.6 to +10 deg depending on where the tangent is taken).
- **Model** (`-stroke-fixture`, one motor, Brownian off, 4 azimuths, psi -4/0/+4, new SIGN AUDIT line): +psi moves the
  lever tip right-handed relative to the site AND makes the filament roll more right-handed at EVERY site. The mapping
  structure -> psi -> twirl keeps its sign. sg = +1 for every motor (a rotation cannot flip a triple product).
- **New:** the single-stroke roll is dominated by a psi-INDEPENDENT, site-dependent term (up to 16 deg per stroke) whose
  sign is OPPOSITE to a rigid-screw expectation; it averages out over a lawn (psi0 null). Mechanism untested
  (hypothesis: radial S2 pull on the off-axis lever tip).
- Repo: `threejs_*` viewer symlinks now ignored; brief clarifies rigor heads are ~93 % of bound time (the review misread
  "detach cause rigor" = rupture).

### 2026-12-02 — LOWATP10_PAIR finished: psi +4 twirls RIGHT-handed at Beausang's speed; psi 0 null; handedness re-verified

**Result (6 x 3 s, 10 uM, d400, canon v5, rupture off; finished 2026-11-14, every run launched once, 0 invalid).**
v 0.19-0.22 um/s, avgBound ~54, height mean ~21 nm, every detachment ATP-driven. Turns/um, SE from 0.25 s blocks
(11 per run, first 5 ms burned):

| | lawn 02 | lawn 03 | lawn 04 | pooled |
|---|---|---|---|---|
| psi +4 | -2.08 +- 0.54 | -1.11 +- 0.72 | -2.26 +- 0.73 | **-1.82 +- 0.39** |
| psi 0 | -0.65 +- 0.79 | +0.32 +- 0.84 | -0.23 +- 0.79 | **-0.18 +- 0.47** |
| paired psi4 - psi0 | -1.44 | -1.43 | -2.03 | **-1.63 +- 0.61** |

- psi +4 twirl exists (4.6 sigma, every lawn) and is RIGHT-handed, about as at saturating ATP (canon v4: -0.9 to -1.7).
  Beausang 2008 (left-handed, ~+2.1 in our convention) is ~10 sigma away. Lowering ATP to his speed changes neither
  sign nor (much) size.
- The tilt causes it: paired -1.63 (2.7 sigma, same sign on all lawns), matching the -1.3 predicted from the 20 uM pilot.
  psi 0 is consistent with zero: nothing in the model supplies a left-handed twirl at our broad (~85 deg) capture zone.
- Measured per-lawn SE (0.54-0.84) is better than the pre-campaign +-1.16.

**Handedness re-verified (jba asked: the near-equal magnitude with opposite sign is jarring, and earlier models twirled
left).** Convention: roll is right-hand about u (barbed, +x); glide is pointed-first (-x), so + roll = omega antiparallel
to v = LEFT-handed. Independent frames-only readout (probe label azimuth about the barbed axis vs centroid motion; no
harness roll code; scratch script): psi4 lawn 02 -2.10, psi0 lawn 02 -0.64, psi4 lawn 04 -2.18 turns/um, RIGHT-handed,
matching the harness. The same readout on the September long run `d800_epsM1p25_fdt_maty6` gives +3.00 turns/um,
LEFT-handed (harness +2.98). So the convention is unchanged across eras. Every earlier left-handed twirl (Sep-Oct long
runs, +6-8 turns/um low-ATP pilots) carried `stroke_skew_deg -1.25`, whose sign was CHOSEN left-handed (cryo-EM measured
+1.25); the Nov 3 control was psi = -10 by design. Both structural chiral inputs taken literally (eps +1.25, psi +4) are
right-handed. The model now reproduces Beausang's own paradox: right-handed stroke, yet left-handed twirl in experiment.
The magnitude match is not tuned: k ~0.33 turns/um/deg (flexP) x 4 deg ~ 1.3.

**Next (jba 2026-12-02): roll torque by nucleotide state** (Beausang's rigor-drag hypothesis). New read-only diagnostic in
`SiteNormalLongGlideHarness`: per-step sum of each bound head's axial couple on its segment, (bondData 9..11).u, by state,
-> summary line "ROLL TORQUE BY STATE" (mean torque and the roll it drives, vs measured roll), plus per-episode
`J_ADPPi/J_ADPearly/J_ADPlate/J_rigor` (pN.nm.us) in episodes.tsv. canon_gate PASS. Launched 08:39 as
`campaigns_2026-11/LOWATP10_TORQUE`: the lawn-02 psi4/psi0 pair resumed from the 3.0 s checkpoints (copies) to 3.5 s,
~11 h. The 10k-step gate run is too short to check the torque total against the roll (Brownian dominates at 1.25 ms).

### 2026-11-05 — Campaign switched to 10 uM (LOWATP10_PAIR, launched); 20 uM psi0 at 1.29 s; zone + literature

**Decision (jba).** Run the psi4/psi0 pair at **10 uM** instead of 20 uM, lawns 02-04, d400, 3 s, canon v5, rupture
off. Reason: Beausang 2008 analysed filaments at 0.1-0.25 um/s (their polTIRF could not follow >0.25 um/s, >15 uM),
while 20 uM glides at 0.5 um/s here. Beausang did NOT report a larger twirl at lower speed: the pitch was insensitive
to velocity and ATP over 5-20 uM. No rate constant changed (jba suggested one; declined under the no-tuning rule).
Predicted v at 10 uM is about 0.25 um/s (about 5 nm per ATP-limited attachment), untested on this motor. Expected
resolution: +-1.16 turns/um per lawn, +-0.67 pooled; Beausang's +2.1 at about 3 sigma; psi effect (-1.3) about
1.4 sigma. Launched 23:57 with `scripts/park_queue.sh RUN_LOGS/motor_audit/campaigns_2026-11/LOWATP10_PAIR`;
about 6.7 days of GPU.

**20 uM psi0 (LOWATP_PAIR), stopped at t = 1.29 s by jba decision** (checkpoints kept, resumable; `STOPPED.txt`).
- **Low-ATP gliding works on the current motor**, rupture off: 0.49 / 0.55 um/s, about 30 bound, height p50 23 nm,
  every detachment ATP-driven, invalid 0, stationary over five 0.26 s blocks. The 2026-10-19 dock/steric motor
  stalled at this condition (rigor drag cancelled the stroke). Which later change removed the brake is not known;
  an episode impulse decomposition on the current `episodes.tsv` would say.
- **Twirl: none resolved.** +0.80 / +0.11 turns/um (lawn 02 from t = 5 ms; a +0.2 turn landing transient in the
  first ms). Per-lawn SE +-0.87 from the roll diffusion (D about 5 rad^2/s at 60 ms lags). Pooled +0.57 +- 0.61.
  Same lawn, 0-0.5 s: psi4 pilot -2.3 vs psi0 -0.07 (about 1 sigma).

**Capture zone and attachment rate** (`docs/twirling/LATTICE_AUDIT_2026-11-05.md`): the zone is about 85 deg wide
(alpha_eff about 0.5) in every run. Cause: head freedom via the S2 swivel and hinge, NOT the missing sterics (S2 and
lever clear the actin). k_A about 22 /s at low ATP; duty ratio not the barrier. Lattice: correct handedness, half of
native density.
**Literature** (`docs/twirl/HMM_BINDING_AZIMUTH_LITERATURE_2026-11-05.md`): no gliding-assay measurement of binding
azimuth exists. Vilfan's narrow zone comes from Steffen 2001, which used S1 on a bead (no S2). The indirect evidence
favours a broad zone for tethered heads.

**Code (physics-neutral, canon_gate PASS v5):** frame index = t / VIZ_STRIDE so a `-resume` continues numbering;
`HeadChainSystem.siteCouple` local `eps` renamed `psi` (hp[3] is the swing tilt).

### 2026-11-04 — Low-ATP pilots, canon v4 reference lawns, mechanism survey; LOWATP_PAIR campaign parked

Full handoff (results, conventions, launch procedure, open items): `docs/twirling/HANDOFF_2026-11-04.md`.

**Headline.** Every run so far twirls RIGHT-handed (negative turns/um), at saturating ATP and at 20 uM. Experiment is
left-handed: Beausang 2008, myosin II, about +2.1 turns/um in our convention. This is what canon v4 predicts, since the
structural swing (psi +4) is right-handed. Lowering ATP has not brought in a left-handed mechanism, but the low-ATP
evidence is about 1-1.5 sigma on one lawn.

**Canon v4 reference, saturating ATP, d1600, 0.3 s** (`campaigns_2026-11/CANON_V4`):
- lawn 02: 5.04 um/s, avgBound 10.2, **-1.67 turns/um**, height p50 38.5 nm;
- lawn 03: 5.27 um/s, avgBound 10.6, **-1.07 turns/um**, height p50 40.5 nm;
- invalid 0 on both.
The predicted value was about -1.3. Lawn 04 is running; at 0.196 s it reads -0.41 turns/um.

**Low-ATP pilots, 20 uM, k_ATP 5, lawn 02** (`CANON_V4/pilot`).
- At 60 ms:
  - d100 / 200 nm ceiling floats off (avgBound 0.8, height 82 nm);
  - d400 / 200 nm: avgBound 21.6, height 27.5 nm;
  - d100 and d200 with a 45 nm ceiling (declared `-deviate z_slab`; jba: lower the ceiling, add no force) sit at
    22.5 nm, but touch the ceiling 30 % of the time.
- Extended to 0.5 s (resumed once, stitched):
  - d400 / 200 nm: avgBound 33.8, 0.51 um/s, roll -0.70 turns, **-2.3 turns/um**, height p50 22.5 nm, ceiling contact 0 %;
  - d200 / 45 nm: avgBound 16.1, 0.58 um/s, -0.57 turns, **-1.7 turns/um**, height 21.5 nm, ceiling contact 24 %.
- In both extended runs, all detachments were ATP-driven and invalid was 0.
- The thermal roll spread at 0.5 s is about 0.4-0.6 turns, and both runs are on one lawn: a hint only.
- Correction: I earlier told jba the height was "15 nm". That read the absolute `z_now_nm`; the lawn is about 7 nm
  below z = 0.

**Mechanism survey (subagent, all model generations).**
- No twirl mechanism has been resolved at low ATP across independent lawns.
- No low-ATP zero-chirality control has ever been run.
- long4um d600 20 uM (pre-head-chain, 4 lawns, 2 s) gave +2.53 / -11.33 / +22.76 / -0.67 turns/um: null, never
  journaled until now.
- Eps (stroke skew) has lost its lever arm under the head chain. bindAzim now reaches only the F8 anchor (about
  0.08 nm per stroke) and the dock target, rotated about the filament axis in series with kappa 23.4: at most about
  0.5 pN.nm per head.
- Recommendation accepted by jba: do not revisit eps.

**Resume pitfalls found.**
- `-resume` resets the roll, avgBound and capture accumulators, and rewrites the trajectory and episodes; fwd is
  continuous.
- It also restarts viewer-frame numbering at 0, overwriting earlier frames. Fix planned: frame index = t / VIZ_STRIDE
  (not applied yet).

**New tools (uncommitted).**
- `scripts/park_queue.sh`: unattended queue and watchdog; resumes from checkpoints, at most 3 JVMs, refuses without
  the recorder, never kills anything.
- `scripts/stitch_resume.py`: joins resumed segments so roll is cumulative.

**Decision (jba): "run the pair at d400".** `campaigns_2026-11/LOWATP_PAIR/jobs.txt`:
- 20 uM, d400, 3 s, canon v5, rupture off.
- psi +4 (canon) vs psi 0 (`-swing-tilt 0 -deviate swing_tilt_deg`), paired on lawns 02-04.
- psi 0 is the missing null control and isolates helix-step and rigor-drag twirl (Beausang's candidates).
- `psi4_lawn02` continues the d400 pilot from step 4,000,000.
- About 11 days for all six runs. Not yet launched: the pre-launch steps (frame fix, gate, migration) wait for lawn 04
  to finish.

**Literature, Nishizaka 1993 (read 2026-11-04: abstract, plus Beausang's and Vilfan's discussion; full text
paywalled).**
- With HMM at 1-2 mM MgATP, a supercoiling assay shows a RIGHT-handed torque. So our saturating-ATP right-handed twirl
  AGREES in sign with the only high-ATP experiment.
- The conflict with experiment is only at low ATP (Beausang, left-handed, 5-20 uM).
- Beausang (rigor drag) and Vilfan 2009 (target-zone binding with an opposite-helicity stroke) both propose an
  ATP-dependent crossover from right-handed to left-handed. That makes the low-ATP psi4/psi0 pair the discriminating
  experiment.
- Also from Beausang: only about 20 % of their filaments twirled (94 left, 3 right), at 0.1-0.5 um/s.

**Open.** Push v5 to main? Rigor rupture (off)? Should 45 nm become canon? How long is jba away (chain lawns 05/06)?

### 2026-11-03 (later) — CANON V5: k_ATP = 5 /uM/s; low-ATP condition 20 uM; first low-ATP pilots on the current model

**Decision (jba).** 20 uM ATP, the top of Beausang's 5-20 uM, and k_ATP 5 /uM/s.
- Evidence (JOURNAL 2026-10-12): Capitanio 2012 raw data (PMC6565606), single-molecule fast skeletal myosin at 15 uM,
  76 /s at zero load; vs 2.4 for solution acto-S1 (Ritchie 1993).
- Canon v5: preset `-atp-k 5`, row 5. The v5 golden's step, twist and steric lines are identical to v4 (k_ATP is inert at
  saturating ATP).
- The running v4 saturating queue: lawn 02 is on the v4 binary; lawns 03 and 04 will start on v5. The physics is
  identical at saturating ATP, but their manifest will read v5.

**Pilot 10 uM / k 2.4 (old rate), d1600, lawn 02, 160k steps (20 ms).** Bound heads climbed 9 -> 189 and were still
rising (cap 233, det 44). Forward travel was +7 nm; v_win fell 3.5 -> 0.35 um/s. Not at steady state, but heading for a
rigor jam: each head waits ~40 ms for ATP. Cost: 23 ms/step sharing the GPU.
**Pilots now running:** 20 uM / k 5 (atpOn 100 /s) at d400 and d1600, lawn 02, 480k steps (60 ms), sharing the GPU
with the queue (~30 ms/step).

### 2026-11-03 — CANON V4: psi = +4 deg, sign taken from structure; twirl handedness is now an output

**Sign check (no sign error).**
- Model: in `HeadChainSystem.siteCouple`, psi < 0 gives s.(u x n) < 0, a left-handed swing. That matches the
  left-handed twirl measured at psi = -10 (flexP).
- 8R9V -> 8RBF, same frame: the lever tip moves +53 A axially and +5.9 A along u x n, a RIGHT-handed swing,
  psi = +4.5..6.4 deg. This agrees with Klebl 2025 ("4 deg right-handed") and does not depend on the polarity assigned to u.
- Beausang 2008 (BJ 95:5820) made the same argument: the docked myosin II swing is ~20 deg right-handed (Lys843), yet
  myosin II and V twirl left-handed (0.47 / 1.7 um pitch), so the twirl "is not explained by the path of the power
  stroke". They also report only weak coupling between linear and angular velocity.
- So this is not a difference between isoforms. At -4 deg, the v3 sign was a structural feature with its sign inverted.

**Decision (jba).** Follow the structure: psi = +4 deg, canon v4. The twirl is reported as it comes out. A right-handed
twirl would mean the swing tilt alone does not explain the experimental twirl.

**Done.**
- `ModelCanon` VERSION v4, PSI_DEG +4.
- Golden `fixtures/canon/v4_lawn02_10k.golden` recorded; gate re-run PASS (bit-identical). The manifest kernel
  check reads psi +4.00.
- Lawns 02 -> 03 -> 04 launched sequentially (`CANON_V4/queue.sh`, 2.4M steps each, ~14 ms/step, ~9.3 h per lawn).
- Linear expectation from flexP (k ~ 0.33 turns/um/deg): about -1.3 turns/um, i.e. right-handed. This is NOT a gate:
  flexT at psi = 0 was +0.78 / -0.99 / -0.24, so a +4 deg effect is near the per-lawn noise.

**Open.** Rigor rupture is still off (decide before the low-ATP canon). Not committed; main is unpushed.

### 2026-11-03 — CANON V3: model promoted to main under a manifest; psi = -4 deg (Klebl 2025), eps = 0, capture fix

**Why.** The current model (head chain, rate capture, flexible PAIRS chain, roll spring, swing tilt) lived only in
the uncommitted, non-git copy `~/Code/SoftBox-pairs` (11 new + 9 modified sources vs `ecdcb05`), and realism
features had repeatedly been dropped silently. jba: promote it to `main` and add a manifest plus checks.

**Import, gated.** The SoftBox-pairs sources and `params/pairs_table.tsv` were copied into the repo. The repo build
replays flexT lawn 02 bit-identically (step, twist and steric lines through step 10,000; `CANON_V3/import_T0`). The
sibling copies are now read-only history.

**Manifest (`softbox/ModelCanon.java`, rules in `docs/MODEL_CANON.md`).**
- 48 rows (MODEL / FIXTURE / NUMERICS), each with its canonical value, a getter that reads the RESOLVED value
  (after `cfg()`) and its basis.
- The canonical preset is prepended to every `-run`/`-chain-equiv`. An undeclared deviation stops the run before any
  wall-clock (tested: `-stroke-skew -1.25` refused).
- `-deviate <id>` declares a deviation; `-canon none` gives the old behaviour.
- A kernel cross-check confirms kappa 23.4, dock 512, psi and capture k_ori 22.38 as packed in hp/sbP.
- The manifest goes into the log and `run_config.json`.
- Opt-outs added for the canonical on-switches: `-no-head-chain`, `-no-rate-bind`, `-no-swivel-dock`,
  `-no-head-floor`, `-no-f8-tip-fix`, `-no-rollspring`, `-no-pairs`.
- Scripts: `scripts/canon_glide.sh` (canonical reference assay; campaign scripts pass assay conditions only) and
  `scripts/canon_gate.sh`, a golden trajectory of lawn 02 over 10k steps, `fixtures/canon/v3_lawn02_10k.golden`.
  The gate re-ran bit-identical (PASS).

**Decisions (jba).**
- **psi = -4 deg canonical.** Klebl et al. 2025 (Nature 642:519, actomyosin-5a 8R9V/8RBF): the lever swings ~93 deg
  "predominantly along the actin axis, and is displaced azimuthally by only 4° right-handed"; "a small (4°)
  right-handed component to the lever swing". Their separate 7 deg is the tip azimuth at full lever length,
  including a 2.5 deg lever torsion. Our own measurement on the deposited models (actin-CA superposition,
  screw-operator axis; only ~2 nm of lever modelled):
  - total swing 88-92 deg;
  - psi = asin|omega.u| = 4.5-6.4 deg from the lever-helix direction;
  - ~2 deg from the converter's rigid-body rotation axis;
  - a 2-6 deg bracket, so 4 deg is central.
  Caveats: myosin-5a, not II (no myosin II measurement found); and because the converter axis is fixed in the head,
  psi rotates the whole docked head about its long axis. Sign = left-handed, matching Beausang's myosin II, as an
  input. **Open:** Klebl's swing is right-handed, and a screw's handedness does not change when the frame is
  swapped, so the myosin-5a structure taken literally predicts a RIGHT-handed twirl (psi > 0 here). Raised with jba.
  The twirl rate is reported, not fitted to Beausang.
- **eps (stroke skew) = 0 canonical.** Retired as the chirality input; the conserved-core contacts do not move
  (-0.2 deg).
- **Capture bookkeeping fixed.** Rate capture scored the stroke axis against the bare filament axis, while the bound
  dock targets the psi-turned axis. `RateBindSystem.rateGate` now stores the drawn site's target (u turned by psi
  about the head-axis target; rbC rows 8-10, sbP[47]) and `rateCommit` scores against it. It is bit-identical at
  psi = 0 (`-canon none` flexT replay identical through 10k steps). At psi = -10 the old error was ~0.09 kT per
  attachment, absorbed by the hinge.

**Bugs found on the way (fixed).**
- **eps = 0 on the GPU lean path crashed** at the first frame (`TornadoInternalError: invalid variable`). `prevNuc`
  is read only by the strokeSkew task but was in the demand-pull list, so with eps = 0 the device never allocated it.
  It is now pulled only when strokeSkew is wired. Every earlier GPU run had eps != 0, so this was latent.
- `run_config.json` was invalid JSON (`"mirror_sign": +1.0`). Fixed.
- The banner's stale "filament ~2.106 um" was removed, and the POLARITY GATE line now says the gate is NOT USED
  under rate capture with the dock.

**CPU/GPU (kernel changed).** `-chain-equiv 5000` at canon (5x0.6 um, 4800 motors, full readback): **0 boundSeg / nucleotide decision mismatches over 6287 bound motor-steps; filament <= 1.09e-6 um**;
head frame decorrelates through the documented chaotic free-roll mode (max|dhc| 1.98) -- the same acceptance as the head-chain
port and psi = -10 (`CANON_V3/equiv_canon.log`).
A first attempt with `-resident -leanreadback` compared stale host copies (dnodes 0.03 um at t=200 with no bound
motors). Lesson: chain-equiv needs full readback.

**Not decided / unchanged.** Rigor rupture stays OFF (open; decide before the low-ATP canon). The GPU "EXPERIMENTAL /
bound-branch gate not green" banner is kept. Next: canonical psi = -4 lawns 02-04 (twirl rate reported), then low-ATP.

### 2026-11-03 — SWING-PLANE TILT positive control: psi = -10 deg gives a steady LEFT-HANDED twirl on every lawn

**Mechanism (new flag, SoftBox-pairs).** `-swing-tilt <deg>` sets the head-chain stroke-axis rotation `hp[3]`
(`HeadChainSystem.siteCouple` rotates the dock target cT about aT by psi, mirror-coupled like eps). This tilts the plane
of the lever swing off the filament axis, so each stroke gets a sideways component ~stroke*sin(psi). It is distinct from
`-stroke-skew` (eps moves only the F8 anchor azimuth, R*eps ~0.08 nm/stroke) and from any bias of the pliant-hinge rest
(rotation about c moves the tip perpendicular to c, so it gives no sideways stroke). Guard: refuses without `-head-chain`.
Banner + run_config carry psi. CPU/GPU check (reduced lawn 5x0.6, 4800 motors): 0 boundSeg/nucleotide decision
mismatches over 3360 bound-steps to t=4000, filament <= 4.8e-7 um; head frame decorrelates via the documented chaotic
free-roll mode (as in the head-chain port acceptance). Log `campaigns_2026-11/SWING_TILT/equiv_psi-10.log`.

**Design.** flexP = flexT + `-swing-tilt -10` and nothing else (flag diff checked; both carry the inherited
`-stroke-skew -1.25`, `-rollspring -rollstiff 40`, `-pairs 0.1 1.0 0.003`, d1600, 24 segs, eta 0.01, no rupture,
saturating ATP). Same three lawns, 0.3 s each, GPU device-resident, run one at a time (13 ms/step alone vs 36 with 3).
psi = -10 deg is a deliberately large positive control, not a structural value.

| lawn | flexT turns/um | flexP turns/um | paired d | flexP v (flexT) um/s | flexP avgBound (flexT) |
|---|---|---|---|---|---|
| 02 | +0.78 | +3.02 | +2.24 | 5.40 (4.95) | 10.6 (8.4) |
| 03 | -0.99 | +3.23 | +4.22 | 5.92 (5.39) | 11.5 (10.9) |
| 04 | -0.24 | +3.14 | +3.38 | 4.97 (5.68) | 8.6 (10.7) |
(lawn 04 final: 0.3 s, 1.50 um glided, +4.72 turns.)

- **Resolved at the lawn level:** mean paired d = +3.28 +/- 0.57 turns/um (5.7 sigma, n = 3); same sign on all lawns;
  flexP lawn-to-lawn spread ~0.1 turns/um, against flexT's ~+/-0.9 (flexT's roll is quenched lawn noise). Rolls
  accumulate steadily from ~0.03 s (probe phase monotone), where flexT wanders and jumps.
- **Tilt, not engagement:** lawn 04 had FEWER bound heads than flexT (8.6 vs 10.7) and the same twirl.
- **Gliding unharmed:** velocity within +/-0.5 um/s of flexT, 0 invalid / solver failures; height (lawn 03 middle
  23-29 nm, lawn 04 middle 31-38 nm, ends higher) and Lp at modes 4-8 (9-19 um) as in flexT.
- **So the current model is not roll-suppressed:** given a sideways stroke component it twirls; the eps scheme alone
  does not supply one.

**Handedness trace (probe readout).** `SiteNormalLongGlideHarness` probe `phase = atan2(n_z, n_y)` of the label's
radial unit vector in the lab frame, i.e. the azimuth about +x measured +y -> +z. Increasing phase = angular velocity
along +x (right-hand rule). The filament glides pointed-end first toward -x (frames: `glideAxis` "pointed-leading = -x";
centroid x 1.00 -> -0.22 um on lawn 02). omega . v < 0 => the label traces a **LEFT-HANDED** helix. This matches the
sign predicted for psi < 0 and Beausang 2008's left-handed twirl (94/97 twirlers). Per the standing posture
(handedness is an input in this coarse model), the sign is set by the sign of psi, not predicted. The harness log
`roll=` agrees with the probe (+4.83 vs +4.82 turns, lawn 02).

**Scale, not a fit.** Assuming the response is linear in psi (untested: one psi), k ~0.33 turns/um/deg. Beausang's
twirlers (0.47 +/- 0.19 um left-handed, ~2.1 turns/um) would correspond to psi ~6-7 deg; their all-filament average
(2.7 um pitch, ~0.37 turns/um) to ~1 deg. Caveats: Beausang is whole skeletal myosin at low ATP, ours single-headed
NMII-parameterised at saturating ATP and eta 0.01; every one of our filaments twirls, only ~20 % of theirs do. jba
(2026-11-03): the numerical psi is for structural/MD work; the coarse model is not asked to supply it.

Runs: `RUN_LOGS/motor_audit/campaigns_2026-10/RATE_GLIDE_D800/flexP_fil24_d1600_lawn0{2,3,4}`, viewer
`threejs_rate_flexP_fil24_d1600_lawn0{2,3,4}`. Open: whether the twirl is linear in psi (a
psi = -5 arm would test it); low-ATP several-second runs (awaiting jba's choices on [ATP], k_ATP, rupture).

### 2026-11-02 — TRIAD vs DOCK: triad stays OFF (decision, jba); stroke skew verified unchanged; flexible chain tuned

**Decision (jba): no contact-patch triad; the head-chain dock stays the bound actomyosin interface.** The triad
(`-triad`, opt-in) was dropped silently on 2026-10-25 when `-head-chain` came in (only record: a comment in
`CHAIN_GLIDE/queue.sh`, "full-frame dock replaces it"); found today. As wired the two are incompatible: the head-chain
solve reads only the bond's net force at the F8 point (`HeadChainSystem.solve`), so a triad couple would act on the
filament with no reaction on the head. A head-chain triad was built (`HeadChainSystem.triadBond`: contacts fixed in
the head's material frame, head offsets derived from the actin points through the dock target frame => exactly
strain-free at the stereospecific pose; geometry gate PASS, max |f| 6e-28 N over 4 azimuths x 2 sgnS x 3 tilts,
rotational k 5.0 / 9.7 pN.nm/rad^2 at k_F8 2) and then BACKED OUT unrun, because the literature makes it redundant:
- rigor heads have ONE stereospecific orientation, FWHM ~15 deg (Thomas & Cooke 1980, SH1 spin label) => by
  equipartition kappa >~ 330 pN.nm/rad^2 (lower bound, our reduction). The dock's 512 is consistent with that.
- the interface is effectively rigid in series: whole rigor head 1.7 pN/nm (Lewalle 2008), compliance in the
  converter/lever (Seebohm 2009, via Caremani & Reconditi 2022); MD domain contacts 10^2-10^3 pN/nm (Baker & Voth 2013).
- a triad of F8-split springs (k_F8 1.0 pN/nm here) adds only 2.6-5 pN.nm/rad^2 (~1 % of the dock); alone it would
  leave the bound head ~70 deg rms. As a rigid interface (no dock) it needs 26-43 pN/nm per contact, which removes
  the F8 series compliance and probably needs an implicit filament side: a project, not taken.
- footprint from PDB 5JLH / 5H53 (our measurement): 5.4-6.4 nm axial, 56-68 deg azimuthal, contacts at r 3.6-3.8 nm,
  two same-strand subunits (Fujii & Namba 2017); CM loop / HLH / loop 2 form a ~1.2-2.4 nm triangle.
- 2026-09-12 (rigid rod, site latch 512): triad and single spring gave the same handed roll per eps (ratio 0.991).
What is lost without the triad: only an explicit patch geometry; torque transmission is carried by the dock.

**Stroke skew: same scheme as before.** `-stroke-skew` -> `EPS_STROKE_DEG` -> `ChiralSiteSystem.strokeSkew`
(bindAzim += mirror*eps at ADP.Pi->ADP) is byte-identical to main and unchanged since 3769ff6; the surface bond reads
bindAzim for the F8 anchor and the head-chain dock builds its target from it. So eps -1.25 IS active in every
`-head-chain` run. The HEAD CHAIN banner's "stroke skew NOT applied" refers only to an unused head-chain stroke-axis
rotation (hp[3] = 0). Other channels off: conv skew 0, registry inert, EPS_BIND 0, f8-tan 0.

**Flexible filament (SoftBox-pairs `-pairs`).** BoA's deflection benchmark pins both ends, so it mostly measures link
stretch, not bending (ratio 0.043 at fracMoveTorq 0.003 vs 0.046 at 0). Thermal tuning with Gittes cosine modes
(`scripts/filament_modes.py`) on a bare 24-seg chain: {fracMove 0.1, fracR 1.0, fracMoveTorq 0.003} => Lp ~9.7 um
(row in `params/pairs_table.tsv`). Energy per DOF: fracR 1 + rotational noise on all segments is equipartition-
consistent; default noise (BRotCoeff ends, 0 interior) runs bending cold (0.69 kT/2 interior). Not changed.
`flexT` gliding (d1600, 24 seg, 7x3 um, eps -1.25, rupture off, saturating ATP, 0.3 s, lawns 02/03/04): LS v
4.95 / 5.39 / 5.68 um/s, avgBound 8.5 / 10.9 / 10.6, 0 invalid; Lp_n modes 4-8 8-14 um, smooth (lag-1 +0.27..+0.41);
height: middle 24-32 nm, leading end 53-80 nm, trailing 37-62 nm. Roll +1.12 / -1.71 / -0.39 turns
(+0.75 / -1.01 / -0.23 turns/um): no consistent sign.

**Process rule adopted:** before any new campaign, diff its flags against the parent arm; removed or changed realism
features go to jba as decisions, not script comments or table caveats.

### 2026-10-12 — low-ATP "jam" is a slow CREEP; anchors; k_ATP 5 at 20 uM glides in Beausang's range; twirl NOT resolved

Handoff for a fresh session: `docs/twirling/HANDOFF_2026-10-12.md`. All runs SiteNormal GPU (experimental site-normal
graph), eta 0.01, dt 1.25e-7, rupture OFF, swivel + polarity gate, eps -1.25, `-noise-seed 11`, mat 6x4 um, 2.1 um rod.
**Long low-ATP runs slow down after ~0.1-0.3 s** (10 uM, k 2.4). Every rupture-off run taken long drops from the
0.13-0.29 um/s of the first 0.1 s to a CREEP of 0.03-0.09 um/s (not a stop; "jam" was too strong). The 0.1 s pilots that
gave "steady 0.17-0.25 um/s" (2026-10-08) were too short: that claim is RETRACTED as a steady state.
**Mechanism (episodes + frames).** Balance of ~13-15 pN spread over 40-60 heads; thermal force noise per head ~+-2 pN, so
a force cap cannot select the draggers. ANCHORS = forward-stroking heads whose S2 points toward the POINTED end: mean
-0.3..-0.5 pN over the attachment vs +0.1..+0.2 pN for the others. Stroke-axis vs S2-direction alignment decorrelates
over ~0.3 s (corr +0.59 -> -0.05) = the slowdown time. Tether curve (rigor force vs glide offset): within +-0.5 pN over
+-35 nm, stiff only at the ends (+1.4 pN at -42 nm, -3.5 pN at +42 nm) => many weak pulls, no wall.
**Sensitivity pilots, seed 20260901, d400 unless stated, speed fitted after 0.1 s (um/s, to ~0.5 s):** baseline 0.061
(48 bound); S2-direction gate 90 deg 0.090 (41); base hinge 1.0 x kb 0.062 (47); 12-segment flexible filament 0.064
(53); k_ATP 5 0.082 (34); S2 60 nm ~0.04-0.08; d800 ~0.04-0.09; d200 ~0; d50 0.034 +- 0.05 (9); d25 0.18 +- 0.30 (4).
Block scatter +-0.02-0.03 => NONE separated from baseline on one lawn. The S2-direction gate only MOVED the drag (strongly
wrong-way episodes 66 -> 8, but the mildly wrong-way group's impulse -781 -> -1126 pN.ms). Sparse lawns unresolved.
**High ATP demonstration (2 mM, d400, rupture off, 0.3 s, one lawn):** 2.29 um travelled, 7.4 +- 0.5 um/s after 0.1 s,
~3 bound. The model glides at saturating ATP (the earlier 0.1 s run read ~12 um/s).
**k_ATP 5 /uM/s at 20 uM (jba's choice; release 100 /s), d400, FOUR lawns (seeds 20260901..04), 1.0 s each:**
lawn 02 0.114 +- 0.05, lawn 03 0.142 +- 0.04, lawn 04 0.172 +- 0.02 um/s (after 0.1 s; 22-26 bound; 180-211 nm
travelled); lawn 01 0.13 +- 0.09 to 0.40 s (OOM-killed, resumed 2026-10-12). Mean ~0.14 um/s = bottom of Beausang's
0.1-0.5 range, ~1/5 of the detachment-limited ideal (7 nm x 100 /s = 0.7). No decay to zero after 0.3 s. Force balance as
at 10 uM: 92 % of bound time rigor at -0.07 pN, ADP +0.9 pN for 7 %, mean attachment 10.8 ms.
**Evidence for k_ATP ~5:** Capitanio 2012 raw data (PMC6565606), fast skeletal S1, 15 uM: 76 /s at zero load => ~5
/uM/s; flat under assisting load. Ours (2.4) is solution acto-S1 (Ritchie 1993 via Deacon 2012). Beausang's 25 mM KCl
would favour faster; no number found. DEFAULT UNCHANGED (2.4) -- jba decision pending.
**Twirl vs Beausang (pitch 0.47 +- 0.2 um, ~2 turns/um, ~20 % of filaments): NOT RESOLVED.** Net roll after 0.1 s: +0.4 to
+2.1 turns on 0.13 um of travel (all four positive), pooled drift 1.6 +- 0.8 turns/s (2 sigma) against roll diffusion
~0.73 turns^2/s (~1 turn rms in 0.77 s). If real it is ~11 turns/um, ~5x tighter than experiment. LEAD (unchecked): with
~25 heads bound the filament still rolls ~1 turn/s diffusively => bound heads barely restrain roll. Resolving 0.3 turns/s
at 3 sigma needs ~150 s simulated; the mirror (eps sign) pair on the same lawns is the affordable test.
**Roll NOISE is motor-set, not solvent-set (added 2026-10-12, later).** Roll diffusion D (MSD/2t after 0.1 s, turns^2/s):
2 mM d400 (3 bound) 4-9; 20 uM k5 d400 (22-26 bound, 10.8 ms attachments) 0.3-2, typ. 0.7; 10 uM k5 d400 (34 bound)
0.065; 10 uM k2.4 d400 variants (41-56 bound) 0.005-0.04; d800 (100 bound) 0.01-0.02. Free 2.1 um rod at eta 0.01:
~30 turns^2/s (estimate, r = 3.5 nm assumed, unchecked) => bound heads CAGE the roll (D falls with lag at 10 uM); the
earlier "bound heads barely restrain roll" lead is RETRACTED. Head count vs attachment time not separated (10 uM d200,
26 bound: 0.01-0.02). Roll increments do not track forward increments (r from -0.7 to +0.6 in 50 ms blocks). Beausang's
selection (near-constant omega, >=180 deg, >=1.6 s) implies D <~ 0.01 turns^2/s, i.e. the many-heads regime.
**Lower-noise twirl options (jba prefers long runs over short mirror pairs):** (1) more heads bound for longer -- longer
filament, higher density; (2) mirror pair on the same lawns; (3) roll-clamp torque + measured roll mobility; (4)
two-headed myosin (model change). Precision on turns/um after 5 s, one lawn: ~+-1.3 at 10 uM k2.4, ~+-3.8 at 20 uM k5
d400, vs Beausang ~2. 5 s = 40M steps ~ 44 h alone.
**QUEUED (detached, survives the session):** `TWIRL_SWIVEL/long4um_d600_katp5_atp20/queue.sh` -- 4.212 um rigid rod
(`-filsegs 1 -rigid-len-segs 24 -filx 0.5`; the length flag is IGNORED without the explicit `-filsegs 1 -filx`),
d600, 20 uM, k5, rupture off, 2.0 s (16M steps), seeds 20260901..04, two at a time (01+02, then 03+04); re-running the
script skips finished lawns and resumes unfinished ones (backs up outputs first). Started 2026-10-12 12:39 PDT.
**Infrastructure.** (1) HOST OOM: four concurrent long runs grow to ~8 GB each (-Xmx12G) on the 31 GB host; the kernel
killed lawn 01 (exit 137) at 0.40 s. Run <= 3 at once or find the growth. (2) GPU throughput is shared: 1 run ~250
steps/s, 4 runs ~90 each, 7 runs ~50 each -- concurrency buys nothing. (3) `-resume` works but REWRITES
trajectory_summary.csv / episodes and RESETS the roll and avgBound accumulators: back up first and stitch (lawn 01 backup
in `katp5_atp20/lawn01_pre_resume_backup/`, resumed at step 3225000, roll offset +0.28 turns). (4) `run_in_background`
is killed at ~30 min: launch `setsid nohup ./scripts/run_gpu_monitored.sh ... &`. (5) Viewer: single-threaded
sim_server hangs on Chrome preconnects => `scripts/sim_server_threaded.py` (wrapper; sim_server.py untouched). (6) An
NVIDIA unattended upgrade broke WebGL until reboot (CUDA unaffected).
**New flags (UNCOMMITTED):** `-s2dir-gate-deg`, `-s2-len`, `-rigid-len-segs`, `-dump-motors`, tether curve
(`tether_curve.tsv`), swivel cull label 110 nm (CLAUDE.md still says 100).
**Open (jba):** rupture default; k_ATP 2.4 vs 5; ADP catch distance 2.5 vs ~0.8 nm; whether real assays release rigor heads
by something the model lacks; high-ATP robustness panel (deferred); roll restraint by bound heads; mirror twirl pair.

### 2026-10-08 (later) — low-ATP STALL was a model artifact: POLARITY GATE + S2 SWIVEL; cull 110 nm; rupture literature

**Cull reach (`-cullprobe`).** No-cull d800 2 mM 0.02 s: 0/168 binds from sites beyond the 80 nm cull, but the farthest
bind site was 77.7 nm and far heads entered capture reach 3x in 15M samples => SiteNormal cull now 110 nm
(`-cull-queryr`, `-legacy-cull-queryr` = 80); legacy reproduces the running d800 rows 10/10; cost unchanged.
**Backward strokers.** The 2026-10-04 random-orientation default rotated the WHOLE motor frame (stroke axis bhat/econv,
`matBeamGeomTilt`), and the site-normal capture gate is polarity-blind (radial only) => ~half the lawn bound and stroked
BACKWARD. Rupture off (d800 10 uM): 84-96 heads bound, symmetric ~74 vs 74 pN tug-of-war, net glide ~0 over 0.1 s.
With rupture ON the signed rigor law ripped backward (assisting-load) heads off at ~800 /s => the glide direction came
from KINETIC RECTIFICATION. The two d800 S2FIX long runs were stopped (`*_BACKWARDSTROKERS_stopped`).
**Fix 1 — g9 STEREOSPECIFIC POLARITY GATE** (`ChiralSiteSystem.siteCommitB`, bhat in params rows 19..21, sbP[36..37];
SiteNormal default 90 deg, `-polarity-gate-deg`, `-no-polarity-gate` reproduces old rows 9/9). Alone: moved ~18 nm then
stalled (only ~half the motors can ever bind: their head-neck azimuth was fixed).
**Fix 2 — S2 SWIVEL (jba option a)**: base joint resists ELEVATION only (azimuth free; exact Hessian term added), the
stroke frame follows the S2's last-segment azimuth while UNBOUND and is held while bound (`TwoBodyBeamAnalyticGpu.
matSwivelFrame`, needs its WorkerGrid -- without it the kernel cost 77 ms/step); cull centred on the fixed base point E,
100 nm (`-swivel-queryr`); frame+params checkpointed. `-no-swivel` reproduces the gate-only rows. CPU vs GPU short run:
aggregate agreement only (as before; bound-branch gate not green).
**Result (d800 10 uM, rupture OFF, one lawn, 0.1 s):** steady **0.17-0.25 um/s**, ~87 heads bound (95.8 % of bound time
rigor), per-episode force balance ~0 (ADP +2.3 pN push, rigor -0.065 pN drag) = classic detachment-limited gliding
(v ~ stroke x k_ATP[ATP]), Beausang's range. Gate-only: same rigor drag (-0.063 pN) reached at ~0.03 um/s => each
waiting rigor head ~5x less "sticky" with swivel (the S2 pivots with the filament until ATP releases the head), plus
~2x more usable motors. New `-episodes <stride>` + `scripts/episode_forces.py` (per-attachment impulse by state and
orientation; NB the all-episode mean is ~0 by force balance in ANY steady state -- compare drag vs SPEED, not drag alone).
**Saturating ATP (2 mM, gate + swivel, rupture on):** ~12 um/s, ~5 bound (same geometry with backward strokers: ~2.7).
Earlier "biological" high-ATP speeds were partly propped up by backward strokers; the model now runs near its own
unloaded ceiling. **jba: NO speed tuning** (speed has been chased both ways for months).
**Rigor rupture — OPEN, default unchanged (ON).** Guo & Guilford 2006 (full text): loads PERPENDICULAR to actin, positive
magnitudes only; their own 0.07 pN rigor lifetime 3.8 s (model 7 ms); loading-history dependent. The model's signed
axial reading (fast release of dragged = assisting-load heads) is an extrapolation. Axial three-bead data (cardiac/slow
skeletal, 10 uM ATP, PMC11657034): assisting load does NOT accelerate rigor detachment; >=5 pN SLOWS it. Nishizaka 2000:
opposing-load slip, tau0 ~65 s. jba: likely a real effect, direction uncertain. Low-ATP gliding no longer needs it.
**Beausang 2008 conditions** (arXiv 0810.3925): whole rabbit skeletal myosin on poly-L-lysine, dead heads removed and
capped, 0.1 % methylcellulose at <=0.1 mg/ml, 25 mM KCl, 22-23 C, 5-20 uM ATP chosen only to slow filaments; only
**~20 %** of filaments twirled (94/97 left-handed), pitch -0.47 +/- 0.2 um among twirlers => compare twirl FRACTION.
**Swivel literature:** Toyoshima 1989, Sellers & Kachar 1990 (direction set by actin polarity on random lawns), Tanaka
1998 (antiparallel heads step ~half, correct direction), Gundapaneni 2005 / Nishizaka 2000 (S2 torsionally floppy). Free
azimuth may OVERstate backward-tail motors' contribution (Tanaka) -- recorded, not acted on.
Survey + addenda: `docs/twirling/MODEL_ASSUMPTION_SURVEY_2026-10-08.md`. Runs: `campaigns_2026-10/TWIRL_S2FIX/{cullcheck,
polarity,swivel2}`. Twirl handedness: eps sign is a deliberate input (jba). All pilots eps = -1.25 deg.

### 2026-10-08 — S2 one surface + soft base hinge; height columns; d800 S2FIX pair; MODEL ASSUMPTION SURVEY

**S2 geometry fixed (SiteNormal defaults; `-s2-floor-legacy -s2-hinge 1 -s2-lift-init off` = legacy, gated 10/10 rows
identical vs the pre-change sweep).** Found while tracking height: the S2 base was CLAMPED to a horizontal departure
(`g4Tan = bhat`, every explicit-S2 builder) and its floor sat 50 nm BELOW the filament floor, so **51 % of unbound
near-filament heads hung below the "glass"** (filament rested on the floor, 1-2 nm clearance). Not a buried flag: the
old articulated GlidingHarness motor stood its rod vertical; the explicit-S2 motor laid S2 flat implicitly. Now: one
surface (S2 floor = filament floor = lawn plane), base joint **0.1 x kb** (jba "reasonably soft"; unmeasured; scan
deferred), per-motor hemisphere initial lift (`matc[5]` per-mille, joint-0 bend block of `matS2SolveStep*`).
Pilots d1600 10 uM 0.05 s, one lawn: heads below floor 51 % -> 8-10 % (heads still lack own exclusion); bound now
~36 vs ~21-27 old (**~1.5x engagement**, not the 2x a 10 ms look suggested); free hinge == 0.1 x kb in engagement;
filament ~9 nm clear of the floor. **All absolute engagement / density-curve / height numbers on explicit-S2 before
this are superseded; same-geometry A/B effects (triad base, mirror, viscosity scaling) stand.** 10 uM density sweep
stopped as voided. New: 9 height columns in the trajectory (z_now/ends/tilt/floor clearance/contact fractions),
`scripts/filament_height.py` (frame-based; `zmin`/`zmax` remain running extremes).
**Launched (2026-10-08): `campaigns_2026-10/TWIRL_S2FIX/` d800 x {10 uM 6x4 lawn, 2 mM 20x6 lawn (measured k =>
4800 /s, not the frozen 2e4)}, lawn 20260901, 3.5 s, GPU experimental path, probes 1, frames every 1 ms.**
**MODEL ASSUMPTION SURVEY (`docs/twirling/MODEL_ASSUMPTION_SURVEY_2026-10-08.md`).** Four read-only reviews. Tier 1:
(1) **twirl handedness is an INPUT** -- eps -1.25 deg magnitude from cryo-EM at 1.2 sigma (+1.25 measured), sign
CHOSEN left-handed; (2) rigor rupture (k0 140 /s extrapolated to zero load) is the main low-ATP rigor exit and a
ruptured head cannot rebind until ATP + hydrolysis -- untested at low ATP; (3) one linear-implicit Newton step on
kbind (a ~1.7) holds bound-head orientation variance at ~0.54x equipartition, and the filament roll reaction is
explicit. Tier 2: cull radius sized for the clamped S2 (new `-cullprobe` diagnostic running on a no-cull d800 2 mM
GPU run, `TWIRL_S2FIX/cullcheck/`), actin radius 3.5 nm (moment arm, roll drag), no near-wall drag, `leverRest0`
from the build pose, homogeneous lawn, uncalibrated kF8/kconv/kbind, Beausang conditions unrecorded.

### 2026-10-07 — rod TILTED THROUGH the slab (centre-only walls); end-contact walls; dt check; 10 uM density sweep

**d1600 (matched 100/s and 5 uM, new defaults, 8x4 lawn, stopped at 2.2 s).** Matched: steady 0.65 um/s glider,
roll +1.43 +/- 0.78 turns/s (1.8 sigma), pitch -0.49 um/rev (Beausang -0.47) but unresolved and DECLINING by quarter
(+2.5, +2.1, +1.1, +0.3 turns/s) as engagement fell 24 -> ~16 heads. 5 uM: erratic (11 heads, 2x lateral, 3x heading
jitter), +4.1 +/- 1.3 turns/s, pitch -0.13 um/rev; glides 0.50 um/s for 8x slower ATP binding (93 % of detachments by
rupture) -- the rupture-pacing flag, two lawns.
**RETRACTED (same day):** the "filament rises to a +16 nm steady height over ~1 s / start-up transient" story -- it was the
midpoint of the trajectory's `zmin`/`zmax`, which are RUNNING EXTREMES since t=0. The frames show the truth: the rigid
rod PITCHES, with one end up to ~120-290 nm above the +70 nm ceiling and the other up to ~60-220 nm below the lawn
plane (an end beyond a wall in 36-67 % of frames). Cause: `matZSlab` pushes the segment CENTRE only (no torque) --
validated on 0.18 um chain segments, not a 2.1 um rod -- and full-FDT pitch diffusion (~37 deg RMS/s free) now tips
it once engagement dips. The viewer's 0.2 um box (+/-100 nm, drawing only) hid most of it (jba watched it "inside the box").
**Fix (`MatSoaSlice.matZSlabEnds`, default in SiteNormal; `-z-slab-centre` legacy):** each END's surface tested and
pushed there with a levelling torque; per-end gain from the combined translation+rotation mobility. Gates: legacy
flags reproduce the old binary 10/10 rows; free rod (d2, 0.1 s): worst penetration 0.2 nm (legacy 231 nm). Ceiling now
floor + 70 nm (jba; numerical only). Frames carry `bounds.zMin/zMax`; the BoA viewer draws the box at the walls.
**dt check (d1600, 6x4, matched rate, 0.1 s, old centre walls):** heads bound 23.2 +/- 1.0 (dt) / 27.2 +/- 0.7 (dt/2) /
29.6 +/- 1.1 (dt/4) => ~first-order, extrapolated ~31-32: **production dt under-binds ~25 %**. Glide speed, lateral and
heading jitter show no dt trend. jba's call: keep dt 1.25e-7, record the bias (a binding sub-step is the remedy if ever needed).
**Launched: density sweep at TRUE 10 uM (24/s)** -- d1600/d2400/d3200, lawn 20260901, 6x4, end-contact walls, full
lawn frames every 2 ms; ~77 steps/s each (~4 days for 3.5 s; judged along the way). Voided runs' frames (~93 GB)
moved to removeMe (emptied by jba); trajectories/logs kept.

### 2026-10-04 — d800 low-[ATP] lawns split; virtual microscope; REALISM AUDIT => four new defaults; canon2 relaunch

**Polarized d800, 10 uM (old ATP map), rupture ON.** Lawn 20260901 (10x4): clean persistent LEFT-handed twirl, +8.1
turns / 2.78 s, +2.90 +/- 0.38 turns/s, +6.1 turns/um, directedness 0.76-1.00 (stopped at 2.78 s to free the GPU).
Lawn 20260902 (6x4): **no twirl** (+0.07 +/- 0.81 at 1.1 s; ~3 sigma different) -- the lawn switches the phenotype.
Virtual microscope on lawn 20260901 (`scope_analysis/`): thermal roll 6.3 deg/ms; at Beausang's 80 ms polTIRF cycle
the 2.75 turns/s twirl reads +0.17 +/- 0.20 (aliased, invisible); 40 ms 66 %, <=20 ms full.
**Then jba spotted every motor facing the same way.** `RAND_BASE_AZ` was off: one lab-fixed base frame
(bhat=+x along the filament, econv=+y) for the whole lawn. A code audit (subagent, file:line) and a literature audit
(Beausang 2008, Sase 1997, Lewis 2012, Vilfan 2009, Deacon 2012) then found, and this session fixed, as DEFAULT ON
with exact opt-outs (all opt-outs together == pre-audit binary, GPU 11/11 rows; details in CLAUDE.md):
random motor orientation (seed = lawn seed); **rigid-rod rotational Brownian at FDT** (old 0.5 = v1 chain-end Lp
knob quartered rotational diffusion; free-rod D_roll new/legacy = 3.83); **ATP binding k = 2.4 /uM/s** (rabbit
fast-skeletal acto-S1; old map implied 10); hard z-slab instead of the harmonic well; cull sites rotate with motors
(measured harmless: stale sites stayed >= 55 nm clear). **Every roll SE and twirl number before today was made in
a 4x-too-quiet thermal roll on a polarized lawn.** Gate W (CPU 1 vs 8 workers) FAILS pre-existing (all-legacy) and with
the slab; CPU only. Viewer: `-viz-lawn` writes every motor (far-field as grey `anchor`; BoA viewer edit for grey
heads/levers). Launch scripts default to 1 probe (8 identical probes on a rigid rod).
**Pilots (50 ms, new defaults, 10 uM = 24/s):** rigor 83-91 % of bound time and ~90 % of detachments by RUPTURE
(residence ~5 ms vs ~42 ms ATP-limited) -- open question whether rupture makes low-ATP gliding too ATP-independent
(test: v vs [ATP]). **Launched (canon2, ~42 h):** d800 lawn 20260901 at the MATCHED atpOn 100/s (clean test: do the
fixes kill the twirl?) and lawn 20260902 at 5 uM (12/s), both 10x4, full-lawn frames.

### 2026-10-03 — low-[ATP] d200 pair FINISHED (3.5 s, 2 lawns): the twirl does NOT slow in proportion -- it is ~absent

`d200_atp10_epsM1p25_fdt{,_s20260902}_rup` (10 uM, eta 0.01, rupture ON, eps -1.25, roll Brownian ON, 6 x 4 um):
both 3.5 s, 0 invalid, on-lawn (min margin 1.60 / 1.07 um). Glide **0.46 / 0.50 um/s** (in Beausang's window),
avgBound 6.0 / 5.9, ~1400 strokes/s (high ATP d800: 8200/s).
**Roll:** lawn 1 +1.58 turns, +0.45 +/- 0.60 t/s (SE plateaued), +0.98 +/- 1.30 turns/um; lawn 2 -4.27 turns,
-1.22 +/- 1.10 t/s (SE still RISING at the largest block => optimistic), -2.44 +/- 2.19 turns/um. **Pooled
+0.06 +/- 0.53 turns/s, +0.09 +/- 1.12 turns/um.** "Slowed in proportion" predicts ~1.3-1.7 turns/s (~2-3 turns/um)
=> **~2.4-3 sigma short** (less, given lawn 2's SE). Roll per stroke: +0.12 +/- 0.15 and -0.32 +/- 0.28 deg vs
+0.48 +/- 0.14 at high ATP (~2.4 sigma). Persistence: directedness +0.09..+0.31 (lawn 1) and -0.22..-0.59 (lawn 2,
drifting RIGHT-handed late) -- no observer would call either a twirler.
**What changed with ATP -- rigor occupancy.** Bound head-time NONE/ADP.Pi/ADP: **high ATP 7 / 15 / 78 %**,
**low ATP 81 / 2 / 17 %** (both lawns). Of ~6 bound heads, ~5 sit in rigor; 65 % of detachments are rupture.
Glide per stroke fell only ~25 % (0.45 -> 0.33-0.37 nm) while roll per stroke fell to ~0. HYPOTHESIS (untested):
rupture releases rigor heads under axial load, so they resist the glide less than they resist the roll. Test: the
queued d800 (avgBound ~22, also rigor-dominated) and a roll-per-stroke vs rigor-count breakdown (needs a per-row
rigor count, not in trajectory_summary today). Caveats: two lawns; 2.1 um rigid filament (thermal roll unchanged).
**d800 launched** from the queue at 06:21 (10 x 4 um lawn, 32k motors, stop at 3.5 s or 6 um).
**UPDATE (12:40, d800 at 0.60 s of 3.5 s, ONE lawn, early):** avgBound 22, 0.49 um/s, roll **+3.2 +/- 0.7 turns/s
(4.3 sigma, SE plateaued), +6.7 +/- 1.5 turns/um, directedness +0.96 at 33 ms** -- a clean persistent left-handed
twirl at the same [ATP]. This argues AGAINST the rigor-brake hypothesis above (d800 is at least as rigor-dominated)
and FOR detectability: ~6 bound heads cannot hold a 2.1 um filament's roll against thermal tumbling; ~22 can.

### 2026-10-02 — low-[ATP] interim: no resolved twirl yet at 1.4 s; eta=0.1 arm null; d800 GLIDES with rupture ON

**d200, 10 uM, eta 0.01, rupture ON (2 lawns, 1.39 s of 3.5 s):** 0.48 / 0.41 um/s (inside Beausang's window),
avgBound 6.1 / 5.3; roll -0.44 +/- 0.97 and +1.18 +/- 1.01 turns/s (blocked SE PLATEAUED), pooled +0.35 +/- 0.70.
If the twirl simply slowed with the glide (high-ATP pitch ~3 turns/um, or ~1300 strokes/s x the high-ATP +0.48
deg/stroke) expect ~1.3-1.7 turns/s => currently ~1.5-2 sigma short. Directedness 0.1-0.3 at 33-250 ms (high ATP:
0.85 at 100 ms). Roll per stroke: lawn 2 +0.44 deg (= high ATP's +0.48), lawn 1 -0.06. Full runs => pooled SE ~0.4,
~3-4 sigma between "slowed in proportion" and "gone". If gone: detectability (a 2.1 um rod's thermal roll does not
slow with ATP) vs mechanism (rigor heads holding/unwinding roll) -- split roll/stroke by rigor-bound count.
**eta 0.1, d200, 10 uM, lawn 20260901, 3.5 s (dt 1.25e-6, 2.8M steps, 4.5 h on GPU):** 0.28 um/s, avgBound 1.9
(engagement -3x for glide -1.6x, as in July), roll -0.73 +/- 0.58 turns/s, -2.7 +/- 2.1 turns/um -- unresolved;
~2.2 sigma from "geared" (+2), ~1.4 sigma from "drag-limited" (+0.2-0.3). The July eta^-0.97 is on a PRE-triad,
pre-site-normal motor and does not automatically transfer; a saturating-ATP pair would test it cleanly.
**d800, 10 uM, rupture ON, 10 x 4 um lawn (100 ms probe, then stopped as agreed):** GLIDES ~0.46 um/s (2nd half),
avgBound 21.6, 2/3 of detachments by rupture -- vs the rupture-OFF pilot's stall (avgBound 38, ~0 um/s). The d800
stall was the missing rupture. A third GPU arm cut all arms to ~122 steps/s (two arms: ~258 each).

### 2026-10-01 — RIGOR RUPTURE WAS OFF in the whole twirl lineage; now default ON; low-[ATP] d200 relaunched (2 lawns)

**The defect.** Canon v2 (2026-07-22) promoted rigor rupture mode 1 (force-dependent detachment of nucleotide-free
heads, Guo-Guilford catch-slip) to default ON, but only inside `ExplicitCompleteMatHarness.runProductionCell`'s arg
parse, and the kernel gates on the DATA field `rigorParams[0]`, which only `installRigor` writes. `ChiralSiteHarness`
/ `SiteNormalLongGlideHarness` build through `ChiralSiteHarness.build()` and never called it, so **every ChiralSite
and site-normal run before today (viscosity, mirror, low-ATP, all twirl campaigns, both long structural runs) had
rupture OFF.** Little effect at saturating ATP (an ATP head leaves in ~50 us anyway); dominant at 10 uM, where rigor
heads pile up and drag (the d800 and d400 low-ATP "stalls" were this).
**Fix.** `build()` -> `applyRupture()` installs mode 1 by default; `-no-rupture` restores the old path. Rupture-ON
record ids (atp/atpden/etamap/s2map/zsm/lat) carry a `_rup` suffix so a report can never mix the two.
**Gates** (`TWIRL_LOWATP/rupture_gates.sh`): G1 `-no-rupture` == pre-change binary, 12 rows byte-identical; G2
saturating ATP d800, 30k steps: avgBound 9.98 -> 9.34, captures 55 -> 60 (small, as expected); G3 10 uM d200 50 ms
pilot: **avgBound 16.0 -> 7.5, glide ~0.26 -> ~0.64 um/s**.
**Stopped/superseded (rupture OFF):** d400 (stalled, ~0.02 um/s at 1.5 s); three extra d200 lawns (stopped at
0.004 s); the original d200 arm died at 1.58 s (0.16 um glided, avgBound 12.5) with no clean exit, most likely when
its launching session ended -- background runs die with the Claude session that started them.
**Relaunched** `scripts/twirl_long_lowatp.sh` DENS=200, rupture ON, seeds 20260901 and 20260902 (`*_rup` dirs), 3.5 s,
probe frames every 1 ms; review at 12-18 h before adding lawns. Not parked on CPU: ~8 days/arm, it would slow the
host-bound GPU arms, and the CPU runner orders surfPrune/chem differently.

### 2026-09-30 — run 2 through a virtual microscope: invisible at video rate; low-[ATP] reruns launched

**Microscope emulation of `d800_epsM1p25_fdt_maty6`** (probe roll from the 1 ms frames, matches the harness roll
counter at r = 0.999997; scripts in its `scope_analysis/`). Thermal roll ~25 deg/ms SD on a ~4 deg/ms drift, so
exposure averaging kills the orientation signal: noise-free, full-360 readout recovers **+1.3 of 38.5 turns at
80 ms** (Beausang's polTIRF cycle), +1.9 at 33 ms, 22.7 at 10 ms, 38.7 at 2 ms. A real experimentalist would
score this filament a NON-twirler. The rendered movie still shows the probe circling (1 ms snapshots, no blur).
**Beausang 2008 could see twirl only because they slowed filaments** (5-20 uM MgATP, 0.1-0.5 um/s, ~1 turn/s;
they state >0.25 um/s was "difficult"). So run 2 (3.6 um/s, ~11 turns/s) is not in their regime.

**Low-[ATP] reruns of the structural run.** New `-atp-uM` on `SiteNormalLongGlideHarness` (sets
`ChiralSiteHarness.ATP_UM`; build() already applies it to atpOn only). Gate: no flag == `-atp-uM 2000`,
trajectory rows byte-identical. run_config now records atp_uM, the as-built atpOn, and the real runner (it said
"CPU sequential" on GPU runs). 50 ms pilots at 10 uM, 6 x 4 um lawn, rupture off (as run 2):
**d800 STALLS** (38 bound, 90 % rigor; ~34 rigor heads drag +0.15 pN each vs ~4 post-stroke heads push -1.35 pN
-- a rigor tug-of-war); **d400 +0.11 um/s** (22 bound); **d200 +0.24 um/s** (16 bound, +0.28 turns in 50 ms).
The July density ladder (ChiralSite lineage, eps 15, 10 uM) glided at d200 (0.44) and d400 (0.28); d800 was
not tested there.
**Launched** `scripts/twirl_long_lowatp.sh` DENS=200 and DENS=400, 3.5 s each, in parallel on the GPU
(experimental site-normal graph, ~210 steps/s each, ~36 h), frames every 1 ms with probes. Both reproduce their
pilots exactly at step 10000. The question: does rotation slow with glide here (Beausang: pitch insensitive to
velocity), or does the pitch collapse as it did in July?

### 2026-09-28 — long twirl run 2 FINISHED: a persistent left-handed roll over 3.5 s, rate not steady

`d800_epsM1p25_fdt_maty6` (eps -1.25 structural, roll Brownian ON, 20 x 6 um lawn, 96k motors, all four speed
flags): 28M steps / **3.5 s in 39.2 h** (~199 steps/s), 0 invalid / 0 solverFail, stayed on the lawn (min lateral
margin 2.29 um), 12.9 um glided at 3.68 um/s, avgBound 5.64. 3500 probe frames (4.5 GB) in `simviewer/longrun`.

**Roll: +38.6 turns left-handed; +11.0 +/- 3.2 turns/s (3.5 sigma, blocked SE still rising at the largest block
=> optimistic); +2.99 +/- 0.86 turns/um.** Run 1 (other lawn, 1.72 s on-lawn) gave +1.94 +/- 0.86; naive pooled
~2.5 +/- 0.6 turns/um vs the structural prediction ~1.7-2.0 and Beausang 2008 ~2.1 (twirlers-only, skeletal
myosin II). Consistent, two lawns, NOT a measurement of the population.

**Would an experimentalist call it persistent? At seconds, yes; frame by frame, no.** Fraction of windows rolling
left-handed / directedness (net / mean |roll|): 33 ms 69% / 0.64; 100 ms 82% / 0.85; 250 ms 92% / 0.98; 500 ms and
1 s 100% / 1.00. **The RATE is not steady:** per 0.5 s, turns/um = 6.7, 4.0, 3.0, 2.1, 0.4, 4.3, -0.3 -- fast early,
two ~0.5 s stalls late. Run 1 was jittier (100 ms directedness 0.59). Note ~11 turns/s is ~0.37 turns per 30 fps
frame -- resolvable, but run 2's early ~28 turns/s would alias at video rates.

### 2026-09-26 (later) — long-glide GPU path 5.7x faster (35 -> 199 steps/s at 96k motors), all byte-identical

Profiled the 96k-motor twirl run (stack sampling + a new `-kprofile <n>` per-task TornadoVM profile; the profile
log ACCUMULATES every execute, so parse only the last record). Four default-off `SiteNormalLongGlideHarness` flags,
each gated byte-identical on trajectory rows (and frames) vs the path before it:

| flag | what | where the time was | gate |
|---|---|---|---|
| `-resident` | motor/filament state uploaded once, not every step | ~10% | GPU d200 |
| `-chunkocc` | `siteOccupancyResolve` / `matSurfaceStericPrune` (single-thread serial over ALL N) skip empty 256-motor blocks via a parallel `ChiralSiteSystem.occChunkFlags` pre-pass writing bits into the stats-array tail; stats arrays of size 4 (every other caller) => unchanged. Also the host census skips blocks bound neither now nor last step | 10.5 of 12.4 ms/step GPU; ~65% of host after the next fix | GPU d800 (43 captures), CPU d800 (31) |
| `-leanreadback` | per-step copy-back only what the loop reads (~6 of 41 MB); frame/checkpoint/milestone/coverage state `UNDER_DEMAND`, pulled lazily | ~7 ms/step copy-out | GPU rows + 6 frames |

**Correction logged:** the first stack profile's 57% "host->device copy" was kernel-ARGUMENT writes at each launch,
which wait on queued kernels -- i.e. mostly GPU time. The handoff's "the device cull MASKS" explanation was also
not the cost (an early-returning thread is ns); the cost was the two single-thread serial resolvers.
**Pre-existing issues found (not fixed except as noted):** (1) GPU-path checkpoints never copied back `justBound`,
`prevBound`, `prevNuc`, `avgInit`, `cooldown`, `forceDotAvg`, so resuming from one was not exact -- `-leanreadback`
pulls them before `writeState`; (2) **runner ORDER mismatch**: `stepGlidingCPU` runs `surfPrune` AFTER `chem`/
`strokeSkew`, `buildGlidingGraph` runs it BEFORE `chem` -- a candidate cause of the not-green bound-branch CPU/GPU gate.
Long run relaunched with all flags: **198.7 steps/s, 3.5 s in ~1.6 days** (was ~9.3).

### 2026-09-26 — long twirl run 1 stopped at the lawn edge; relaunched on a 6 um-wide lawn (slow: ~35 steps/s)

**Run 1** (`d800_epsM1p25_fdt`, 20 x 2 um lawn, eps -1.25, roll Brownian ON): drifted ~1 um sideways in 1.7 s
and rode the lawn y-edge from **1.72 s** (glide 3.57 -> 2.61 um/s, avgBound falling); stopped at 2.35 s (the
JVM wedged in TornadoVM on SIGTERM -- main stuck in `TaskGraph.execute`, shutdown hook joined on it -- SIGKILLed,
no hs_err, GPU clean). **On-lawn: +11.9 turns left-handed, +6.9 +/- 3.1 turns/s, 1.94 +/- 0.86 turns/um
(2.3 sigma, blocked SE not plateaued => optimistic).** Consistent with the structural prediction (~1.7-2.0) and
Beausang's ~2.1, NOT resolved. Not a clean persistent twirl: eighths +4.0 +3.3 -0.6 +0.2 +4.5 -3.0 +1.7 +1.5 --
a weak left-handed bias under +/-3-turn thermal tumbling (eps=4 rolled ~3x faster, 7-8/8 slices monotone).

**Run 2** (`d800_epsM1p25_fdt_maty6`): 20 x 6 um lawn (96000 motors), heap 10G, new **`-stop-offlawn <um>`**
(harness: stop_reason OFF_LAWN once yMargin < -um, checked on the trajectory row; default NaN = off, echoed in
the banner). **Measured 35 steps/s, NOT the ~65 extrapolated from rate ~ N^-0.38** (3x motors cost ~2.8x) and
the GPU sits ~55% busy => some host-side cost scales with N. 3.5 s = ~9.3 days (~3.3 sigma if the twirl is
~2 turns/um); 3 sigma ~2.9 s ~7.7 days. Open: profile the N-scaling host cost; a 16 um-long lawn saves ~20%.

### 2026-09-24 — ROLLCLAMP_TWIRL stopped at 0.32 s; ONE long FDT twirl run parked at the structural eps

**ROLLCLAMP_TWIRL (7 arms, one lawn, roll Brownian OFF, stopped by jba's call at ~0.32 s).** The imposed stroke
skew becomes PERSISTENT filament roll, visible in single trajectories (d800 eps+4 7/8 octants negative, eps-4
8/8 positive). eps_odd: d800 **-20.7 +/- 2.9 turns/s (7.2 sigma)**, d200 -13.6 +/- 3.5 (3.9 sigma); eps-even
consistent with zero at both. **Per distance glided the response is ~density-flat: -5.6 (d800) vs -6.3 (d200)
turns/um**, i.e. ~1.4-1.6 turns/um/deg. Per stroke, BOTH glide (~1.0 -> 0.4 nm) and roll (~2.2 -> 0.82 deg,
55% -> 20% of eps) fall ~2.5x as avgBound goes 1.6 -> 6.2: engagement constrains roll and glide EQUALLY, so
turns/s rises only because strokes/s rises ~4x. jba's hypothesis (twirl falls/saturates with avgBound) is
therefore untested in turns/um beyond two densities, one lawn each. Roll-Brownian OFF bought only ~10% less
roll noise (0.065-0.068 vs 0.073 per row) -- the direct thermal roll torque is NOT the dominant roll noise.

**Parked: `scripts/twirl_long_structural.sh`** -- d800, eps **-1.25 deg** (structural: the motor-side F8-anchor
tangential shift, docs/twirl/ACTIN_SITE_LATTICE_LITERATURE_BASIS.md s7.4.1; sign chosen LEFT-handed: +roll is
right-handed about +x = barbed, glide is -x, so +roll = omega antiparallel to v), roll Brownian ON, 20 x 2 um
mat (32000 motors), 3.5 s, rhodamine probes x8 (exag 11.4x) + JSON every 1 ms (~580 KB/frame, ~2 GB).
Measured **88 steps/s alone => 3.7 days**. Expected single-trajectory SNR ~1.8*sqrt(T). **RISK:** the lawn is
only 2 um wide and past d800 runs drifted up to 0.4 um laterally / 3-7 deg heading per 1.3 um of travel; a
watcher flags yMargin < 0.2 um (the harness has no off-lawn stop). The printed "lawn margin -7.053" is a
formula artifact (assumes a centred filament); the real end-of-run axial margin is ~1.45 um.

### 2026-09-23 — TWIRL: the diffusive background is REAL ROTATIONAL BROWNIAN MOTION; the few-head regime cannot show twirl

**Resume point: `docs/TWIRL_SESSION_HANDOFF.md` — read it first.** Next action is committed and ready:
`./scripts/rollclamp_twirl.sh` (7 arms, ~1 day), launched-but-stopped before a reboot; none of it ran.

**THE FINDING.** The eps=0 "diffusive twirl" is not an artefact — it is free rotational Brownian motion,
and our runs reproduce the analytic value: `gamma_roll = 4*pi*eta*L*R^2 = 3.24e-24 N.m.s` (the `R^2` is
the point — actin is 3.5 nm thin), `D_roll = kT/gamma = 1278 rad^2/s`, giving **8.05 turns RMS at 1 s
against our measured 6.87**. A 2.1 um filament held by ~1 bound head genuinely tumbles several turns per
second, so a ~1 turn/um twirl would need ~95 s on a ~286 um mat.

**THE REAL ASSAY ESCAPES THIS VIA ENGAGEMENT, NOT DRAG.** A 20 um filament in water has about the same
`gamma_roll` as ours (10x length cancels 10x viscosity). What differs is that at full lawn density 10-50
heads are bound at once and the cross-bridges clamp roll to a rigid surface — both what makes twirl
observable and what generates it. **We deliberately run avgBound ~1, which is exactly the regime where
roll is unconstrained and twirl is unmeasurable.** That is a scoping statement about what this model can
be asked and it outlives the twirl question. Hence the new design: density 800 (avgBound ~6-10, jba's
publication density) plus `-norollbrownian` as a background-free diagnostic readout of the chiral torque.

**ALSO THIS SESSION.** Conforming triad promoted to canonical on mechanical grounds (2026-09-19; it does
NOT explain the roll). Runner/mat benchmark on an idle machine: GPU rate ~ N^-0.38 (the device cull MASKS),
CPU ~ N^-0.19 (it COMPACTS), GPU still wins ~2.9x everywhere realistic; `-workers 8` slower than `-workers 4`.
`-noise-seed` added (keys the RNG independently of the lawn) — and was silently INERT on first attempt
because this harness has its own duplicate step loop, the third such incident; resolved values are now
echoed in the banner.

### 2026-09-18 — THE TRIAD HAD NO REACHABLE REST STATE; and every roll error bar to date was wrong

Two independent defects found while chasing the achiral roll. **Read the retraction list before trusting
any roll number in this repo dated before today.**

**1. TRIAD ZERO-STRAIN DEFECT (geometry — deterministic, seed-free, established).**
`CrossBridgeSystem.bondForcesSurfaceTriad` placed the actin-side contacts ON the filament cylinder (an ARC
at radius `Ractin`, `azv = az0 + offT/Ractin`) but the head-side anchors as a FLAT triangle in the head's
transverse plane (`ht + offA*hy + offT*hz`). The two triangles are not congruent, so three ZERO-REST springs
had **no attainable zero-energy state**. New gate `-triad-zerostrain` (pure geometry, no scene, no runner)
places one head EXACTLY on-site and calls the real kernel:

    conform   |summed extension|   roll torque      verdict
    OFF             1.0725 nm      -7.822e-13     FRUSTRATED
    ON              0.0000         0.000e+00      STRAIN-FREE

Per-vertex extensions at the ideal pose are 0.72 / 0.18 / 0.18 nm (rho 2.26, Ractin 3.5, vertex arcs
+37.0/-18.5/-18.5 deg) — UNEQUAL, so the pose that ought to be the energy minimum carries a net force AND a
negative roll torque. Every bind re-imposed it with the same sign.

FIX `-triad-conform` (`TRIAD_CONFORM`, triP[3], DEFAULT OFF, regression byte-identical): lay the head-side
vertices on the same cylinder — `offT*hz` becomes `R*sin(d)*hz + R*(1-cos d)*hu`, d = offT/R. Two vertex
angles, both geometry constants, hoisted out of both loops (no runtime-angle transcendental in the kernel).

`-triad-tiltscan` maps the frustration away from the ideal pose:
- **AXIAL tilt: the roll torque is CONSTANT** (-7.8221e-13 from -40 to +40 deg). The 3-fold layout makes it
  pose-independent, so this is a steady twist per bound motor, not a rectification.
- **AZIMUTHAL tilt:** steep and nearly ODD (+4.2e-12 .. -5.2e-12), crossing zero near -7 deg. Its symmetric
  average never cancels (-7.8e-13 .. -5.1e-13, always negative).
- **AXIAL FORCE IS EXACTLY ZERO at every pose** (Sum offA = 0 over 0/+-120 deg) ⇒ the defect has **no direct
  glide component**. Conform ADDS an odd axial restoring force the flat triad structurally lacked.

REGRESSION: 9 rows x 40 columns byte-identical to `ALPHA_LONG/ap60` with conform OFF, 7 of them with motors
bound through the triad kernel.

**2. THE RUNNER BANNER WAS FALSE.** `SiteNormalLongGlideHarness.banner()` printed `EXECUTION = CPU ... No GPU
work is launched` UNCONDITIONALLY, but `runLong()` force-sets `SITE_NORMAL_DEVICE_OK` when `-gpu` is passed, so
`buildGlidingGraph` does NOT refuse. **Every GPU-flagged roll arm ran on the experimental device path** whose own
runtime message says "treat trajectories as a device smoke/visualisation, not a measurement." Banner now reports
the path actually taken. The roll is NOT a device artifact — the CPU `TWIRL_ALPHA_EPS0` arms reproduce it.

**3. THE ROLL ERROR BARS WERE WRONG BY 2.4x, AND THE DOMINANT TERM IS QUENCHED.**
Reported uncertainty used `sd(dRoll)*sqrt(N)`, which assumes independent increments; a bound motor persists
across many output rows. Four CPU arms at ONE configuration (alpha=60, triad, eta 0.01, eps 0):

    +5.85   -15.92   -12.36   -10.72  turns/s     <- same configuration, different seed

    blocked within-arm SE (thermal)  +/- 5.0    <- shrinks with run length
    across-seed sd (measured, n=4)   +/- 9.67
    => QUENCHED component            +/- 8.3    <- 73% of the variance

`ChiralSiteHarness.build(seed)` lays a DIFFERENT motor lawn per seed. No single trajectory can see that spread:
a 1 s arm has SE 9.7, a 16 s arm still has SE 8.4. **Run length is nearly useless; only seeds help.** New
`scripts/roll_estimator.py` (batch-means blocking + `ensemble()` + `paired()`).
**DESIGN CONSEQUENCE: pair at matched seeds** — the same seed is the same lawn, so the quenched term cancels in
the difference (unpaired diff sd 13.7 ⇒ 17 pairs for 10 turns/s at 3 sigma; PAIRED sd 7.1 ⇒ 4 pairs).

**RETRACTED (all n=1, all re-scored against +/-9.67 — none resolved):**
`alpha=0 is the unique null` (0.04 sigma) · `alpha=-60 is the strongest arm` (1.70) · `the roll does not need
the power stroke` (0.96; the 4-significant-figure turns/attach agreement was one arm vs one arm) · `removing the
triad kills the roll` (0.13) · `Brownian-off kills the roll` (0.13) · `patch size does not matter` (0.85) ·
`the conform fix has not killed it` (1.11). The mirror decomposition that would separate artifact from genuine
chiral twirling has n=2 per side: EVEN -8.29 +/- 4.8 (1.7 sigma), ODD +3.25 +/- 4.8 (0.7 sigma) — **neither the
achirality nor the chirality of this roll is established.**

**WHAT STANDS:** a negative roll EXISTS — pooled over 8 non-zero-alpha arms across BOTH runners,
**-9.79 +/- 2.59 turns/s (3.8 sigma)**; and all of item 1, which is deterministic.

**OPEN / RUNNING:** `TRIAD_CONFORM/conform` (seed 20260901) + `CONFORM_PAIRED` seeds 20260902/03 — three matched
pairs of frustrated vs strain-free triad at alpha=60. Both arms of a pair share a runner, so device-path
artifacts cancel with the lawn; quote the DIFFERENCE, never the absolute level. Pending that, jba has agreed the
strain-free triad should become canonical, which re-baselines every triad number in this repo.

### 2026-09-12 — TRIAD BASE DOES NOT SUPPRESS TWIRLING (0.991x). The 12x claim was a one-seed draw under the diffusion floor.

**The standing "TRIAD/SINGLE = 0.085 (12x suppression)" result is RETRACTED.** At **eps = 8 deg**, matched
scene / lawn / runner / seed against the existing `RIGID_EPS_LADDER` e8 pair (mat 14x2, rho 2000, dt 1.25e-6,
rigid nSeg=1, target 1 um, `-randbase-seed 20260901`): single-spring odd/eps = **-1.500**, triad odd/eps =
**-1.486**, **ratio 0.991**. Both triad arms are INDIVIDUALLY resolved (z = -7.08 / +6.39; increment sign
fraction 0.15 / 0.80) with a clean mirror reversal (-12.71 / +11.06 turns/um) and 0 invalid / 0 solverFail.
Gliding is unaffected too (avgBound 2.14 / 2.00 vs 2.12 / 2.18; velocities overlapping). **The triad base is
usable for the two-point / derived-chirality work without costing the twirl.**

**Why the old number was wrong — a power failure, not a physics difference.** New instrument: drift-vs-diffusion
on the roll coordinate, `z = net roll / (sd(dRoll) * sqrt(N))` over the trajectory rows, plus the increment sign
fraction. Applied to the established single-spring ladder (same scene, 1 um of travel):

| eps | odd turns/um | odd/eps | z native / mirror | sign frac |
|---|---|---|---|---|
| 1 | -1.31 | -1.31 | -0.70 / 1.00 | 0.51 / 0.54 |
| 2 | -2.80 | -1.40 | -2.60 / 1.29 | 0.35 / 0.56 |
| 4 | -5.87 | -1.47 | -3.93 / 3.12 | 0.34 / 0.68 |
| 8 | -12.00 | -1.50 | **-5.88 / 8.16** | 0.26 / 0.89 |

**At eps = 1.5 NO arm is resolved, single-spring included** (|z| <= 2.7, sign fraction ~0.5): the accumulated
roll is at its own random-walk spread, so 0.085 was a RATIO OF TWO UNRESOLVED QUANTITIES. The expected odd
signal there (~2.07 turns/um) is the same size as the diffusive spread (~1.7 turns) => z ~ 1.2 per arm, ~1.7
per mirror pair. That also explains the already-flagged "reference itself 50% off" (-2.10 vs the ladder's
-1.45): the reference was not anomalous, it was sampling noise of the signal's own size. Re-read with both
eps=1.5 seeds complete AND distance-matched, triad odd/eps = **-1.23 +/- 0.94** — consistent with the ladder,
not 12x below it. Consistent with the standing note that net roll / T is not a rotation rate
(`twirl-omega-is-diffusive-artifact`); this adds a per-arm resolvability test.

**Predicted before the run, from the geometry.** eps enters the triad through ONE scalar: `strokeSkew` writes
`bindAzim += mirror*eps`, and `bondForcesSurfaceTriad` reads that same `bindAzim` as `az0` for all three
contacts. So eps is a RIGID rotation of the whole 3-contact actin triangle about the filament axis. Each foot
is then displaced purely tangentially IN ITS OWN local frame, so each keeps its full moment arm R and the
**axial couple k*R^2*eps is preserved EXACTLY**; only the vector SUM of the three k/3 forces loses the cosine of
the vertex azimuth spread (+37.0 / -18.5 / -18.5 deg) = **0.898x** on the net tangential force. Predicted ratio
~1.0, measured 0.991. A large suppression, had it been real, would therefore have had to live in the rotational
RESPONSE (3 non-collinear contacts clamp the head's orientation), not in the drive.

**Rode along: the triad head-side patch basis was corrected.** `hy` was `motorYVec = perp3(uVec)`, a LAB-fixed
perpendicular re-synthesised each step; it is now a material direction perpendicular to the head axis, seeded
RELAXED at bind (= uSite projected, the actin-side axial leg) and parallel-transported thereafter
(`headRollStep` pattern). `-triad-labpatch` restores the legacy basis as a regression control. **In THIS scene
it is an exact no-op** — legacy vs material agree to the last printed digit on every channel — because the lab
axis coincides with the filament axis and the latched head axis stays perpendicular to it, so `perp3` returns
that axis identically and transport leaves it fixed. It bites only where that coincidence fails: a bending /
multi-segment filament, a tilted filament, or `-headtilt` (which gives the head axis an axial component). An
earlier claim here that the lab basis produced a "spurious roll brake in the twirl channel" is WITHDRAWN — the
data and the algebra both say it does not, in this geometry.

**SCOPE — every number in this entry is EXPLORATORY.** All of it is at `aeta = 0.1 Pa.s` (~100x water), used
deliberately as a CONVENIENCE: it permits the larger timestep that makes these sweeps affordable.
**Publication numbers will be re-measured at `aeta = 0.01 Pa.s`** — the lowest trustworthy viscosity per
VISCOSITY_SENSITIVITY Part II, and the regime where twirling is actually resolved at the canonical operating
point (at 0.10 the twirl is 1.06 sigma / 58% seed sign even at n=24, i.e. BLIND). Nothing here is a
quantitative prediction. The comparisons are internally matched (same eta, same scene, same lawn) and that is
the whole of what they claim.

**Open.** eps=8 is n=1 per arm — decisive for presence/absence, not for a 10% difference; no triad arm above
eps=8; the eps=1.5 pair is underpowered BY CONSTRUCTION and should not be re-run at 1 um of travel (it needs
~8 um or ~9 mirror pairs). New: `scripts/triad_eps8.sh`, `-triad-labpatch`, `scripts/patchbasis_bite.sh`.

### 2026-09-09 — TWO-POINT ATTACHMENT WORKS: the sites were ONE-SIDED. §3–§7 superseded.

**The standing conclusion "two-point attachment destroys gliding" is FALSE.** With the two sites STRADDLING
the bound site (n−2 and n+2) instead of trailing it (n and n−2), a two-spring bond glides at **0.946x** the
single-spring control: **+1.087 +/- 0.093 vs +1.149 +/- 0.243**, all four seeds positive, LESS variable than the
control and holding MORE bound heads. The one-sided pair gave 0.072 with scrambled signs — a **14x** recovery.

**Why (the proof that made it findable).** For N zero-rest springs of stiffness k/N,
`F_total = k(centroid(p) − centroid(a))`, and with symmetric head anchors F1 == F2 exactly, so the torques
reduce too: **N springs ARE one spring of stiffness k at the SITE CENTROID.** Sites n and n−2 lie on the same
side, so that centroid sat **2.70 nm rearward** — 54 % of a ~5 nm stroke — moving the propulsion→opposition
crossover to BEFORE the attachment starts. Every attachment pushed the filament backward; the trajectory
duly showed it reversing (−0.013, −0.041 um windows). Straddling puts the centroid at arc 0.00 / azimuth 0.0
(0.38 nm inward radial residue only) and gliding returns.

**Void:** §3 (the 0.06–0.19x collapse, the mirror reversal), §5 (linkage softening), §6 (site-normal
loosening), §7 (the whole decomposition and the couple analysis) — all characterise the one-sided pair and say
so nowhere. §7's two exact KERNEL GATES stand (the code is correct); its mechanism conclusions do not. The
`HEAD_CONFORMATION_JUSTIFICATION` claim that two-point is an excluded structural alternative is withdrawn.

**Eight explanations were refuted before the right one** — torsional clamp, converter shift, misaligned feet,
axial cancellation, torsional decoherence, filament couple, numerical ringing, spring frustration — each built
after seeing data rather than predicted. The surviving account came from two jba questions: zero-rest springs
need a relaxed state, and N springs of k/N must behave like one spring of k. The second reduces the problem to
"where is the centroid", which is answerable by inspection.

**REOPENS the derived-handedness route.** Two-point was the path to chirality from the helical site geometry
rather than an imposed `epsStroke`; it was closed on the strength of the void sections. Next experiment: run
the straddled bond at **eps = 0** and measure whether the lattice chirality alone produces twirl.

New flags: `-twopoint-straddle`, `-twopoint-alignfeet` (a true zero-energy state but dynamically identical to
foot=0, since the resultant is unchanged — retained only to document that). Report:
`docs/twirl/TWOPOINT_ATTACHMENT_SCOPE.md` §8.

### 2026-09-06 — MISSING INTER-SEGMENT TORSIONAL CONSTRAINT: twirl magnitudes INVALIDATED; RollSpringSystem wired in

**Found by jba from the movie:** three fluorescent probes on DIFFERENT segments of one filament rotated by
**-12.25 / -3.11 / -8.64 turns** (internal twist drift **+9.14** and **+3.61** turns over 959 frames). The
filament was NOT rotating as a body.

**Cause — structural.** `ChainBendingForceSystem` never receives `yVec`; it is not even a kernel parameter. Its
F4 "torsion" is `cross(u_i,u_j)`, a perpendicular-axis bending straightener with **zero torque about the shared
axis**. INHERITED, not a porting error: v1 documents the same hole (`AZIMUTHAL_BINDING_BUILD_READ.md` Verdict A,
*"segment roll is a free, uncoupled, random-at-birth DOF"*). `RollSpringSystem` (2026-07-09, Increment 1) is the
fix and was validated in isolation but **never wired into the site-normal lineage** (`ChiralSiteHarness` check
108 asserts it OFF).

**Wired in** (`-rollspring`, `-rollstiff`): both CPU step paths + BOTH GPU graph builders, `rollP`+`f.yVec`
uploaded. Rest twist from the SCENE's segment length (0.1755 um -> -22.50 deg/joint), not the prototype's
`stdSegLength`. Gates: OFF byte-identical, ON differs, 0 invalid / 0 solverFail.
**Two wiring bugs caught by the ON-must-differ gate** (both would have passed silently otherwise): the task went
into the wrong graph builder, and `rollP`/`yVec` were never uploaded.

**First re-measurement (eps=4, rho=2000, eta=0.1):** probe turns -1.43/-1.59/-1.82, drift **-0.16/-0.39** turns
(20-50x more coherent). **Twirl per micron INCREASES: -2.40 -> -3.39 turns/um** (pitch 0.417 -> 0.295 um) --
coupled segments let distributed motor torques ADD instead of cancelling. **A recorded forecast is REFUTED:** an
18k-step smoke suggested pitch would grow to several um and leave the experimental band; that was a transient and
the direction is opposite. Re-measure, do not rescale old numbers.

**INVALIDATED (magnitude only):** every pitch in TWIRL_SKEW15 / EPS_LADDER / RANDBASE_LADDER / LOWVISC_STROKE /
LOWVISC_EPS4 / the 5um movie; the "same order as experiment" claim; the eps calibration; the "3-7 deg required"
structural argument; SITE_LATTICE_TWIRL_NULL's 82sigma; and **VISCOSITY_SENSITIVITY Part II** (its
*"rotation is drag-limited"* mechanism used PER-SEGMENT rotational drag).
**SURVIVES:** chirality sign structure, the mirror sign reversal, monotonicity in eps, all NULLs, and the gliding
work (two-point / linkage / kbind).

**Scope (jba priority): coherence is the gate, physical stiffness calibration is DEFERRED.** Primary observable =
residual internal twist drift per micron from material probes (invisible to every aggregate scalar we log);
target <=0.05 turns/um vs ~0.3-0.8 at f=0.5. Sweep f in {0.5,1.0,1.5}, f<2 by stability construction. The
roll-spring stiffness is **uncalibrated** (no reference to actin C ~ 2.8e-26 N.m^2 anywhere in the prototype), so
re-measured pitch is reproducible-under-stated-coupling, NOT yet a physical prediction.
Notice: `docs/twirl/TORSIONAL_COHERENCE_INVALIDATION.md`; 5 affected docs bannered.

### 2026-09-04 — Two-point attachment: the F9 null (§4) and the linkage-softening negative (§5)

**§4 — "free the head↔converter connection" is a NULL for a trivial reason; the question is UNTESTED, not
refuted.** Added a `keepF9` gate (`xbParams[13]`, `-twopoint-keepf9`) to `bondForcesSurfaceTwoPoint`. On/off is
**byte-identical over 60k GPU steps**. Cause found by three probes: (a) the flag reaches the kernel
(`keepF9` 0.0 vs 1.0 in the resolved buffer); (b) a forced 1e-18 N·m torque injected at the same site drives
`rollTurns` to +28.7 vs −0.23 ⇒ the torque channel IS consumed; (c) `restF9` forced to 45° changes nothing.
The answer is **`j1FMT` (`xbParams[2]`) = 0.000** ⇒ the F9 torque is identically zero. **F9 is dead code in the
site-normal gliding harness**, in the default `bondForcesSurface` as much as in the two-point path.
- **RETRACTED:** the "head is pinned THREE ways (two springs + F9 + kbind)" rationale in the kernel comment and
  the scope doc is WRONG. F9 was never a constraint. Comments corrected in place.
- **RETRACTED:** an earlier NO-F9 smoke reported as a null ran against a **stale binary** (class file postdated
  the run output; a build inside a backgrounded command had not finished before the runs launched). Void, not a
  result.
- Because removing F9 was a no-op, the experiment carries **no information** about whether head reorientation
  salvages two-spring gliding. NOT counted as a refuted fix.

**§5 — relaxing the UPSTREAM linkage (neck/converter/S2) does NOT rescue two-point gliding.** Per jba the
site-normal `U_bind` is **reserved** (candidate power-stroke conformational channel), so the test used three new
DATA-ONLY knobs on per-motor `params`: `-soft-conv` (`params[6]` kconv), `-soft-s2a` (`params[11]` g4ks),
`-soft-s2b` (`params[13]` g4kb). FDT-safe by construction (Brownian amplitudes are built from the drag gammas,
not these stiffnesses); `f=1.0` verified **byte-identical**.
- **Run-length gate:** a first 6-arm screen at 40k steps **failed its own positive control** (two-point/baseline
  0.52× vs the known 0.06–0.19×) and was **discarded, not reported**. At 200k the control passes (A = 1.049 µm/s,
  B = 0.222, **B/A = 0.212**) and only then were treatment arms read.
- **Result:** converter 0.280×, S2-bend 0.268×, S2-axial **0.152×** (worse), all three together 0.334× — vs
  baseline 1.000. **Flat over 100× in stiffness** (0.212/0.334/0.247/0.343 at f = 1/0.1/0.03/0.01) while
  avgBound decays 0.84 → 0.30 ⇒ the knob bites, gliding does not respond.
- **Confound excluded:** soft converter with NO two-point bond glides at **0.78×** ⇒ a soft linkage still
  transmits force; C/D/G fail because the softening is irrelevant, not because the linkage went floppy.
- **Structural reading:** the two-point bond is a **torsional clamp at the actin interface**; upstream compliance
  sits on the wrong side of it. The only compliance that would release the head is rotational freedom **relative
  to actin** — the reserved site-normal channel. Constraint and release are both in the reserved channel.
- n = 1 per arm: several-fold effects resolved, the ordering among the treatment arms is NOT.


**§6 (same day, later) — loosening the RESERVED site-normal channel does NOT rescue two-point gliding, and
§5's clamp explanation is REFUTED.** New DIAGNOSTIC knob `-soft-kbind <f>` scales `params[7]=kbindCode` (the
torsional spring holding `xHeadHat` to `-n_site`); reaches both readers (`gateP[0]`, `snP[4]`), bound stiffness
only (`kDet` untouched); `f=1.0` byte-identical.
- **Controls:** loosening the latch ALONE barely moves single-point glide (0.93x, 1.12x) ⇒ the site-normal latch
  is NOT what limits gliding in the working model.
- **Ladder non-monotonic** (0.212/0.273/0.119/0.485 at f=1/0.3/0.1/0.03) ⇒ x0.03 taken to multi-seed as a
  CANDIDATE only. **Multi-seed (4 matched seeds): paired H-B = -0.025 +/- 0.154, t=0.16 ⇒ NULL.** The x0.03
  single-seed 2.29x was a draw (H/B spans 0.14-2.74).
- **RETRACTED — §5's structural reading.** "The two-point cost is a torsional clamp at the actin interface whose
  only release is the site-normal channel" is a falsifiable prediction; releasing the clamp does NOT recover the
  glide, so the clamp reading is **withdrawn**. §5's MEASUREMENTS stand (upstream softening null; the F control
  excludes the floppy-linkage confound) -- only the explanation is retracted. **The mechanism of the two-point
  penalty is NOT identified.** Untested candidate (recorded as a guess, not a result): an axial tug-of-war
  between two springs anchored 5.4 nm apart along the axis, one AHEAD of the head.
- **LOAD-BEARING — two-point is a HIGH-VARIANCE configuration:** 0.046-0.515 um/s across 4 seeds (**11x**) vs
  single-point 0.977-1.171 (+/-10%). ⇒ **every single-seed two-point number is unreliable, including §3's
  0.06-0.19x "collapse"** (n=1); the n=4 mean is **0.254x** baseline, ABOVE that range. Likely also explains the
  §3 mirror reversal that would not reproduce. **Carry-forward: no two-point claim below n=4 paired; report the
  paired difference, not a ratio of means.**


**§7 (2026-09-05) — DECOMPOSITION: the cause is ACTIN SITE SEPARATION; §3–§6 were CONFOUNDED; the kernel is
CLEAN.** jba: *"There must be a simple bottom line... I'm suspicious of a sign error or other bug."* Right
instinct, wrong target — the kernel is sound, the CONFIGURATION carried TWO independent defects.
- **TWO EXACT KERNEL GATES.** `foot=0,w=0` (one spring, tip anchor) AND `foot=0,w=0.5,pair=0` (two springs,
  tip anchor, SAME site) each reproduce single-point **to 4 dp on all 4 seeds** (1.0487/0.8522/0.7661/0.5073)
  ⇒ **NO BUG.** These gates should have existed from day one; their absence let a confounded setup survive
  three rescue campaigns.
- **TWO INDEPENDENT SUFFICIENT CAUSES, either alone fatal:** (1) the **2.82 nm anchor offset** (my footprint
  embellishment) — one spring + offset already fails; (2) **actin site separation** — zero offset, two
  springs, **already fatal at ONE monomer (2.7 nm)**; `pair=0` is perfect. **Weighting is IRRELEVANT**
  (w=0/0.25/0.5 all ≈0, scattered sign) ⇒ the "asymmetric weighting leaves an uncancelled torque" idea is
  ALSO wrong.
- **Ladder (signed v, n=4):** SP **+0.794+/-0.112** `[+,+,+,+]` | pair=0 **+0.794** identical | pair=1 (2.7nm)
  +0.074+/-0.131 | pair=2 (5.5nm) -0.117+/-0.191 | offset variants -0.05..-0.13, all sign-scattered.
- **The motor is DE-RECTIFIED, not weakened:** faxPos/faxNeg magnitudes UNCHANGED vs single-point, net
  collapses **-0.43 pN -> ~0**, glide direction becomes seed-dependent.
- **Leading (still unproven) reading:** a single zero-rest spring is a BALL JOINT (no torque about the
  attachment ⇒ head pivots freely); two separated springs form a COUPLE pinning head orientation to the
  filament material frame, stiffness growing with separation. **The stroke appears to need the head to pivot
  on actin.** This is the §5 clamp hypothesis — and **§6 did NOT refute it** (§6 loosened `kbind`, the
  site-normal orientation latch, a DIFFERENT constraint that never touched the couple). **§6.1's retraction
  of the clamp reading is itself WITHDRAWN.**
- **§3–§6 CONFOUNDED:** all pre-§7 two-point numbers had BOTH defects. They survive only as *"two-point AS
  IMPLEMENTED did not glide"*, not as tests of the mechanism. §3's 0.06–0.19x ratios are void (single-seed +
  doubly-confounded). The converter shift (dTheta = -1.90+/-0.75 deg) is most likely a CONSEQUENCE of the
  offset torque, **not** an independent mechanism — do not cite it as one.
- **Reporting error corrected:** I reported `abs(v)` earlier, which HID that two-point glide flips direction
  seed to seed. Signed velocities from now on; n>=4 minimum.
- New CLI: `-twopoint-ancw`, `-twopoint-pair`, `-soft-conv/-soft-s2a/-soft-s2b`, `-soft-kbind`, `-convdiag`
  (all default-off, no-op verified byte-identical). **Keep GATE-1/GATE-2 as regression tests.**

Report: `docs/twirl/TWOPOINT_ATTACHMENT_SCOPE.md` §4–§7. Two-point remains a recorded negative.

**Low-viscosity ε=4° stroke-skew campaign (running):** at t ≈ 0.415 s / 0.82 µm, ε-odd
**−1.289 ± 0.157 turns/µm** (n=3 pairs), pitch **0.78 µm** — inside the experimental 0.47 ± 0.19 µm band.

### 2026-08-13/15 — LONG FULL-MAT SITE-NORMAL GLIDING ASSAY: **CLASS A, STRONG GLIDE — +2.000 um REACHED**;
### and the pinned (dt, eta) pair is UNSTABLE

**HEADLINE — CLASS A, MET ON BOTH ENSEMBLE SEEDS INDEPENDENTLY. Seed 20260901 reached +2.00007 um at step
911 827 (t = 2.2796 s) and seed 20260902 +2.00006 um at step 958 627 (t = 2.3966 s), both INSIDE the pre-set
1e6-step horizon.** `STOP=TARGET_REACHED` on both. Full-run LS velocity **+0.8215 / +0.7898 um/s**; **live-axis cumulative
forward +2.00242 um vs fixed-axis net +2.00006 um — agreeing to 0.1 %**, so the filament travelled two
microns ALONG ITS OWN AXIS, not two microns of lab-x (the Phase-6 distinction, closed). Milestones monotonic
and none reversed: 0.25/0.50/1.00/1.50/2.00 um at t = 0.230/0.562/1.227/1.862/2.397 s. **Mechanism over 3663 (s902) / 3772 (s901)
attachments:** duty P(0)=0.283 P(1)=0.362 P(>=2)=0.354 P(>=5)=0.0096 (**unbound 28 % of the time and glides
anyway** — intermittent few-head regime); mean residence 327 steps = 817 us; detachment **3662 ATP / 0 rigor
/ 0 other** (Lymn-Taylor exclusively); bound nucleotide ADP 984 958 / ADP.Pi 143 373 / NONE 72 840 / **ATP 0**
(bound heads post-stroke, as required); axial force **680 055 negative vs 521 116 positive** samples = a real
tug-of-war with a persistent 57:43 pointed bias, mean **-0.3230 pN**; azimuth **93 % SIDE** (7419/1120423/
73329); peak axial force 9.66 pN, below the 12 pN cap. **invalid 0, solverFail 0** over 958 628 / 911 828 steps,
contour 2.10600 um conserved, z within +-7.6 nm. **Twelve milestone crossings across three seeds, every one
in the expected pointed-leading direction, none reversed.** **The criterion, horizon and stop rule were all fixed before
any data existed and NONE was altered** — at step 880 000 the seed's projection sat BEHIND the pace needed
and extending the cap was explicitly declined.

**The primary trajectory (seed 20260813) COMPLETED at t = 1.000 s (400 000 steps), stopped there at jba's
request so the machine could carry two visualised ensemble seeds; individually class B:
THE REVISED SITE-NORMAL MOTOR GLIDES, POINTED-LEADING, at ~0.95 um/s.** Net forward **+0.94596 um** against
a Brownian floor of 0.19647 (**ratio 4.81**, vs **4.83 predicted for a constant 1.00 um/s drift** — 1 %
agreement, where pure diffusion predicts a FLAT O(1) value). LS velocity **+0.9505**, start->end +0.9359,
100 ms windows **+1.0465 +- 0.323**; **58 of 58 rolling windows positive across two window sizes, none
negative**. Mean axial force **-0.2560 pN** (productive sign) sustained all run. avgBound 1.34, **max 7
simultaneous heads**, 1727 captures / 1675 strokes. **invalid 0, solverFail 0**, contour exactly 2.10600 um,
z within +-6.4 nm. Azimuth occupancy **94 % SIDE** (3489 lower / 503 092 side / 29 989 upper). Rotation
ended -5.9 deg (+-3 deg wander) ⇒ genuine axial motility, no gross twirling (reported, not interpreted).
**CONFIRMED ON TWO FURTHER INDEPENDENT SEEDS:** all three reach +0.25 um in the expected direction at
0.89 / 1.09 / 1.35 um/s, all three with negative mean axial force ⇒ the single-lawn-artefact hypothesis is
dead. **CLASS B (WEAK GLIDE)** — the assay's own **+2.000 um criterion was NOT reached** (needs t ~ 2.1 s;
the primary was stopped at t = 1.0 s at jba's request to free the machine for two visualised ensemble seeds,
which continue toward it).

**RETRACTION, AND THEN THE TEST PASSING ON ITS UNCHANGED TERMS — both recorded.** At step 90 000 I wrote
"DRIFT RESOLVED ... ~1.26 um/s" on `ratio >= 3` plus a then-favourable sqrt-t slope (+0.509). **Withdrawn at
step 150 000.** The slope was the fragile half
and continued data eroded it: **+0.509 -> +0.302 -> +0.196**, heading for the diffusive 0 not the drift 0.5.
The ratio has sat FLAT (3.26/3.07/3.09/2.92/3.06/3.01/3.33/3.23) across eight checkpoints while t nearly
DOUBLED, where a constant drift demanded x1.37 growth; displacement grows SUB-linearly (0.286 -> 0.388 um vs
0.477 for a steady 1.27 um/s) and `v_fit` decays monotonically 1.27 -> 1.23 -> 1.10 -> 1.00. A ratio pinned
near 3 while the floor grows underneath is a single excursion, not steady transport. This is a milder form of
the §14i error mode and is recorded, not overwritten.

**What SURVIVES and is independent of the kinematics:** the mean axial force on the
filament, classified BY FORCE SIGN against filament polarity (NOT the retracted `F*v` power metric), is
stably **-0.19..-0.21 pN** — negative is productive — with propulsive -1.08 vs resisting +0.81 pN, i.e. a
real tug-of-war with a consistent pointed-directed bias, not a 50/50 split. Engagement `avgBound` 1.29, **max
7 simultaneous heads**, 385 captures / 373 strokes. invalid 0, solverFail 0, z within +-6.4 nm, contour
conserved. **The withdrawal was CORRECT at the time** — t = 0.15-0.30 s contains a genuine slow patch (+0.68 um/s
disjoint window inside an otherwise ~1.1 um/s trajectory), which is what flattened the ratio. **By t = 0.9 s
the SAME unchanged criterion was met** (ratio 4.78 vs 4.83 predicted; slope recovered to +0.445). **No bar
was moved** — it was set before the data existed, failed, and was later met. Preserved in full because this
report's other contribution is catching two overclaims in §14i, and it would be worthless if it committed
the same error silently.
**Caveat bounding everything: ONE SEED**, significance against a Brownian null for a single trajectory; a
3-seed ensemble at ~90 k steps each is the highest-value follow-up.

**The contrast that makes the point:** the failed eta=0.01 arm "reached" +0.25 um in **1605 steps** on an
11.6 nN spike; this run took **74 270 steps** to the same displacement at **1.68 pN**, coverage still
contour-complete.

### 2026-08-13 (later, part 1) — the pinned (dt, eta) pair is UNSTABLE

**What was done.** Built the long, high-density, full-mat gliding compatibility test for the revised
site-normal motor — 7x1 um lawn, 3000 heads/um^2 (21 000 motors), 12-segment flexible actin, production
per-segment UNION cull, up to 1e6 steps. **Nothing was tuned**: no molecular parameter, gate, threshold, rest
pose, rate or chemistry setting was touched. Report: `docs/motor/SITE_NORMAL_LONG_GLIDING_ASSAY.md`. Raw:
`RUN_LOGS/motor_audit/site_normal_long_glide/` (+ `..._ETA001_FAILED/`). New:
`softbox/SiteNormalLongGlideHarness.java`, `scripts/run_site_normal_long_glide.sh`.

**THE LOAD-BEARING FINDING — `dt = 2.5e-6 s` with `eta = 0.01 Pa.s` is past the explicit integrator's
stability limit for the F8 bond.** The first attempt at that pair reported "+0.25 um" at step 1605 and
"+0.50 um" at step **1606** — a quarter-micron in ONE timestep, driven by **11.6 nN** from a single bound
head (~2000x physiological) — and by step 2000 the filament sat at `z in [-15.9, +13.5] um`, sixteen microns
out of a nanometre-deep chamber. **Every value stayed FINITE throughout, so a NaN/Inf check never fired.**

*Mechanism, measured.* Nothing is wrong until step 169, when one motor binds. From that step the filament's
z extremes **swap sign on EVERY step** while the amplitude grows geometrically (0.003 -> 0.085 um) and the
bond force climbs 5.9 -> 134 pN. That is the explicit overdamped update when `dt*k/gamma > 2`, amplification
`|1 - dt*k/gamma|`; the measured growth of x1.155/step gives **`dt*k_F8/gamma ~ 2.16`**, just past 2. The
bond ends 65.5 nm long.

*Cause isolated by matched controls* (identical scene, seed, cull, workers, dt; only eta differs):
`eta=0.01/dt=2.5e-6` blows up (134 pN, +-16 um); **`eta=0.10/dt=2.5e-6` is stationary (1-5 pN, +-3.5 nm,
attachments lasting 130-430 steps)**; **`eta=0.01/dt=2.5e-7` is stationary (3-5 pN, +-3.5 nm, up to 5 bound
by step 600)**. Not the cull (gate C: culled motors never came within 57 nm of the filament, x19 the 3 nm
`g0` radius), not the striping (gate W: bit-identical). It is `gamma ~ eta`. **CLAUDE.md already carries the
rule** from the viscosity campaign — `dt(eta) = dt0*eta/eta0` is REQUIRED, which for eta=0.01 prescribes
exactly 2.5e-7 — and the faithful-dt ceiling of 1e-5 at canonical eta scales to 1e-6 at eta=0.01.

**Consequence for the record: the 5000-step `-glide-compat` smoke (`SITE_NORMAL_HEAD_BINDING.md` §14i) ran at
this same pair.** Its per-seed glide values (+1.65 / +11.39 / -6.80 um/s) are **not trustworthy even as
noise** and must not be quoted; a withdrawal banner is now on §14i and a pointer on
`SITE_FRAME_POWER_STROKE_AUDIT.md` §7b. **§1-§4 of the stroke audit are UNAFFECTED** — that fixture is
Brownian-off, filament-clamped and force-measured, so the "pointed-directed at 8/8 helical azimuths" result
is not an integration-stability question.

**Execution change that made the assay possible (additive, default-inert, arithmetically neutral).** The
explicit-S2 step is >99.9 % `matS2SolveStepTilt`, and that kernel was the ONE stage the explicit path never
culled — it solved all N motors every step (5.9 s/step at 21 000 motors = 68 days for 1e6 steps).
`matS2SolveStepTilt` gained a single guard `if (restC.get(8*nM+m) != counts.get(4)) continue;`; `restC` grew
`8N -> 9N` (row 8 = cull/worker tag) and `exCounts` `4 -> 5` ints (elem 4 = worker id). **Both default 0 ⇒
the guard never fires on any existing path ⇒ every existing run is byte-identical.** `stepGlidingCPU` gained
an optional `MatCullPlan` that runs the validated `MatSoaSlice.matCull` and tags kept motors round-robin so
the SAME kernel is invoked once per worker. There is still exactly ONE copy of the step sequence.

**Gates (all PASS).** **P0** the device path REFUSES site-normal (asserted, not assumed) ⇒ CPU runner.
**C** cull completeness: the literal brute-accepted-never-culled test is *vacuous* at this horizon (0
accepted candidates in 120 sampled steps — capture is ~1e-5/eligible motor-step), so the well-powered form
was used — over **2 417 570 culled motor-samples the closest culled head came 57.11 nm** from the filament vs
a **3.00 nm** `g0` radius, **x19 margin**; `queryR` (80 nm, the value `buildS2Mat` itself sets) NOT enlarged.
**W** striping bit-identical (1 vs 8 workers, all deltas exactly 0). Worker scaling 318 -> 108 ms/step
(1 -> 16); the solve is latency- not compute-bound (SMT at 16 beats 8 physical by 28 %), serial stages ~8 ms.

**Gate A (culled vs ALL-ACTIVE freeze control) — the cull is a NO-OP, not merely a good approximation.**
Matched arms at the production `eta=0.1/dt=2.5e-6`, 400 heads/um^2, 6000 steps: culled and all-active agree
to **every printed digit** — avgBound 0.1232 = 0.1232, captures 3 = 3, boundSteps 739 = 739, netFwd
+0.00143 um = +0.00143 um — while the culled arm is **11.0x faster** (237 s vs 2610 s). Designed as an
order-of-magnitude regime check; chaotic decorrelation did not occur because the only channel by which a
detached motor can influence anything is BINDING, and a culled motor is out of binding range by construction
(gate C: never closer than 57 nm vs a 3 nm gate) ⇒ freezing its beam is causally invisible. **Stated limit:**
6000 steps at low density demonstrates the mechanism, not a theorem for a frozen motor that later re-enters
range and binds.

**Health guards added** (finiteness was demonstrably not enough): stop on |bond force| > 200 pN for 20
consecutive steps (the model's own faithful release cap is 12 pN), centroid > 0.5 um off the lawn plane, or
centroid leaving the lawn footprint.

**What's open.** The primary trajectory was re-based to the **canonical, validated `eta = 0.1 Pa.s,
dt = 2.5e-6 s`** (a stated deviation from the requested eta = 0.01: making that valid costs a 10x smaller dt
and buys only 0.25 s of simulated time against 2.5 s, while the Brownian floor is the same 0.31 um in both,
so canonical has ~6x the signal-to-noise for the motility question; and `v ~ eta^-0.20` makes speed nearly
eta-insensitive). **eta = 0.1 is CONSERVATIVE for recruitment (~2.3x lower avgBound)** — if the outcome is
recruitment-limited, the follow-up is an `eta=0.01 / dt=2.5e-7` arm, already shown stable. Trajectory in
progress at ~128 ms/step; t=0 coverage is contour-complete (143-171 candidates on each of the 12 segments).
Gate A (culled vs all-active freeze control) not yet run — it must not run concurrently.

### 2026-08-13 (final) — SITE-FRAME POWER-STROKE POLARITY AUDIT: the 50/50 was my measurement artefact

**What was done.** Audited why the revised motor's bound population read ~50/50 pulling/resisting. **Nothing
was tuned or changed** — head geometry, gates, tolerances, chemistry, stiffnesses and the detached rest pose
are all untouched. Report: `docs/motor/SITE_FRAME_POWER_STROKE_AUDIT.md`. Raw:
`RUN_LOGS/motor_audit/site_frame_power_stroke/`. New: `softbox/SiteFrameStrokeAudit.java`.

**RETRACTION of the previous entry's gliding reading.** I reported "51.2 % pulling ... mean axial force pull
`+3.8546e-14` vs drag `+3.8452e-14 N`, equal to 3 sig figs ... no net thrust, a resolved statement". **Both
halves are withdrawn.**

1. **`nPull`/`nDrag` are not a polarity observable.** `ChiralSiteHarness:2290` computes
   `power = fax * vFil` and classifies by **mechanical power against the INSTANTANEOUS filament velocity**.
   With the 6.41 um/s Brownian floor established in the same report, `sign(vFil)` is a coin flip, so the split
   tends to **50/50 BY CONSTRUCTION whatever the sign of `fax`.** It measured the filament's Brownian motion.
2. **The "equal to 3 sig figs" coincidence compared two different subgroups.** The right quantity is their SUM:
   net axial force **-0.068 / +0.497 / -0.198 pN** per seed, mean **+0.077 +- 0.213 pN**, `|mean|/SEM = 0.36`
   ⇒ **unresolved, which is NOT the same as zero.**

**What was learned.**

1. **The sign convention, measured rather than assumed:** `dot(b_hat, u_fil) = +1`, `dot(end2-end1, u_fil) > 0`,
   `bindArc` increases toward `+u_fil` ⇒ **`+u_fil` = BARBED, `-u_fil` = POINTED**. Productive: **`fax < 0`**
   (force on filament toward pointed), motor reaction `> 0` (toward barbed), **glide `< 0`**.

2. **THE STROKE POLARITY IS CORRECT AND AZIMUTH-INVARIANT.** Deterministic fixture, motor Brownian off, the
   REAL `ADP.Pi -> ADP` transition (F8 never moved by hand), azimuth swept by **rotating the filament's
   material frame** so the site's axial coordinate is fixed. Isometric clamp: `fax_post` **NEGATIVE at 8/8
   azimuths** (-3.24…-10.38 pN); stroke increment `d fax = -1.39 pN` mean (6/8). Free filament: residual force
   relaxes to ~0 with mixed sign — expected for a single motor reaching a new equilibrium, not a contradiction.

3. **A confounded first sweep, recorded so it cannot be mistaken for a result.** Walking the `every4` lattice
   advances the site **+10.8 nm axially per step**, so it measured an increasingly stretched bond (`fax` -10.7
   -> -67 pN), not the same configuration at a new azimuth. Discarded and redone by frame rotation.

4. **The site-normal torque injects NO axial force, by construction:** `siteCoupleStep` writes only
   `bondData[d+9..11]` (segment TORQUE) and never `d+6..8` (FORCE) — a pure couple.

5. **The historical -8.458 nm stroke and the site-frame `d sF8` are DIFFERENT observables** — the former is an
   essentially unloaded F8 displacement, the latter what survives after the F8 spring resists. Under clamp the
   displacement is suppressed ~8x and reappears as force (`d fax = -1.39 pN`) in the SAME direction. Signs
   agree; only the displacement/force partition differs.

6. **Natural events are UNDERPOWERED and no conclusion is drawn from them:** 3 episodes in 7.2e6 motor-steps,
   all one motor at one site, so Phase 7's decomposition and the Phase-8 anchor comparison are degenerate.

**DIAGNOSIS: primary D (telemetry interpreted backwards). A REFUTED, F REFUTED. B/C/E remain OPEN** as
contributors to the underlying force distribution. **D alone fully explains the reported 50/50.**

**⇒ A longer Brownian-ON gliding run is now justified; no mechanics correction is indicated first.** Required
window ~40 000 steps/seed. `-glide-compat` now prints `r.fax` with a significance test so the polarity
observable cannot be missed again.

### 2026-08-13 (latest) — LEGACY g6/g2 RETIRED: the canonical site-normal motor BINDS NATURALLY

**What was done.** Retired the two legacy capture gates that the previous audit measured rejecting every
otherwise-qualified candidate — `g6` (head side) and `g2` (`|phi - phi_pre| < 25 deg`) — **for the canonical
site-normal motor only**, then re-tested natural binding from scratch with the detached rest pose, `k_det`,
the 25 deg tolerance, `xCatch`, the preload threshold, `k_bind`, `g3`, `g5` and chemistry ALL untouched.
Report: `docs/motor/SITE_NORMAL_HEAD_BINDING.md` sections 14b-14h. Raw:
`RUN_LOGS/motor_audit/site_normal_gate_retirement/`.

**Why those two.** `g6` allows the head centre 2.25 nm above the segment centre; the canonical pose puts it
6.414 nm there (measured, 2.85x) — it was written for a head approaching from the lawn side and is
structurally incompatible with a radially outward head. `g2` is a historical PRE-STROKE lever-angle gate, not
a stereospecific head/site requirement. Of the 10 candidates simultaneously in reach and correctly oriented,
`g2` rejected 10/10 and `g6` 9/10.

**How.** Explicit branches guarded by `sbP[27]`, **never faked as "pass = true"** — the funnel and the marginal
diagnostic print `[RETIRED]`, so "it stopped rejecting" cannot be misread as "everything satisfies it".
`SITE_NORMAL_KEEP_G6/G2` re-apply them for the ablation control only.

**What was learned.**

1. **The OFF path is BIT-IDENTICAL.** The two guard lines were reverted in a scratch copy of the tree, rebuilt,
   and both binaries ran the LEGACY path over 12 motors x 150 000 steps with a fingerprint covering capture
   decisions, bound-step count, final `(phi, psi, chi)` and every beam node to 17 digits: `diff -> IDENTICAL`.
   *(Scope: that scene yields 0 legacy captures, so the capture-decision part is verified trivially plus by
   construction; the trajectory/geometry equality is a full bit-for-bit match.)*

2. **THE MOTOR NOW BINDS NATURALLY — and `g6` was doing far more than one rejection.** Funnel over 200 000
   single-motor steps: `g8` accessibility `66.9 % -> 97.5 %`, `g0` (<3 nm) `0.037 % -> 0.317 %` (**8.5x**),
   `g4` (preload) `0.012 % -> 0.094 %` (**8.0x**), captures **0 -> 2**. `g6` was cutting precisely the
   outward-standing head poses that both reach a site AND satisfy the canonical orientation, so removing it
   multiplied the spatially-qualified candidate SUPPLY, not just the pass rate.

3. **The rate-limiting gate is now the law's own criterion, `g1'`** — 2 of 185 spatially-qualified candidates
   within 25 deg (1.08 %; mean 100.4 deg, best 14.3 deg). `g3` and `g5` reject NONE of the survivors, so the
   `g5` rewrite in terms of `theta_bind` is sound. This is the intended state: the bottleneck moved from two
   gates structurally at odds with the law to the stereospecific test itself.

4. **Captures are mechanically clean — NO SNAP.** Per-step motion at the capture step is **1.08x** (head
   centre) and **1.16x** (F8) the ordinary detached thermal step, and the S2 extension change is **0.61x** it;
   `|d chi| = 13.86 deg` is exactly the free-head thermal increment `sqrt(2kT dt/gamma_psi)`. `theta_bind`
   relaxes 24.2 -> 3.9 deg in ONE step without overshoot. The implicit bound spring is stable at
   `tau/dt = 0.274`.

5. **The recruited azimuth band MOVED, but it is still one band.** All 3 captures are "upper" (site normal
   pointing away from the lawn) — exactly where the canonical geometry says a radially standing head must bind,
   and the OPPOSITE band from the legacy path, which reached only side azimuths (section 9m). **3 events cannot
   distinguish "upper is preferred" from "upper is all this scene offers"** — genuinely open.

6. **Yield is 3, not the requested 20** (~1 per 1.6e6 motor-steps). Reported, not extrapolated.

7. **ABLATION (explanatory only; neither gate reintroduced), matched seed/scene/horizon:** A both live **0** |
   B g6 retired **0** | C g2 retired **0** | D both retired **1**. **Neither gate alone is the blocker — they
   had to go together**, exactly as the marginal measurement predicted. Small counts: pattern clear, ratio not
   quantified.

8. **The viewer acceptance condition holds, measured ON the frames.** `threejs_sitenormal_bound_capture`,
   **801 frames, one per timestep**, capture at frame 400. Over its 197 bound frames
   `dot(xHeadHat, -n_site)` **mean +0.9921** (best +1.0000, worst +0.9120) ⇒ **mean theta_bind 7.20 deg**, head
   centre **+4.6 .. +8.4 nm outward** throughout.

9b. **BOND LIFETIME / DUTY (Phase 7).** 2.16e7 motor-steps, 5 captures all resolved: mean **264.4 steps =
    661.0 us**, median 89.0, p10 17 / p90 197; **duty 0.00612 %**; **every release in state NONE** (ordinary
    ATP-binding terminus, not rupture); **mean orientation error while bound 6.68 deg** vs a 5.14 deg thermal
    amplitude — the potential holds the head at its thermal floor. **No evidence of altered persistence**, but
    **n = 5 is a sanity check, not a distribution**. Duty, not the bond, limits `avgBound`.

9. **Gate retirement did NOT touch bound mechanics.** `LiveNeckHeadProbe -reg` reproduces the axial-F8 baseline
   digit for digit (stroke -8.458 nm pointed, `k_ext` 0.7566, theta -24.853, contour 0.999981, stable) — as it
   must, since only capture ELIGIBILITY changed.

10. **GLIDING COMPATIBILITY — NOT DEMONSTRATED, and the resolvable half explains it.** 3 seeds x 5000 steps,
    density 400, `eta = 0.01 Pa.s`, nothing tuned: glide **+2.08 +- 5.25 um/s**, sign FLIPPING (+1.65 / +11.39
    / -6.79) ⇒ not resolved. **The estimator could not have resolved it:** the filament's own diffusion gives
    an apparent-velocity floor `sqrt(2D/T) = 6.41 um/s` over the 9.375 ms window, and the seed SD is 9.1 um/s.
    Resolving 2 um/s needs ~38 600 steps/seed. **A limitation of the smoke test I chose, not of the motor.**
    **The pull/drag decomposition IS resolvable (a time-average, not a slope) and says there is no thrust:
    51.2 % pulling, mean axial force pull `+3.8546e-14` vs drag `+3.8452e-14 N` — equal to 3 sig figs.**
    **What worked: the motor RECRUITS (`avgBound = 0.72 +- 0.30`, structurally 0 before) and the solver is
    CLEAN (0 invalid / 0 solverFail).** Rotation sign-flips, `+9.8 +- 129.7 rad/s` — diagnostic only, NOT a
    twirling result. Phase 10 not run (precondition failed); Phase 11 launched then **cancelled** — with the
    powered velocity unresolvable an ATP-null arm cannot resolve a difference either, and at `[ATP]=0` heads
    cannot detach so the floors are not matched. **Next: a LONGER WINDOW, not a bigger scene.**

11. **GPU: STOPPED AT CPU, per this task's own instruction.** The device graph has no `beamGeomTilt`, no
    `s2solveTilt` and no `kbindGate` — **the entire chi-dynamic 3-D head stack has never been on the device**.
    Wiring it is **5 kernels** (including `matS2SolveStepTilt` at **15 args, exactly the TornadoVM cap**,
    replacing the graph's largest kernel) plus 4 new transfers, with an unquantified lowering risk. That is a
    port, not a wiring step, and it would obscure the physics result.

### 2026-08-13 (later still) — F8 LONG-AXIS GEOMETRY CORRECTION: the 23.2 deg head-axis offset was a coordinate bug

**What was done.** Moved the head's F8 material point onto the ellipsoid's long axis, where it was always
meant to be, and removed the machinery the off-axis version had forced into the site-normal law. Report:
`docs/motor/SITE_NORMAL_HEAD_BINDING.md` section "F8 LONG-AXIS GEOMETRY CORRECTION". Raw:
`RUN_LOGS/motor_audit/f8_long_axis_correction/`. CPU sequential runner, plus ONE monitored GPU parity gate.

```
    R_F8   (+3.5, +1.5) -> (+3.5, 0) nm    ON the long axis, 1.0 nm inboard of the +x tip (a = 4.5 nm)
    R_CONV (-3.5, -1.5) -> (-3.5, 0) nm    antipodal, also on the long axis
    eBind = normalize(xF8 - xH) = xHeadHat = the ellipsoid long axis     ONE vector, three names
```

**RETRACTION.** The previous entry called the 23.19859 deg `eBind`->`xHeadHat` offset "a RIGID property of the
head body". The measurement was right, the interpretation was wrong: it was the signature of an unintended
transverse component in one material coordinate.

**Archaeology.** Introduced 2026-07-14 (`e17b5a4`, Exp-3C topology) annotated "opposite **corner**" with
`|r_F8 - r_conv| ~ 7.6 nm` named as the design quantity; graded "geometric construction, **no citation**" in
the canonical-freeze inventory, which inventories only the SEPARATION; and Exp 3D measured the kinematics to
be insensitive to it (its deliberately flatter `(3.7, 1.0)` candidate scored within noise of the refined
best). Never intended, never cited, never calibrated.

**`R_CONV` was audited separately, and it DID have to move — but not because of mirroring.** It does not
enter the head axis at all (`xF8 - xH = R(r_F8)` for ANY `r_conv`). It had to stay antiparallel because
(a) `matS2SolveStepTilt` derives `Gamma_psichi = 0` EXACTLY from `rho = xH - C` being parallel to the head
axis, so an off-axis `r_conv` breaks Boltzmann consistency of the plain Ito update, and (b) `C`, `xH`, `xF8`
must stay collinear with `xH` the midpoint — the recorded Exp-3C topology and what every viewer/steric
read-out assumes. **Not tuned back:** converter arm `7.6158 -> 7.0000 nm` (-8.1 %), `gamma_psi` -5.3 %,
`tau/dt` `0.289 -> 0.274`. The opt-in `CONV_ECC_SCALE` knob is now **inert** (it scales a zero).

**What was learned.**

1. **The identity is exact and the second orientation convention is gone.** `max |xHeadHat - eBind| = 1.9e-16`
   over 400 randomised (psi, chi); `chi = 0` reproduces the material `a_hat` axis to 0.0e+00. The `cos(delta)`
   / `sin(delta)` branches, the tilted orientation coordinate and the `psi-chi` Hessian cross term were all
   DELETED from `matS2SolveStepTilt` — the cross term is now 0 exactly, because the two head-axis directions
   are orthogonal for every `chi`.

2. **The 23.2 deg polar dead cone was real, and it is gone.** The head axis now reaches **100.00 % of 4pi**
   (2000 equal-area bins), with **0** bins unreachable beyond the `|chi| <= 89 deg` pole clamp and Jacobian
   rank 2 everywhere. The old geometry could not point the head within 23.2 deg of `+-econv` — **8.09 % of
   the sphere** — because `xHeadHat . econv = cos(delta) sin(chi)` was bounded by `cos(delta)`. **All 7
   consecutive every4 site azimuths are now canonically reachable (was 5 of 7).**

3. **`d xF8/dq` is correct through the REAL kernel:** worst relative error **1.2e-07** against central
   differences through `matBeamGeomTilt` over 12 random `(phi, psi, chi)` x 3 coordinates. The `U_bind`
   generalized-force FD test now sweeps 4 tilt AZIMUTHS as well as 4 misalignments, because a single tilt
   direction can put the whole misalignment into one coordinate and leave the other identically zero — which
   is what the first version of the gate was unknowingly doing.

4. **Single-motor mechanics rebaselined, nothing tuned** (validated estimator `LiveNeckHeadProbe -reg`):
   stroke `-8.381 -> -8.458 nm` (+0.9 %), **polarity pointed-first unchanged**, `k_ext` `0.7211 -> 0.7566`
   pN/nm (+4.9 %, slightly AWAY from the `Cmot` band 0.60-0.64 — reported, not corrected), theta `-24.972 ->
   -24.853 deg`, S2 extension/contour unaffected, all arms stable, fixed-site relaxation stationary at
   `rel = 4.1e-09`. **The stroke surviving the head's material-point move is a direct test, on the production
   explicit-S2 motor, of Exp 3D's claim that displacement depends on `(phi_pre, dTheta, L_B)` and not on
   `r_F8`.** The `k_det` 5/10 arms are numerically identical, correctly — `k_det` applies only while detached.

5. **Monitored CPU/GPU parity on the corrected geometry PASSES** (`ExplicitMatSolveHarness` through
   `scripts/run_gpu_monitored.sh`): port-vs-`s2SolveM` 1.2e-09 um, GPU-vs-mirror 9.7e-10 um, recorder
   running, exit 0, no crash.

6. **GPU note — a PREREQUISITE, not a validation gap.** The site-normal law still refuses the device path,
   but the reason is that the device gliding graph wires `beamGeom` + `s2solve`, the **non-tilt** kernels:
   **the chi-dynamic 3-D head has never been on the device graph at all.** Porting it is separate work.

7. **Viewer acceptance holds numerically on the emitted frames:** `min dot(normalize(xF8 - xH), xHeadHat) =
   0.99999998`, `max |cross| = 6.3e-04 nm` — exact to the frame file's own print precision.

8. **PHASE-9 RETRACTION — the "anti-correlation" is withdrawn.** The previous entry concluded, from "0 of 81
   spatially-qualified candidates within 25 deg", that spatial proximity and correct orientation are
   anti-correlated. Measured directly on 5 809 (old) / 7 751 (new) candidate evaluations at matched seed:
   **Pearson r(d, theta) = -0.004 and +0.068** — no correlation in EITHER geometry, conditional mean theta flat
   across distance bins, and the conjunction `d<2 nm AND theta<=25 deg` is **4 in both arms against 5.8 / 3.2
   expected at independence**. The "0 of 81" was a small-sample artefact. **The correction did not need to
   break an anti-correlation, because there was none.**

9. **Capture is still ZERO, and the bottleneck is now cleanly stated.** 0 natural captures in 200 000
   single-motor steps with the detached rest pose untouched. Two independent scarcities multiply: (i) spatial
   reach is rare and got RARER — `g0` `0.123 % -> 0.037 %`, `g4` `0.041 % -> 0.012 %`, because `|r_F8|` shrank
   3.808 -> 3.500 nm; (ii) the detached native rest orientation is still ~100 deg from the canonical target —
   CASE C, untouched here by instruction. **Conditioned on the full spatial chain the orientation DID improve**
   (mean 106.8 -> 90.9 deg, best 41.4 -> 35.0 deg) and the distribution **split into two identifiable modes** —
   "approaching from outside" (12 of 23 in [30,80) deg) and "threaded through the actin" (11 of 23 in
   [100,170) deg, the known steric defect) — where the off-axis geometry smeared them into one lump at 107 deg.
   The second mode is a STERIC artefact, not an orientation-law failure.

10. **THE BOTTLENECK, and it SUPERSEDES the "CASE C is the cause" reading.** The ordered funnel answers "which
   gate stopped the survivors"; that is not "which gate is incompatible with the law". Evaluating all eight
   gates INDEPENDENTLY on 1 373 candidates with `d < 3 nm`: marginal pass `g0` 100 % · `g3` 99.4 % · `g8`
   46.9 % · `g6` 44.6 % · `g4` 29.9 % · **`g2` phi 13.0 %** · `g5` 3.2 % · **`g1'` orientation 2.6 %**. **Of
   the 10 candidates BOTH in reach AND correctly oriented: `g2` rejects 10/10, `g6` rejects 9/10, `g8` rejects
   6/10, `g3`/`g5` reject none.** **`g6` is STRUCTURALLY incompatible with the canonical pose** — it allows the
   head centre 2.25 nm above the segment centre and the canonical pose needs **6.414 nm** (measured at the same
   sites, 2.85x the threshold); it was written for a head approaching from the lawn side, and the site-normal
   law requires one standing off the surface. The rewritten `g5` budget rejects NONE, so that rewrite is sound.
   **⇒ the next decision is `g6`/`g2`, not recalibrating `(c1,c2,c3)`.**

**Nothing else was touched:** detached rest pose, `(c1,c2,c3)`, `k_det`, the 25 deg gate, `xCatch`, the
preload threshold, `k_bind`, chemistry, the site lattice. No steric forces. No gliding or twirling campaign.

### 2026-08-13 (later) — CANONICAL SITE-NORMAL HEAD BINDING: `xHeadHat = -n_site`

**What was done.** Implemented the specified stereospecific bound pose — the head-local **+x** axis (its
ellipsoid LONG axis) antiparallel to the helically informed outward actin-site normal — as a capture gate, a
bound orientation potential, and an exact equal-and-opposite filament reaction. Flag-gated, DEFAULT-OFF,
byte-identical when off. Report: `docs/motor/SITE_NORMAL_HEAD_BINDING.md`. Raw:
`RUN_LOGS/motor_audit/site_normal_head_binding/`. CPU sequential runner throughout; no GPU work launched.

**PHASE 0 — the load-bearing result, and it was not what the previous two reports assumed.** `xHeadHat` is
**NEITHER `eBind` NOR `-eBind`**. `eBind = normalize(xF8 - xH)` is the direction of the *material point*
`r_F8 = (+3.5, +1.5) nm`, which sits a FIXED `delta = atan2(rF8y, rF8x) = 23.19859 deg` off the head's long
axis: `dot(xHeadHat, eBind) = cos delta = 0.919145`, constant to **2.3e-12 deg** across 400 randomised
(psi, chi) states, and at `chi = 0` `xHeadHat` reproduces the head's material `a_hat` axis to 3.3e-16. Every
angle in `POST_HEAD_FREEDOM_VALIDATION.md` §5 and `CHI_AWARE_CAPTURE_ORIENTATION_AUDIT.md` §3/§4 was measured
on `eBind` and against the OUTWARD normal; both now carry correction banners, and §3(a)'s "neither +n_site nor
-n_site is the target, the question has no good answer" is withdrawn — the answer is `-n_site`, on `xHeadHat`.
Two visualization defects fell out and are fixed: the ellipsoid was drawn along `eBind` and centred on the
midpoint of `xH..xF8` rather than on `xH`.

**The law.** `headAxisStep` writes `xHeadHat` into `outGeom` rows 9..11 — ONE axis for the gate, the solver
target, the steric read-out and the viewer. `siteGateA` gains `angle(xHeadHat, -n_site[k]) <= 25 deg` against
the ACTUAL candidate site, replacing the actin-blind `|psi - psiActin|`; `g5`'s orientation energy becomes
`1/2 k_bind theta_bind^2`, the energy the bond will actually carry. `siteCoupleStep` rebuilds
`eTarget = -n_boundSite` each step from the LATCHED site's live material frame, and applies
`T_fil = -T_head = -lambda (xHeadHat x eTarget)` through the byte-unchanged `bondData[d+9..11]`/`segGather`
channel — ONE evaluation at ONE configuration feeding both sides. `matS2SolveStepTilt` carries the term
implicitly (`tau/dt = 0.289`) with the exact Gauss-Newton Hessian, which now has a genuine psi-chi cross term
`k_bind sin(d) cos(d) sin(chi)` that is identically zero at `d = 0`. **Nothing was tuned**: `k_bind` stays 512
pN.nm/rad^2, the detached rest potential and `k_det` are untouched, and the site exerts zero torque, zero
attraction and zero retargeting before the latch.

**Gates — all PASS.** A target 5.6e-17 with `Q_psi/Q_chi ~ 1e-35`; B rigid covariance `max |dU| = 2.6e-06 kT`;
C site material frame 1.8e-08; D reaction closure `|T_head + T_fil|/|T_head| = 9.8e-09` (the float32 precision
of the shared bond channel) with FD virtual work summing to zero to 4-6e-09 on three axes; E every reachable
`every4` azimuth at `dot = 1.000000000000`; Phase-6 finite differences 3e-11 relative at 15/25 deg; Phase-6b
stability bounded and relaxing to the 5.1 deg thermal amplitude; and DETACHED OFF == ON **bit-identical**
(0.000e+00 over 12 motors x 5000 steps).

**What was learned.**

1. **The specification is geometrically self-consistent and it substantially fixes the steric defect.** At the
   canonical pose the head centre sits `|r_F8| cos delta = +3.500 nm` OUTWARD of the site — exactly `R_actin`,
   7.0 nm from the axis, F8 on the filament-facing end. Head/actin overlap falls from mean -3.09 nm / worst
   -6.54 nm to **-0.92 .. -1.00 nm**, with NO steric force added. The residual ~1 nm is arithmetic: a 2.75 nm
   transverse semi-axis at 7.0 nm from the axis still reaches ~1 nm inside a 3.5 nm cylinder.

2. **A NEW STRUCTURAL CONSTRAINT — a 23.2 deg dead cone.** `xHeadHat`'s component along `econv` is
   `cos(delta) sin(chi)`, bounded by `cos delta`, so the head's +x axis **cannot point within 23.2 deg of
   +-econv** and the canonical pose is geometrically UNREACHABLE there: **2 of 7 consecutive every4 azimuths**.
   `chi` gave `eBind` the full sphere; `xHeadHat`, being `delta` off it, inherits a polar cap. About
   `1 - cos delta ~ 8 %` of site normals admit no canonical bound pose at all. This is a property of the
   (psi, chi) parameterisation, not of the new law.

3. **The `g5` energy budget is not a free rider.** It carried `1/2 k_bind (psi - psiActin)^2`; leaving it would
   have gated capture on a potential that no longer exists. Rewritten in terms of `theta_bind`, the 15 kT
   threshold corresponds to `theta <= 28.1 deg`, i.e. it sits just outside the 25 deg gate rather than
   silently dominating it.

4. **ZERO natural captures across three horizons — the blocking result, and it is NOT a tolerance problem.**
   Capture funnel over 200 000 steps: `g6` 79.6 %, `g8` 77.8 %, `g0` (<3 nm) 0.123 %, `g4` (preload, <2 nm)
   0.0405 % -> **81 candidates clear every spatial gate and NOT ONE is within 25 deg**; mean
   `angle(xHeadHat, -n_site)` = **106.8 deg**, best **41.4 deg**. 1 motor x 600 000 steps: 0. **12 motors x
   200 000 steps = 2.4e6 motor-steps: 0.** A 180-deg control also gives 0 (the rewritten `g5` budget binds at
   28.1 deg — the two agree, a consistency check on the implementation). **The precise failure is an
   ANTI-CORRELATION, not a rate:** orientation-compatible poses DO occur (2.1-3.6 % of loose-reach steps, best
   **2.34 deg**) and spatially-qualified candidates DO occur (0.04 %), but their intersection is empty in every
   run — the poses that bring `xF8` within 2 nm of a real site are precisely the ones whose long axis is not
   radial. This is the previous audit's CASE C measured on the correct vector, sharpened. Phase 8 forbade
   retargeting the detached potential, so it is not closed here. Recommended follow-on (separate task, re-baselines every capture statistic): re-derive `(c1, c2, c3)`
   — the native head pose in the live neck frame — from the canonical bound geometry rather than from the
   historical `psi_actin`.

**What is open.** No steric force was implemented (measurement only, as instructed). No twirling was run and
none is interpreted. No device run: the two new kernels are ordinary `@Parallel` kernels but the GPU path
REFUSES rather than running unvalidated physics. **There is no naturally bound motor to film, so the only
viewer trajectory is the deterministic canonical-pose fixture `threejs_sitenormal_canonical`; gliding and
twirling stay blocked until the detached-search question is settled.**

### 2026-08-12 (later) — MECHANICS REPAIR: the F8 virtual-work axis and the S2→lever moment transfer

**What was done.** Repaired both hard findings the 3-D-head work surfaced, default-on, and re-baselined the
core motor honestly. **F8 remains a purely translational spring; no stiffness was fitted or tuned.** Report:
`docs/motor/RESTORED_3D_HEAD_TILT_DOF.md` §13–§15. Raw: `RUN_LOGS/motor_audit/mechanics_repair/`.

**Fix 1 — the F8 generalized-force axis was ORTHOGONAL to the true one.** The explicit-S2 solvers projected the
translational F8 spring onto φ/ψ about `eup`, but the geometry rotates about `econv`. With the converter
geometry planar this is not an approximation — it is orthogonal, so **an in-plane bond force fed exactly ZERO
generalized load into φ and ψ**, and the only load the legacy axis felt (out-of-plane) is the one the true
geometry ignores. Present since `1b227c0` (2026-07-15). Corrected on all eight assemblies (production kernel +
tilt kernel + `beamRelaxAnalytic` + the two scalar twins + the two replicas + the harness mirror), carried by
one switch (`matc[4]` / `TwoBodyConverterMotor.F8_AXIS_LEGACY`). Gates: FD-vs-column **4e−08**; virtual-work
closure **3.5e−07**; in-plane load matches the FD ground truth to ~1e−07 where legacy gave exactly 0; and a
fixed-site relaxation is now **stationary under the true potential gradient (rel 1.0e−08)** vs legacy's
**1.9e−01** — legacy was converging to the fixed point of the wrong variational problem.

**Fix 2 — the S2 ended at the lever as an exact ZERO-MOMENT PIN.** The beam's bending energy stops at node M;
the lever entered only as a translation, so once the head's rest pose became neck-relative **nothing at all
constrained φ**. **Archaeology found no historical joint to restore** — the direct counterpart, the sphere-head
J2 rod↔lever joint, has `myoJ2FracMoveTorq = 0.00` in the frozen v1 oracle, i.e. it is *itself* an exact free
hinge, so Option B would have restored the defect. **Option A taken:** the lever is the terminal orientation of
the S2 chain, held by the beam's **OWN** `kbend` (EI/l₀ = 7.2e−20 N·m/rad², AMK 2008) against a rest angle read
off the as-built geometry — the same kind of build-time constant as the clamped joint 0's `g4Tan`. **No new
parameter.** Gates: the zero-energy `(φ+δ, ψ+δ)` mode is gone; rigid covariance 4e−14; bending the distal S2
shifts the lever's rest angle **1:1**; joint compliant (13.7° thermal play, τ = 8.55 µs > dt).

**What was learned.**
- **The lever wander is NOT joint slack.** Gate E's repaired arm still shows SD(φ) = 119.8° in the lab frame
  (down 8.1× from the 976° free rotor, which independently reproduced §B's 810–1077°). The follow-up settles
  it: the joint holds **θ_joint = angle(ŝ,uB) to SD 10.81°, below its own 13.70° thermal amplitude**, mean on
  its rest angle to 0.07°, while the distal S2 tangent itself swings 26.7°. The residual is **inherited S2
  orientation** — the honest consequence of anchoring the lever to a floppy beam instead of a lab frame.
- **`k_ext` moved TOWARD an independent reference without being tuned.** 0.9906 (pre-repair) → **0.6093** (axis
  fix) → **0.7211** (both). The axis fix lands inside the `Cmot` fixed-anchor band 0.60–0.64 pN/nm — a path
  that has always used `econv` and was never touched. **Stroke and polarity survive**: −8.000 → −8.381 nm,
  pointed-first throughout. The 4E trap did not fire — the joint *removes* a compliant mode.
- **A negative result, kept on the record:** the first-cut `k_ext` estimator used a 1 pN/nm probe spring far
  softer than the motor and returned ≈105 pN/nm. Badly conditioned, not a result; the validated Phase-11
  estimator is used instead and the bad one is retained behind a printed warning.
- **A pre-existing device condition, proven not ours:** `matS2SolveStep` fails PTX compilation with FMA fusion
  on (`PTXFMANode` NPE). The **pristine pre-repair kernel fails identically**, and `run_chiral_sites.sh`
  already carried `-Dtornado.enable.fma=false`.

**Validation.** CPU/GPU parity **PASS** on a real device TaskGraph (`ExplicitMatSolveHarness`, monitored):
lowers + executes, 0 NaN, GPU vs CPU-mirror **9.75e−10 µm**, CPU-mirror vs the scalar twin **1.16e−09 µm**.
Production smoke (`-conv-pilot`, monitored): glide −2.009 µm/s, avgBound 2.25, **0 invalid / 0 solver**.

**What's open.** Bound explicit-S2 results on every `eup` path re-baseline — including the standing
load-insensitivity / V₀-over-drive / Outcome-C observations, which must be **re-examined** (not explained away)
now that the load actually reaches the converter. The lever joint is in the production solvers only; the `Cmot`
`s2Solve` path and the beam replicas keep the free hinge (stated limitation, keeps their gates valid).
`LiveNeckHeadProbe` Phase-11 arm *labels* are now stale — read by configuration. **Site-normal binding and
twirling remain OUT OF SCOPE and were not started.**


### 2026-07-28 (later) — n=4 EXTENSION: the low-ATP torque plateau is REAL, and its mechanism is near-total cancellation

**What was done.** Executed the pilot's own recommendation (option 2): added the per-head signed-torque and
axial puller/dragger instrumentation FIRST, proved it inert, then extended the ladder to n=4. **32 records**
(16 reused + 16 new), one driver attempt, no retries, **0 invalid / 0 solver / 0 rate-cap**.

**Instrumentation proven inert before use.** Re-running one arm (5 µM, +ε, seed 101, 800k steps) against its
saved pre-instrumentation baseline left **79 of 80 pre-existing fields byte-identical**, including `glide`,
`omegaFit` and `tau` on a chaotic trajectory. The one field that moved is `qOmega`, by **exactly ×12.000000**
— the intended whole-filament roll-drag fix, checked against its expected relation rather than waived.

**What was learned.**
- **The plateau is REAL.** τ_odd across a 400× ATP range: −1.893, −1.803, −1.687, −1.879 ×10⁻²² N·m —
  **max/min 1.122, i.e. 12 % variation**, every condition individually resolved. Across-ATP spread / within-
  condition SD fell **0.92 → 0.32** (Ω_odd 1.12 → 0.52). Closure tightened to **1.006 ± 0.029 over 16/16 arms**.
  At n=2 this could only be called consistent-but-unpowered; at n=4 it is class **A**, supported.
- **Its mechanism is near-total CANCELLATION (class C confirmed).** Net chiral torque is a **0.14–0.7 %
  residual** of two almost exactly balanced populations (Σ τ⁺ ≈ +1.04e-19 vs Σ τ⁻ ≈ −1.04e-19 at 5 µM), and the
  cancellation becomes MORE complete as ATP falls (0.711 % → 0.136 %). The invariant holding the plateau up is
  the **per-head torque magnitude: 5.36–5.50e-21 N·m, constant to 2.8 %** across the whole range, while
  contributing heads grow **7.9×** with ± counts matched to <0.4 %. So the plateau is not "torque saturates" —
  it is "population grows, cancellation absorbs it exactly".
- **Chiral torque is DECOUPLED from axial mechanical role (class D confirmed).** Heads classified each step by
  `F_axial · v_filament`: axial pullers and draggers carry the **same** torque sign at **4 of 4** conditions, at
  comparable per-head magnitude and near-identical residence (at the reference, −1.888e-23 vs −1.912e-23).
  A head opposing the glide contributes chirality in the same direction as one driving it.
- **Class B is superseded, not rescued.** The flux/impulse route stays ATP-dependently censored (0.28 % →
  16.6 %); class C now accounts for the plateau directly, using only uncensored per-step quantities.
- **Reported as UNRESOLVED, not interpreted:** torque by nucleotide state (rigor contribution changes sign
  across conditions) and by stroke phase — both rest on 4 arms per condition, since only 17 of 32 arms carry the
  decomposition.

**Open / not run.** Backfill of seeds 101–102 with instrumentation (15 arms, ~10 h) would take the per-head
decomposition to 8 arms per condition and is what would resolve the by-state and by-phase splits. The low-ATP
mirror control and the ε=0 null were never run and remain the outstanding controls for any low-ATP chirality
claim.

### 2026-07-28 — LOW-[ATP] CONDITION TRANSFER: gliding transfers, rotation does not; the pitch match sits at the WRONG ATP

**What was done.** Bounded condition-transfer study asking whether the frozen motor reproduces the experimental
twirling assay's 5-20 µM ATP manipulation when ONLY [ATP] changes. Stage 0 audit + Stage 1 validation (19/19
gates) + Stage 2 duration pilot (16 arms). **Stopped at the pilot checkpoint by direction — the n=8 production
ladder and the controls were NOT launched**, and the pilot was converted into an analysis-only mechanism study.
Report `docs/twirling/LOW_ATP_GLIDING_TWIRLING_FINDINGS.md`; records `RUN_LOGS/chiral_sites/lowatp/`; analyses
`RUN_LOGS/lowatp/`.

**The interface.** `nucParams[1]` (`atpOn`, NONE→ATP) is the SOLE [ATP]-dependent transition — traced through
the state/probability flow, not inferred from names (`nucParams[2]/[3]` are named "ATP" but are hydrolysis of
already-bound ATP and are intrinsic). It is a pseudo-first-order hazard frozen at 2.0e4/s for saturating ATP,
and a linear scaling interface was already declared in-repo (Sm4 `-atpscale`, class D). The absolute axis is
anchored on the repository's OWN declared saturating condition (2 mM, Rossi et al. 2012, `GLIDING_TARGET_25C.md`),
so **no biochemical rate constant was invented or fitted**; every record carries the effective hazard in 1/s so
the study can be relabelled under a different anchor by a pure rescale. `applyAtp` is data-only in the
`applyEta` precedent: no kernel edit, no buffer resize, no TaskGraph change, no change to RNG draw count or
event ordering. Absent ⇒ exact no-op; explicit reference ⇒ identity; [ATP]=0 ⇒ the established ATP-free path.

**Also established in the audit:** this lineage never sets `RUPTURE_MODE`, so rigor mechanical rupture is OFF
here (the canonical default-ON is applied only in `ExplicitCompleteMatHarness.main`). ATP binding is therefore
the sole detachment pathway, exactly as the completed viscosity campaign had it. A fixture-only diagnostic
quantified what the competing channel WOULD do: at 5 µM a rupture-ON motor would detach mechanically 73 % of
the time — the crossover sits inside the experimental window.

**What was learned.**
- **Gliding transfers cleanly, and it is the solid result.** v_even falls **25.7×** monotonically from 2 mM to
  5 µM (−4.19 → −0.163 µm/s), seed spread only 1.15–1.32×, placing 5 and 10 µM **inside the reported
  0.1–0.5 µm/s band with nothing tuned**. Engagement is equally clean: bound population 4.5 → 34.7, rigor
  occupancy 0.08 → 0.94, residence 1.1 → 21.1 ms, 100 % ATP-triggered detachment, pre-stroke lifetime invariant
  at ~100 µs (reproducing the viscosity campaign's chemistry-limited pre-stroke dwell).
- **Rotation does NOT follow — and that is a torque statement, not an artifact.** Ω_odd stays between −40 and
  −71 rad/s across a 400× ATP range, and **measured rotation closes against independently accumulated torque at
  1.033 ± 0.031 with 8/8 sign agreement**. So the flat rotation IS a flat τ_odd. Turns-per-µm rises from −2.53
  to −58.8 purely because v_even collapses.
- **The pitch comparison is NEGATIVE and must be quoted that way.** The model reproduces the experimental pitch
  (0.47 ± 0.20 µm) at **saturating** ATP (−0.396 µm) but **not at the concentration the experiment used**: at
  5 µM it gives −0.017 µm. The reported insensitivity of pitch to filament velocity is not reproduced.
  ⇒ interpretation class **B** (gliding transfers, pitch shifts), with the magnitude unresolved.
- **The plateau is NOT established at n=2.** Across-ATP variation in Ω_odd and τ_odd is SMALLER than the
  within-condition seed scatter (ratio 1.12 and 0.92); 9/16 arms fail window stability; the ε-EVEN rotational
  background reaches 1.08× the odd signal at the reference; every n=2 CI includes zero.
- **Three defects found by the analysis, all diagnostic/reporting, all fixed.** (1) `omegaPred` divided the
  WHOLE-filament torque by ONE segment's roll drag ⇒ `qOmega` low by nSeg=12; closure reads 0.086 before the fix
  and **1.033** after. No claim ever used it (rotation results use `omegaFit`). (2) The Stage-2 G4 gate omitted
  the preregistered "unless the CI includes zero" clause and so reported failure at the HIGH-ATP end purely
  because Ω_odd is unresolved there; with the clause implemented, re-running over the same 16 records (0 newly
  run) independently returns **200 ms** as the shortest common duration. (3) `reportAtpMirror` printed a false
  "does NOT reverse" verdict when native partners were missing.
- **A real analysis artifact, not fixable by code:** episode right-censoring rises **0.28 % → 16.6 %** as ATP
  falls and removes precisely the longest, highest-impulse episodes. The per-episode impulse route therefore
  closes to 2 % at the reference and **inverts sign** at 5 µM. The flux/impulse compensation picture (flux ÷2.46,
  residence ×3.5 entirely in the post-stroke limb, ≈99 % of odd impulse in that limb, product flat to ~2 % at
  20→10 µM) is coherent but **cannot be promoted to proven**. τ and Ω are per-step accumulations over all bound
  heads and are never censored — which is why they close while the impulse route does not.
- **Torque cancellation and axial puller/dragger decoupling are NOT diagnosable from this pilot** — only NET
  torque is stored and per-head axial force is absent. The eight per-head reduction fields needed are recorded
  in the report; the loop already computes their inputs.

**Machine event.** The first 200 ms pilot attempt died at CUDA 719 → SIGSEGV in `libcuda.so`, then a host crash
and reboot. Evidence archived per CLAUDE.md (`gpu-crash-case-20260728-001308.tar.gz`; **no Xid** in the
previous-boot log). The atomic-record design lost nothing; a new crash-resilient driver
(`scripts/run_lowatp_campaign.sh`) resumed and completed the remaining 15 arms in one attempt.

**Recommendation (recorded, not executed).** Extend selected low-ATP conditions to **n = 4** (~11 h) — the point
where Ω_odd itself becomes resolved at every ATP. Do NOT use n = 8 for the plateau question (spread/SEM 2.61 < 3);
n ≈ 16 (~76 h) is required and should be reserved for publication work. Add the per-head reduction fields first.
All 16 pilot arms are reusable as-is (one binary; the five differing `rev=` stamps are HEAD-at-write-time from
doc/script commits made while runs were in flight, with no `softbox/*.java` change).

**Open / not run.** ε=0 null at low ATP; low-ATP mirror control; n≥4 statistics; a rupture-ON low-ATP ladder.

### 2026-07-27 — MIRROR CONTROL: the ε-ODD twirl REVERSES on a mirrored lattice ⇒ CHIRAL IN ORIGIN; the last open gate on the viscosity study is closed

**What was done.** The single gating experiment left open by the n=24 twirling confirmation. New
`-eta-mirror` / `-eta-mirror-report` on `ChiralSiteHarness`: the SAME eta-map arms with `TArm.mirror=−1`
(the field already existed; the eta-map arms passed +1), η=0.01, both ε signs, **n=8 matched seeds** (a
subset of the §12b native seeds, so native/mirror are seed-paired). **16/16 records, 0 invalid, 0 solver**,
GPU device-resident no fallback, 0.6 h. Mirror ids carry an `m_` prefix so they cannot collide with native.
Raw `RUN_LOGS/2026-07-27_eta_mirror_n8.txt`; report `docs/VISCOSITY_SENSITIVITY_FINDINGS.md` §12c.

**What was learned.**
- **ALL THREE signed quantities REVERSE.** Ω_odd native **−91.34 ± 39.84** (2.29σ, 75 % seed sign) →
  mirror **+67.93 ± 35.29** (1.92σ, 75 % seed sign); P_turn −3.508 → **+2.178** turns/µm; τ_odd
  −2.727e−22 → **+2.000e−22** N·m. Antisymmetry sum −23.41 ± 62.58 (**0.37σ**).
- **⇒ The twirl is CHIRAL IN ORIGIN.** The chiral-origin caveat that has ridden on every twirling claim
  since the premise test is **discharged**.
- **The load-bearing evidence is the SIGN FLIP, not the null sum.** The harness's `σ(sum) < 2` criterion is
  weak-power — a noisy enough measurement passes it trivially. What discriminates is that mirror came out
  **positive at 75 % seed sign** while native came out **negative at 75 %**, on matched seeds; against the
  no-reversal expectation the mirror arm sits **4.5σ** away. Quote it that way, not as "sum ≈ 0".
- **Magnitude antisymmetry is NOT established.** |mirror|/|native| = **0.74**; the sum's SEM (62.58) cannot
  resolve a ~26 % gap. n=8 was sized for a *sign* test and delivered one — nothing more.
- **The §18 pre-registration held.** Predicted +77 ± 28 (≈2.7σ); observed +67.93 ± 35.29 (1.92σ) — within
  0.3σ. Native n=8 subset 2.29σ vs n=24's 4.74σ; 4.74·√(8/24)=2.74σ ⇒ no tension.
- **V3 is UNCHANGED — still NOT SUPPORTED.** τ_odd remains FLAT in η. The mirror control is **orthogonal**:
  it establishes that the flat τ_odd is a *genuine chiral torque* rather than an achiral artifact. The two
  compose into the complete account — **the motor generates a chiral torque whose magnitude does not depend
  on viscosity; rotation rises as η falls purely because rotational drag falls.** Chirality supplies the
  **sign**, mobility supplies the **scaling**. Neither claim implies the other.
- **Standing phrasing is now:** *"a confirmed viscosity dependence of rotation per unit distance, of
  MOBILITY origin, acting on a torque that is CHIRAL in origin."* Both halves must travel together.

**Process note — a GPU hard freeze interrupted the first attempt.** The run died at seed 107 (Xid 79 +
154, `state=EXECUTING`, step 41737/80000) leaving 6 of 16 records, all at ε=+1, hence **zero matched pairs
and no partial result**. Crash case collected (`gpu-crash-case-20260727-172447.tar.gz`) before resuming, per
the standing rule. The resume-safe record design did its job — the relaunch reused the 6 and ran only the
missing 10. One more instance of the standing unresolved TornadoVM/NVIDIA freeze; nothing implicates the
mirror arms.

**What's open.** Nothing gating. **Optional refinement:** mirror at **n=24** (≈32 records, ≈2 h) to test
*magnitude* antisymmetry — a refinement, not a gate; no conclusion depends on it, and a 26 % gap at 0.37σ is
at least as likely noise as signal. **Deliberately NOT run:** mirror at the canonical η=0.10 — the native
twirl there is 1.06σ / 58 % seed sign at n=24, so there is nothing resolved to reverse.
**Canonical viscosity UNCHANGED; nothing tuned; frozen model untouched; default-off.**

### 2026-07-27 — TWIRLING CONFIRMED at n=24 (3.55σ) — and it is MOBILITY, not chirality; the canonical 0.1 Pa·s is BLIND to twirling even with 24 seeds

**What was done.** The brief's adaptive-powering extension (twirling only — gliding was already 4.8–7.8σ):
η = 0.10 and η = 0.01 to **24 matched seeds**, both ε signs. 32 records reused, 64 newly run, **96/96,
0 invalid/solver**, 2.23 h, GPU device-resident. Raw `RUN_LOGS/2026-07-27_eta_twirl_n24.txt`; report
`docs/VISCOSITY_SENSITIVITY_FINDINGS.md` §12b.

**What was learned.**
- **The effect HELD AND SHARPENED — it did not regress.** d(turns per µm) **−3.188 ± 1.570 (2.03σ, n=8)
  → −2.347 ± 0.661 (3.55σ, n=24)**; Ω_odd @ η=0.01 **−91.3 ± 39.8 (2.29σ) → −77.0 ± 16.3 (4.74σ)**,
  seed-sign 75→83 %; d(η·|v|) **7.84 → 17.07σ**. The central value moved −26 % while the SEM tightened
  2.4× — a real effect measured more precisely, not a small-sample artifact decaying.
- **The canonical viscosity is BLIND to twirling.** Ω_odd @ η=0.10 = **−4.89 ± 4.60 (1.06σ, 58 % seed
  sign — a coin flip) even at n=24**. At 0.1 Pa·s twirling is not merely weak, it is **undetectable with
  24 seeds**, while the SAME measurement on the SAME scene reaches 4.74σ at η=0.01.
- **THE MECHANISM IS NOW DECISIVE — the two phenotypes are in DIFFERENT classes because different things
  limit them.** **Rotation is DRAG-LIMITED** (Ω ∝ η^−1.2, **τ_odd FLAT**) ⇒ twirling obeys **V1 mobility
  scaling**. **Translation is NOT** (v ∝ η^−0.232, engagement +92 %, flux +149 %) ⇒ gliding is **V2**.
  Turns-per-distance is the **RATIO** of the two ⇒ rises η^−0.97 at 3.55σ, **fully accounted for by the
  two limiting regimes with NO appeal to viscosity-dependent chirality**.
- **⇒ V3 is NOT SUPPORTED.** τ_odd (−1.6e-22 → −2.3e-22, overlapping) and J_total_odd (−4.2e-26 →
  −2.2e-26) show **no monotone increase** ⇒ **no evidence of increased generated chiral impulse**. The
  *mechanochemistry* of twirling is not viscosity-sensitive; its **mobility** is.
- **Pre-stroke lifetime is viscosity-invariant in PHYSICAL time to 0.2 %** (99.25 vs 99.45 µs) — a
  near-exact confirmation of the n=8 reading, and exactly what a chemistry-limited phase must do.
  Post-stroke −23 %, total residence −20 %, while avgBound **+92 %** ⇒ the carrier is attachment **FLUX**.

**What's open — ONE gating experiment.** *(RESOLVED 2026-07-27 by the mirror control — see the entry above;
the quantities DO reverse. The paragraph below is preserved as the state of knowledge at the time.)* The
**mirror control at η = 0.01**: the per-distance twirling
effect is confirmed as a **measurement**, but its **chiral ORIGIN is unestablished** until the signed
quantities reverse on a mirrored actin lattice. `TArm` already carries the `mirror` field (the eta-map
arms pass +1); **n=8 suffices for a sign test** (Ω_odd would land ≈ +77 ± 28, ≈2.7σ) at **≈1 h**. Until
then this must be reported as *"a confirmed viscosity dependence of rotation per unit distance, of
MOBILITY origin"* and **NOT** as evidence about motor chirality. Lower priority: force decomposition;
η > 0.1 (Part I's knee, untested on the current motor). **Canonical viscosity UNCHANGED; nothing tuned.**

### 2026-07-27 — VISCOSITY PREMISE TEST (one gliding assay): dependence is REAL and is NOT clock rescaling — V1 refuted at 7.8 sigma; the canonical 0.1 Pa·s SUPPRESSES twirling below detectability

**What was done.** Per jba's rescope, the premise "is there ANY viscosity dependence for gliding and
twirling" was tested with a **SINGLE gliding assay**: both phenotypes read from the SAME runs (gliding =
ε-EVEN, twirling = ε-ODD), so the brief's separate twirling scene was **dropped** — halving the compute
and removing a cross-scene confound. 4 η (0.10/0.05/0.02/0.01) × 8 matched seeds × both ε signs, matched
**20 ms physical** duration (dt AND steps scaled), GPU device-resident, monitored, no fallback. 64/64
records, **0 invalid, 0 solver failures**, 1.85 h. Report: `docs/VISCOSITY_SENSITIVITY_FINDINGS.md` §§7–19.

**What was learned.**
- **Gliding SPEED is nearly viscosity-insensitive:** a **10× drop in viscosity buys only 1.60×** in speed
  (−2.915 → −4.652 µm/s), **v ∝ η^−0.203**. Independently reproduces the standing "cycle/tug-of-war-limited,
  η^−0.18" verdict and **confirms Part I's low-η branch** even though Part I's lever was filament-only.
  (Part I's claimed knee **above** 0.1 remains untested on the current motor.)
- **But η·v is NOT flat — it collapses 6.3×** (paired 4.84 / 7.14 / 7.84σ) ⇒ **pure mobility rescaling
  (V1) is REFUTED.** The **mechanism** is viscosity-sensitive: avgBound **+126 %**, strokes/s +177 %,
  episode rate +184 %.
- **The carrier is attachment FLUX, not residence.** Converted to PHYSICAL time, pre-stroke lifetime is
  **invariant** (~100 µs ±4 %, chemistry-limited) and post-stroke falls 21 %; total residence **falls 19 %**
  while the bound population **rises 126 %** ⇒ heads attach ~2.8× more often (matches the 2.84× episode
  rate). Coherent with the standing **"recruitment is REACH-limited"** finding.
- **TWIRLING is where viscosity bites.** At the **canonical η the twirl is NOT RESOLVED (0.61σ**;
  Ω_odd = −4.01 ± 6.54, consistent with zero). It becomes strongly resolved as η falls (2.53 / **3.83** /
  2.29σ; **100 % seed sign agreement at η=0.02**); **Ω_odd rises 22.8×** (η^−1.358, *steeper* than pure
  mobility) and **turns-per-µm rises 14×** (η^−1.154), resolved at η ≤ 0.02. **τ_odd and J_total_odd show
  NO monotone trend** ⇒ the gain is **mobility + engagement, NOT more generated chiral impulse**. The twirl
  is limited by **rotational drag**, not a chiral-torque deficit.
- **Classes:** V1 **REFUTED** (7.8σ), V2 **CONFIRMED**, V3 **PARTIAL**, V4 not the explanation,
  V5 **EXCLUDED** to η=0.01, V6 **REFUTED**.
- **Assay implication:** η₀ = 0.1 Pa·s does **not** materially bias gliding-**speed** conclusions (1.6× over
  10×), but it **does** bias engagement/flux (avgBound 2.3× lower) and it **actively suppresses twirling
  below detectability**. **0.1 Pa·s is a poor operating point for studying twirling.**

**What's open.** The brief's adaptive-powering trigger is **met for twirling only** (d(turns/µm) at
2.44σ / 2.03σ, inside the 1.5–3σ band, stable sign, clean health): extend η=0.10 and η=0.01 to **24 seeds**
(~2.3 h, resume-safe), then the **mirror control** at η=0.01 if it survives. Gliding needs no extension
(already 4.8–7.8σ). Not run: force decomposition (the §9 tug-of-war reading is consistent with but not
demonstrated by these data), η > 0.1, η < 0.01. **No canonical value changed; nothing tuned; frozen model
untouched.**

### 2026-07-27 — Viscosity Part II Stages 0–2: a COHERENT solvent-viscosity path (`-eta`), and the gate that it is trustworthy to 0.01 Pa·s

**What was done.** Stage 0/1/2 of the lower-viscosity reconnaissance on the CURRENT explicit-S2 /
discrete-site / linear-ramp motor. **No powered gliding or twirling screen has been run; no viscosity
sensitivity is claimed.** Report: `docs/VISCOSITY_SENSITIVITY_FINDINGS.md` **Part II** (Part I, the
2026-07-09 three-point probe, is preserved unaltered as historical context).

**What was learned.**
- **There was no coherent viscosity path, and none at all in the current assay.** `Constants.aeta = 0.1`
  is a compile-time `static final` (javac inlines it ⇒ no runtime override is possible); `ChiralSiteHarness`
  exposed no viscosity lever. The `-aeta` flags that exist elsewhere scale the **filament drag only** —
  a partial diagnostic rescale. **Part I therefore does not transfer to the current motor.**
- **`-eta` (default-off) is DATA-ONLY** — the `applyS2Lawn` precedent. Only 3 of the 17 per-motor params
  are viscosity-bearing (`gammaPhi[8]`, `gammaPsi[9]`, `g4gammaNode[16]`); plus filament and motor-body
  drag tensors. No kernel edit, no buffer resize, no TaskGraph change. Stiffnesses untouched.
- **FDT is preserved by construction:** all four Brownian channels build their amplitude as
  `sqrt(2kT·γ/dt)` from the same γ that is scaled ⇒ `D = kT/γ ∝ 1/η` with no hand-scaled noise.
- **STRUCTURAL: two force-law families.** Class I (S2 beam, φ/ψ, head roll, filament rigid body) relaxes
  ∝ η. Class II — the **fracMove** family (chain PAIRS F3/F4, F10 alignment) — relaxes a **fixed fraction
  per STEP**, γ-independent. Under **fixed dt** Class II does not respond to viscosity at all (a different
  physical system, not merely under-resolved); under `dt(η) = dt₀·η/η₀` it relaxes at `k/dt ∝ 1/η` and
  matches Class I. **The scaled-dt protocol is required for coherence, not hygiene.**
- **Gates.** Stage 0: all 8 drag channels exactly ∝ η, stiffnesses invariant, η=0.1 an exact no-op.
  Stage 1: dimensionless factors **exactly invariant** across η 0.10→0.01 (0.52011 / 3.4561 / 111.41 /
  0.19099) ⇒ no new numerical regime; and the per-step Brownian displacement is **invariant** (it would
  grow ×3.16 at fixed dt). Stage 2: ζ, γ_roll ∝ η; D ∝ 1/η; τ_S2 ∝ η — all exact.
- **η = 0.01 adjudicated trustworthy.** The twirl equivalence (where head roll is the primary observable)
  **PASSES at η=0.01 on a longer horizon and cleaner than at η=0.10**. The gliding equivalence trips only
  the **absolute** `max|dOmega| < 1e-5` gate on a diagnostic accumulator (rel 3.34e-06 vs 1.31e-06 ≈ 29 vs
  11 float32 ULP) while **every decision channel is exact** (bind/site/azimuth 0 mismatch).
  **The gate was NOT relaxed to make it pass** — recorded as a bounded, decision-exact anomaly.

**What's open.** Stages 3–5: the 8-seed gliding and twirling viscosity screens at η = 0.10/0.05/0.02/0.01
with scaled dt and both ε signs, plus the fixed-dt vs scaled-dt discrimination. Sized at ~5–6 h GPU
device-resident wall-clock (matched 20 ms physical duration ⇒ 18× the η=0.1 step count summed over the
four arms). Canonical viscosity **unchanged**; nothing default-on.

## The canonical model (one path, honestly declared in code)
- **Motor:** sphere-head, neck powerstroke (axial-swing-locked, f̂-directed). Hard-won over many geometries; the
  lay-the-neck-near-the-filament families all failed and are gone.
- **Constraints:** Hookean linear + torsional **springs** (fixed stiffness), no fraction-per-step / rate machinery.
- **Kinetics:** Lymn-Taylor cycle with **ADP·Pi-only binding** welded in (ATP-binding-driven detachment; catch-slip
  demoted to ADP-release load modulation).
- **Cross-bridge:** coupled per-segment implicit solve (`-xbimplicit2`), canonical for the dense/ring regime it
  scales to.
- The code now **declares** this as the default (no post-parse promotion, no flag-jungle); a fresh reader gets the
  right model from the source instead of reconstructing it from flags.

## The honest canonical gliding baseline
**≈ 2.83 µm/s** (GPU 3-seed mean velFitX 2.825 ± 0.054; CPU spot-check 2.867; per-bound ~0.85), at **Vmax of the
skeletal band** (~1.5–4 µm/s, Vmax ~2.9). Measured on the trustworthy transcendental-free springs path
(GPU≡CPU basin verified). *Caveat:* 0.6 s / 3-seed is a solid but short steady window — a longer, more-seeded
confirm is warranted before this is quoted as a formal validation number.

## Why the dt drama is over (the arc, compressed)
The "~2× dt-bias" that launched the arc was **not** a motor defect — it was two artifacts, now removed:
1. **A frozen skeleton.** The structural joints + tail anchor were fraction-per-step and *froze* (variance→0) as
   dt→0, artificially stiffening the fine-dt motor and inflating fine-dt glide. Reformulating them as
   dt-convergent springs removed it.
2. **A wrong-basin baseline.** The GPU `-ratefix` path landed in a LOW glide basin via an `exp/log`-in-a-hot-kernel
   PTX-scheduling artifact, amplified by a **bistable** operating point. The transcendental-free springs path lands
   in the correct HIGH basin. Prior GPU tables carrying `-ratefix` (the old "per-bound 0.736" baseline) were
   reading the wrong basin.

With both fixed, **production dt=1e-5 per-bound is ~converged**. The residual production-dt gap now lives in
**avgBound (engagement, ~−27% vs the fine-dt limit)** — the real open item, and it's kinetics / capture geometry,
**not** numerics.

## Findings retired (do not re-litigate)
- **Integration order:** 2nd-order (trapezoidal) was null in the assay. No sub-step needed for gliding.
- **Thermostat / Euler-Maruyama variance correction:** the F8-bond correction is physically real and, per the
  uniform equilibrium gate, *required* for equilibrium modes / *forbidden* for driven modes — but its measured GPU
  "effect" (`-allnoise`) was the basin-flip artifact, not physics; correcting every mode nets ~0 at production dt.
  Dropped. `-segimplicit` retained for the dense/ring collective-load regime.
- **Convex detachment-rate sampling:** dt-flat. Not the residual.

## Reproducibility discipline (codified in CLAUDE.md)
The gliding steady state at this operating point is **bistable and knife-edge** — basin selection by last-bit PTX
scheduling is not physically controlled. Standing rule: **GPU numbers need a CPU-arbiter cross-check** for
structure-differing A/Bs, reported results, and periodic spot-checks. Springs is the transcendental-free path that
makes the GPU internally deterministic. (Bistability origin: most likely a GPU execution artifact selecting a state
the CPU won't spontaneously enter; a genuine chaotic attractor is not *fully* excluded — the CPU-seed-from-GPU-
microstate test was infrastructure-bailed — but the practical verdict is runner-independent: run the deterministic
transcendental-free path.) Consequence worth remembering: prior GPU A/Bs whose arms differed in kernel structure
(much of the `-allnoise`/`-thermcorr` record) may have compared basins, not physics.

## Code state — canonical collapse COMPLETE (Stages 1–3, byte-identical throughout)
- **Rollback tags (all pushed):** `pre-canonical-collapse-2026-07-08` (5b60b0a) · `post-stage1-pre-deletion-2026-07-08`
  (1b87c72) · `post-stage2-2026-07-08` (a10a871).
- **Removed** (preserved in git): rate machinery, noise-correction family, failed integrators
  (`-xbimplicit`/`-xbdash`/`-xbsat`), superseded kinetics (`-atprecharge` etc.), `-freshread`, motor recasts
  (`-hfswing`/`-rollsign`/`-mhatset`), failed motor geometries.
- **Kept:** `-segimplicit` (ring) · `-legacymotor` + `BoA-v1ref` (regression references, v1 bit-parity is no longer
  a validation gate) · `-forcecapdetach` (renamed from `-faithfulrelease`; threshold `-detachcap`, default 12 pN;
  opt-in, not in canon) · opt-outs `-legacycycle`/`-explicitxb`/`-nosprings`/`-allowbindany` · `-tauavg` +
  `ATP_RELEASE` (feed kept phase-2 paths) · all diagnostics, each MARKED `[NON-CANONICAL DIAGNOSTIC]` where it
  diverges (all 8 own-scene diagnostics deliberately probe non-canonical scenes — none silently pass as canonical).
- **`coltol`/`density`:** swept experimental parameters — loud placeholder warning, no canonical/meaningful default.

## Deferred future work (each its own task)
- **The avgBound engagement deficit** — the live scientific open item (kinetics / capture geometry).
- A **longer, more-seeded canonical gliding validation** number vs the band.
- Phase-2 two-point canonical motor (`-canonical`/`-config1`/`-perphead`, opt-in).
- `-forcecapdetach` **promotion** decision (a 12 pN force-cap detachment in canon re-baselines avgBound ~7.6→6.5).
- Springs **fine-dt / physical-stiffness recalibration** (only if running below refDt, or giving the stiffnesses
  persistence-length / bending-modulus meaning).
- Optional cosmetic sweep of the remaining documented-orphaned methods.

## Flagship (unchanged)
Whole-cell contractile ring formation via protein nodes, faithful to fission-yeast SCPR. Gliding was the validation
vehicle; it now sits on solid canonical footing, and the integrator canon (`-xbimplicit2` + `-segimplicit`) was
chosen to scale to the intense-tug-of-war/dense regime the ring lives in.

_Housekeeping (2026-07-08): the dt-convergence → canonical-collapse arc (96 entries) was archived to
`JOURNAL_ARCHIVE.md` (commit `30d101e`), and the base-dir experiment drivers were reorganized in the following
reorg commit — retained investigation drivers → `scripts/archive/`, retired dead-end drivers → `removeMe/`; LIVE
subsystem/benchmark drivers stay at the repo root. See those dirs' READMEs._

## 2026-06-24 — CROSSOVER DIAGNOSIS: the high-scale v2-GPU/v1-GPU crossover is an ARTIFACT of v1-GPU under-binding (verdict (a), ~100%), MEASUREMENT-ONLY
Re-analyzed the 4-way grid + re-measured v2 per-graph timing (uncommitted `-pergraph` instrument) + READ v1's GPU binding path (BoA-v1ref, read-only; no edits). **Cheap cut:** per-doubling step-time ratios v2-GPU 1.85/1.98/2.05 (≈ ideal 2.0 = honest ∝1/N) vs v1-GPU **1.25/1.34/1.52 (impossible for a full-work path ⇒ dropped work)**. **Thrust 1 — lead C confirmed:** v1-GPU binds 53/41/27/**19%** of v1-CPU @ 1/2/4/8× (near-FROZEN absolute bound 245→573 vs v1-CPU 459→3067); v2 control has NO divergence (v2-GPU/v2-CPU 118→162%, both track scene). **Work-normalized (bound-motors processed/wall-s = steps/s×bound): v2-GPU 4.7–6.1× AHEAD at EVERY scale — the crossover VANISHES.** Raw crossover ~4×; **work-normalized crossover: NONE in [1×,8×]**. **WHY v1-GPU under-binds:** `MyoMotor.bindTimer` is `static` (ONE global, `:73`), reset to 0 by any release (`MyoFilLink:315`), refractory gate `bindTimer<myoRebindTime(=1e-5=dt)` (`MyoMotor:455`) enforced SERIALLY on the host during the GPU bind-unpack (`GPUMotorBinding:~1840`) — the device `bindKernel` is purely geometric/first-hit (`:643-760`); rising releases/step gate out a growing fraction of candidates ⇒ widening deficit. = the documented BoA `bindTimer` static-global race (RESIDUAL_DOSSIER Part 2), a BoA concern NOT a v2 issue. **Thrust 2 — v2 per-graph scaling (re-measured, reproduces doc steps/s):** TOTAL **p=0.98 (HONESTLY LINEAR)**; dominant `fdFil` (62%@8×) p=0.98 dead-linear; only minor super-linear leans `fdXForm` (xlink formation broad-phase, p=1.11) + `fdBind` (motor reachable broad-phase, last-doubling 2.63×) — the real v2 high-density targets but NOT the crossover. **Verdict: (a) artifact, ~100%; faint (b) named but non-causal.** Report: `CROSSOVER_DIAGNOSIS_FINDINGS.md`. Instrument uncommitted (production byte-unaffected when `-pergraph` absent); BoA-v1ref/v1scratch byte-clean.

## 2026-06-24 — STANDARD 1× BENCHMARK: four-way (v1/v2 × CPU/GPU) sweep 1×/2×/4×/8×, MEASUREMENT-ONLY
**Parity gate PASSED** after 2 scene-param standardizations (NOT model edits): v2 myosin reach `REACH 0.025→0.006 µm` (v1 `Env.myoColTol`, was 4.2× over-reach ⇒ bound 1971 vs v1 ~550) + v2 crosslink on-rate `XLINK_ON_RATE 10→40` (v1 pf_1x, ⇒ pForm 0.00995→**0.0392 == v1**). All other ~30 params verified 1:1 (dt 1e-5, box ±3.5355, 64 mono/seg → 0.1755 µm segLen, crosslink reach 0.0108 µm ALREADY matched, aeta 0.1, 24 myo/node, deterministic bind, catch-slip kOff=100, 12 pN cap, treadmill OFF). Added `-reach`/`-xlonrate` CLI flags + flipped the two defaults. Post-fix **v2-CPU bound count tracks v1-CPU within ~10% at all scales** (506/915/1567/2757 vs 459/894/1611/3067) — work-matched. v1 measured via `BOA_STEP_PROFILE=1 BOA_PROFILE_WARMUP=50` (warmup-excluded ms/step); v2 harness excludes warmup natively. **Steady-state steps/s 1×/2×/4×/8×:** v1-CPU 30.4/18.7/10.9/5.86 · v1-GPU 21.4/17.1/12.8/8.4 · v2-CPU 15.3/7.6/3.8/1.8 · v2-GPU **49.5/26.7/13.5/6.6**. **Crossovers:** v1 GPU>CPU at 2–4× · v2-GPU always > v2-CPU (≥3.2×) · cross-engine v2-GPU vs v1-GPU cross at ~4×. **3 named leads (flagged, NOT chased):** (A) v2-CPU single-thread runner 2.0→3.3× slower than v1's 16-thread pool, gap WIDENS with scale; (B) v2-GPU's lead over v1-GPU erodes 2.31×→0.79× across scale; (C) v1's OWN CPU≢GPU binding diverges+widens (v1-GPU binds 53%→19% of v1-CPU @ 1×→8×) — v1-internal confound that flatters v1-GPU at scale. VRAM: v2-GPU 508 MiB(1×)/1420(8×) vs v1-GPU flat ~1.6–1.8 GB (v2 far leaner). All 16 cells MEASURED (none extrapolated); all stable/finite/conserving. Report: `STANDARD_BENCHMARK_4WAY_FINDINGS.md`. Scaled v1 PFs in `/tmp/v1_fdt_diag/pf_{2,4,8}x*`.

## 2026-06-24 — V2OneX GPU chained-split DONE (device-resident, all gates green): v2-GPU 50 steps/s
Branch `v2onex-gpu-split`, **Part 2 committed.** Wired `runGpu` to a device-resident 5-graph chained split (`buildPlanSplit`/`stepSplit` + `blkBind`/`blkStruct`/`blkFil`/`blkInteg`/`blkXForm` + `buildSplitScheduler` + `hostNodeCSR`/`hostSegCSR`), a faithful PORT of FullSystemDemo's split adapted to V2OneX's clean subset (ONE grid-bound node-shell motor population, crosslinkers ON, NO turnover/nucleation/free-minifilament). **Lowered on PTX the FIRST attempt** — no Graph-resize, no CUDA 701, no executeAlloc NPE (the `V2ONEX_GPU_FINDINGS.md` partition + GridScheduler re-keying were correct as written; the only iteration was adding the CPU≡GPU `-cmp`/`-brownoff` validation harness). Partition: G0 fdBind (publish+grid+reach+bind+cycle) · G1 fdStruct (zero/brown + joints/dimer/tether/node-gather/bond) · G2 fdFil (chain + seg-gather + xlink force/2-pass, the xlink link-state UPLOADER) · G3 fdInteg (confine/integrate/derive) · G4 fdXForm (device filID + crosslinker FORMATION, **cadence-gated SINK** t%100==0). **Gates (aorus RTX 5070):** (1) lowers clean; (2) device-resident — per-step host xfer = `mot.boundSeg` ≈38 KB (CSR-host) + render pulls at report cadence, NO full-state copy (`-devicecsr` also resident, 46.3 steps/s, CSR bit-identical); (3) **CPU≡GPU** via `-cmp -brownoff` — bound-set Δ ≤ 5/9600, coord Δ a BOUNDED chaotic plateau (1.2e-2→8.7e-2 µm over 200 steps, slow Lyapunov, no NaN/divergence — the accepted many-body op-ordering decorrelation); Brownian-ON bound-count trajectories match ±5/2141 (0.2%) over 1500 steps; (4) work parity — bound heads ±3–5 every checkpoint (CPU 2141 = GPU 2141 @ 1500), links same small-N regime; (5) **v2-GPU = 50.0 steps/s** (warm-excluded) = **3.6× v2-CPU 13.7, 2.3× v1-GPU 22** (four-way: v1-CPU 29 / v1-GPU 22 / v2-CPU 13.7 / v2-GPU 50.0); (6) disclosure honored (runGpu device-resident, no silent fallback). **No per-execute creep** (no fdNuc carrier; fdXForm a throttled SINK; steps/s flat 50.2→50.0 over 1500→2000). New `-cmp`/`-brownoff`/`-devicecsr` flags; FullSystemDemo + all validated paths untouched; no shared-kernel/physics edit. Report: `V2ONEX_GPU_FINDINGS.md` (gate table filled).

Last updated: 2026-06-24

## 2026-06-24 — V2OneX: IC parity fix DONE; GPU chained-split PLANNED (paused before behavioral commit)
Branch `v2onex-gpu-split`. **Part 1 (committed):** v2 IC now places filaments by v1's `makeRandomFilament` (two random box points → in-plane axis) — z-poke 1580→0/10000, box geometry already matched (v1 `rdmPtInside`=±boxXDim/2). Re-baseline v2-CPU 1× = **13.7 steps/s** (v1-CPU 29). **Part 2 (PAUSED, no behavioral commit):** the device-resident `runGpu` port is fully SPECIFIED (`V2ONEX_GPU_FINDINGS.md`) — 5 chained graphs fdBind·fdStruct·fdFil·fdInteg + gated fdXForm SINK (V2OneX = clean subset of FullSystemDemo's split, minus turnover/nucleation/minifilament; node-shell binding == the mot2 GRID path). Held back from a blind one-shot commit because the ≈80-buffer per-graph residency bookkeeping + GridScheduler keying + CPU≡GPU bit-validation need GPU-in-the-loop iteration (the template's own executeAlloc-NPE/CUDA-701 lessons), and the bail rule forbids committing unvalidated behavioral code. `runGpu` left unchanged (still discloses the blocker — gate-6 compliant, not silent). Next GPU-attached session: §'fast path'.

Last updated: 2026-06-24

## 2026-06-24 — NEW "1x" CONTRACTILITY BENCHMARK STANDARD (declared by jba) + v1 CPU/GPU baseline
**THE 1x SCENE (find it here):** a shallow-slab contractility test — **box 7.071×7.071×0.5 µm = 25 µm³**;
**400 protein nodes**, each carrying **24 singlet myosins** (`numNodeMyos:24`, `numNodeMyoDimers:0`) = **9600 myosins**;
**1000 filaments × 10 segments** (`minFilLength:1.72`/`maxFilLength:1.82`) ≈ **10000 segments** (balanced so #segs ≈ #myo
≈ 10k); **crosslinking ON** (`xLinkOnRate:40`, `xLinkConc:1.0`); **aeta=0.1**; **treadmilling/biochem OFF**
(`noMonomersSimd:true` — static IC filaments, NO formin nucleation); random placement (`rdmPtInside`). v1 PF:
`/tmp/v1_fdt_diag/pf_1x` (scratch build `/tmp/v1scratch` = BoA-v1ref + a ThreeJSWriter crosslink-emit addition;
BoA-v1ref byte-clean). **v1 baseline (10000 steps): CPU 29 steps/s (349.7 s, 2.25 GB); GPU 22 steps/s (457.0 s incl.
~40-60 s JIT warmup, 4.24 GB); GPU/CPU=0.77×.** **Crossover finding:** the v1 GPU device path is kernel-launch-bound at
this scale — scaling 250→1000 filaments barely moved GPU (29→22 steps/s, work nearly free) but cratered CPU
(180→29), so GPU/CPU climbed 0.16×→0.77×; "1x" sits AT the CPU/GPU crossover (GPU overtakes only at larger scale —
v1max 16× was GPU 386 vs CPU 52, ~7×). GPU runs fine with `noMonomersSimd:true` for this singlet-myosin/no-minifil
config (no `Graph resize`). CPU 516 vs GPU 324 crosslinks = expected float32/RNG-ordering divergence (aggregate, not
bit-identical). **v2 (SoftBox) 1x harness BUILT — `softbox.V2OneXHarness` + `run_1x.sh`** (new files only, no shared
edits; pure composition of validated subsystems): ONE shared `FilamentStore` of 1000 static IC chain filaments (10
seg, random pose, biochemically inert — no growth/depoly/aging/sever/nucleation) that BOTH the 400×24 node singlet
myosins bind (grid binding + CrossBridge + nucleotide cycle/stroke + node gather) AND crosslinkers link; containment;
aeta=0.1 (Constants default). Scene built EXACT: 400 nodes / 10000 segs / 9600 myo / 40000 xlink slots, box 25 µm³.
**v2 CPU baseline: 13.9 steps/s** (vs v1 CPU 29 → **v2 ~2× slower** — grid-binding + per-step formation overhead;
profiling follow-up). Stable, no NaN, binding climbs 235→930 heads (contractile). **Parity deviations flagged:** (a)
**filament orientation** — v2 uses uniform-random orientation; v1's `makeRandomFilament` places by two random
in-box endpoints ⇒ in-plane bias (≤~17° tilt in the 0.5 µm slab), so v2 has 1580/10000 segs poking past ±z (bounded)
where v1 fits the slab — fix for EXACT parity = match v1's endpoint placement; (b) segLen 0.1755 vs nominal 0.176
(integer-monomer, 0.3%); (c) crosslinks slow to form from random placement (0 @200 steps vs v1's 516 @10k — compare
at 10k); (d) **GPU path = TODO** (the FullSystemDemo `Graph resize` single-TaskGraph blocker; CPU is the v1-comparable
baseline). `run_1x.sh -cpu -steps N` (`-gpu` falls back to CPU w/ notice).

## 2026-06-24 — DILUTE single-free-body FDT diagnostic EXECUTED: v1 free bodies move at CORRECT FDT (gate PASSES)
Ran the recommended clean diagnostic on byte-clean `BoA-v1ref` (CPU, external `/tmp` PF — no repo edit): **1 free
filament (single 0.194 µm rod) + 1 free node** (`numNodeMyos=0`, bare sphere, **known D=5e-15** control) in a 3 µm
empty box at **aeta=1.0**, **treadmilling OFF** (`noMonomersSimd=1` rigid rods; all poly/depoly/aging/sever/nucleation/
crosslink rates 0), full Brownian. 30k steps, 1204 frames @0.25 ms. **RESULT — bare-amplitude probe (per-frame MSD,
1203 samples): filament 1.007× FDT, node 0.990×; node fit recovers its set D 5.22e-15 vs 5.00e-15 (1.04×) ⇒ validates
pipeline + v1 amplitude.** Filament tracks the node at every lag (long-lag MSD rollover appears in BOTH ⇒ single-traj
statistics, not a filament deficit). Rotational 0.23× = the deliberate `BRotCoeff=0.5` amplitude (by design). **VERDICT:
v1's free bodies move at correct translational FDT ⇒ the dense-scene sub-FDT (prior entry) was network CONFINEMENT,
confirmed by removing it ⇒ NOT a free-body suppression, no fix needed ⇒ go build the matched benchmark scene.** Frames
viewable: `threejs_output_v1fdt_diag` (sim_server). `BoA-v1ref` byte-clean; no code change. Report:
`V1_STRAIGHT_FILAMENT_FINDINGS.md` §D.

## 2026-06-24 — v1 two filament populations + free-body FDT@aeta=1.0 check: CONFOUNDED BY CONFINEMENT (observation-only)
Gate before scene-matching: do v1's genuinely FREE bodies move at correct FDT amplitude (aeta=1.0 fixed yardstick),
or are they suppressed? Measured from existing GPU render frames `/tmp/v1max/threejs_v1_16x_free/` (23 frames,
0.022 s; the named `threejs_output_v1_16x_diag` doesn't exist — this is the matching freemotion render). No new run,
no edits. **Measurement 1 — TWO populations CONFIRMED:** free-IC **6095/6219 (98 %)**, mean 0.191 µm, actively
treadmilling+splitting (segment count grows **1984→6219**); formin-nucleated **124 (2 %)**, short stubs (mean
0.066/median 0.011 µm), count matches `kNodeNuc·400·0.022≈88–124`. Both prior single-population readings were real.
**Measurement 2 — FDT check CONFOUNDED:** per-segment displacement is treadmill/split-dominated (free-IC full set
reads ~8× ABOVE FDT — artifact); the constant-length+isolated (uncrosslinkable, un-tethered) subset reads ~0.17×
FDT but is **survivorship-biased toward stuck filaments**. **Decisive control = the NODE** (`nodeTransDiff=5e-15`
set directly ⇒ amplitude correct *by construction*): it STILL reads **0.06× that D** with a **plateauing MSD**
(1.9→5.5 nm² over 1–8 ms vs free 30→240) ⇒ confined to a ~2 nm cage by its own network — so **"below FDT" is NOT
diagnostic of an amplitude bug here; sub-FDT motion is network CONFINEMENT**, plus aeta=1.0 making true FDT small
(~7 nm/1 ms). Also: **no free myosin population exists** — all 7200 myosins are node-anchored (`minifilaments:0`;
`onFil=0` = unbound-from-filament, still node-tethered). **VERDICT: NOT a demonstrable free-body suppression; gate
INCONCLUSIVE from these frames** (1 ms/22 ms resolution + dense network can't isolate the bare amplitude). Do NOT
declare/fix a bug. **Recommend (flagged, not run): a dilute single-free-body diagnostic** (1 filament + 1 node in an
empty box, aeta=1.0, dump EVERY step, MSD vs 6Dt) to read the bare amplitude cleanly. Category stays (c) by design
(short+confined) with the caveat that free-FDT amplitude is **unverified** at this resolution. No code change.
Report: `V1_STRAIGHT_FILAMENT_FINDINGS.md` (Addendum A–C).

## 2026-06-24 — Why are v1's "free" filaments straight while treadmilling? CODE READ (observation-only)
Question gated by two prior wrong inferences ⇒ code read, not a mechanism guess. Scene = `/tmp/v1max`
`v1max_16x_freemotion` GPU render (`BoxOfActin -r -gpu`). **Leading hypothesis ("GPU Brownian gate zeroes their
thermal scale") FALSIFIED.** `Env.brownianFilMotionOff` is **never set** (no PF key, no code assignment — `bFilOff`
always false); per-segment `f.brownianOff` is **benchmark-only** (`makeStraightChain` `:4002` + `-deflect` `:2917`,
re-derived complete). The GPU gate (`GPUMoveThing.java:6399-6433/6511-6525`) applies **full translational Brownian**
to every node-scene filament. **Scene-ground-truth correction (from PF + frame):** this is **NOT a free-filament
assay** — it's a 400-node formin (`forminsPerNode:6`, `kNodeNuc:10`, release 1/s) + crosslinker (`xLinkOnRate:40`,
`xLinkTransAttn:1.0`, `maxLinksOnSeg:10`) network; the 7200 myosins = 400 nodes × 18 motors (jba's hub observation
✓); 0 minifil; 6219 short segments (mean **0.188 µm** ≪ Lp~10 µm). **"Barely moving" = two BY-DESIGN constraints,
both faithful CPU+GPU:** (M1, dominant) formin/node attachment slaves the filament to a near-stationary node
(`nodeTransDiff:5e-15` ⇒ node RMS/frame `sqrt(2·5e-15·1e-3)≈3.2 nm`, matching the recon's 3–5 nm); (M2) crosslink
Brownian attenuation `1/(1+xLinkTransAttn·linkedToCt)` (`linkedToCt`=crosslinker degree, `FilSegment.java:626,635`
CPU / `:6519-6522` GPU). **84/16 split** = constrained (attached/crosslinked, barely move) vs uncrosslinked-free
(full FDT ~80 nm) — a boolean, not a uniform gate; and 80 nm is invisible at a 16 µm/0.022 s field. **"STRAIGHT"** =
short+stiff + **end-segments-only rotational Brownian** (`rScale=0` when `(filAtEnd1&&filAtEnd2)`=interior;
`filAtEnd*`="has a linked neighbour at that end", `:2818-2832`) — **this convention AGREES with v2**
(`DiffusionHarness.java:543-544`), NOT a divergence. **The ONE real v1↔v2 divergence: v2 OMITS the crosslink
Brownian attenuation** (v2's `filLinkCt` feeds only the force-law `fracMove`, never `brownTransScale/brownRotScale`)
⇒ v2's crosslinked filaments are thermally louder by design. **Category (c) BY DESIGN** (no flag tripped, no bug;
short + genuinely constrained). No code change. Report: `V1_STRAIGHT_FILAMENT_FINDINGS.md`.

## 2026-06-24 — CSR-host promoted to the PRODUCTION DEFAULT (re-validate + re-baseline)
Branch `cadence-gate-fdturn` (the probe work FF-merged onto it). jba signed off on making CSR-host the default; per
CLAUDE.md a default flip re-baselines prior validation numbers, so this is the full job (not a flag flip). **Default
now = full CSR-host:** (1) the STATIC node-attach CSR-inverse (`attachNode` fixed) is host-precomputed once,
UNCONDITIONAL (`hostNodeCSR`; the 3 device scans never built) — pure win ~+2–3 % all scales; (2) the DYNAMIC
node-shell seg-gather CSR (`boundSeg`-keyed) is host-built each step (`hostSegCSR`, from `boundSeg` pulled after
`fdBind`) + re-uploaded `EVERY_EXECUTION` into `fdFil`. **`-devicecsr`** reverts (2) to the device path (static (1)
stays — bit-identical to device, so `-devicecsr` reproduces the old default's RESULTS exactly); **`-megakernel`
stays OPT-IN.** **Crossover investigation (the load-bearing decision):** an isolated warm-session draw read the
dynamic part −4.7 % at 1× (the bail trigger), but a **controlled 3-config back-to-back** (old-device(97) / static-
only(94) / full(91), same thermal state/scale) showed the dynamic part **net-positive at EVERY tested scale**
(+3.5/+3.5/+8.6/+8.3/+5.9 % at 1/2/4/8/16×) — the −4.7 % was a thermal outlier, so the bail toward static-only was
NOT taken; full CSR-host ships as default. **Re-baseline (controlled, vs old full-device): +6.8/+7.2/+7.0/+10.5/+7.1 %
at 1/2/4/8/16×** ⇒ new-default v2 steps/s **67.7/47.9/30.4/16.9/9.0** (v2/v1 ≈ 0.86/0.69/0.54/0.45/0.45 — narrows but
doesn't reverse v1's lead; the §4(b) work asymmetry still dominates, confirmed by the megakernel probe). **Re-validated
on the new default AND `-devicecsr`:** CPU≡GPU AGREE (identical aggregate — CSR is pure-integer ⇒ host==device bit-for-
bit), conservation EXACT, 0 phantoms, no NaN; `-cpu` arithmetic unchanged (cpuStep always computed CSR host-side);
constituent spot-check (node harness) green; `BoA-v1ref` byte-clean. **Creep guard:** the `EVERY_EXECUTION` re-upload
is WITHIN the existing `fdFil` execute() (not a new execute) ⇒ no new per-execute creep carrier; 4000-step window
showed no anomalous decay (the §8 creep is ~0.005 % at that horizon, sub-noise). **Scale caveat (flagged):** the
dynamic round-trip's copy traffic grows ∝ scale (≈350 KB/step at 16×) — re-verify net-positive at ring-scale before a
very large run; `-devicecsr` is the escape hatch. `SCALE_SWEEP_FINDINGS`/`V1_MAXIMAL_BENCHMARK §3` carry re-baseline
banners. Report: `MEGAKERNEL_PROBE_FINDINGS.md` (UPDATE banner); log `RUN_LOGS/2026-06-24_csrhost_default_rebaseline.txt`.

---
Older increment history (through 2026-06-23) and the archived dt-convergence / canonical-collapse arc
(2026-06-24 dt-convergence study → 2026-07-08 canonical collapse; superseded by the capstone above)
live in JOURNAL_ARCHIVE.md.

### 2026-07-26 — STUDY B (D4 vs D5) — a heterogeneous S2 lawn behaves like its MEAN: Delta_mean(v) = +0.005 +/- 0.152 µm/s (0.03 sigma) => B1; short class under-recruited but carries 38 % MORE torque

First heterogeneous-lawn test. D4 (25 %@30 + 75 %@40, realised exactly 300/900, mean exactly 37.5000 nm) vs D5
(homogeneous 37.5). Canonical gliding scene, 24 matched seeds, both eps signs, 96/96 records, 0 invalid/solver,
no crash. Report §§9-19.
- **CORE: heterogeneity does NOT matter beyond the mean.** D4 v_even **-2.766 +/- 0.133**, D5 **-2.771 +/- 0.148**,
  **Delta_mean = +0.005 +/- 0.152 (0.03 sigma)**, 50 % seed sign, CI [-0.291,+0.293] — excludes anything beyond
  ~10 % of v. Variability/flux unchanged (CV 0.236 vs 0.262; avgB 2.85 vs 2.97; strokes/s 3642 vs 3725).
- **Delta_mix = -0.152 +/- 0.140 (1.08 sigma, n=8), Delta_curve = -0.117 +/- 0.177 (0.66 sigma, n=8).** The
  post-hoc null needs seed-matched homogeneous 30/40 records and the Study-A map has only 8 seeds vs this
  campaign's 24, so **Delta_mix is unresolved because UNDERPOWERED, not because interaction is excluded.
  B3 is UNTESTED, not refuted.** Pairing is never manufactured (sbPosthoc returns NaN beyond seed 8).
- **CLASS ENRICHMENT (the new stratified telemetry):** short 30 nm class **under-recruited 13-15 %**
  (E_bind 0.853, E_bound 0.866, E_stroke 0.865) and **under-propulsive 19 %** (E_prop 0.814) — but carries
  **38 % MORE axial torque than its deposited share (E_torque = 1.383 vs 0.872)**. Consistent selection
  signature that does NOT reach the population endpoints. J_total enrichment row OMITTED as uninterpretable
  (class sums have opposite signs => shares leave [0,1]).
- **TWIRL:** D4 Omega_odd -9.786 +/- 3.478 (2.81 sigma), D5 -8.358 +/- 3.120 (2.68 sigma),
  **Delta_mean 0.30 sigma**, Delta_mean(tauOdd) 0.29 sigma. Both twirl negative, consistent with the converter
  mechanism. No resolved change, no broadening => **no mirror control warranted.**
- **Validation 12/12** incl. exact 300/900 counts, mean exactly 37.5000, and **broad mixed-lawn full-graph
  CPU/GPU equivalence** (bindMism=0, convFlagMism=0, dSegTorque 2.18e-24, bound CPU=GPU=12, no fallback).
- **DEFECT FOUND AND CORRECTED:** the first Study-B pass shipped a **silently-failed source edit** (indentation
  mismatch) so the per-step class accumulators were computed but never copied onto the result — every per-step
  class field persisted as 0. Caught because the enrichment table printed NaN rather than a plausible number.
  D4 re-run with the fix; 48 records verified **BIT-IDENTICAL across all 10 physics fields**, confirming the fix
  was inert and §11's gliding result was never affected.
- **B1 primary + partial B4** (selection signature, not selection-dominated). Density follow-up **NOT gated**.
  Distributed S2 length currently rates as an **optional assay uncertainty model**, not a mechanically
  consequential fixture feature.
- **NEXT: extend the homogeneous 30/40 nm arms from 8 to 24 seeds (~15 min, 32 records)** to power Delta_mix —
  the cheapest way to turn the one blind comparison into a real test of mixed-population interaction. Do NOT
  widen the distribution or run the density panel first.

### 2026-07-26 — STUDY A COMPLETE — H3 CONFIRMED under dt refinement (pooled dv/dL = -0.0179 +/- 0.0055, 3.28 sigma); H6 excluded, H5 refuted; **Study B now AUTHORISED**

Ran the dt/2 map at the FULL six lengths (96/96 records; the 30/40/50 subset was reused, only 25/35/45 newly
run). Report §7.1.
- **THE GATE IS MET. H3 CONFIRMED.** production dt **-0.02171 +/- 0.00754 (2.88 sigma)**; dt/2
  **-0.01406 +/- 0.00815 (1.73 sigma)**; **paired change under refinement +0.00764 +/- 0.01412 = 0.54 sigma**
  (i.e. the 65 % magnitude ratio is NOT a resolved reduction); **pooled over both timesteps
  -0.01788 +/- 0.00545 = 3.28 sigma**. Sign preserved at both timesteps. **H6 EXCLUDED.**
- **Stated honestly:** the dt/2 arm ALONE is 1.73 sigma and does not independently establish the effect. The
  confirmation rests on the conjunction of (a) sign preservation, (b) no resolved slope change, (c) pooled
  3.28 sigma — not on the dt/2 arm standing alone.
- **Why the earlier 3-point gate failed:** {30,40,50} sits on the flattest part of the response and reproduces
  -0.00815 even at PRODUCTION dt, so it could not adjudicate anything. The full lever arm was required.
- **TWIRL — a further nail in H5.** Omega_odd at 35 nm **FLIPS SIGN** under refinement (-17.12 -> +4.22) while
  the other five lengths keep sign. A per-length twirl that is not even SIGN-STABLE under dt at n=8 confirms
  §6.3 (chi2/dof 1.63 about a common value): the twirl is noise, not a length-structured response.
- **STUDY A COMPLETE; STUDY B NOW AUTHORISED.** Numerical review passed: smooth response, 0 invalid / 0 solver
  across 192 records, effect survives dt refinement.
- **NEXT (Study B):** the D0-D5 quenched lawns — mechanism + 10 validation gates already built (§5.1). Sharpest
  first comparison is **D4 (25 %@30 + 75 %@40, mean 37.5) vs D5 (homogeneous 37.5)**: a resolved difference is
  direct evidence of mixed-population mechanical interaction, since Study A establishes that the MEAN matters.
  The post-hoc mixture null `X_posthoc = sum p_k X_homog(L_k)` builds directly from the homogeneous map in hand.
  Still unrun: density subset (saturation shift), mixed-lawn CPU/GPU equivalence.

### 2026-07-26 — STUDY A §7 — the prescribed dt/2 subset (30/40/50 nm) is INCONCLUSIVE BY CONSTRUCTION; H3 stays provisional, Study B stays gated

Ran the dt/2 refinement subset (1.25e-6 s, 16000 steps, matched 20 ms, 8 seeds, both eps signs, dt-tagged
records `s2maph_*`; 48/48 complete, 0 invalid/solver, no crash). Report §7.
- **The gate returned NO VERDICT, and the reason is the SUBSET, not the physics.** Trend on {30,40,50}:
  production dt **-0.00816 +/- 0.01035 (0.79 sigma)**; dt/2 **+0.00329 +/- 0.01703 (0.19 sigma)**. Re-fitting the
  PRODUCTION-dt 6-point map restricted to those same three lengths reproduces **-0.00815** — i.e. the prescribed
  subset **sits on the flattest part of the response** and fails to resolve the trend even at the reference
  timestep, where the full 25-50 nm map resolves it at 2.88 sigma. A test that cannot see the effect at
  production dt cannot say whether refinement destroys it. **Reporting "the sign flipped at dt/2" as a
  refutation would be WRONG** — both numbers are consistent with zero and with each other.
- **What it DOES establish: a per-length dt systematic of 0.08-0.16 µm/s (3-6 % of v)** (30 nm -0.149,
  40 nm +0.162, 50 nm +0.080). The whole length effect across 30->50 nm is only ~0.26 µm/s, so over that window
  the dt systematic is COMPARABLE TO THE SIGNAL. Propagated onto the 6-point slope it contributes
  ~0.008 (µm/s)/nm — the same order as the 0.0075 statistical SEM, so **dt uncertainty roughly doubles the error
  budget on dv/dL and cannot be neglected.**
- **Omega_odd** shifts with dt at every length (-17.2->-19.9, -4.0->-9.3, -2.9->-3.1) but keeps its NEGATIVE
  sign — consistent with §6.3's finding that the twirl is noise-dominated, not length-structured.
- **Model caveat added:** v_even rises in magnitude to 45 nm then falls at 50 (drop within SEM), so the linear
  slope is a SUMMARY of a possibly non-monotone response, not a validated functional form.
- **Classification unchanged: H3 (mean-sensitive), PROVISIONAL. H6 still not excluded. Study B still NOT
  authorised** — the brief gates it on Study A passing numerical review, and §7 did not pass; it returned no
  verdict.
- **NEXT: the dt/2 map at the FULL SIX lengths (25-50 nm), not a 3-point subset** — only a matched lever arm can
  adjudicate H3 vs H6 (96 records at 16000 steps, ~80 min). Also unrun: density subset, D0-D5 lawns, stratified
  enrichment, mixed-vs-post-hoc null, mixed-lawn CPU/GPU equivalence.

### 2026-07-26 — STUDY A (S2 fixture) — per-motor free S2 length implemented DATA-ONLY (10/10 gates); homogeneous map: mean gliding IS length-sensitive, dv/dL = -0.032 (µm/s)/nm at 3.69 sigma (H3, PROVISIONAL pending dt/2)

Implemented Study A and ran the homogeneous response map. Report:
`docs/gliding/S2_FIXTURE_HETEROGENEITY_FINDINGS.md` §§5-8.
- **The audit verdict held: DATA-ONLY.** The entire mechanical change is three lines in `packExMat` writing
  `params[11..13]` per motor. No kernel edit, no buffer-size change, no TaskGraph change. `applyS2Lawn` assigns a
  QUENCHED per-motor L_i and rebuilds l0_i/ks_i/kb_i/g4E[m]/g4Node[m] TOGETHER, with **M held global** and EA/EI
  fixed (one continuum material, different unsupported spans). Exact counts + deterministic shuffle on a PRIVATE
  counter-based fixture stream; `queryR` uses max L_i; `g4floorZ` stays global.
- **Validation 10/10 PASS**, incl. the two hazards the audit named: degenerate 100%@40 is **byte-identical** to
  OFF; per-motor homogeneous @30 nm is **byte-identical** to the global length sweep @30 nm; the legacy scalar
  path (`s2NodeForcesM`) now **THROWS** on a per-motor lawn instead of silently ignoring it; lawn is QUENCHED
  (drift 0.00e+00 over 200 stepped steps); uncorrelated with anchor x/y and motor id (r <= 0.011).
- **CORE GLIDING RESULT — mean speed IS sensitive to free S2 length.** Canonical scene (12-segment filament,
  filament Brownian ON, 400 heads/um^2, 8 matched seeds, GPU, 48/48 records, 0 invalid/solver, no crash).
  **Pairwise vs 40 nm resolves NOTHING** (all <= 1.82 sigma) — reporting only those would have concluded "no
  effect". The matched-seed **TREND test resolves it: dv/dL = -0.03194 +/- 0.00866 (µm/s)/nm, 3.69 sigma, 88 %
  of seeds**; |v| rises -2.248 (25 nm) -> -3.091 (50 nm), **~37 % across the range**. Widest paired contrast
  50-25 nm = -0.844 +/- 0.333 (2.54 sigma, 6/8).
- **Variability is NOT length-dependent** (CV 0.19-0.39, non-monotone) => not H2. Engagement/stroke flux trend
  the same way (88 % seed agreement) but only ~1.4 sigma => H4 unresolved.
- **Classification H3 (mean-sensitive), PROVISIONAL.** Not H1/H2/H7. **H6 NOT excluded** — the dt/2 subset is
  outstanding, and the trend's likely carrier (postLife, +0.67 steps/nm) is exactly the dt-sensitive channel of
  §23.13a. **Study B is NOT authorised** until that resolves.
- **+/-eps ARM ADDED (96/96 records) => the twirl map is now eps-ODD.** Code byte-identical to the +eps run
  (`git diff` over softbox/ empty), so the signs pair legitimately; the 48 +eps records were reused.
  **SECONDARY TWIRLING RESULT: NO resolved length dependence.** Omega_odd = -12.0/-17.2/-17.1/-4.0/-12.7/-2.9
  rad/s looks jagged but **chi2 = 8.14 on 5 dof (chi2/dof = 1.63) => consistent with PURE SEED NOISE** about
  -11.34 rad/s; trend dOmega_odd/dL = +0.410 +/- 0.210 (1.95 sigma), unresolved (tauOdd 1.09, J_stroke 1.33,
  J_total 1.19 sigma with 38 % seed agreement = random). **Sign NEGATIVE at all six lengths (preserved).**
  **H5 REFUTED.** Because no S2-dependent twirl peak survives, the mandated mirror control was DELIBERATELY NOT
  SPENT — there is no peak to credit. vOdd small/sign-inconsistent vs vEven => propulsion stays eps-even (§21.4).
  `Q_omega` 0.08-0.17 is EXPECTED (12-segment filament vs the one-segment rigid scene the identity was built on),
  so these Omega_odd values are NOT comparable to §25.7.
- **CORE GLIDING RESTATED with the proper eps-EVEN estimator: dv_even/dL = -0.02171 +/- 0.00754 (µm/s)/nm,
  2.88 sigma, 88 % seeds, ~20 % over 25-50 nm** (-2.341 -> -2.819). The single-sign +eps arm had read
  3.69 sigma / 37 %; the eps-even value is smaller, correct, and SUPERSEDES it.
- New: `-s2-lawn`, `-s2-lawn-weights`, `-s2-lawn-seed`, `-s2-fixtures`, `-s2-map`;
  `ExplicitCompleteMatHarness.{applyS2Lawn, s2LawnString, s2LawnOn, resetS2Lawn}`; `Glide2D.g4{Lnm,l0,ks,kb}Arr`;
  §3.5 guard in `TwoBodyConverterMotor.s2NodeForcesM`. Records `RUN_LOGS/chiral_sites/s25powered/s2map_L*_*.tsv`.
- **NEXT: the dt/2 subset at 30/40/50 nm.** If the ranking survives, H3 confirmed and Study B opens; if not, the
  result becomes H6 (timestep-confounded). Also unrun: density subset (saturation shift), a true +/-eps
  twirl-vs-L map, D0-D5 lawns, stratified enrichment, mixed-vs-post-hoc null, mixed-lawn CPU/GPU equivalence.

### 2026-07-26 — NEW STUDY (S2 fixture heterogeneity) — SOURCE AUDIT ONLY: per-motor free S2 length is a DATA-ONLY change; one legacy scalar path would silently ignore it

Opened a separately bounded study of the assay fixture "mechanically free S2 length" — does replacing the
homogeneous 40 nm lawn with a heterogeneous one change the core GLIDING predictions, their variability or their
density dependence? Twirling is auxiliary and must never select a distribution. Report:
`docs/gliding/S2_FIXTURE_HETEROGENEITY_FINDINGS.md` (new, consolidated — deliberately NOT appended to the
already-huge chiral-sites report). **AUDIT ONLY — no implementation, no campaign, no result; report sections
5-19 are scaffolded and explicitly unrun.**
- **FEASIBILITY: PASSES, data-only.** `params` is ALREADY a per-motor planar buffer (17 comps x N) and BOTH
  runners already read `params.get(11*nM+m)` etc. per motor (`beamRelaxAnalytic:95`, `matBeamGeom:311`,
  `matS2SolveStep:949`). The homogeneity lives in `packExMat`'s fill loop
  (`for c<17: params.set(c*N+m, pr[c])` — the same row copied to every motor), not in the storage.
  => per-motor `ks_i`/`l0_i`/`kb_i` needs **NO kernel edit, NO buffer-size change, NO TaskGraph change**.
  The Study-A stopping rule "cannot be implemented without invasive kernel redesign" is NOT triggered.
- **No CPU/GPU divergence risk on this path:** `stepGlidingCPU` calls `matS2SolveStep`/`matBeamGeom` DIRECTLY —
  the same kernel methods the TaskGraph wires — so both runners consume identical per-motor params.
- **HAZARD FOUND (the "silently assumes identical lengths" question — answer: YES).**
  `TwoBodyConverterMotor.s2NodeForcesM:6771` and `s2SolveM:6785` read the SCALARS `G.g4ks`/`G.g4kb`/`G.g4l0`
  (and `ExplicitBeamAnalytic.beamTangentFree`). They serve the legacy `stepGlideS2` stepper, which the
  ExplicitCompleteMat path never calls (it appears there only in a COMMENT) — but under a heterogeneous lawn
  that path would silently ignore every per-motor assignment. **Must be guarded/asserted before any campaign**
  rather than relying on the call graph staying as it is.
- **M must stay GLOBAL:** `nodeStride = 3(M+1)`, `sysStride = (3M+2)(3M+3)`, `exCounts[2] = M`. Per-motor M
  needs ragged buffers + kernel topology change. So hold **M = 4** and vary `l0_i = L_i/M` (6.25-12.5 nm over
  L in 25-50 nm) at fixed EA/EI — one continuum material, different unsupported spans.
- **Per-motor emergence geometry already exists** (`g4E[m]`, `g4Node[m][j]`, `frame[9..11]`). Consistency
  requirement recorded: varying `L_i` must update `l0_i`, `ks_i`, `kb_i`, `g4E[m]` AND `g4Node[m][*]` together —
  changing L while retaining 40 nm stiffness or emergence geometry is the obvious failure mode.
- **Globals needing explicit handling:** `queryR = G4_QUERYR + L + 0.01` must use **max L_i** or the neighbour
  search is non-conservative for the longest motors; `g4floorZ` is a min over emergence points (one substrate
  plane — stays global, but couples the distribution to every motor's floor term).
- **NEXT:** implement the per-motor assignment (M fixed, §3.5 guard), then the Study-A validation fixtures
  BEFORE any campaign. NOT RUN: homogeneous 25-50 nm map, dt/2 subset, H1-H7 classification, D0-D5 quenched
  lawns, stratified enrichment, mixed-vs-post-hoc null, density dependence, twirling readout, mixed-lawn
  CPU/GPU equivalence.

### 2026-07-26 — §25.7 POWERED CONFIRMATION (24 matched seeds) — the linear ramp TWIRLS and mirror-reverses, but is NOT more productive than always-active; the n=8 J_pre "inversion" does not reproduce (P2 + P3)

24 matched seeds, eps = +/-15 deg, 7 arms x 24 = **168/168 atomic records**, GPU device-resident, resume-safe.
Report: Section 25.7.
- **ACTUAL TWIRLING RESULT.** always-active Omega_odd(slope) **-6.956 +/- 3.170 (2.19 sigma)**; LINEAR
  **-9.729 +/- 2.682 (3.63 sigma)**, CI[-15.07,-4.62]; linear MIRROR **+11.962 +/- 3.050 (3.92 sigma)** =>
  **REVERSED**; eps=0 control +2.824 (0.55 sigma) = achiral. **The filament twirls and the linear ramp twirls
  chirally, in the same direction as always-active.**
- **PRIMARY paired Delta Omega_odd = -2.773 +/- 4.485 rad/s (0.62 sigma), CI[-11.07,+6.23], 63 % of seeds
  negative.** Favourable SIGN retained and 84 % of the n=8 central effect retained, but **does NOT exclude
  zero**. Co-primary **Delta J_total = -1.461e-26 (0.32 sigma)**. **P1 FAILS.**
- **What the ramp demonstrably DOES (paired, per seed):** **Delta J_pre = -7.967e-26 (5.06 sigma)** — the
  opposing preload is ABOLISHED (+7.468e-26 at 7.75 sigma -> -4.983e-27 at 0.45 sigma).
  **Delta J_charge_release = -4.560e-26 (2.85 sigma)** => **RC5 still refuted, now on a proper paired statistic.**
- **What it COSTS:** **Delta J_stroke = +3.407e-26 (8.88 sigma, 100 % of seeds)** — the stroke window drops to
  28 % of always-active; Delta J_productive_early = +5.894e-26 (6.28 sigma). The two nearly cancel in J_total,
  which is exactly why Delta J_total is 0.32 sigma.
- **CORRECTION TO §25.4:** the claimed **J_pre SIGN INVERSION does NOT reproduce**. n=8 read -2.694e-26; n=24
  gives **-4.983e-27 at 0.45 sigma with 46 % seed sign** = indistinguishable from zero. Established is
  ABOLITION, not inversion. The n=8 inversion was a small-sample artifact; §25.4's headline is corrected in place.
- **Mirror: ALL chiral quantities reverse** (J_pre, J_stroke, J_total, tauOdd, Omega_odd) => **P5 excluded**.
- **Waiting state (corrected q@pre sampling):** linear carries **0.0003 deg at attachment, 0.0005 deg at the
  last waiting step**, rising to 1.395 deg at lag 0 and 14.85 deg max; always-active sits at 15.0000 throughout.
- **Health:** vEven -6.5 %, avgBound -4.1 % (both inside the 15 % gates); **0 invalid / 0 solver / no fallback**
  in all 168 records. Pre-run validation at this revision: fixtures 12/12, incompatible-mode rejection throws,
  linear-ramp full-graph CPU<->GPU equivalence PASS (convFlagMism=0, dSegTorque 1.51e-24).
- **Closure investigated, NOT repaired — partial P7.** always 1.008 (good), linear native **0.751 (CAUTION)**,
  linear mirror 0.880 (good). **Censoring is NOT the explanation**: censored fractions 4.6/5.1/4.4 %, episodes
  46.5/45.4/45.6 per seed, postLife 275.8/269.9/274.5 steps — the linear population is not truncated. Unexplained.
- **Adaptive extension rule NOT met** (requires 1.5-3 sigma; got 0.62) => **did not extend to 48 seeds**.
  Conditions 1,2,5,6 met but the rule is conjunctive.
- **Resume-safe driver** (new): atomic temp+rename record per (mechanism, lattice, sign, seed) with COMPLETE
  marker, git rev / boot id / recorder session; restart skips only COMPLETE; pairing returns NaN unless BOTH
  signs exist; statistics recomputed from records via `-conv-powered-report`. Built after the Xid-79 freeze
  destroyed the first Stage-4 attempt. This campaign completed in one attempt.
- **Classification: P2 primary (twirl-capable, not more productive) + P3 secondary + partial P7.**
- **NEXT: do NOT power this further** — the schedules are equally productive. Do the **closure audit**
  (left-censored episodes; torque from bound heads that never stroke; why linear native 0.751 vs mirror 0.880).
  NOT RUN: 5/30 deg scaling, 48 seeds, randomized base, Ractin=0, dt/2, roll coherence, filament Brownian,
  multisegment, new ramp shapes.

### 2026-07-26 — §25 STAGE 4 — the progress ramp INVERTS the pre-stroke preload and §24's charge-release invariance does NOT generalise (RC1 qualified / RC3 / RC5 refuted)

Eight-seed, five-schedule full-cycle budget screen at eps = +/-15 deg (A always-active, B binary gated, C linear,
D smoothstep, E delayed q0=0.25), matched seeds, GPU device-resident. Report: Section 25.4. Log
`h4_ramp_screen_n8_gpu.txt`.
- **Waiting state: the ramp works live.** At ATTACHMENT every ramped arm carries **exactly 0 deg** where
  always-active carries the full 15; by the stroke instant it has risen to only **0.25-1.4 deg** (E/D/C), and by
  lag 7 it is essentially complete (12.3-13.4). Telemetry defect stated: the intended last-waiting-step sample
  lands on lag 0 (ledger runs after matCock), so the dwell is BRACKETED by q@attach and q@lag0; fixed for future
  runs, affects no impulse channel.
- **FINDING 1 — `J_pre` REVERSES SIGN under continuous ramps.** always-active **+6.999e-26** (opposing) ->
  linear **-2.694e-26**, smoothstep **-3.148e-26** (now CONTRIBUTING), delayed -3.381e-27 (~0). The ramps do not
  merely reduce the opposing preload — they invert it.
- **FINDING 2 — §24's charge-release invariance does NOT generalise. RC5 REFUTED for continuous ramps.**
  `J_pre + J_stroke`: A +2.437e-26 -> B +2.918e-26 (invariant under the BINARY switch — the basis of §24's
  "loading and release are inseparable") but C **-3.872e-26**, D **-4.576e-26** — moved decisively and
  sign-changed. §24's entanglement conclusion is specific to a DISCONTINUOUS switch, not a property of the
  mechanism.
- **Endpoints:** `J_total`/A = 1.107 (C linear), 1.055 (E), 0.642 (D), 0.486 (B); Omega_odd/A = **1.259 (C)**,
  0.941 (E), 0.688 (D), 0.589 (B). **C linear improves BOTH endpoints over always-active** while carrying 0 deg
  at attachment. Gliding and engagement healthy everywhere (vEven within 0.3-15 %, avgB within 5 %).
- **NO provisional finalist: pre-registered gate 2 (|J_stroke| >= 50 % of A) FAILS for every schedule**
  (0.26 C / 0.31 D / 0.08 E / 0.004 B). Gates 1,3,4,5,7,8 + numerical health pass everywhere; gate 6 passed
  deterministically in §25.3. **But gate 2's rationale is undermined by Finding 1** — it presumed `J_pre` could
  at best reach zero, so the stroke window was the sole carrier. Recorded as a finding about the GATE, and C is
  NOT declared a finalist.
- **Closure: partial RC7.** A closes at 1.032 (reproducing §23.5) but every non-baseline schedule under-closes
  (B 0.587, C 0.792, D 0.817, E 0.718). Flagged, not explained; censoring is the hypothesis, not the answer.
- **RC3 secondary CONFIRMED:** ordering by onset, |J_stroke|/A = 0.31 -> 0.26 -> 0.08 and |J_prodEarly|/A =
  0.46 -> 0.50 -> 0.29 => early chiral charging DOES matter.
- **Device residency re-verified rather than assumed:** the ramp adds no task/buffer/device work, but the kernel
  body changed, so `-conv-equiv` was re-run with the smoothstep ramp — bindMism=0, convFlagMism=0,
  dSegTorque 1.51e-24, firstDiv=none, PASS, no fallback. 0 invalid / 0 solver in every arm.
- **GPU HARD FREEZE on the first attempt (Xid 79 "GPU has fallen off the bus" + Xid 154 "Node Reboot Required",
  host reboot, exit=134 at step 6660/8000).** Evidence collected per policy BEFORE resuming GPU work; written up
  in `docs/GPU_CRASH_CASE_20260726_XID79.md`. Failure window = INSIDE kernel execution (state=EXECUTING), not
  teardown. Partial log kept as `.CRASHED-xid79.txt` and NOT used — a matched-seed comparison cannot be spliced
  across a reboot; the screen was re-run in full within one boot.
- **NOT RUN (stop rule):** 5/30 deg scaling, 24/48-seed endpoint, mirror campaign, randomized-base, Ractin=0,
  dt/2, multisegment roll coherence.
- **NEXT:** power **C linear** vs always-active at 24 matched seeds + the MIRROR control (no ramped chirality
  control has been run). Its Omega_odd edge rests on n=8 with SEMs +/-3.5-4.8 and is NOT resolved. Do not re-use
  gate 2 as written.

### 2026-07-25 — §25 STAGES 0-3 — corrected progress-ramped converter skew: waiting-state skew 42 % -> 0.08 %, activation force step 22.3 % -> 3.9 % (12/12 deterministic gates; Stage 4 NOT run)

Continuation of the §25 Stage-0 audit. Implements the corrected theta normalization and the three ramp shapes,
and passes the deterministic kinematic + force-continuity gates BEFORE spending GPU time. **Noncanonical,
flag-gated, DEFAULT-OFF (`-converter-skew-progress-ramp off|linear|smoothstep|delayed`); mutually exclusive with
the §24 binary gate, rejected at startup. No geometry/gauge/S2/F8/kinetics/rates/lattice/Brownian/dt/RNG/
canonical default/`CANON_VERSION` touched.** Report: Sections 25.2-25.3.
- **One source of truth:** `ChiralSiteSystem.THETA_PRE = -0.08736` / `THETA_POST = +0.523599` (= ADP_THETAS
  exactly) with provenance in javadoc, pushed to `chiP[21..22]`; ramp shape `chiP[23]`, onset `chiP[24]`. The
  ramp is applied INSIDE the existing `convFrameStep` (eps_eff replaces eps in BOTH the rotation and the
  interface gauge) — no second converter-frame implementation. Host twin `rampF`/`epsEff` for TELEMETRY ONLY,
  gated against the analytic forms by fixture 401.
- **The §25.1 correction works.** Unloaded relaxed prestroke q = 0.00000 / eps_eff = 0.000 deg; poststroke
  q = 1.00000 / eps_eff = 15.000 deg. **LOADED waiting pose: q = 0.01622 => eps_eff = 0.0117 deg = 0.08 % of
  eps_max**, against **42 %** under the rest-constant normalization. **Class RC4 refuted.**
- **Identity:** ramp OFF reproduces always-active BIT-IDENTICALLY; eps_max = 0 BIT-IDENTICAL to canonical for
  every ramp shape.
- **Stage 2 (unloaded path):** all arms reach the SAME endpoint (8.0000 / -7.7274 / -2.0706 / ~0) but the ramped
  arms take a **longer CURVED path** — arc 9.19 (linear) / 9.19 (smoothstep) / 9.39 (delayed) nm vs 8.71 for
  always-active. Visible only because the whole path was measured. **Ascending<->descending converter-basis
  retrace residual = 0.00e+00** for all ramps => pure function of (phi,psi), no hysteresis, no hidden state, no
  lab latch. No ramp less smooth than baseline (2.06003 vs 2.06091 nm max per-step).
- **Stage 3 (loaded force continuity) — the headline.** TWO metrics must not be conflated: max dF/F over the
  whole transition is dominated by the STROKE (always-active, with NO activation event, shows 0.4848 vs binary's
  0.4948). The ACTIVATION-ATTRIBUTABLE step (pose/beam/chemistry frozen, only eps_eff changed; reproduces
  §24.7a's independent 33 % snap) gives **binary 22.3 % -> delayed-ramp 3.9 %, an 83 % reduction**, clearing both
  the >=50 % gate and the stricter 10 % pre-registered target. Force pair closed (0.00e+00), dissipation
  non-negative and near-identical (3.451e-20 J) across ramps. **12/12 gates PASS.**
- **Four gates initially failed; ALL FOUR were mis-specified METRICS, not physics** (absolute 1 nm per-step
  limit vs the 2.06 nm intrinsic relaxation rate the BASELINE also shows; a retrace test pairing convF from a
  step's start with phi/psi from its end and probing xF8, which also depends on the moved beam pivot; a
  comparator whose curEps was not gate-aware so the binary reference read 0.0 %; normalizing by the
  INSTANTANEOUS |F| instead of the pre-transition force the brief specifies). Corrected and recorded.
- **STAGE 4 NOT RUN and NO decision class RC1-RC8 assigned** — every class is a statement about dynamic impulse
  channels. Pending: the 8-seed budget screen (always-active / binary / linear / smoothstep / delayed),
  `J_pre+J_stroke`, `J_stroke+J_post_early`, selection gates, angle scaling, powered endpoint, mirror /
  randomized-base / Ractin controls, closure, dt/2.
- New: `-conv-ramp-fixtures`, `-converter-skew-progress-ramp`, `-converter-skew-ramp-onset`;
  `ChiralSiteSystem.{THETA_PRE, THETA_POST, rampF, qTheta, epsEff}`; `checkConvSkewModes`.

### 2026-07-25 — §25 STAGE 0 (audit only) — the progress-ramp normalization specified in the brief would preload every WAITING motor by 42 %

Source + progress-coordinate audit for the §24.11 follow-up (ramp eps continuously in the converter's own
coordinate instead of switching it on chemical state). **AUDIT ONLY — no ramp implemented, no decision class
assigned; §25.2-25.15 are explicitly pending.** Report: Section 25.1. Log `h1_ramp_audit_cpu.txt`.
- **No circular dependency (audit option B).** `q[m]=phi`/`q[N+m]=psi` are written ONLY by the solve kernels
  (beamRelaxAnalytic:290, matS2SolveStep:1175); `convFrameStep` runs FIRST, so the phi/psi it reads are the
  PREVIOUS step's converged state — a stored state variable. No predictor/corrector needed; no thetaS-derived
  "rest progress" (that would be the §24 binary switch in disguise).
- **THE FINDING: theta at the RELAXED PRESTROKE pose is -0.08736 rad, NOT the rest value -0.52360.** The
  converter spring is not relaxed during the ADP.Pi dwell (head docked, psi pinned near 0, phi at the binding
  lean, so theta sits ~0.436 rad off rest). Normalizing q on the REST constants — as the brief specifies —
  gives **q(prestroke) = 0.4166, i.e. 42 % of eps applied to every WAITING motor**: a standing preload, exactly
  §25 class R5 and a subtler form of the §23.7 pivot-gauge confound.
- **Resolution:** normalize on the MEASURED relaxed equilibria, theta_pre = -0.08736 (calibrated) and
  theta_post = +0.52360 (= ADP_THETAS exactly — the converter DOES fully relax post-stroke). Flagged as a
  CALIBRATION, not a derivation, and mildly load-dependent (loaded prestroke -0.07745 = 1.6 % of range) => the
  eps=0 achirality control and a no-chiral-docking-displacement check at attachment become mandatory.
- **Coordinate chosen: theta = psi - phi** — the converter's own generalized coordinate (the one thetaS acts on),
  monotone 0/399 unloaded, available pre-geometry, reverses with the stroke, not self-referential. `phi` retained
  as a pre-registered sensitivity check (theta ~ -phi, since psi moves only 0.1185 vs phi's 0.7294). **F8 axial
  displacement DISQUALIFIED** — written by `beamGeom`, i.e. AFTER `convFrameStep`, so it WOULD be circular.
- Under load theta acquires 51/399 reversals (F8 axial 130/399) — correct for a REVERSIBLE coordinate-coupled
  ramp, but it makes the per-step delta-eps_eff continuity metric a first-class observable.
- New: `-conv-ramp-audit` (`runRampAudit`/`rampAuditTrace`), read-only; no physics, no default, no kernel touched.

### 2026-07-25 — STATE-DEPENDENT CONVERTER SKEW — the pre-stroke preload IS removable, but the stroke goes with it: J_pre and J_stroke are one strain cycle (decision P2)

The exact next experiment Section 23.19 named: apply the converter skew only from the ADP.Pi -> ADP transition
onward, so the STROKE PLANE is chiral without the WAITING motor being chirally preloaded. Target = remove the
opposing `J_pre` while preserving `J_stroke`/`J_post_early`/`J_post_late`. **Noncanonical, flag-gated,
DEFAULT-OFF (`-converter-skew-state-gated`); no converter geometry/skew definition/axis/gauge/S2/F8/binding
gate/kinetics/rates/lattice/density/Brownian/dt/RNG/canonical default/`CANON_VERSION` touched — the only change
is WHEN the existing rotation is active.** Report: Section 24 of
`docs/DISCRETE_ACTIN_SITE_CHIRAL_BINDING_AND_STROKE_FINDINGS.md`.
- **TASK-ORDER AUDIT FOUND A REAL ONE-STEP OFFSET.** `convFrame` runs BEFORE `chem`/`cock`, but `s2solve` (which
  executes the stroke) runs at the END of the step and reads BOTH `convF` and `thetaS`. A naive gate would have
  activated the skew **one full step late**, taking the first/largest stroke increment unrotated = P2 by
  construction. **Fix:** in the gated mode ONLY, invoke `convFrameStep` a SECOND time immediately after `cock`
  (`convFrame2`), mirrored in the GPU graph, `stepGlidingCPU` and the fixture stepper. Nothing reordered; a task
  ADDED only when the feature is on => default task list / CPU sequence / PTX byte-unchanged.
- **State predicate = `thetaS` itself** (`q[2N+m]`), the quantity `matCock` writes from `nucleotideState` — one
  state source, no guessed nucleotide integer, **no new kernel argument**; `chiP[19]` flag, `chiP[20]`
  discriminant from the same `cockP` constants.
- **Deterministic fixtures 20/20 PASS.** Pre-stroke dwell becomes EXACTLY eps-independent: gated +eps and -eps
  rows are LITERALLY IDENTICAL to the eps=0 row; eps-ODD pre-stroke tau **+0.0000e+00** (vs -3.9023e-22
  always-active), F_t +0.0000e+00. Activation synchronous with the rest switch (thetaS -0.52360 -> +0.52360 and
  flag 0 -> 1 on the SAME step). Unloaded stroke bit-preserved (8.0000 / -7.7274 / -2.0706). Loaded stroke ODD
  tau_ax **-8.9145e-23 in BOTH modes**. Force pair closed, energy closes, detach clears (pointwise 0.00e+00).
- **CPU/GPU with gating ON: PASS** device-resident, **convFlagMism=0** over 200 steps, dSegTorque 1.51e-24,
  firstDiv=none, no fallback.
- **LIVE (8 seeds, 5/15/30 deg): TARGET HIT, EXPERIMENT FAILED.** `J_pre` reduced **93 % / 58 %** at 5/15 deg and
  driven through zero at 30 — but `J_stroke` collapses with it (**-4.563e-26 -> -1.9e-28** at 15 deg) and
  `J_late` roughly halves. Measured gain **0.47 / 0.49 / 1.15** vs the pre-registered **1.14 / 1.53 / 1.88**;
  Omega_odd -12.68 -> -7.47 at 15 deg (WORSE). The additive prediction is REFUTED. One thing did improve as
  predicted: the eps-scaling of |Omega_odd| steepens to **1.00/1.43/3.74** (A 1.00/1.20/1.84; predicted
  1.00/1.62/3.05).
- **WHY — the loading/release entanglement (the finding).** (a) Opening the gate displaces F8 by only 0.047 nm
  = **0.6 % of the stroke** (so NOT a teleport) but is a **33 % instantaneous step in the bond force**, exactly
  zero at eps=0. (b) **`J_pre + J_stroke` is nearly INVARIANT under gating** (ratio 0.75 / 1.20 at 5/15 deg)
  while each channel collapses individually => the pre-stroke dwell CHARGES a chiral strain and the stroke
  DISCHARGES it. **The preload is not a removable parasite; it is the loading half of the same cycle whose
  release is the stroke impulse.** Section 23's channel decomposition was right as ACCOUNTING, wrong as CAUSAL
  SEPARABILITY.
- **Decision P2** (primary) + **P4** (late tail also changed) + **P7** (gated residual under-powered, all control
  arms 1.0-1.7 sigma at n=8; Omega_odd mirror DOES reverse -7.47 -> +6.78, but `J_odd[0-7]` reversal and the
  randomized-base sign are noise-limited once `J_stroke` is annihilated). **P6 excluded on displacement, real in
  force.** P1/P3/P5/P8 = NO. 0 invalid / 0 solver / no fallback anywhere.
- **Phase 2 NOT run, by the pre-registered stopping rule** (advance required PRESERVED `J_stroke`); the dt check
  likewise, since there is no finalist. Stated as choices, not gaps.
- **Two fixtures initially failed and BOTH were mis-specified TESTS, not physics** (detach gate demanded stale
  scratch bytes be scrubbed — pointwise clearance is 0.00e+00 in both modes and the +/-eps post-detach spread is
  elastic S2 history present identically in the always-active mechanism; the eps-EVEN F_ax gate applied an
  ensemble claim to one frozen configuration). Corrected the tests, recorded the correction.
- **NEXT: RAMP eps, do not switch it** — `eps_eff(theta) = eps·clamp((theta−theta_pre)/(theta_post−theta_pre),0,1)`
  with `theta = psi − phi`. Zero at the pre-stroke rest BY CONSTRUCTION (no gauge switch, no force step), full
  eps post-stroke, plane rotates WITH the swing. Discriminator: does `J_pre + J_stroke` — invariant under
  SWITCHING — finally move? If not, the chiral strain cycle is irreducible and the next lever is the DUTY CYCLE
  (atlas class C), not the skew schedule. Fixture 306's analytic `-8 sin eps` must be re-derived for a ramp.

### 2026-07-25 — CONVERTER-TWIRLING EFFICIENCY + MOTOR-GEOMETRY AUDIT — the chiral impulse is NOT lost (the stroke window under-counts it ~2.6x); the loss channel is the PRE-stroke preload; geometry is NOT a demonstrated lever (decision E5+E2, gain largely dt-numerical)

Diagnostic follow-up to Section 22: WHERE does the converter-generated chiral impulse go between the stroke event
and the much weaker population-mean roll? Built a **full bound-cycle angular-impulse budget** (per-episode
`J_pre`/`J_stroke`/`J_post_early`/`J_post_late`/`J_total`/`J_recoil`/`f_retain`, **seed = the independent unit**),
stratified the losses, defined the twirling-efficiency metrics, mapped onto the reduced twirling atlas, audited the
motor geometry in source, and ran one-factor-at-a-time geometry sweeps + a powered finalist. **Measurement-side
only: no device kernel, no TaskGraph task, no canonical default/param/chemistry/dt/RNG/ordering, `CANON_VERSION`
untouched, `BoA-v1ref` byte-clean; every geometry hook is a default-off scene scalar (exact no-op).** Report:
Section 23 of `docs/DISCRETE_ACTIN_SITE_CHIRAL_BINDING_AND_STROKE_FINDINGS.md`.
- **THE PREMISE WAS FALSE (the headline).** `f_retain = J_total/J_stroke = +2.90` at 15 deg (+8.19 at 5 deg, +2.16
  at 30 deg) — the post-stroke bound period **reinforces** the stroke impulse, it does not cancel it. The 0-7-step
  stroke window captures only **15-47 %** of a bound episode's chiral impulse. **Closure:**
  `episode rate x J_total_odd` reproduces the measured `tau_odd` to **1.05 / 1.01** at 15/30 deg (1.26 at 5 deg),
  vs **0.15-0.47** using the stroke window alone. **Decision E1 refuted, E6 refuted; atlas class A** (direct chiral
  stroke with retained bound displacement), NOT the atlas conservative-failure class A5/A6.
- **The ONE loss channel is the PRE-stroke dwell.** `J_pre` is opposite-signed and **super-sin** (x3.40/x7.83 at
  15/30 deg vs sin 2.97/5.74), cancelling **45 % -> 61 % -> 77 %** of the stroke channel. The stroke channel
  (`J_stroke + J_post_early`) itself scales **prop. sin eps** cleanly (x2.49/x4.6). A third channel, `J_post_late`,
  is **eps-independent** and dominates at 5 deg (83 % of `J_total`). => **Section 22.4 sub-sin Outcome B is a
  super-linear opposing pre-stroke preload + a constant bound-tail pedestal, NOT "dilution over the bound
  population".** Net stroke contribution grows 1.00->1.75->1.93 — which is what the observed Omega_odd growth
  (1.00->1.20->1.84) actually tracks.
- **Phase F (gauge) = E5, the biggest signal in the lineage.** The pivot gauge — identical unloaded stroke
  increment by construction — gives **Omega_odd = +49.5 +/- 4.6 rad/s (10.81 sigma)**, i.e. **4x the interface
  gauge and OPPOSITE handedness**, via `J_pre` x3.8 and `J_post_late` sign-reversed (`J_total` -1.32e-25 ->
  **+5.53e-25, 14.6 sigma**) while the stroke channel *weakens*. In atlas terms **A3 (chiral binding registry)
  overwhelms A2 (oblique stroke)**. Reported as the **E7 "preload chirality" confound, NOT adopted**: the static
  bound-pose preload, not the stroke, is this motor's dominant chiral lever — and the Section 21.2 interface gauge
  was the right default precisely because it suppresses it.
- **Phase B source audit: no kernel change needed for any geometry sweep** (every quantity is a per-motor
  `params[]`/`frame[]` entry from `Glide2D` scalars: lb=8.000 nm, |d0|=7.6158 nm, rCF8_perp=3.000 nm; L=40 nm,
  M=4, l0=10 nm, ks=0.4200 N/m, kb=7.200e-20 N.m from EA=4.2e-9 N / EI=7.2e-28 N.m^2). **Structural finding: the
  unloaded stroke is the NECK-LEVER swing at radius lb, not the converter arm** (the bound head's psi is pinned by
  the binding spring), so |dr| = 2.lb.sin30 = 8.0000 nm and is **bit-identically invariant** to S2 length
  (20-80 nm), S2 bend stiffness (0.5-2x), F8 eccentricity (0.75-1.5x raw or |d0|-compensated) and converter
  transverse offset (+/-2 nm). Geometry can only act through the *loaded* transmission and the static preload.
  (Consistent with `canonical-motor-divergence`: step prop. LEVER.)
- **Geometry sweeps: 1 lever, 4 nulls.** **S2 free length = E2 CONFIRMED** — `f_retain` falls **monotonically**
  with length (5.45/2.90/2.13/1.68/0.72 at 0.75/1.00/1.25/1.50/2.00x) with `J_stroke_odd` FLAT. **Powered finalist
  L=30 nm (0.75x), 24 matched seeds: Omega_odd -6.96 (2.19 sigma) -> -19.18 +/- 4.77 (4.02 sigma), x2.76**, with
  `J_stroke` unchanged to **0.7 %**, all the gain in **`J_post_late` (x3.74)**, **zero glide cost** (v_even -2.688
  -> -2.675, +0.5 %), engagement -6.6 %, eps=0 achiral at 0.8 sigma. => a compliant S2 bleeds off the retained
  chiral bound displacement over the ~0.7 ms residence; shortening the tail stops the bleed. **S2 bend stiffness
  NULL** even at larger kb => the absorbing compliance is the **axial/span** path, not bending. **F8 eccentricity
  NULL** (raw and |d0|-compensated; non-monotone, and the one "better" arm runs at 2.1x the baseline glide speed =
  textbook E7). **Converter transverse offset NULL** (E4 refuted; sign preserved at every offset => no handedness
  of its own).
- **Instrumentation neutrality:** adding `q`/`nodes`/`outGeom` to the production copy-out list (`EPISODE_TELEM`,
  transfers only) reproduces Section 22.3's 15 deg/n=8 pilot **digit for digit** (Omega_odd slope -12.675 vs
  -12.68, 3.61 sigma) and Section 22.8's 24-seed shared-native arm exactly (-6.956 vs -6.96; 2.28 sigma). eps=0
  half-split NULL sizes the budget noise floor: `J_stroke` null 0.15-0.92 sigma; `J_total` null 0.62-1.13 sigma —
  so `J_total` is resolved but tail-noise-limited (stated, not smoothed).
- **Regression:** `-fixtures` **24/24**, `-conv-fixtures` **8/8** (incl. 209 eps=0 byte-identity, 204 randomized
  base, 205 Ractin=0), `-conv-stage1` **8/8**. **0 invalid, 0 solver failures, no fallback in any arm of any run.**
  All GPU work device-resident via `run_gpu_monitored.sh` with the external recorder RUNNING.
- **Finalist controls (n=16, L=30 nm) PASS:** mirror **REVERSES** (Omega_odd -23.42 -> **+18.68**;
  `J_odd[0-7]` -5.056e-26 -> **+4.422e-26**; mirrored eps-ODD 2.87 sigma) and the randomized-base sign
  **SURVIVES** (-23.42 shared -> -4.44 randomized, both negative) => LOCAL-frame effect, same chirality as
  baseline at ~2.7x magnitude.
- **TIMESTEP (dt vs dt/2, matched 20 ms, n=8) — the mechanism survives, the FINALIST GAIN DOES NOT.**
  dt-robust: sign + channel structure identical; **`J_pre` dt-stable to 0.3 %** (+6.999e-26 -> +7.021e-26);
  `J_total` to 26 %; **closure 1.05 -> 1.12**; Omega_odd stays negative/resolved (+14 % slope / +33 % tau
  magnitude shift, same family as Section 22.9). `J_stroke`/`f_retain` are **NOT** dt-invariant by construction
  (step-defined window; `f_retain` +2.90 -> +14.86 is a shrinking denominator). **At dt/2 the baseline and the
  L=30 nm finalist are statistically indistinguishable** (-14.50 +/- 5.9 vs -12.21 +/- 4.5, dOmega << 1 sigma)
  because the BASELINE's own `J_post_late` rises **x1.86** under refinement and closes the gap => the production
  dt **under-resolves the compliant tail's late bound-phase torque**, so the x2.76 headline is **substantially
  numerical, NOT a validated design gain**. Gate #10 **PARTIAL**; final gate **9/10 with #10 partial**.
  Connects to the standing cross-bridge sub-step lineage.
- **`-conv-equiv` device re-gate PASS** — 200 device-resident steps, bindMism=0, convFlagMism=0,
  max|dConvFrame|=5.61e-07, max|dSegTorque|=1.49e-24 N.m, firstDiv=none, bound CPU=9/GPU=9 — **digit-identical
  to Section 21.6**, proving the device path is byte-unchanged.
- **Exact next step — target `J_pre`, not the stroke and not the geometry:** a **STATE-DEPENDENT converter skew**
  (eps=0 in ADP.Pi, eps!=0 from the ADP.Pi->ADP transition onward; gate `convFrameStep` on `nucleotideState` as
  `matCock` already gates `thetaS`). Atlas class **D/A4**, the atlas's strongest R4 mechanism. Falsifiable budget
  prediction: `J_total` x1.14/x1.53/x1.88 at 5/15/30 deg, Omega_odd eps-scaling rising from 1.00/1.20/1.84 to
  ~1.00/1.62/3.05. Run it at the **baseline L=40 nm** geometry with a dt/2 arm from the start; do NOT stack the
  L=30 nm finalist (it would confound state-dependence with the timestep effect). **Only after that** enable
  filament Brownian motion or the `RollSpringSystem` roll-coherence test. Do NOT raise eps further, do NOT adopt
  the pivot gauge, do NOT re-derive from `J_stroke` alone.
- **New:** `softbox/ConvBudget.java`, `ChiralSiteHarness.Ledger` + `-conv-budget`/`-conv-gauge-compare`/
  `-conv-geom-sweep`/`-conv-geom-values`, `ExplicitCompleteMatHarness.{EPISODE_TELEM, applyGeomScales, S2_LEN_SCALE,
  S2_BEND_SCALE, CONV_ECC_SCALE, CONV_ECC_COMP, CONV_TRANS_NM}`. Logs `RUN_LOGS/chiral_sites/p1..p9_*`,
  `f1..f5_*`, `r1_regression_cpu.txt`.

### 2026-07-25 — STRONGER CONVERTER-SKEW DIRECT-TWIRLING ASSAY — direct body-fixed roll RESOLVED and mirror-reversing (decision D1; Outcome-B scaling)

Signal-strength follow-up to §21: does increasing the true converter skew ε produce a **directly measurable**
body-fixed filament roll in the full-mat, one-segment, filament-Brownian-off assay? Only `-converter-stroke-skew-deg`
(binding-skew=0, old-stroke-skew=0, registry K=0, target-zone OFF, roll spring OFF). **No mechanism/converter change;
noncanonical, default-OFF, ε=0 byte-identical; `CANON_VERSION` not bumped; `BoA-v1ref` byte-clean.** New host-side
measurements only (slope-fit Ω+R², windowed stroke-conditioned impulse `J_θ`, `-conv-sweep`/`-conv-controls`) — no
device kernel ⇒ §21.6 device graph byte-unchanged. Report: §22 of
`docs/DISCRETE_ACTIN_SITE_CHIRAL_BINDING_AND_STROKE_FINDINGS.md`.
- **Stage 0 all green:** `-conv-stage1` 8/8, `-conv-fixtures` 8/8 (incl. 209 ε=0 byte-identical, 205 Ractin=0, 204
  randomized-base sign), `-conv-equiv` PASS device-resident (no fallback), `-fixtures` all PASS incl. [8]
  all-flags-off bit-identity. Config audit truthful per arm. 0 invalid/solver/fallback anywhere. Post-reboot GPU
  gates (nvidia-smi + recorder RUNNING) verified before every device run; all GPU work via `run_gpu_monitored.sh`.
- **Stage-1 pilot (shared base, 8 seeds, 20 ms):** direct Ω_odd **RESOLVED at every angle** (5°: −10.9/2.87σ; 15°:
  −11.3/3.24σ, 8/8 seeds; 30°: −17.3/2.10σ), NEGATIVE, monotone in ε — the §21 5° null is gone (longer window did
  it). **Best angle = 15°.**
- **Outcome B scaling:** per-stroke impulse `J_odd` scales ≈ sin ε (ratio/5° 2.65×/4.84× vs sin 2.97×/5.74×, 16–27σ)
  — the mechanism's geometric scaling is intact — but the population-mean direct twirl Ω_odd grows only sub-sin
  (1.2×/1.84×), diluted over the whole bound population.
- **Powered native (48 seeds, 15°): Ω_odd = −9.55 ± 1.8 rad/s (5.33σ endpoint / 4.78σ slope)** — clears 3σ; ε=0
  achiral control consistent with zero odd roll (Ω +0.12, 0.1σ). vOdd ≪ vEven (gliding odd ≈0). Q_omega=1.000.
- **Chirality proofs:** stroke-conditioned `J_odd` NEGATIVE in **0/48 native seeds positive**, POSITIVE in **24/24
  mirror seeds** — perfect seed-level reversal (20–32σ). Shared-MIRROR Ω_odd REVERSES (native −6.96 → mirror
  +11.89, 24 seeds). Randomized-base: sign SURVIVES (both negative; magnitude/engagement drop as expected) ⇒
  local-frame effect.
- **Timestep (dt vs dt/2, 15° shared, matched 20 ms):** sign/resolution/seed-coherence PRESERVED (Ω_odd −11.3→−15.1,
  both ~3.1–3.2σ, 0/8 seeds+ both dt); documented ~33 % Ω_odd magnitude dt-sensitivity (per-bound XB force; glide
  even dt-stable ~2 %) — conclusion unchanged.
- **Decision D1** — directed twirling established (10/11 success-gate points PASS; #5 partial: resolved ensemble
  drift on a per-seed random walk, R²≈0.5). Smallest resolved skew ≈5–15°. Roll/distance ≈0.53 turn/µm (diagnostic
  only, not a pitch). Viz: `threejs_conv_twirl_{eps0,plus,minus,mirrorPlus}` (illustrative, single-seed). **Next
  (separately gated): the `RollSpringSystem` roll-coherence test.**

### 2026-07-24 — TRUE LOCAL-FRAME ROTATION OF THE CONVERTER POWER STROKE — deterministically exact + stroke-conditioned chirality; live arm-mean under-powered (decision C3, not the §20 structural null)

The mechanism the increment always intended: rotate the **motor-side converter stroke plane** by a signed angle
`eps` in the bound actin-site frame, so the nucleotide-driven converter swing itself is redirected (NOT the old
`epsBind`/`epsStroke` actin-attachment offsets, which §20 showed are never dynamically created — decision T5).
**Noncanonical, flag-gated, DEFAULT-OFF, byte-identical when disabled; `MotorModel.CANON_VERSION` NOT bumped;
`BoA-v1ref` byte-clean; canonical explicit-S2 path untouched.** New flag `-converter-stroke-skew-deg` (independent
of `-binding-skew-deg`/`-stroke-skew-deg`; all three logged separately). Report: §21 of
`docs/DISCRETE_ACTIN_SITE_CHIRAL_BINDING_AND_STROKE_FINDINGS.md`.
- **Strategy A (rotate the converter basis triad).** `ChiralSiteSystem.convFrameStep` builds the per-motor rotated
  triad `(R·bhat,R·econv,R·eup)` about `k=−mirror·nSite` (⇒ `R·uSite=cos·uSite+sin·tSite`) + a gauge offset that
  puts the rotation centre at the **binding interface**. `matBeamGeom`/`matS2SolveStep` gained a `convF` argument
  on a **flag-0-canonical branch** (geometry AND its Jacobians/`Qphi`/`Qpsi`/F8 Hessian use the same rotated frame;
  the beam frame — floor `eup`, `g4Tan`, `g4E` — is NOT rotated). Every other caller passes a zeroed `convF`
  (`identityConvFrame`) ⇒ byte-preserving. Converter equivariance `x̃(R·F)=R·x̃(F)` verified term-by-term.
- **Stage 1 (deterministic, unloaded, measured relative to the S2 pivot P):** the converter stroke rotates to
  **machine precision** — `dr_u(eps)=8cos(eps)`, `dr_t(eps)=−8sin(eps)`, worst rel **5e-15**, `|dF8|=8.0000 nm` at
  every angle, radial 0, **90° = 100% tangential**. (Measuring `xF8` absolutely folds in the eps-independent
  beam-drift of P — that was the initial confound.) Loaded (filament fixed): regenerates a monotone eps-ODD axial
  torque (−1.2e-23→−8.9e-23 at 2°→15°) + eps-ODD tangential force; the propulsive `F_ax` is eps-EVEN. **8/8 PASS.**
- **Stage 3 symmetry: 8/8 PASS** — eps=0 byte-identical to canonical; ±eps reverse; randomized base keeps the
  LOCAL sign; `Ractin→0` kills the torque arm (measured 0); rigid-rotation covariant (rel 1.2e-4); converter skew
  NEVER moves the actin site; clean detach. (Mirror sign-reversal is an ensemble claim per §15, not a 1-config gate.)
- **CPU/GPU equivalence (full `buildGlidingGraph`, device-resident, bailout=false):** convFlagMism=0,
  max|dConvFrame|=5.6e-7, max|dSegTorque|=1.5e-24, bit-close 200/200, 0 invalid. Added `convF` to the non-prod
  device→host readback (gated `convSkewOn()`).
- **THE LIVE RESULT (GPU device-resident, same clean single-segment scene as §20).** Honest, at n=16:
  the population **arm-mean** eps-ODD torque is UNDER-POWERED — randomized-base **null** (0.11σ, 8/16), shared-base
  a **lean** (1.44σ, 12/16 same sign, tauOdd −3.1e-22); the n=4 pilot's 3.27σ was a lucky draw. BUT the
  **stroke-event-conditioned** ODD torque (binned by lag since ADP·Pi→ADP) is **coherently signed across every lag
  bin** — native randomized NEGATIVE (−2 to −4e-22 across bins, incl. lag 0), mirror POSITIVE (+0.3e-22 across
  bins) ⇒ **the chirality REVERSES with the lattice mirror in the stroke-conditioned torque**, which the diluted
  arm-mean washes out. `Q_omega=1.000` (rotation pathway exact). **Crucially unlike §20's old skew** (structurally
  never created — age-0 already null, T5): here the deterministic Stage 1 PROVES the torque is regenerated at each
  stroke, so the live under-resolution is a **power** limitation, not absence ⇒ **decision class C3** (event-torque
  real + mirror-reversing; population impulse under-resolved at n=16). Needs more seeds to resolve the arm-mean.
- **Regression:** 24 fixtures + chiral-equiv + canonical explicit-S2 gate all reproduce their pre-increment values.
- New: `ChiralSiteSystem.convFrameStep`, harness modes `-conv-stage1`/`-conv-fixtures`/`-conv-equiv`/`-conv-pilot`/
  `-conv-campaign`/`-conv-compare`/`-conv-dt`. **Next (separately gated): the roll-coherence test with
  `RollSpringSystem`** — now cleared, since a resolved net torque exists in the no-roll-spring model.
```
./scripts/run_chiral_sites.sh -conv-stage1     # deterministic angle sweep through 90° + closure (CPU)
./scripts/run_gpu_monitored.sh ./scripts/run_chiral_sites.sh -conv-equiv         # full-graph CPU/GPU (device-resident)
./scripts/run_gpu_monitored.sh ./scripts/run_chiral_sites.sh -conv-campaign -gpu -seeds 16 -steps 4000
./scripts/run_gpu_monitored.sh ./scripts/run_chiral_sites.sh -conv-compare -gpu  # BIND vs STEP vs CONV
```

### 2026-07-24 — REDUCED TWIRLING-MECHANISM ATLAS — the inverse question: smallest chiral coupling that yields nonzero cycle-integrated angular impulse

A parallel, **isolated**, CPU-only atlas over a reduced 3-DOF local-frame motor `q=[x,y,ω]` (overdamped Langevin,
per-state quadratic energy `½(q−q_s)ᵀK_s(q−q_s)`, full U→P→S→U mechanochemical cycle). New files only
(`TwirlReducedMotorSystem/Atlas/Harness`, `run_twirl_mechanism_atlas.sh`, `RUN_LOGS/twirl_mechanism_atlas/`); **no**
dependence on `TwoBodyBeamAnalyticGpu`/`TwoBodyConverterMotor`/explicit-S2/`bindAzim`; no canonical anything touched;
`BoA-v1ref` byte-clean. Report: `docs/TWIRLING_MECHANISM_ATLAS_FINDINGS.md`. Runner: plain JVM (CPU-first; GPU deferred).
- **The master accounting identity (verified ≤1e-11):** `J_θ = −R·γ_y·Δy_bound − γ_ω·Δω_bound`. The cycle impulse is
  set ENTIRELY by the NET chiral-coordinate displacement accrued **while bound**; rectification needs it driven
  net-nonzero while bound and reset while unbound. Energy closes (cycle returns q→start to machine ε).
- **R4 winners (resolved + mirror-flips, N=8000):** A1 direct tangential stroke (−10.5σ), A2 oblique stroke
  (odd-in-ε exact, −4.3σ), A3 finite-rest **binding** registry (−10.6σ), A4 state-dependent **preferred azimuth**
  (−15.9σ, and the ONLY one surviving R_actin→0 ⇒ a direct couple), A11 handed compliance **+ kinetic truncation**
  (+12.6σ; deterministically transient, rectified by the duty cycle — needs NO dedicated circumferential stroke),
  A12 multi-state loop (−18.1σ). A9 torque-dependent detachment = **R4 motor-borne** (−7.0σ; flips under α_τ→−α_τ
  but NOT under actin mirror — chirality from the rate, not the lattice).
- **FAILURES:** A5/A6 (off-diagonal compliance alone) = **R1** — large peak τ (1.3–5.7e-20 N·m) but cycle impulse
  15 orders smaller (≈0). A7/A8 = R0. A10 (strain-gated **achiral** stroke) = R2 null.
- **This is the askew-attachment failure, generalized + explained.** The zero-rest point-spring askew mechanism is
  A5/A6 (compliance+offset → transient torque, zero cycle impulse); the atlas reproduces the ~19σ dynamic null and
  the frozen-vs-cycle discrepancy exactly. Fixes = A1/A4 (drive the coordinate with the nucleotide rest switch) or
  A3 (bind off-rest) or A11 (keep compliance, exploit the duty cycle).
- **Minimal gliding assay (Stage 5):** all mechanisms glide identically (~9.7 µm/s); only chiral ones twirl — A0
  roll consistent with thermal zero (0.17σ), A1 −0.79 rad/µm, A4 −5.9 rad/µm (biological ~1 turn/µm). A4's twirl
  survives filament Brownian (7σ). Moving-site passage (Stage 3) preserves sign/magnitude for all winners.
- **Next full-motor test (recommendation):** grade by ⟨J_θ⟩=−Rγ_y⟨Δy_bound⟩, never frozen torque. Priority
  A1/A2 done as a **driven** stroke (drag the bound F8 anchor tangentially, not re-tether a zero-rest spring) →
  A4 (but the registry couple must gain an axial-u projection; §7 radial-axis suppression) → A11 (cheapest: a
  signed `K_xy` in the bound compliance + existing detachment).

### 2026-07-24 — SINGLE-SEGMENT, FILAMENT-BROWNIAN-OFF dynamic twirling assay — **T5: the askew torque does NOT survive dynamically**

Executes the previous entry's §17.4 ("power the dynamic endpoint, do not add mechanism") with the two confounds
removed at the source: **ONE rigid filament segment** (full contour, no bending/joints/intersegment torsion) and
**all four filament Brownian channels masked**, motor/S2 + head-roll Brownian untouched. Report: §20 of
`docs/DISCRETE_ACTIN_SITE_CHIRAL_BINDING_AND_STROKE_FINDINGS.md`. Noncanonical, flag-gated, default-off; no kernel
edited; no CANON_VERSION bump; `BoA-v1ref` byte-clean.
- **RESULT — T5.** 24 matched seeds × 20 ms, GPU device-resident: `tauOdd = +2.86e-23 ± 9.9e-23 N·m` — **0.29σ,
  13/24 seeds same sign (a coin flip)**. The frozen probe re-run **in this exact scene** predicts **−1.82e-21**, so
  this is an **EXCLUSION at 18.6σ**, not a power failure: ≥9× below the frozen value at 2σ, ~64× below at the central
  value. `omegaOdd = +0.88 ± 3.1 rad/s`, `turnsOdd = +0.0021 ± 0.0073`. **Mirror does NOT reverse** (native +2.9e-23,
  mirrored +1.3e-22, both positive, 0.29σ/1.29σ) — the chirality signature that is unmistakable frozen is absent live.
- **The rotation pathway is VERIFIED, so the null is in the torque.** `Q_omega = omega_measured/(tau/gamma_roll) =
  **1.000** to four digits in EVERY arm. `gamma_roll = 3.2419e-23 N·m·s` ⇒ 1e-21 N·m would give **30.85 rad/s**. A
  persistent torque WOULD twirl; there is none to convert. Not T1/T2/T3/T4/T6/T7.
- **WHY (age-resolved, the T5 sub-question answered AGAINST relaxation).** The odd torque is already absent in the
  **age-0** bin (+3.4e-23 vs the −9e-22/head the frozen probe implies) — the strain is **never created**, not created
  and relaxed. Cause is the §7 structural fact: a **zero-rest-length point cross-bridge carries no preferred
  DIRECTION**. Frozen = an imposed *displacement* of an already-bound head (real strain); dynamic = a head that
  *binds to* the offset site and inherits no systematic tangential strain.
- **A MEASUREMENT DEFECT FOUND + CORRECTED (carries back to prior reports).** The `Ractin = 0` control reported
  **−160 rad/s at zero torque**. Cause: `ExplicitTwirlGlidingHarness.rollAngle` references **b̂ projected ⊥ û**, and
  this scene builds the filament along **+x = b̂** ⇒ near-degenerate reference tracking the rod's TUMBLE azimuth.
  Replaced (additively; that harness is **byte-unchanged**) by a **parallel-transport body-fixed** measure, gated by
  prescribed pure tumble → −2.4e-06 rad (legacy: −2.4981) and prescribed pure spin +0.40 → **0.400000**. ⇒ **the
  `turns` columns of §13/§14 and of the predecessor twirl/target-zone reports are NOT body-fixed roll**; no published
  conclusion rested on them, but the numbers are superseded.
- **Gates.** Twirl audit **10/10 PASS** (one-segment contour 2.1060 µm == the 12-seg chain; **roll drag additive** —
  one rod 3.241935e-23 == Σ of 12 segments, ratio 1.000000, so it is NOT one short segment's drag; filament Brownian
  **exactly 0.000e+00** on every channel/step; motor Brownian still moves the beam **3.3e-03 µm** by direct replay,
  `matc[3]=0` ⇒ no state quieting; `Ractin=0` ⇒ τ and roll both vanish; roll spring / torsion spring / registry all
  OFF). **CPU/GPU PASS device-resident, no fallback**: `bindMism=0 siteIdMism=0 max|dAzim|=0 max|dHeadTau|=0`,
  axial-torque agreement **9.2e-05 relative**, `firstDiv=none` for 300 steps, masked `|rand|=0` on BOTH runners.
- **Brownian ON/OFF:** both null (0.51σ / 0.19σ, SEMs within 1.25×) ⇒ **T4 excluded** — removing filament thermal
  motion reveals no hidden mechanism. (Sanity: `Q_omega` departs from 1 with Brownian ON, as it must.)
- **dt/2 at matched simulated time:** `tauOdd` +3.44e-22 → +1.43e-22, a **0.53σ** shift, both consistent with zero,
  `Q_omega = 1.000` at both, no instability ⇒ the interpretation is not a timestep artifact. (`avgBound` +13 % and
  glide +38 % at dt/2 — the *pre-existing* production-dt bias, in the EVEN channel only.)
- **Stopped early, on instruction, at 145/288 (arm, seed) runs** once the primary + mirror blocks were complete at 24
  seeds. **Open:** shared-base `S±` and multisegment `MS±` at 24 seeds (`S0` done: `avgBound` 2.69 vs 1.68 randomized).
- **Health:** 0 invalid, 0 solver failures in every arm at both timesteps; gliding −0.6…−1.9 µm/s; balanced
  bind/detach (~0.006/step, residence ≈ 274 steps ≈ 0.69 ms). 3js: `threejs_twirl_{Rplus,Rminus,RMplus}` (150 frames
  each) with filament **material roll ticks**, per-head torque-sign colouring, total-torque and accumulated-roll bars.
- **Regression:** chiral fixtures **24/24 PASS**; canonical explicit-S2 `-gliding` gate **PASS** digit-for-digit
  (`mism=0`, `binds=11 detach=10 firstDiv=t=4 invalid=0`). `buildS2Mat` gained a 6-arg overload; the 5-arg form
  delegates ⇒ every existing caller byte-unchanged.
- **NEXT (a mechanism step, not a statistics step; do NOT power this further, do NOT add a roll spring):** give the
  F8 cross-bridge a **nonzero rest length / preferred bond direction** behind a default-off flag, and re-run the
  **frozen** probe FIRST — verify `l0 = 0` is byte-identical and that the eps-odd tangential force survives
  *re-binding* rather than only *displacement*. Only then is a dynamic ensemble worth running. Cheap prerequisite:
  finish `S±` at 24 seeds (~19 min GPU).

### 2026-07-24 — DISCRETE ACTIN SITES + a HEAD ROTATIONAL DOF + slightly-ASKEW binding/stroke (noncanonical, default-off)

Tests **mechanical stereospecificity** as the twirling route, after the Vilfan kinetic route closed: strong binding
registers the head to a DISCRETE local actin-site frame, and a small offset defined in that LOCAL CHIRAL frame gives
every stroke the same-signed circumferential component regardless of which side of the filament the motor sits on.
**All additive; every feature independently switchable; feature-off bit-identical; no canonical kernel edited; no
chemistry/S2/stroke/dt/RNG/CANON_VERSION change; nothing tuned; no torque sign chosen by a parameter.**
- **Stage 0 audit (§2).** Explicit-S2 solves **14 DOF** (12 beam nodes + `phi` + `psi`), one implicit Newton step/step.
  `matPlaceHeadExplicit` synthesises the head `yVec` from a **LAB-FIXED perpendicular** ⇒ **no head material frame,
  no spin coordinate**. F9/F10 are **identically zero** (`j1FMT=0`). The head-side torque slot `bondData[3..5]` is
  **never read** in this lineage (`matS2SolveStep` takes only the head FORCE; `segGather` only `[6..11]`) ⇒ a couple on
  the head is representable ONLY via a new integrated coordinate. **Confirmed + corrected** the prior claim: `phi`/`psi`
  both carry generalized forces about **`eup`** in BOTH twins, while their GEOMETRIC rotations are in the `(eup,bhat)`
  plane / about `econv` — pre-existing, faithful, frozen, **not touched**, and a further reason to keep the new DOF
  decoupled. All motors share ONE lab-fixed base frame (the flagged scene artifact).
- **Stage 1 — the new coordinate.** Head roll about **`eBind = normalize(xF8−xH)`**, stored as a **covariant unit
  3-vector** `headRef` (never a lab angle), parallel-transported (Gram–Schmidt = discrete rotation-minimizing frame),
  Brownian on its own stream (salt "HOMG"), drag = the head's own `bRotGam` (2.513e-24 N·m·s). **Both `xF8` and `xH`
  lie on that axis ⇒ EXACTLY decoupled from the 14×14 solve** — the canonical solver is byte-unchanged and no
  redesign was needed (this is why the outcome is not M7).
- **Equal-and-opposite:** registry couple `+tau·eBind` on the coordinate, `−tau·eBind` into the seg-torque slot that
  the **byte-unchanged `segGather`** sums into `filament.torqueSum` (residual 5.8e-08). Brownian = thermostat, no reaction.
- **Stage 2 — discrete persistent sites.** Analytic lattice in the filament material frame (bends/rolls/translates with
  it); site id = filament-global `round(globalArc/rise)`, **latched at attachment, never re-derived**; bounded ±3-site
  neighbour search (never all-pairs); finite 3D capture (a fresh bind with no site in reach is RELEASED — an honest
  recruitment loss); exclusive occupancy by the validated serial-resolve pattern. Five lattices: native 2.70 / every3
  8.10 / every4 10.80 nm (analytic 166.5°/mon helix) + **artificial** stair9-45 / stair9-90 (diagnostic, NOT biology).
- **Stages 3/4/5.** Registry `U=½K Δω²` (K=0 exactly inert; K parameterised transparently as `kT/target²` — measured
  RMS mismatch **1.234 rad @ K=2e-21** vs equipartition 1.43, **0.0995 @ K=4.12e-19** vs 0.100). Askew bind = a
  local-tangent-plane offset of the bound interface; askew stroke = the equivalent **rest-coordinate** advance at
  ADP·Pi→ADP (once per stroke). **A zero-rest-length point cross-bridge cannot carry a preferred DIRECTION, only a
  preferred POSITION** — hence the position form; and the axial channel is fed ONLY by tangential FORCE
  (`T·û = Ractin·F_t` exactly), so an orientational couple about the ≈radial bond axis cannot twirl. Stated up front.
- **Fixtures 24/24 PASS** (clean-rebuild re-run on the final tree), incl. FDT variance ratio **0.9985**,
  `tau=Ractin·F_t` per head to **6.8e-08**, closed force pair **0.00e+00**, ±torque symmetric, a 180° reference
  reversal shifting the registry torque by **exactly `K·π`** (rel 1.7e-08), K=0 exactly inert, all-flags-off
  **bit-identical**.
- **CPU/GPU: PASS, full graph device-resident, no fallback.** Site IDs, bind decisions and retained azimuth **EXACTLY**
  identical; `max|dOmega|=5.4e-06`, `max|dFilCoord|=1.2e-07 µm`, **firstDiv = none over all 200 steps** (the canonical
  baseline decorrelates at t=4) — quantising the attachment removes the continuously-resampled phase that amplified
  float op-order divergence. 0 invalid / 0 solver.
- **RESULT — M2, the first non-cancelling axial torque in this lineage.** The decisive measurement is a
  **frozen-configuration ε-response** (CPU): advance ONE ε=0 trajectory, then at each sampled step apply ±ε to the bound
  interfaces, re-run only the bond stage, and read the torque — same heads, same sites, same pose. Every prediction met:
  **linear in ε to 0.3 % over ±5°**, exactly **odd** in ε, axial (propulsive) force **even** in ε (identical to 4 digits
  at every ε), and `Σ|τ|/|Στ|` collapses **19.7 → 2.1** (prior attempts: 7.2–301). **The sign is set by the actin
  lattice in all four control cells** — slope `dtau/deps` (e-21 N·m/deg) = native/shared −0.9525, native/random
  **−0.7886**, mirror/shared **+0.9460**, mirror/random **+0.5670**. **M5 excluded** (survives randomized motor-base
  azimuths at 83 %); mirroring the helix reverses it in both base scenes.
- **HONEST LIMIT — the dynamic ensemble does NOT resolve it.** 22 arm-configs × 6 matched seeds × 4000 steps,
  device-resident: every paired ε-odd `dtau` is **≤1.9σ** (per-arm SEM 3e-22–2e-21 vs a ~2e-21 signal) ⇒ **under-powered
  by ~10×**; pairing does not rescue it because ±ε decorrelate chaotically. Signs are nevertheless consistent with the
  frozen probe, and the mirrored arm flips. **NO twirling claimed, no pitch reported, roll spring left OFF** (per the
  task's gate: roll coherence only after a resolved torque). The registry alone is NOT the driver (as §7 predicts
  geometrically); askew-stroke (M3) is implemented + fixture-validated but not separately resolved. The ε=0 baseline
  torque has **no reproducible sign** across the four control cells ⇒ an attachment-statistics residual, unexplained,
  and never used for a claim.
- **Lattices:** all five glide and engage cleanly (−3.5…−4.2 µm/s, avgB 3.8–4.2, 0 invalid); dynamic per-lattice torque
  differences are NOT resolved ⇒ **no lattice ranking claimed**, and the idealized 9 nm staircases are not promoted.
- **Regression:** canonical `-gliding` (`mism=0, binds=11 detach=10, firstDiv=t=4, invalid=0`) and `-traj`
  (`Δnode=1.3e-08, firstDiv=none`) both **GATE PASS** with the pre-increment numbers; legacy helical-surface **10/10**;
  Vilfan Stage-A **16/16**. `BoA-v1ref` byte-clean; production untouched.
- **Monitoring:** recorder verified running first; **every** GPU command through `run_gpu_monitored.sh`;
  `TornadoCrashDiagnostic` lifecycle tracing integrated into the new entry point before campaign use.
- **Next smallest step (power, don't add mechanism):** `B askew-bind K=0` at **ε=±5°** with **randomized bases**,
  ~24 matched seeds, longer cells — resolve the ~1e-21 N·m odd torque in a LIVE ensemble. Only then diagnose the ε=0
  residual, and only then the separately-gated roll-coherence test.
- **3js:** `threejs_chiral_sites_{C2,Bplus}` (150 frames; bound-site bond lines coloured by axial-torque sign + head
  material-frame ticks). New: `softbox/{ChiralSiteSystem,ChiralSiteHarness}.java`, `scripts/run_chiral_sites.sh`.
  Report: `docs/DISCRETE_ACTIN_SITE_CHIRAL_BINDING_AND_STROKE_FINDINGS.md`; logs `RUN_LOGS/chiral_sites/`.

### 2026-07-24 — STAGED BROWNIAN-NOISE ABLATION of the Vilfan target-zone mechanism (noncanonical, default-off)

Asked which Brownian forcing channels destroy the target-zone phase coherence, by ablating them one physical
subsystem / one motor binding state / one force-vs-torque channel at a time. **All additive; feature-off
bit-identical; no new force law, torsional registry, roll spring, lateral stroke, binding-axis preference, axial
confinement spring or fitted parameter; no chemistry/S2/stroke/dt/RNG/CANON_VERSION change; nothing tuned.**
Executes the prior entry's §19 next step ("attribute the axial phase-coherence budget to a *body*").
- **Brownian-source audit (§2).** The step has exactly FIVE RNG-bearing kernels; three are Brownian. Filament
  force + torque (`brownianForce`, body frame: comp 0 = AXIAL / ROLL, 1-2 = transverse / tumble-bend); motor S2
  beam-node force + generalized `phi`/`psi` torques (inside `matS2SolveStep`, salts 0x4811/0x4841/0x4842). **The
  motor sub-bodies are NOT Brownian-integrated at all** (`matPlaceHeadExplicit` overwrites their pose from the
  beam solve) and the **tail anchor is pinned** ⇒ there is no separate head/neck/converter/tail channel to mask.
  `matBindExplicit` contains **no RNG** — the canonical bind is purely geometric.
- **Masks.** (a) NEW `BrownianForceSystem.brownChannelMask` task between `brown` and `integ` scales the four
  body-frame filament channels — `brownianForce` byte-unchanged, no second RNG, no second physics impl, task only
  wired when a channel is off. (b) 3-line binding-state mask in `matS2SolveStep` via `matc[3]` (bit0 bound-off,
  bit1 unbound-off) replacing `brownOn` at the THREE stochastic RHS sites only; `matc[3]=0` ⇒ bit-identical.
  A masked bound motor still relaxes, strokes, bears load, and detaches — nothing pinned/zeroed/bypassed.
  **Draws are SKIPPED, provably stream-neutral** (every RNG here is counter-based/stateless).
- **Fixtures 12/12 PASS**, incl. a per-step per-motor audit over a real 400-step trajectory: a BOUND head is
  bit-identical to Brownian-off while an UNBOUND head is bit-identical to canonical, with FREE→bound and
  bound→FREE transitions inside the window ⇒ switching timing verified.
- **GPU: device-resident under every policy, no fallback** (`bailout=false`), attachment events + accept decisions
  EXACTLY CPU≡GPU. Bonus: the quiet arms are **bit-close for all 200 steps** (maxΔfil 5.96e-08 µm) where the
  canonical arm decorrelates at t=181 ⇒ the documented explicit-S2 chaos is thermally driven.
- **RESULT — the primary hypothesis FAILS. Arm B (filament Brownian off + bound-motor Brownian off, unbound
  search retained) restores NOTHING**: `leadAcc−leadCand = -0.0188±0.0139` (1.4σ, WRONG sign), `⟨Δψ⟩acc
  +0.0104±0.0085` (1.2σ), and the noise/drift ratio gets **WORSE, 122 → 184** (the glide halves, so the drift
  falls faster than the noise). Arms C/D also null.
- **ATTRIBUTION (the real finding), from the B↔E single-channel contrast + the G/H/I decomposition:** the phase
  jitter of the candidate coordinate is **≈72% UNBOUND-motor Brownian, ≈27% filament AXIAL translation, ≈3%
  filament transverse+bend, ≈0% filament ROLL, ≈0% BOUND-motor** (median|Δarc| 0.903 nm A → 0.656 B → 0.005 E;
  re-enabling ONLY the filament axial channel, arm G, restores 0.897 nm ≈ A). **Bound-motor noise cannot matter
  structurally — a persisting target-zone candidate is BY CONSTRUCTION an unbound head**, so the phase the
  mechanism must track belongs to a head that has to be noisy to bind at all. The axial channel is 99.98% of the
  budget in every arm; sign convention verified (resid(A) 0.017-0.069 vs resid(B) 1.43-1.56).
- **Arm E (all Brownian off) DOES restore coherence** — ⟨|ΔΔψ|⟩ 0.0085 vs drift 0.00097 (ratio 8.8 vs 122-187),
  ac1 +0.68, residence 508 steps, the only arm where residence reaches `t_c` — **but the flux endpoint is STILL
  unresolved** (`leadAcc−leadCand +0.0475±0.0687`). Its eye-catching `⟨Δψ⟩acc = -0.299±0.046` is NOT a signal: the
  candidate pool is itself at -0.417 (69.5% leading, matching the 69.2% of accepts), and the α=0 control proves
  the skew is **hazard-induced persistence, not geometry** (α=0 candidate histogram FLAT, every run exactly 1 step
  long, vs 172/352 runs ≥8 steps at α=6 — rejected heads get stuck and re-counted). **Arm E buys coherence at the
  cost of ergodicity** (avgBound 0.65, accFrac 0.004); the two are inseparable.
- **TORQUE — two N5 caveats, both flagged, neither claimed.** (i) Arm B gives the first net axial torque resolved
  in this lineage (-8.9e-22±2.4e-22 N·m, 3.7σ, 9/10 seeds, cancel 9.5) — **but its α=0 control F2 has the SAME
  sign** and the target-zone increment is 1.5σ; every bound-quiet arm shows it (G 10/10, H 8/10, I 9/10) and arm D
  washes it out ⇒ it tracks "is the bound complex quiet?", not "is the target zone on?". (ii) Arm E α=6 vs α=0 IS
  a resolved target-zone-dependent torque (+1.35e-22±3.3e-23, 9/10, 3.4σ vs control) — but it is **azimuth
  concentration** (accepted-azimuth peaked vs flat; cancel 3.2 vs 24.0) at avgBound 0.65, i.e. the torque of the
  occasional single head, and is confounded by **all motors sharing one base frame**. **NO twirling anywhere**:
  roll is incoherent along the filament in every arm (|mean|/SD = 0.16-0.52) and arm B's turns (-0.10±0.15) are
  0.7σ and OPPOSITE in sign to its own torque.
- **Verdict: N3 with its diagnosis completed + N4's stated conclusion on the coherence question + an ACTIVE N5
  caveat.** Not N1, not N2. N3's four candidates: unbound search noise CONFIRMED dominant; candidate-definition
  site persistence EXCLUDED (same-site frac 0.991-1.000); short residence a SYMPTOM; deterministic solver motion
  EXCLUDED (0.0085 vs 0.850 rad/step).
- **Regression:** canonical explicit-S2 device gate `-gliding` (`mism=0, binds=11 detach=10, firstDiv=t=4,
  invalid=0`, GATE PASS) and `-traj` PASS, Stage-A fixtures 16/16, legacy helical-surface 28/28 — all with the
  pre-increment numbers; **arms A and F1 reproduce the whole 10-seed Stage-A campaign digit-for-digit** (incl. the
  12-bin histogram). `BoA-v1ref` byte-clean; production untouched.
- **Next smallest step (a SCENE change, not physics): give each motor an independent random base azimuth and
  re-run arms B / F2 / E unchanged** — the cheapest discriminator for both N5 torque confounds. Until then no
  quiet-scene torque can be interpreted. The kinetic target-zone route is closed at biological drag/temperature;
  the mechanical (Stage B) route stays blocked on a head rotational DOF about the bond.
- **3js:** `threejs_vilfan_brown{A,B}` (151 frames, identical but for the Brownian policy). New:
  `BrownianForceSystem.brownChannelMask` + the ablation modes in `VilfanTargetZoneHarness`
  (`-brownian-fixtures` / `-brownian-equiv` / `-ablation` / `-decompose` / `-brownian-policy`). Report:
  `docs/VILFAN_BROWNIAN_NOISE_ABLATION_FINDINGS.md`; logs `RUN_LOGS/vilfan_brownian/`.

### 2026-07-24 — ALWAYS-ON TORNADOVM/GPU CRASH MONITORING (diagnostic instrumentation; default-OFF, no physics change)

Built low-overhead monitoring that stays enabled during ORDINARY GPU campaigns until the next naturally occurring
hard freeze supplies evidence. **No stress rig, no crash reproduction, no automatic GPU recovery.** After a freeze
the last durable marker localises the failure to GPU execution / result handling / `plan.close()` / delayed
post-close cleanup / JVM shutdown / an unrelated period. **It cannot show root cause** — Xid 79 is equally
consistent with the driver/GSP firmware, PCIe, power delivery, motherboard or GPU hardware.
- **Layer 1 (Java).** `CrashTrace` = durable append-only phase log: **ONE** append `FileChannel` for BOTH
  `write()` and `force(true)` (the handoff's BufferedWriter+second-channel sketch is rejected — two buffers, two
  positions, force can flush nothing), mirrored to stderr, idempotent close. Fields: UTC ts, `seq`, **trace-relative**
  `elapsedMs` (NOT "uptime"), pid, thread, phase, details. `TornadoCrashDiagnostic` owns the trace, the shutdown hook
  (registered before any GPU work; trace closed only at the END of the hook so `SHUTDOWN_HOOK_*` write through a live
  channel), a 5 s daemon heartbeat, explicit `plan.close()`, the optional pauses and the close policy. **All no-ops
  when tracing is off.**
- **Integration is NARROW** — `ExplicitCompleteMatHarness` (`run_singlehead_gpu.sh`) + `ExplicitTwirlGlidingHarness`
  (`run_explicit_twirl.sh`), both device plans in the latter. There is **no common plan-construction path** (47 files
  build their own), so a repo-wide edit was rejected. **Plan-close ownership audited: NO instrumented harness ever
  called `plan.close()`** (only `FullSystemDemoHarness:2309`) ⇒ the constructing method owns it; explicit close is
  added **only when tracing is on**, after the cell JSON + `.done` are durable.
- **Repeated execute:** `PLAN_EXECUTE_BEGIN/END` bracket the loop; `EXECUTE_CALL_BEGIN/END` are durable for the
  FIRST + FINAL call (and every Nth with `-gpu-crash-execute-every`), carrying executeIndex/step/simulationTime/
  graphName/seed/density/arm. In-memory counters ride the heartbeat. **No per-timestep disk forcing** (26 markers for
  a 2000-step cell). **Sync audit:** `execute()` is blocking and the graph declares `EVERY_EXECUTION` copy-outs
  consumed on the next line ⇒ result consumption IS the sync; no sync added. The one real explicit sync
  (`runEquivKernels`' `UNDER_DEMAND` `transferToHost`) got `DEVICE_SYNC_BEGIN/END`.
- **Launch-config check:** logs + WARNS (never changes) on `tornado.enable.fma=false`, `recover.bailout=false`,
  `maxbytecodesize>=65536` (the `EXPLICIT_S2_GPU_LOWERING_REGRESSION` flags). Device identity logged at
  `PLAN_CONSTRUCTION_END` (`PTX -- NVIDIA GeForce RTX 5070`) — after the plan exists, so runtime init order is unchanged.
- **Layer 2 (Linux).** `scripts/gpu-crash-recorder.sh` — kernel journal follow, ~1 s nvidia-smi telemetry (+`rc=`),
  5 s `/proc/meminfo`, 60 s extended NVIDIA + **sysfs PCIe link state + AER counters** (readable unprivileged; `lspci`
  detail and `nvidia-smi -q -d PCIE` are NOT on this box/driver), recorder health + status; PID lock, clean trap
  (`sleep & wait` so `--stop` is immediate), capability probes that report rather than fail, 14-day retention.
  Optional **user-level** systemd unit + installer (nothing privileged/system-wide). `run_gpu_monitored.sh` wraps an
  existing launcher unchanged (env-based trace enable, tee'd evidence dir, command+env recorded, **child exit status
  preserved**). `collect_gpu_crash_case.sh` → one `~/gpu-crash-case-*.tar.gz` + the marker→window interpretation table.
- **VALIDATED (no crash attempted).** Logger gates 7/7 PASS (`run_crashtrace_validate.sh`, emit+verify in 2 JVMs).
  Monitored real GPU cell: trace unique/ordered/survives shutdown, `PLAN_CLOSE_BEGIN→END` 7 ms, device-resident, no
  fallback, `invalid=0`. **Scientific output IDENTICAL to an uninstrumented control** — all 92 cell-JSON keys equal
  (only wall-clock keys differ), `PARTCROW` line character-identical; twirl `-equiv` gates unchanged. **Overhead
  ≈0.13 %, below run-to-run noise** (10k-step cells: control 422.0/382.3 vs traced 413.9/451.8 steps/s). Journald
  mirror (`-t tornado-teardown`) puts Java + kernel on one clock. Collector correctly extracted the REAL previous-boot
  evidence: **Xid 79 + 154, 40 GSP/heartbeat lines**.
- New: `softbox/{CrashTrace,TornadoCrashDiagnostic,CrashTraceValidationHarness}.java`,
  `scripts/{gpu-crash-recorder,run_gpu_monitored,collect_gpu_crash_case,run_crashtrace_validate,install_gpu_crash_recorder_user_service}.sh`,
  `scripts/systemd/softbox-gpu-crash-recorder.service`. Report:
  `docs/TORNADOVM_GPU_CRASH_MONITORING_IMPLEMENTATION.md` (the single authoritative doc).
  **Pending user action:** `systemctl --user enable --now softbox-gpu-crash-recorder.service` (installed, validated,
  left disabled); optional `sudo loginctl enable-linger` for logout survival.
- **POLICY (2026-07-24, CLAUDE.md "Mandatory GPU crash monitoring"):** the implementation is validated and suitable
  for routine campaigns ⇒ monitored GPU execution is now **mandatory project policy** — verify
  `./scripts/gpu-crash-recorder.sh --status` before the first GPU run and launch every GPU run through
  `./scripts/run_gpu_monitored.sh <launcher> <args>` as the outermost launcher, until the crash cause is diagnosed
  and the rule is deliberately revised.

### 2026-07-24 — VILFAN-STYLE STEREOSPECIFIC TARGET-ZONE BINDING in explicit-S2 gliding (noncanonical, default-off; Stage A = A2)

Tested whether a continuous, stereospecific actomyosin orientation constraint — Vilfan's moving-target-zone
mechanism — makes the binding kinetics acquire a preferred torque sign during explicit-S2 gliding. Built Stage A
only (graded angular attachment hazard); Stage B/C deliberately NOT entered. **All additive; feature-off
bit-identical; no chemistry/S2/stroke/dt/RNG/CANON_VERSION change; nothing tuned.** Ran only after the lowering
work confirmed the full explicit-S2 graph is device-resident (prior entry).
- **Frames (audited, reported).** Actin: `uActin = filUVec`, `nActin = cosφ·segY + sinφ·segZ` at
  `φ = twistRate·(bindArc−½segLen)`, `tActin = uActin×nActin`. Motor: `mHat = −normalize(xF8−xH)` (the head long
  axis from the beam pose). **Degeneracy disclosed:** the explicit-S2 head has NO rotational DOF about its own
  long axis (`phi` and `psi` are BOTH parameterised about the single base axis `eup`; `matPlaceHeadExplicit`
  synthesises the head yVec from a lab-fixed perpendicular) ⇒ only the ONE-angle azimuthal mismatch ⊥`uActin` is
  definable; head pitch discarded.
- **New kernel `matTargetZone`** (both runners): signed `deltaPsi` via the project's float32-stable
  `asin(|cross|)`/`acos` form (PTX has no atan2; raw acos is ill-conditioned at both ends — the stable form cut the
  CPU/GPU residual 7×), hazard `w = exp(−0.5·alphaPsi·deltaPsi²)` applied to the geometric candidate BEFORE
  commitment, sampled from a PRIVATE wang-hash stream (salt "TZBD") so no existing RNG stream shifts.
  `alphaPsi=0` skips the draw ⇒ byte-identical. Rejected head returns to the free pool (the depletion that the
  mechanism needs). Retains `bindAzim=φ` + new `MotorStore.bindPsi0=deltaPsi`.
- **Gates: 16/16 fixtures PASS** — alpha=0 bit-identical; aligned⇒0; signed ±; ±π wrap continuous; lab-rotation
  invariant; roll shifts phase by −δ; polarity and mirror flip sign; weight symmetric + monotone; large alpha
  narrows without any absolute-lab-azimuth preference; CPU≡GPU decisions EXACT (mismatch/weight last-bit).
- **FULL target-zone gliding graph DEVICE-RESIDENT** (`bailout=false`, FMA off ⇒ no silent fallback), surface OFF
  and ON: `bindMism=0 acceptMism=0 max|Δpsi0|≤5.2e-06`; chaotic decorrelation only, as in the canonical baseline.
- **The mechanism WORKS in a deterministic kinematic rig** (imposed constant translation, 60k steps):
  `⟨Δψ⟩` = +0.0570 (+v) / −0.0581 (−v) / −0.0003 (v=0) / **+0.0002 with depletion disabled** — a symmetric hazard
  plus finite kinetics plus pool depletion gives the predicted signed, direction-locked flux asymmetry.
- **RESULT — Stage A = A2 (target zones narrow binding; NO signed flux bias).** 10 seeds × 6000 steps,
  device-resident, ρ800: `⟨Δψ⟩acc` = −0.0084±0.0079 / +0.0012±0.0167 / +0.0081±0.0097 at alphaPsi 4/6/8 (all ≲1σ,
  sign not even consistent); paired `leadAcc−leadCand` = −0.004±0.009 / −0.002±0.023 / −0.008±0.011 (consistent
  with zero, and NEGATIVE where the mechanism predicts positive); leading attachments 613 vs trailing 626;
  `τnet` ≤1.6σ with the alpha=0 control of OPPOSITE sign; cancellation 67–174 vs 114 azimuth-blind (**no**
  improvement). Engagement/glide healthy (avgBound 7.13→5.89 = 83% retained; glide −3.56→−3.39 within SEM;
  0 invalid/solver) ⇒ NOT A3, NOT A4.
- **What it DID do:** stereospecificity is real — the accepted-azimuth histogram went sharply peaked
  (`[10972 22723 18403 8293 2720 1045 1391 4807]`) where the azimuth-blind arm was flat; and the candidate
  histogram shows the **pool-depletion notch** at registry. Concentrating the azimuth did NOT stop the torques
  cancelling.
- **ROOT CAUSE, measured (the real finding).** `twistRate = 1076 rad/µm` ⇒ **1 nm of axial head motion = 1.08 rad
  of target-zone phase** (helical repeat only 5.84 nm of arc). For heads that are candidates on consecutive steps:
  observed **|ΔΔψ| = 1.15 rad/step vs a deterministic sliding drift of 0.011 rad/step — a factor ~105** — and the
  `twistRate·Δ(bindArc)` term accounts for essentially ALL of it (1.159 of 1.156). Successive attachment attempts
  sample an UNCORRELATED phase, so no leading/trailing asymmetry can survive. **dt-robust the way that matters:
  the ratio gets WORSE at finer dt (88.7 → 204.8), because drift/step ∝ dt while thermal phase jitter ∝ √dt** ⇒
  refining dt cannot recover the mechanism.
- **Stage B NOT ENTERED — gate not met AND separately BLOCKED.** Torque-coverage audit: F9/F10 are identically
  zero here (`j1FMT=0`); the `kbnd·(psi−psiActin)` bind spring is the only angular analogue and is orthogonal with
  no filament reaction ⇒ no double-count. But a registry couple about `uActin` projects onto the motor's
  generalized coordinates as **exactly zero** (`uActin ⊥ eup`), and `bondData[3..5]` (head torque) is never
  consumed in this lineage ⇒ it would be the world-frame torsional anchor the task forbids. Faithful Stage B needs
  a third head rotational DOF inside the frozen canonical `matS2SolveStep`. **Stage C not reached** (no net torque).
- **Regression:** legacy surface fixtures 10/10 PASS with identical numbers (F8 axial torque 1.921e-21 / 7.527e-24);
  canonical explicit-S2 device gate unchanged (`mism=0, binds=11 detach=10, firstDiv=t=4, invalid=0`, GATE PASS).
- **Motion endpoints settled by an independent replicate** (6 seeds x 3000 steps, device-resident): every primary
  null REPRODUCES. **Cumulative turns are NOT a mechanism signal** — the zero-torque baseline (surface OFF ⇒ axial
  torque exactly 0 by construction) gives −0.44±0.25 turns, comparable in magnitude and OPPOSITE in sign to the
  target-zone arms (+0.28±0.22 / +0.60±0.48 / +0.04±0.19 at alpha 4/6/8), and the baseline's sign FLIPS to +0.17 in
  the other campaign; alpha-dependence is non-monotone. **turns/µm is unusable at these durations** (~0.05 µm
  glided ⇒ +16…−26 ± 6–16). **The cancellation ratio Σ|τ|/|Στ| is ill-conditioned** (divides by a net torque
  consistent with zero): the SAME azimuth-blind arm gives 114 in one campaign and 301 in the other ⇒ do not trend
  it (this also qualifies the 7.2 quoted in the prior twirling report).
- **3js:** `threejs_vilfan_tz_{blind,targetzone}` (151 frames) — roll ticks + cross-bridge lines + the local actin
  surface-NORMAL marker + a motor binding-direction marker coloured by the angular mismatch. New:
  `VilfanTargetZoneHarness`, `scripts/run_vilfan_targetzone.sh`. Report:
  `docs/VILFAN_TARGET_ZONE_BINDING_AND_TWIRLING_FINDINGS.md`; logs `RUN_LOGS/vilfan_targetzone/`.

### 2026-07-23 — EXPLICIT-S2 GPU LOWERING "regression" ROOT-CAUSED: a missing `-Dtornado.enable.fma=false` (launch flag, not source)

The twirling report's §18 claim — "the full explicit-S2 gliding device graph does not lower on this machine, a
PRE-EXISTING `matS2SolveStep` PTX fault" — **was WRONG**. Root cause: a **launch-flag regression**. `matS2SolveStep`
FMA-lowers to an `ArithmeticLIRLowerable` NPE on the PTX backend when `tornado.enable.fma` is left at its default
TRUE; every validated device-resident explicit-S2 GPU run in this project disables it. `scripts/run_explicit_twirl.sh`
(and the prior hand-run commands) **omitted `-Dtornado.enable.fma=false`** and used `maxbytecodesize=16384` instead
of the known-good `65536`. **No source, physics, chemistry, S2, dt, or numerics changed.**
- **Known-good baseline:** `scripts/run_singlehead_gpu.sh` (`ExplicitCompleteMatHarness -production-cell`) —
  `-Xmx8G -Dtornado.recover.bailout=false -Dtornado.enable.fma=false -Dtornado.tvm.maxbytecodesize=65536`. (Sibling
  `run_hmm_gpu.sh` uses the same FMA-off + `fullInlining` for the larger dimer solver.)
- **Matrix (clean rebuild, RTX 5070 / driver 595.71.05, JDK 21.0.11, TornadoVM 4.0.1-dev PTX):** isolated solver
  (`-traj`) FMA-off **PASS** (§8 300 steps firstDiv=none); canonical surface-OFF (`-gliding`) FMA-off **PASS**
  (mism=0, binds=11, invalid=0) but FMA-**ON FAIL** (the exact NPE at `matS2SolveStep`/`PTXLIRGenerationPhase`);
  surface-ON full graph FMA-off **PASS** device-resident (200 steps, finite, no fallback). ⇒ interpretation-matrix
  row "fail only with FMA on" = **known FMA lowering defect / environment regression**; NOT the new surface tasks,
  NOT graph composition (the ISOLATED solver flips on the same switch).
- **Fix:** `scripts/run_explicit_twirl.sh` now carries the known-good flags; `ExplicitTwirlGlidingHarness.runEquiv`
  restored to test the FULL surface-ON graph device-resident (plus the isolated-kernel bit-identity).
- **Gates:** G1 surface-OFF device execution PASS (invalid=0, no fallback); G2 scientific identity PASS
  (bind-identity mism=0; the maxΔfil 1.3e-1 from firstDiv t=4 is chaotic float op-order, the documented standard);
  G3 surface-ON PASS (new tasks device-resident; azimuth/steric decisions bit-identical CPU↔GPU); G4 3/3 fresh
  processes identical (no compiler-cache dependence); G5 the SCRIPT propagates the flags (full graph lowers through
  it — impossible with FMA on).
- **Remaining limitation:** the device path requires FMA off (upstream TornadoVM PTX defect), now encoded in all
  launchers. **Twirling report §18 corrected + superseded.** Report:
  `docs/EXPLICIT_S2_GPU_LOWERING_REGRESSION_FINDINGS.md`. **Azimuthal-gate work may safely resume.**

### 2026-07-23 — EXPLICIT-S2 GLIDING port of helical surface binding + TWIRLING probe (noncanonical, default-off; Category D)

Ported the validated off-axis surface-binding drive into the **explicit-s2-l40 single-head DYNAMIC gliding assay**
(`ExplicitCompleteMatHarness`) and asked whether the filament twirls during bind–stroke–release gliding. **Additive
(+106 lines, 0 deletions in `TwoBodyBeamAnalyticGpu`; +48/−3 wiring in `ExplicitCompleteMatHarness`); feature-off +
R=0 byte-identical to canonical; no chemistry/S2/stroke/dt/RNG/CANON_VERSION change.** The port is SMALL because the
explicit gliding step already uses the lumped `CrossBridgeSystem.bondForces` over a full rigid-rod `FilamentStore`
whose roll DOF is integrated every step, and the model is **pure-F8 (align OFF ⇒ no F9/F10 contamination)**.
- **New kernels (both runners):** `matSurfaceAzim` (retain the material azimuth at the FREE→bound transition;
  reference point = **xF8**, audited; reuses the helical scan; KEEPS canonical `bindArc` ⇒ gliding translation
  unchanged; stored UNWRAPPED since consumed via cos/sin — avoids `Math.floor`, which doesn't lower on PTX) +
  `matSurfaceStericPrune` (3D actin-surface 5.5 nm steric, single-thread serial, lowest-id). Bond swapped to
  `bondForcesSurface` (flag-gated). Retained state = `MotorStore.bindAzim` (prototype).
- **Gates:** 10/10 port fixtures PASS (feature-off≡canonical; R=0≡canonical bit-identical; R=3.5 surface radius;
  azimuth material-latched; 3D steric coincident/threshold/opposite-side/lowest-id; off-axis→**net F8 axial torque
  1.9e-21 N·m** vs 7.5e-24 at R=0). **CPU≡GPU device-resident** on the two new kernels (Δboundseg/Δbindazim/Δoccstats
  = 0, `-Dtornado.recover.bailout=false` ⇒ no silent fallback). 0 invalid/solver.
- **Twirl result — Category D (torques cancel).** Per-head off-axis F8 axial torque is REAL (fixture 10, 1.9e-21
  N·m) but the torques **dynamically CANCEL**: the accepted-azimuth histogram is spread across ALL sides of the thin
  filament (`[69 251 149 0 326 78 272 66]`) ⇒ `Σ|τ_i|/|Στ_i| = 7.2`, and the net roll is **NOT robust across
  density** (surface −1.28 vs control −0.55 turns @ ρ120, but surface −0.29 vs control −0.50 @ ρ200 — the ρ120
  "excess" does not replicate). Roll is also **incoherent** (per-segment spread 2.5–3.9 ≫ mean; no roll spring).
  Gliding PRESERVED @ρ120 (−2.28 vs −2.29), ~19% slower @ρ200 (small rotational load); steric near-inert.
- **Best-supported missing pieces:** (1) **no stereospecific azimuthal binding bias** — the gate records the azimuth
  but accepts a head at ANY side ⇒ torques cancel (PRIMARY, H2/H1); off-axis point placement ALONE is insufficient.
  (2) **no roll-coherence spring** (H3). **Next step:** make the bind gate azimuth-dependent (reuse
  `bindNearestAzim`/`bindNearestFalloff`), THEN add `RollSpringSystem` to the explicit filament.
- **Full explicit-S2 gliding DEVICE graph does not lower on this box** — a PRE-EXISTING TornadoVM PTX fault in
  `matS2SolveStep`, reproduced identically by the CANONICAL (surface-off) graph ⇒ unrelated to the port; the campaign
  is CPU (disclosed), equivalence isolated to the new kernels.
- **3js movies:** `threejs_explicit_twirl_{control,surface,surface_steric}` (151 frames) — actin + per-segment
  material-frame roll-tick markers + off-axis bond lines + motors. New: `ExplicitTwirlGlidingHarness`,
  `scripts/run_explicit_twirl.sh`. Report: `docs/EXPLICIT_GLIDING_HELICAL_SURFACE_TWIRLING_FINDINGS.md`.

### 2026-07-23 — CONTINUOUS HELICAL SURFACE BINDING + minimal TWIRLING DRIVE (noncanonical, default-off; Outcome A)

The audit §11-B twirl DRIVE: place the actin-side cross-bridge attachment on the physical filament SURFACE at a
retained MATERIAL azimuth (instead of the centerline), so the existing F8 reaction gains a ‖û_seg torque and
mechanically drives filament twirling — NO new force law, NO artificial torque. Prototyped in the lumped/gliding
lineage + a dedicated harness. **All additive (298 insertions, 0 deletions in existing files) ⇒ every existing path
byte-identical (`run_xbridge` regression unchanged); no canonical/chemistry/dt/RNG/CANON_VERSION change.**
- **Retained state:** `MotorStore.bindAzim` (one scalar/motor, material-frame ψ; never recomputed from world pose;
  default 0 ⇒ byte-identical). **Off-axis bond:** `CrossBridgeSystem.bondForcesSurface`, `xSite = axis +
  Ractin·(cosψ·segY + sinψ·segZ)`; F stays collinear with (xSite−htip) ⇒ the F8 head/seg couple is CLOSED ⇒
  conservation preserved by construction, independent of xSite. R=0 ⇒ byte-identical to `bondForces`. **Bind:**
  `surfaceBindPropose` (reuses the reach predicate + the existing helical scan to pick ψ by best geometric agreement
  with the head bind-tip = F8 anchor) + `surfaceStericResolve` (3D surface-point exclusion, 5.5 nm, single-thread
  serial, deterministic lowest-id, no RNG/grid/site-index). Ractin default = `Constants.radius` = 3.5 nm.
- **Gates:** 28/28 deterministic fixtures PASS (geometry/material-latching under translate/bend/labrotate/roll/
  re-orthogonalize; 3D steric incl. opposite-side accept + same-step conflict; mechanics incl. analytic R·F_tan
  torque, action-reaction + torque closure < 1e-24 N·m, roll-integrator sign, roll-frozen/force-off/symmetry
  controls). **CPU≡GPU** device-resident: bondForcesSurface+gather last-bit (ΔF 4.3e-19 N); surfaceStericResolve
  **bit-identical** decisions (3 accept/1 reject/1 conflict). 0 invalid/solver.
- **Twirl (campaign, CPU):** off-axis bond → measured axial torque → gathered filament torque → nonzero roll rate →
  signed coherent cumulative turns; **R=0 control = exactly 0**; roll spring gives whole-filament (6-seg) coherence;
  Brownian-directed (−0.40±0.23 turns); translation↔rotation coupled (same bonds drive ΣF·û AND ΣT·û). **G8 = A
  (complete mechanical loop demonstrated)**, honestly qualified: the STATIC bed yields a bounded driven-roll
  DISPLACEMENT (~0.1 turn to a spring equilibrium), NOT sustained rotation — sustained many-turn twirling needs the
  dynamic bind/stroke/release cycle (the deferred next step). ~20% dt-sensitivity = documented XB dt-convergence,
  not instability.
- **Canonical port: NOT done (deferred with a concrete map).** The explicit-S2/HMM cross-bridge is a separate physics
  impl + production hot path ⇒ port is a real increment (thread filYVec into the bind gate, add bindAzim, off-axis
  xSite in the explicit bond, roll DOF on the production path, fresh CPU/GPU equiv + per-assay-class sign-off, then
  demonstrate SUSTAINED ω in the dynamic assay). New: `HelicalSurfaceTwirlHarness`, `scripts/run_helical_twirl.sh`.
  Report: `docs/CONTINUOUS_HELICAL_SURFACE_BINDING_AND_TWIRLING_FINDINGS.md`; log `RUN_LOGS/helical_surface_twirl_all.txt`.

### 2026-07-23 — L60 exposed-S2 gliding SENSITIVITY (declared structural study; L40 stays canonical)

Part A refined the freeze docs (Q9 corrected to the real §6 studies; L40 standardized as CONDITIONALLY FROZEN —
GEOMETRY; **demonstrated-vs-predicted split** — beam/single-molecule L-robustness is demonstrated, ensemble-gliding
L-robustness was only *predicted* since production ran only at L40; L40-reference rationale added;
`S2_DOCUMENT_REFINEMENTS.md`). Part B implemented the L60 config **without touching L40**: single-head beam SoA
strides made M-derived (`base = m·(n·W)`, byte-identical n·W=210 at M=4 — **L40 reproduces velProd +6.5604 exactly**),
`-L 60` flag ⇒ M=6 on the **GPU** device path (0 invalid); dimer `ExplicitHmmDimer.TOTAL_NM` made settable ⇒ Ms=5/
NDOF=25 on the dimension-generic **CPU** object solver (the GPU forked-dimer kernel is Ms=3-specialized and correctly
refuses L60). Part C preflight PASS (`-exp4g`): k_ax 105→70 pN/nm, Euler buckle 4.4→2.0 pN, kComp 105→0.68 (buckles),
stroke 7.27→7.26 (L-robust), contour conserved. **Governance divergence surfaced + user-approved:** dimer L60 GPU
needs a new un-validated kernel ⇒ **reduced CPU dimer sensitivity** (4 ρ × 2 seeds × {L40,L60}, 10k steps) while
single-head L60 gets the full GPU grid (13 ρ × 4 seeds, 40k). Sweeps launched device-disclosed
(`L60_GLIDING_SWEEP_RUN_PLAN.md`, `L60_CANONICAL_SENSITIVITY_MANIFEST.json`).
**RESULT — OUTCOME 1 (quantitative rescaling only; the gliding phenotype is ROBUST to exposed S2 length).**
Single-head (52/52 GPU cells, 0 invalid): Vmax 4.77→4.90 (**+2.6 %, negligible**), ρ½ 418→500 (**+20 %**, a modest
recruitment right-shift = L60 recruits ~10–15 % fewer bound heads/density via the softer axial reaction; mechanical
accessibility, not a new kinetic regime), Hill n≈1 both (near-hyperbolic; hyperbolic preferred ΔAIC +56/+62),
saturation preserved, ATP ~12 % lower (tracks bound heads), peak loads higher (compliant-buckling signature). Dimer
(16/16 reduced CPU cells, 0 invalid): **dimer slowdown PRESERVED** (dimer/single ~0.59 at L40, ~0.7–0.8 at L60),
two-head frac ~0.0002 (single-head-bound fork opposition = a Vmax effect, mechanism unchanged), curve right-shifted
like single-head — quantitatively **noise-limited** (4×2×10k CPU + the L60 branch-excursion tail at the canonical
branchEA=0.03, numerically stable 0 invalid/solver; a flagged substep/NDOF=25-GPU follow-up). **Decision: retain L40
canonical; the §4b "predicted" items reclassified DEMONSTRATED (single-head) / SUPPORTED (dimer); L60 = supporting
§6.2 causal-sensitivity result, NOT canonical v3.** Docs: `L60_{S2_MECHANICAL_PREFLIGHT,SINGLE_HEAD_DENSITY_SWEEP,
HMM_DIMER_DENSITY_SWEEP}_FINDINGS.md`, `L40_VS_L60_GLIDING_COMPARISON.md`, `S2_DOCUMENT_REFINEMENTS.md`,
`L60_{GLIDING_CELLS,DENSITY_FITS}.csv`; freeze docs reclassified. **L40 byte-identity preserved; no chemistry/
force-law/gate/branchEA/EA/EI change; L40 not replaced.**

### 2026-07-22 — CANONICAL FREEZE CLOSURE (canon v2): ADP corrected · rigor rupture promoted · GPU per-assay-class production · S2 Gate A

Closed the canonical-model freeze at **`MotorModel.CANON_VERSION = 2`**. No chemistry tuning, no gliding-target fitting,
no broad reruns. Four closures (`docs/canonical_freeze/CANONICAL_FREEZE_CLOSURE_FINDINGS.md` + three companions):
- **ADP corrected (Part A):** the stale "ADP calibration required / `onADP=1000/s` gives rigor>ADP / partial pass"
  blocker is removed everywhere. The ATP-free protocol (`atpOn=0`) restored **ADP > rigor** (1.17× rigor, peak 32.6 ms /
  6.7 pN; G&G ~1.24×/31.7/6.4) with the frozen params recovered stage-resolved — the prior mismatch was a
  protocol/observation-model artifact, **no ADP retuning**. Remaining ADP limitation stated accurately (sequential
  ADP→NONE+rupture vs the experiment's direct ADP-bond rupture; optional direct channel outcompeted, not required).
- **Rigor rupture PROMOTED (Part B):** `RIGOR_RUPTURE_PROMOTION_REGRESSION` passed every check (rigor force-clamp law
  xCatch 1.5/peak ~7 pN; ATP-free ADP preserved; gliding impact +0.33%±1.56% negligible; **legacy-disable byte-identical**
  — `-no-rupture` reproduced the pre-v2 SHA exactly; SM6 unchanged; SM4 selftest PASS; mode-1 default health-clean
  CPU+GPU, 0 invalid/solver). **rupture_mode = 1 is now the canonical production default** in the single-head/HMM-dimer/
  GPU-production paths; `-no-rupture`/`-legacy-disable`/`-rupture-mode 0` = byte-identical legacy; SM4 apparatus keeps
  default OFF but invokes the same `cycleLymnTaylorRigor` explicitly. all-strong-bound (mode 2) stays OPTIONAL. Double-
  counting guard satisfied without recalibration.
- **GPU per-assay-class production (Part C):** replaced the blanket `DEVICE_VALIDATED=false` refusal with
  `ExplicitHmmDimerGpuParams.productionValidated(Backend)`. The validated forked-dimer/explicit-S2 gliding class runs
  device-resident as the **normal canonical path WITHOUT `-gpu-experimental`** (verified); the full experimental
  single-graph timestep + un-ported two-body GPU models **hard-fail** (verified); no silent fallback. Evidence: V1–V8 +
  moving-actin + binding + chemistry bit-identical CPU↔GPU + 0 invalid/solver all cells; no sweep rerun. `runG4d`
  equivalence suite preserved for future kernel changes.
- **S2 length (Part D):** **Gate A** — L = 40 nm canonical reference geometry; exposed contour length CONDITIONALLY
  FROZEN (all main conclusions L-robust across 40–60 nm at the beam/material level); L60 retained as an optional §6.2
  structural sensitivity. EA/EI unchanged (MD-constrained). No new run.
- Regenerated the manifest + CSVs + the 7 freeze docs to canon v2; updated CLAUDE.md's GPU-gate invariant. Code defaults,
  production runners, manifest, and freeze docs now describe the same canonical model with no contradictions.

### 2026-07-22 — RIGOR MECHANICAL-RUPTURE pathway (SM4 campaign): flag-gated, default OFF

New force-dependent mechanical detachment for a BOUND rigor (NUC_NONE) head, physically separate from ATP binding and
the ADP catch-slip. New kernel `NucleotideCycleSystem.cycleLymnTaylorRigor` (byte-copy of cycleLymnTaylor + the pathway;
cycleLymnTaylor UNTOUCHED); competing hazards resolved by a SINGLE-UNIFORM PARTITION of the cycle's existing draw
([0,pAtp)=ATP, [pAtp,pAtp+pRig)=rupture) ⇒ NO event-order bias, ZERO new RNG draws ⇒ flag-off byte-identical by
construction. Params in a DEDICATED `MotorStore.rigorParams` (no ADP sharing) + `ruptureStats` cause counter. Wired in
Sm4/single-head-mat(CPU+GPU TaskGraph)/HMM-dimer(CPU). `-rigor-rupture`, default OFF.
- **Part A (isolated, ATP-free, n=200, both fixtures):** recovers Guo & Guilford 2006 Table-2 rigor catch-slip. fixed-anchor
  k0=146±11, xCatch=1.63±0.16 nm, xSlip=0.51 nm, peak 6.88 pN, χ²/dof=0.05; explicit-s2-l40 k0=172, xCatch=1.54, peak 7.44.
  Two-pathway beats one-path Bell ΔAIC≥461. k0 upward bias = Jensen thermal convexity (Brownian-off→145; dt-halved→136,
  rate dt-invariant). All deliverables (survival/KM/hazard/cause-summary/fit/covariance). Guo-Guilford ambiguities flagged
  (Fig-4A vs Table-2; ⊥-loading vs axial forceDotFil ⇒ shape match, not absolute lifetimes).
- **Part B regression:** SM4 flag-off 280 events BIT-IDENTICAL; motor-regression Gates A–F max|Δ|=0; ADP→NONE bit-identical
  flag ON vs OFF (total ADP life within SEM, 0.5% rupture leakage at 10pN saturating ATP); SM6 structurally independent,
  unchanged; 0 invalid/0 solverFail/0 rate-cap-warnings.
- **Part C gliding (single-head GPU):** rupture is RARE at saturating ATP (<2% of detachments, 3–43/40k-step cell, at ~0pN
  low load — bound NONE is transient ~50µs). When it doesn't fire ON≡OFF bit-identical. Gliding is chaotic/bistable ⇒
  per-seed ΔV is basin scatter (OFF seeds scatter ±3.5–28%); the one non-chaos signal is d1500 (both seeds +4.3/+5.4%,
  |t|=9) — a small SYSTEMATIC ON-faster effect (rupture clears spent post-stroke drag heads). MODEST/MATERIAL boundary.
- **Part D/E — NEGLIGIBLE; blind SM4 study MAY PROCEED.** Seed expansion decisive: the 2-seed d1500 "+4.8% |t|=9" was a
  COINCIDENCE (10-seed → +1.2%±1.5%, |t|=0.78). POOLED over resolved densities (bound>4, n=22 seeds) = +0.33%±1.56% (|t|=0.21,
  indistinguishable from zero); every density |t|<1, within the chaotic envelope; bound change <1.8%. Dimer (CPU arbiter)
  velocity <0.06% (0.000% when no rupture ⇒ ON≡OFF bit-identical). All 4 Negligible criteria met. Docs:
  `RIGOR_RUPTURE_AND_GLIDING_IMPACT_FINDINGS.md`, `docs/matsoa/SM4_RIGOR_MECHANICAL_RUPTURE_FINDINGS.md`. `BoA-v1ref` byte-clean;
  no production default changed. LESSON: chaotic/bistable gliding A/B needs ensemble + paired t over resolved densities.


### 2026-07-21 — EXPLICIT HMM DIMER: LONG-run (0.1 s) GPU density sweep — steady-state curve is plain hyperbolic

A second, independent device-path density dataset at **8× longer simulated time** (40 000 steps × 2.5e-6 = **0.1 s**/cell
vs the first sweep's 12.5 ms) to cut per-seed variance. **52 cells, 13 densities {100,150,200,250,300,400,500,600,700,
750,1000,1500,3000} × 4 seeds, all ok, 0 invalid/0 solveFail.** Separate dir `RUN_LOGS/hmm_density_sweep_long/`
(gitignored data + CSV `density_summary.csv` + `ANALYSIS.md`); report `docs/matsoa/EXPLICIT_HMM_DIMER_GPU_DENSITY_SWEEP_
LONG_FINDINGS.md`. Config IDENTICAL to the short sweep (only `-steps 40000`); added `-outdir`/`-timeout` to the
orchestrator + an explicit `-cells` mode so top-ups pool into one dataset. Ran low-density-first.
- **VARIANCE COLLAPSED:** the 0.1 s window shrank per-seed velProd SD ~5–7× at low ρ (ρ200 SD 0.94→0.17, ρ300 1.45→0.21);
  final SEMs 0.03–0.11 µm/s (n=4 long beats n=8 short).
- **MEANS DROPPED + CURVE RESHAPED:** longer window strips the startup-transient inflation from the LS-slope velocity
  (e.g. ρ200 +1.90→+1.14, ρ400 +2.43→+1.76). **The steady-state density-response is now plain hyperbolic
  (Michaelis–Menten) saturation: vmax 3.40±0.10, ρ½ 363±28, R²=0.985; Hill n=1.27±0.07 adds nothing (ΔR²+0.009).**
  The short sweep's apparent n≈1.9 cooperativity was a finite-window artifact. Saturates at ρ3000 (+2.914), no decline.
- **Direction verified** (user check): positive velProd = −(centroid-x slope) = harness `velFwd` = **pointed-end-leading**
  glide (barbed=+x, so −x drift = pointed-first = correct for plus-end-directed myosin). Confirmed by code trace + the
  negative raw slope / negative net axial displacement in the JSON.
- **Mechanism unchanged, cleaner:** bound heads rise ~linearly (0.86→26.5), lifetime density-invariant (~0.7 ms),
  two-head frac flat (~0.04); vel/boundHead falls 0.69→0.11 (6.3×) ⇒ transport-efficiency ceiling, not a binding ceiling.
- **Health:** the longer window surfaces the seed-intermittent high-gap tail more, at lower ρ (ρ500 s103 73 nm). **ρ3000
  s102 → 24 µm gap / 78 nN — reproduces the documented ρ3000-seed-102 pathology (CPU ~32 149 nm), finite (0 invalid/
  solveFail), R0-recorded; velProd within-spread and excluding it moves the ρ3000 mean <0.05 ⇒ curve robust.**

### 2026-07-21 — EXPLICIT HMM DIMER: definitive GPU-only density sweep (density-response science on the device path)

Ran the 36-cell GPU-device density sweep (9 densities {100,200,400,500,700,750,1000,1500,3000} × seeds {101–104} ×
5000 steps) at the frozen §1 config (branchEA=0.03, D0, dt=2.5e-6, Brownian ON, cull+`solveGuarded` **active-only**
mechanics, rupture R0, scaled-float, persistent-id RNG). **All 36 cells `status=ok`; 0 invalid, 0 solveFail campaign-wide.**
Report `docs/matsoa/EXPLICIT_HMM_DIMER_GPU_DENSITY_SWEEP_FINDINGS.md`; raw `RUN_LOGS/hmm_density_sweep/` (per-cell JSON +
`ANALYSIS.md` + per-cell logs).
- **NEW driver (device-path science; the prior rupture engine returned only 7 health metrics + used DENSE mechanics).**
  `ExplicitHmmDimerGpuValidation.runProductionCell`/`buildProductionGpu` — one density×seed per JVM, active-only mechanics
  per §1, config enforced+printed+**abort-gated**, ~80 observables pulled per step (motion/velocity, binding
  counts/events/lifetimes, fwd/bwd 2nd-head directionality, chemistry occupancy/turnover, gap/branch/F8 health) →
  **atomic JSON** (temp→rename) + `.done`. Orchestrator `scripts/run_hmm_density_sweep.sh` (§3 order, checkpoint/resume,
  progress file, per-cell logs, hang-retry-once-then-stop). Analyzer `scripts/hmm_density_analysis.py` (§6 stats / §7
  hyperbolic+Hill fits / §8 relationships / §9 per-seed high-density health). `DEVICE_VALIDATED` unchanged (false);
  model unmodified; existing paths byte-unaffected (new files/methods only).
- **Density-response = Hill-shaped saturation to a plateau.** Hill vmax=2.95±0.18, ρ½=**163±26**, **n=1.89±0.57**,
  R²=0.905 (beats hyperbolic ΔR²+0.079). velProd rises +0.88 (ρ100) → **peak +3.14 @ρ750**, then **plateaus ~2.6–3.1
  for ρ≥700** (peak→ρ3000 drop 0.30 ≈ 1 SEM ⇒ marginal; **NOT forced as "high-density suppression"** — saturation-to-
  plateau). All velProd positive/productive; ρ3000 +2.84 ≈ CPU-ref +2.85.
- **The mechanism: efficiency decline, NOT attachment saturation.** Bound heads rise ~LINEARLY with ρ (1.1→38; ATPturn
  22→676 tracks it); attachment lifetime density-INVARIANT (~0.68 ms); two-head fraction flat (~0.06). But **vel/boundHead
  collapses ~10×** (0.78→0.075) and **backward 2nd-head binds grow to dominate** (fwd:bwd ~1:1→~1:1.7). ⇒ crowding adds
  internally-opposing (co-bound tug-of-war) heads, not propulsive ones — glide is **transport-efficiency-limited**.
- **Health clean through ρ1500** (maxGap <5.2 nm, ≤66 pN, 0 exc>50). **ρ3000: 1/4 seeds (s101) → 69.4 nm gap / 825 pN**
  (0 >100 nm, 0 invalid/solveFail); recorded, NOT ruptured (R0). **BASIN-sensitive:** this active-only graph puts the
  >50 nm event at ρ3000 **s101**; the prior dense-mechanics spot-check saw it at **s102** (14.3 nm; clean here 4.3 nm) —
  the documented gliding chaotic-bistability / graph-split hazard. Aggregate response is basin-robust; only the rare gap
  tail is seed/basin-intermittent (CPU = arbiter for that rupture-threshold question, deferred).
- **Fixed en route:** an orchestrator shell bug (`progress()` reused the main loop's `d`/`s` without `local` ⇒ clobbered
  the density index ⇒ scrambled/early-exit first attempt; the 13 cells it did finish were valid and reused on resume).
- **STATISTICS TOP-UP (same day, rev f8dffd3 — harness-only, model/kernels byte-unchanged ⇒ physics identical, pooling
  valid).** Added an explicit `-cells "d:s ..."` mode to the orchestrator and ran 32 more cells: seeds 105–108 at
  ρ{200,400,500,700,750,1000} (→ **n=8**) + new densities **ρ300, ρ600** (n=4). **68 cells total, all ok, 0 invalid/
  solveFail.** The n=8 mid-range halved SEMs (ρ500 0.44→0.23, ρ750 0.35→0.20) and **tightened the Hill fit**
  (R² 0.905→0.936; vmax 2.93, ρ½ **160±17**, n 1.89±0.37). **Key update: the marginal n=4 "high-density dip" WASHED OUT
  — the verdict flips to PURE SATURATION (no significant suppression); ρ3000 sits within noise of the ~2.8–3.0 plateau
  (peak ρ750=ρ1000 +2.96).** Efficiency-decline mechanism unchanged and cleaner (vel/boundHead 0.78→0.075 monotonic
  across the full 11-density ladder). Report + JOURNAL updated.

### 2026-07-20 — EXPLICIT HMM DIMER: dimer-compliance vs the dense-mat joint-gap instability — branchEA is the cure, NOT branch bending / fork

Is the double-head mat's joint-gap instability (maxGap up to ~670 nm, `..._GLIDING_DIRECTIONALITY_FINDINGS.md` §7/§9) and
its dt-sensitivity caused by **excessive dimer-specific stiffness**, and does mechanically-reasonable softening remove it
before adding any cross-bridge substep? Report `docs/matsoa/EXPLICIT_HMM_DIMER_COMPLIANCE_SENSITIVITY_FINDINGS.md`.
Controls added to `ExplicitHmmDimer` (`forkKmult` + census helpers) + the dimer harness (`-branchEA/-branchEI/-forkK`,
`-dt`, gap/branch/excursion instrumentation, `-fixtures` F1–F5); all default 1.0 ⇒ **byte-identical** (velRaw −3.553 @
seed101). Single-head/`TwoBodyConverterMotor`/`MotorModel`/shared-S2 UNCHANGED (git: 0 diff; multipliers read only in
`ExplicitHmmDimer`). Density 500 dimers/µm², D0, 5.4 nm exclusion ON, 6 seeds × 5000 steps.
- **Audit:** REFERENCE BRANCH AXIAL STIFFNESS **420 pN/nm** (= EA_SI 4.2e-9 N / lB 10 nm), traced to `d.segKs`; branch
  bending 0.25·EI on the two fork hinges. **DOUBLE-COUNTING: NO.** **`forkK ≡ branchEI` for Ma=1** (branch has NO interior
  bending hinge ⇒ the only branch hinges ARE the two fork hinges) — the new forkK control is degenerate here (needs Ma>1).
- **Trigger: FILAMENT-MOTION — 100% of >10 nm excursions** (0% at second-bind/stroke/detach). Corroborated by the static
  F1–F5 fixtures (actin fixed ⇒ never >2 nm gap / >110 pN): the moving filament drags bound heads through the near-rigid
  420 pN/nm branch (baseline peak branch force **29 171 pN**, ext to 69 nm) ⇒ transient solver excursion (always recovers,
  invalid 0).
- **branchEA is the clean lever.** **branchEA 0.03 (12.6 pN/nm): maxGap 270→11.8 nm (23×), peak branch force 29171→103 pN
  (283×), zero >50 nm excursions, velocity +1.49 (=baseline +1.48), meanBound 4.46, coupling+stroke preserved (7.98 nm),
  D0≈D2 preserved, 0 invalid** — PROMOTE (stiffest that removes the excursions; 0.01 works but softer than needed).
- **branchEI / forkK softening is REJECTED — destabilizing in the MOVING mat** (opposite of the static fixture): halves-to-
  kills the glide (+1.48→+0.23…+0.61) and makes excursions FAR worse (maxGap to 3817 nm, peak force to **1.6e6 pN**) —
  bending is load-bearing (holds a bound head's geometry through the fork; softening ⇒ fork flops, F2 fork opens 54→75°,
  bound-force+coupling collapse). **No combination beats pure branchEA 0.03** (any bending softening re-introduces the flop).
- **dt (§10):** softening makes the gap/force **dt-CONVERGED** (EA0.03 maxGap 8.4→9.3, peakBrF 96→91 at dt/2 vs baseline
  270→64, 29171→1592) and halves the velocity dt-shift (+27%→+13%). **Excessive branch AXIAL stiffness explains the joint-
  gap instability; the residual ~13% velocity dt-shift is the SEPARATE known cross-bridge under-sampling (substep still
  indicated for THAT, not for the gap instability).**
- Movies `threejs_hmm_compliance_{base,ea0.03,ea0.1,ei0.1,comboEA0.1EI0.3}/` (seed 101, ρ500). Single-head control PASS
  (−2.25 µm/s, no joint-gap metric exists — no forked beam). Raw: `RUN_LOGS/hmm_compliance_sensitivity/`.
- **RECOMMENDED: branchEA=0.03 as the mat-dimer default (branchEI/forkK unchanged); then the cross-bridge substep for the
  residual velocity convergence.** NEXT: adopt + re-baseline the density sweep at branchEA 0.03.

### 2026-07-19 — EXPLICIT HMM DIMER: ENSEMBLE GLIDING + directional rules D0/D1/D2 + DOUBLE-HEAD MAT — OUTCOME A (motion supplies the bias)

New `softbox/ExplicitHmmDimerGlidingHarness.java` (`scripts/run_hmm_gliding.sh`): two reciprocal ensemble gliding assays +
a 2D double-head mat, each dimer running the validated production per-head step (`ExplicitHmmDimer.solve` +
bind/chemistry/gather) generalized to N dimers. NO new conformational mechanism (dirMech=0, per task). 5.4 nm
occupancy exclusion ON in every condition. Report `docs/matsoa/EXPLICIT_HMM_DIMER_GLIDING_DIRECTIONALITY_FINDINGS.md`.
`ExplicitHmmDimer.java`/single-head/TwoBodyConverterMotor/MotorModel/viewer UNCHANGED; new files only.
- **Question:** does the explicit HMM dimer glide directionally WITHOUT an imposed rearward second-head rule, and do
  graded (D1 γ=0.25) / hard (D2 veto) rules change assay behavior? **Answer: OUTCOME A.**
- **Assay A (mobile actin, 16 seeds) + Assay B (fixed actin/mobile assembly, 12 seeds):** both glide directed;
  velocity rises with density (A: +0.55→+1.65 µm/s over ρ 2.85→15.2/µm), **D0 ≈ D1 ≈ D2 within CI on velocity/force/
  persistence** at every density — the rule only trims backward binds (D0 45 → D2 0 at ρ15). RECIPROCITY PASS.
- **E3 prescribed-motion control (the clean test):** forward second-head eligible fraction RISES with forward speed
  (0.70 still → 0.76 at −5 µm/s) and COLLAPSES to 0.22 under reverse motion ⇒ relative translation biases the free-head
  search barbed-ward.
- **Event-conditioned:** backward binds are self-filtering — dwell 0.34 vs 1.09 ms (3.2× shorter) and force −2.4 vs
  +1.1 pN (opposing) ⇒ rare, brief, mechanically harmless. No directional rule needed; D1 optional.
- **DOUBLE-HEAD MAT (per jba: dimers/µm², mirror single-head buildS2Mat 3×1 µm lawn, 2µm filament):** established +
  glides pointed-first **−1.59/−2.29/−2.24 µm/s at 500/750/1000 dimers/µm² (meanBound 4.5/6.8/8.0)**, **D0≈D1≈D2
  (Outcome A holds in the mat)**. Two jba-flagged corrections: (1) **random azimuthal orientation** (`rotateDimerZ` —
  each dimer rotated about vertical; per-dimer frame threaded through bind + solve) — was orientationally aligned; (2)
  **active-cull 30→120 nm** — the tight cull froze dimers as the gliding filament reached them + undercounted binding
  (plateau ~120 nm; meanBound 4.2→6.8). Duty now ≈ single-head mat (4.5 vs 4.57), velocity ~2× slower (shared-tail
  coupling) — the earlier "2–4× lower duty" was the cull artifact. Single-head mat STOPPED per jba (mat must be
  double-head). **Health: maxGap up to ~670 nm mat transients (recovers, invalid 0) ⇒ cross-bridge substep needed.**
- **Health:** invalid 0 / solver-fail 0 everywhere; velocity dt-SENSITIVE (+0.58→+0.32 at dt/2 — known explicit
  cross-bridge substep; directional conclusion dt-robust); coupled-tail joint-gap transients up to ~100–230 nm in a
  minority of mat seeds (recovers) ⇒ a cross-bridge substep is the indicated cure before the mat is a quantitative assay.
- Movies: `threejs_hmm_gliding_{A,B}_D{0,1,2}/` (nDim16) + `threejs_hmm_matglide_D0/` (200 dimers/µm²).

### 2026-07-19 — EXPLICIT HMM DIMER: binding-triggered DISTAL-S2 HINGE (fork forward-advance, mech 9) — FAILS (fork can't advance + unstable)

Tested advancing the shared S2–fork junction PAST the bound actin site via a localized distal-S2 hinge that bends
barbed-ward on binding (the lead-lag successor). Report
`docs/matsoa/EXPLICIT_HMM_DIMER_FORWARD_JUNCTION_HINGE_FINDINGS.md`. Mech 9, default OFF; single-head / TwoBodyConverterMotor
/ MotorModel / shared-S2 / viewer UNCHANGED; gates + exclusion fixtures re-pass byte-identically.
- **FAILS the mandatory J1 fork-advance gate — provable + measured.** Two geometric facts: (1) the distal-S2 tangent is
  already PARALLEL to the barbed axis (tS2·bHat = 0.992) — the fork sits at the +x tip of a straight anchored beam, so
  a barbed-ward bend has NO forward room; (2) the fork already sits **21 nm BEHIND the bound site** (baseline
  junctionLead −20.99 nm — the bound head reaches forward to bind). J1: hingeAdvance goes 0 → −0.23 nm (monotonically
  BACKWARD) as φ 0→30°; junctionLead only worsens. Advancing the fork past the site would need +21 nm — impossible by
  bending. J6 internal balance PASS (1.1e-18 pN), so it's geometry, not a bug.
- **Dynamically unstable** when activated (φ20/stiff1 → gap 3126 nm, 297 pN, invalid 3); only φ2/stiff0.02 stays
  near-healthy (gap 3.96 nm) but is inert-to-BACKWARD (8-seed forward fraction 0.30 < C0 0.652; 1/8 seeds gap>10 nm).
- **Verdict: HINGE RESOLVES FORWARD BIAS = NO; READY TO PROMOTE = NO.** Stroke (8.00/7.60) + shared S2 (<0.003%)
  preserved. A forward-junction advance needs a STRUCTURAL geometry change (angle the S2 anchor pointed-ward of the
  fork, or add S2 slack so straightening advances the fork), tested against the same J1 gate; else adopt the C4 γ0.25
  phenomenological penalty. C0/C4/C3 refs unchanged (0.65 / 0.85 / 1.0).
- **New:** mech 9 in `ExplicitHmmDimer` (distal shared hinge below the fork, preferred bend toward bHat, tunable
  stiffness); `ExplicitHmmDimerForwardHarness -hinge` (junctionLead/hingeAdvance metrics + baseline probe + J1 + J6).
  Movies: `_hinge_ctrl`, `_hinge_mech` (inert low-amp), `_hinge_penalty` (C4). **7th directional mechanism tested; all
  fail without a phenomenological rule — the shared-tail-parallel-to-actin architecture fundamentally resists forward
  biasing.**

### 2026-07-19 — EXPLICIT HMM DIMER: AXIAL LEAD-LAG fork (branch-root rest-angle torques, mech 8) — FAILS (no pivot offset + dynamically unstable)

Tested the directional survey's recommended "genuinely different geometry": state-dependent internal rest-angle
torques at the two branch roots to rotate the fork into an AXIAL lead-lag (free branch leads barbed, bound branch lags
pointed), creating a real `axialPivotOffset = dot(pivotFree−pivotBound, bHat)`. Report
`docs/matsoa/EXPLICIT_HMM_DIMER_AXIAL_LEAD_LAG_FINDINGS.md`. Default OFF; single-head / TwoBodyConverterMotor /
MotorModel / shared-S2 / viewer UNCHANGED; gates + exclusion fixtures re-pass byte-identically.
- **DOUBLE FAILURE.** (1) **Mandatory G1 axial-offset test FAILS:** offset ≤0.16 nm, non-monotonic, goes NEGATIVE at
  large φ (−0.55 nm @30°) — target ≥2.5 nm. Root cause (NOT a rotation-axis bug — G2 polarity / G4 mirror / G5 balance
  2.3e-13 pN all PASS): the PREFERRED branch directions are correctly axially offset, but the SETTLED pivots don't
  follow — the bound pivot is pinned by the head's actin anchor + stiff branch stretch (420 pN/nm), and the free branch
  is already near-axial (ceiling ~0.4 nm). (2) **Dynamically UNSTABLE** at every usable amplitude: φ2/stiff0.1 → gap
  8.5 nm; φ20/stiff0.25 → 394 nm; φ8/stiff1.0 → 2846 nm/796 pN/invalid — the activated fork torque destabilises the
  solve.
- **Dynamic comparison (16 seeds):** lead-lag DEGRADES it — fwdFrac 0.667 (C0) → **0.438** (below 0.5), continuous
  shift +1.29 → −1.36 nm (backward). Only C4 γ0.25 (0.867 [0.50,1.00]) and C3 veto (1.0) resolve it.
- **Verdict: AXIAL LEAD-LAG RESOLVES FORWARD BIAS = NO; READY TO PROMOTE = NO.** A rest-angle torque cannot create a
  pivot lead-lag in this pinned/stiff geometry — a genuine one needs a STRUCTURAL change decoupling the bound pivot
  from its anchor (longer/compliant proximal segment or axially-staggered anchor points), tested with the same G1
  gate; else adopt the C4 γ0.25 phenomenological penalty. Stroke (8.00/7.60 nm) + shared S2 (<0.01 nm) preserved.
- **New:** mech 8 in `ExplicitHmmDimer` (forkCant free +φ toward bHat / bound −ratio·φ away + tunable fork stiffness);
  `ExplicitHmmDimerForwardHarness -leadlag` (G1 monotonicity + screen + G2–G5 fixtures) + `-leadcompare`. Movies:
  `_ll_ctrl` (C0), `_ll_mech` (lead-lag, least-unstable), `_ll_penalty` (C4 γ0.25).

### 2026-07-19 — EXPLICIT HMM DIMER: directional-mechanism SURVEY (M1–M6 conformational steering) — NO conformational mechanism resolves the forward bias

Tested whether a polarity-aware, state-dependent conformational rearrangement can steer the free head barbed-ward for
a resolved forward second-head bias WITHOUT a hard veto. **Answer: NO.** Report
`docs/matsoa/EXPLICIT_HMM_DIMER_DIRECTIONAL_MECHANISM_SURVEY.md`. All mechanisms default OFF; single-head model /
`TwoBodyConverterMotor` / `MotorModel` / shared-S2 material / shared viewer UNCHANGED; gates + exclusion fixtures
re-pass byte-identically.
- **Root cause (from the accessibility study):** the symmetric fork splays the heads TRANSVERSELY (Z) ⇒ both pivots
  sit at the SAME x ⇒ both heads project to ~the same material coordinate. A directional mechanism must move the free
  tip to a different (barbed) x.
- **Deterministic survey** (`-survey`, Brownian-off, free-head B forward shift, sign-robust): **M1/M2/M4 fork/branch
  skew ≲0.05 nm** (ineffective — canting a 10 nm branch barely moves the pivot's x) AND dynamically UNSTABLE at useful
  amp (M1b 15° → gap 129 nm, peak 40 pN, invalid 4); **M3 free-converter cant** = only real shift but tops out **+1.66
  nm at an extreme 30°** cant that BREAKS the bind-orientation gate; **M5 shared-S2 bend ~0** (intact S2 rigid —
  correctly preserved, no leverage); **M6 combined ≲0.2 nm** (no synergy). Intrinsic stroke 8.00 nm / head-anchor 7.60
  nm preserved by all; S2 deform <0.01 nm.
- **Dynamic comparison** (`-compare`, 24 seeds × 16000): C0 baseline fwdFrac **0.652** [0.35,0.79]; **M3 DEGRADES it**
  (10° → 0.524, 20° → 0.292 — the canted head rotates into the BACKWARD-site orientation); only phenomenological rules
  resolve it — **C4 graded penalty γ≤0.25 → 0.842 [0.54,1.00] (excludes 0.5)**, C3 hard veto → 1.0. Second-head binding
  preserved (16 fwd binds in every C4/C3 config).
- **Verdict: CONFORMATIONAL MECHANISM RESOLVES FORWARD BIAS = NO; GRADED PENALTY γ0.25 = the least-artificial resolved
  option; HARD VETO not required.** READY TO PROMOTE DIRECTIONAL MODEL: **NO** (keep C0 default). NEXT: a fork/head
  geometry that AXIALLY OFFSETS the two pivots (lead-lag stagger), not a local cant — or adopt C4 γ0.25.
- **Infra:** `ExplicitHmmDimer` directional layer (forkCant/rotToward branch cant, converter cant, shared bend; all
  `dirMech`/`dirAct`-gated, default byte-identical); 3js `-mech*/-rearveto/-rearpen` + activation ramp + C3/C4 bind-gate;
  `ExplicitHmmDimerForwardHarness -survey/-compare`. Movies: `_dir_ctrl` (C0), `_dir_M3` (M3), `_dir_M1` (M1 unstable,
  rejected), `_dir_veto` (C3).

### 2026-07-18 — EXPLICIT HMM DIMER: emergent FORWARD-vs-BACKWARD second-head accessibility (diagnostic; forward bias UNRESOLVED — mechanism needed)

With the 5.4 nm occupancy exclusion enforced, measured whether the CURRENT mechanics (shared tail + fork + stroke +
actin polarity) makes a barbed-ward site more accessible to the free head after the partner binds+strokes. **No forward
gate / preferred sign / processivity / inter-head coordination added** — purely diagnostic. Report
`docs/matsoa/EXPLICIT_HMM_DIMER_FORWARD_ACCESSIBILITY_FINDINGS.md`. Single-head model / `TwoBodyConverterMotor` /
`MotorModel` / shared viewer UNCHANGED; new logging + `-nostroke` + `solve(decoupleFork)` all default-off ⇒ prior paths
byte-unchanged.
- **VERDICT: UNRESOLVED (weak tendency, negligible clean mechanism).** Structural point: occupancy is the ONLY gate
  after geometry ⇒ eligible⟹accepted (acceptance prob ≈1), so any bias lives in the free-head SEARCH distribution, not
  acceptance ⇒ the decisive analyses are event-independent (deterministic maps + continuous search), not rare binds.
- **Deterministic (Brownian-off) accessibility maps:** the partner stroke shifts the free head's equilibrium by only
  **+0.020 nm (coupled)** vs **−0.025 nm (fork-DECOUPLED, pin the fork node)** — the shared tail transmits ~0 directional
  drive; Δsurf over ±5.4/10.8/16.2 nm offsets is symmetric (~−0.04…−0.18 nm), not a forward opening.
- **Dynamic (40 seeds × 16000, 246 ms one-bound exposure, 33 accepted binds/25 seeds):** accepted **forward fraction
  0.667, seed-clustered 95% CI [0.413, 0.780]** (straddles 0.5 ⇒ not resolved); fwd/bwd rate ratio 2× (0.089 vs
  0.045 /ms); continuous free-head search shifts **+1.66 nm** barbed after stroke but the barbed-ward-occupancy fraction
  moves only 0.107→0.129. Target ≥50–100 accepted binds NOT reached (geometry rarely co-binds ≥5.4 nm; gates NOT
  loosened) ⇒ accepted stats underpowered; conclusion rests on the event-independent analyses.
- **Sign + validation:** barbed-end sign convention PASS; polarity-reversal (sign flips with material coord), y-spatial-
  mirror (shift preserved), A/B-relabel (both offsets small) all PASS. Intrinsic converter stroke 8.00 nm preserved
  (head-vs-anchor / head-vs-actin 7.60 nm; occupancy-independent) — the small dynamic assay strokes are filament+tail
  take-up, not a changed motor stroke.
- **Conditions:** normal / stroke-suppressed (`-nostroke`, mechanical stroke off) / controlled-stroke (deterministic) /
  decoupled (fork-pin). READY FOR MECHANISM CHANGE: **YES** — a mixed-nucleotide leading/trailing lever asymmetry that
  re-aims the free head barbed-ward is the candidate (NOT a shorter branch, already ruled out), or extend sampling to
  resolve the 0.67 tendency first.
- **New:** `ExplicitHmmDimerForwardHarness` + `scripts/run_hmm_dimer_forward.sh` (`-maps`/`-natural`). Movies:
  `threejs_hmm_dimer_fwd` (fwd, seed 19), `_bwd` (bwd, seed 2), `_nostroke` (stroke-suppressed control, seed 13).

### 2026-07-18 — EXPLICIT HMM DIMER: same-filament BOUND-SITE OCCUPANCY EXCLUSION (5.4 nm; prerequisite for the forward-bias study)

Added the dimer-specific rule that once one head is bound, the partner may not bind < 5.4 nm (≈ one actin monomer)
away along the SAME filament — symmetric (no barbed/pointed preference; forward bias must EMERGE), a pure VETO after
the geometric gates and before commit (never moves a head). Report
`docs/matsoa/EXPLICIT_HMM_DIMER_SITE_EXCLUSION_FINDINGS.md`. Single-head model / `TwoBodyConverterMotor` / `MotorModel`
/ `ExplicitHmmDimer` / shared viewer UNCHANGED; **default OFF ⇒ every prior harness path byte-unchanged** (OFF
reproduces prior Movie-B: STROKE 6.17/6.92, maxGap 1.954, invalid 0).
- **Continuous MATERIAL coordinate** (`filMatCoordUm`): walks the chain from the pointed terminal via `end2NbrSlot`,
  accumulating segment rest lengths + `bindArc` from e1 (increasing toward barbed) ⇒ correct same-seg / neighbour /
  **across a segment boundary** / anywhere. Veto = same-filament AND `|sCand−sPartner| < 5.4 − 1e-3 nm` (boundary
  INCLUSIVE-allow at 5.4). Different filaments never exclude.
- **8 deterministic fixtures ALL PASS** (same-site/inside REJECT; ±5.4 ALLOW; ±5.5 ALLOW; cross-boundary continuous
  sep = 3.000/6.000 nm; different-filament ALLOW; A/B-swap symmetric; simultaneous conflict → exactly one accepted,
  lower-index tie-break, A/B-swap mirrors, 6 nm apart → both accepted).
- **Control(OFF) vs Test(5.4nm), 5 seeds × 8000:** min two-head site sep **0.116 → 5.405 nm**; **near-site
  double-binds 0** (invariant holds); same-site double binding 0; mean |2nd-bind offset| 2.06 → 5.82 nm. Second-head
  binding preserved-but-reduced (dblFrac 0.037 → 0.015; the α=10°/Lb=10 fork holds heads close so ~94% of proposals
  fall < 5.4 nm and are correctly rejected). Both directions observed (seed 13: fwd +6.48 AND bwd −5.63 nm). Stroke/
  force preserved, 0 invalid, 0 solver failures. **READY FOR FORWARD-BIAS STUDY: YES** (needs more sampling / a
  head-spreading geometry for statistics — accepted ≥5.4 nm binds are rare, n=4).
- **Diagnostics:** per-proposal log (`dimer_bind_proposals.csv`: time, head, partner state, cand/partner filament +
  material coord, signed offset +barbed, abs offset, accept/reject + reason, both nucleotide states, partner
  power-stroked) + 5 new event-CSV columns (`siteSep_nm, signedSecondBindOffset_nm, secondBindDirection,
  occupancyRejectCount, occupancyRejectThisFrame`). Representative `-3js`: `threejs_hmm_dimer_excl/` (seed 13).
- **New:** `ExplicitHmmDimerSiteExclusionHarness` + `scripts/run_hmm_dimer_exclusion.sh`; `-excl <nm>`/`-noexcl` on
  the 3js harness. `-3js ... -excl 5.4` enables it in a movie.

### 2026-07-18 — EXPLICIT HMM DIMER: SHORT-BRANCH study (variable proximal branch length; shorter branch does NOT improve geometry — 10 nm reference stands)

Generalized the forked dimer beam to a **variable proximal branch length** (3/5/6/8/10 nm, shared S2 = 40 − Lb) via
clean **per-segment rest lengths**, and tested whether a shorter, more biologically plausible proximal compliant
region improves the emergent doubly-bound ADP axial geometry toward the ~5.5 nm structural scale. Report
`docs/matsoa/EXPLICIT_HMM_DIMER_SHORT_BRANCH_FINDINGS.md`. Core motor files (`TwoBodyConverterMotor`/`MotorModel`) +
the single-head model + the shared viewer UNMODIFIED. **Reduces byte-identically to the reference at Lb=10** (5 gates
+ dynamic seed-3 bit-for-bit).
- **HEADLINE (honest negative):** a shorter branch does **NOT** improve the geometry. Head-center separation is
  geometrically `≈ Lb × sin α` (pivots at the branch tips) ⇒ shortening shrinks separation ⇒ **lowers** the 3–8 nm
  offset population. **frac(3–8 nm) is highest at Lb=10** (42–54%); **no branch length reaches a mean ADP axial offset
  near 5.5 nm** (all ~1.6–2.6 nm). Stroke preserved (7.58–7.67 nm), preload@5.5 flat (~2.5 pN, branch-independent),
  coupling tightens as branch shortens (0.36→0.65, still moderate). READY TO PROMOTE SHORT-BRANCH: **NO**.
- **Option A vs B feasibility:** Option A (finite branch) statically EXACT at every Lb. Option B (2 nm localized fork)
  numerically fragile AND geometrically limited (a zero-length coincident-pivot element can't create head separation —
  heads carry world-fixed frames). Option A adopted.
- **Numerical health — a PRE-EXISTING dynamic-solver caveat, not short-branch-specific:** static solver exact (gap 0)
  everywhere; the dynamic path has rare seed-dependent large transient joint-gap spikes **present in the byte-identical
  α=0/Lb=10 legacy reference too** (seed 5 → 15.9 nm; one >50 nm transient at 8 seeds). Reported via spike-robust
  median-per-seed gap: soft short branches (EI×0.25, Lb≤8) elevate spikes; **stiffer (EI×0.50) keeps short branches as
  robust as the reference** (medGap ~2 nm, 0 spikes down to Lb=5). 0 NaN/solver failures.
- **Best stable short alternative** (if biological plausibility weighted over the offset metric): **Lb=6 nm, EI×0.50**
  (shared S2 34 nm, stroke 7.64 nm, moderate coupling 0.65, stable) — offered, not promoted.
- **Viewer cleanup (§13/§14, harness-side, shared viewer untouched):** the "translucent grey converter sphere" = the
  **fork node** emitted as a viewer `nodes` entry (r=6 nm at the fork, ~10 nm from the pivots) — now **default-OFF**
  (`-forknode` restores it; anchor kept; fork shown by the beam-cylinder junction). Also fixed a duplicate: the myosin
  `rod` overlapped the branch beam segment → rod emitted **invisible** (beam segment retained). Removal verified in the
  exported JSON (node count 2→1). Browser screenshot tooling declined this session ⇒ matched before/after trajectories
  provided (`threejs_hmm_dimer_beforefork` vs `threejs_hmm_dimer_shortbranch_B`) for the user to capture.
- **New:** `ExplicitHmmDimerShortBranchHarness` + `scripts/run_hmm_dimer_shortbranch.sh` (`-sweep`/`-static`/`-offsets`/
  `-optionb`/`-cell`). Matched movies A (legacy)/B (reference)/C (Lb=6 short), seed 3, 1068 frames each, invalid 0.

### 2026-07-18 — EXPLICIT HMM DIMER: proximal-fork relaxation study (head-coincidence relaxed; α=10°/branchEI×0.25 recommended)

Confirmed the two heads' coincidence in the first dimer movie is PHYSICAL (the zero-rest-angle fork pulls both
branches collinear), quantified it, and added a locally-compliant proximal fork that relaxes it while preserving the
intact shared paired-S2, the ~7.6 nm stroke, coupling, production binding/chemistry, and numerical health. Shared S2
(EA/EI) untouched. Report `docs/matsoa/EXPLICIT_HMM_DIMER_FORK_RELAXATION_FINDINGS.md`. Core motor files
(`TwoBodyConverterMotor`/`MotorModel`) UNMODIFIED; α=0/×1 default byte-stable (5-gate characterization re-passes).
- **Mechanics (`ExplicitHmmDimer`):** configurable DIRECTIONAL fork rest half-angle α (branch A prefers shared-S2
  tangent rotated +α, branch B −α) as a FULL-3D preferred-direction energy term (not a positional constraint / head–head
  spring / repulsion) + independent `branchEI`/`branchEA` multipliers on the two fork hinges + branch segments. Caught+fixed
  a real instability: an in-plane-only (atan2 signed-angle) first cut left zero out-of-plane fork stiffness → beam blow-up;
  the angle-to-preferred-direction term restores 3D stiffness (α=0 reproduces the baseline maxGap 1.585 nm exactly).
- **§1 baseline overlap (α=0):** mean head-center sep 4.7 nm, overlap<9nm 0.92, two-head ADP axial offset 1.8 nm, only 3%
  in the 3–8 nm structural range. `-3js` coords == sim coords (frame writer reads the live nd/xH/xF8 objects).
- **Static fixtures (§7):** detached open = 2α exactly (stable), single-head-pull coupling ratio 0.53, antisym-pull elastic
  (no buckling), controlled two-head axial-offset 0–11 nm smooth preload (~2.5 pN @5.5 nm, <1 kT stored, stable).
- **α×branchEI sweep (5×4, 10 nm branch, 3 seeds × 8000-step production runs, all invalid=0):** α is the separation lever;
  α≥20° over-separates and SUPPRESSES second-head binding (dblFrac→0.01–0.03) ⇒ rejected (§11); branchEI≤0.1 absorbs the
  stroke. **RECOMMENDED α=10°/branchEI×0.25:** overlap 0.92→0.59, detached sep 4.7→8.8 nm (distinct-but-overlapping), two-head
  ADP frac(3–8 nm) 3%→56%, two-head binding PRESERVED (dblFrac 0.05, dwell 0.58 ms), STATIC single-head stroke 7.58 nm
  preserved, coupling present, 0 invalid/failures. NOT default-promoted (selectable via `-alpha 10 -branchei 0.25`).
- **Two comparison movies (seed 3, 40 ms, 1068 frames):** `threejs_hmm_dimer_baseline` (α=0, headSep 5.2/overlap 87%/open 18°)
  vs `threejs_hmm_dimer_relaxed` (α=10 EI×0.25, headSep 8.4/overlap 58%/open 40°, maxDetachedSep 22.4 nm) — identical
  physics/colors, only the fork differs; both READY. New: `ExplicitHmmDimerForkHarness`, `scripts/run_hmm_dimer_fork.sh`.
  Next (flagged): Option-A finer branch length; longer multi-seed runs to tighten frac(3–8 nm).

### 2026-07-18 — EXPLICIT HMM DIMER: dynamic one-dimer `-3js` movie (real actin + PRODUCTION binding/chemistry; all events + READY)

A directly-viewable coded-geometry movie of ONE anchored `explicit-hmm-dimer-s2-l40` on a REAL dynamic actin
filament through the PRODUCTION per-head machinery — search → canonical half-open bind gate (zero margin) →
`cycleLymnTaylor` chemistry (ADP·Pi→ADP power stroke) → `bondForces` → detach → renewed search. NOT hand-authored,
NOT a fixture replay, NOT the fixed-actin spring. New files only; `ExplicitHmmDimer` core + single-head model +
`TwoBodyConverterMotor`/`MotorModel` byte-unchanged. Report `docs/matsoa/EXPLICIT_HMM_DIMER_3JS_FINDINGS.md`.
- **Architecture:** a 2-motor `Glide2D` runs the exact `stepGlideS2` stages (cull, bind gate, chemistry, θ_s cocking,
  placeHead, bondForces, CSR gather, chainForces, z-confine, filament Brownian+integrate+derive); the ONLY swap is the
  two independent `s2SolveM` tail solves → the coupled forked-tail `ExplicitHmmDimer.solve` (shared S2). Per-head
  converter/pivot state bridged into `Glide2D` each step; chemistry-driven θ_s drives the stroke; `forceDotFil`/`forceMag`
  written back for catch-slip. ⇒ binding/chemistry/stroke/detach/filament are 100% production; only the shared-tail is new.
  Added a lateral (y) confine mirroring the z-confine so the visible piece of the µm filament stays in the heads' plane
  (still fully dynamic — integrates/bends/responds to load/full FDT Brownian).
- **Movie (seed 3, 40 ms, 1068 frames @ stride 15):** all events YES — detached search (frame 9), first bind + two-bound
  (46), stroke ADP·Pi→ADP (47), detach (95), then repeated re-engagement (214 bound frames; engaged across all four
  10-ms quartiles). **stroke 6.94/6.72 nm** (≈ the 7.6 nm working stroke), **peak F8 9.04/9.96 pN**, **partner-head
  induced 9.82 nm** through the shared S2 (the HMM coupling), max joint gap 1.585 nm, contour drift 2.121 nm, binding
  discontinuity 3.02 nm = finite force-onset within the 6.35 nm normal per-step motion (binding writes no coordinates),
  **0 invalid arcs, 0 NaN/solver failures. READY FOR USER VISUAL INSPECTION: YES.**
- **Viewer (no change needed):** 2 `myosins` entries (rod=branch, lever=converter, motor=head colored by nucleotide
  state), shared S2 + branches as `motorSeg` segments from the dimer nodes (fork is ONE shared node, not 2 coincident
  motors), fork+anchor as `nodes`, real actin via the actin renderer, F8 bond line when bound — all exported coords are
  exact simulation state. New: `ExplicitHmmDimer3jsHarness`, `scripts/run_hmm_dimer_3js.sh`. Watch:
  `threejs_hmm_dimer/` at `http://localhost:8000/SoftBox/sim_viewer_boa.html`.
  `./scripts/run_hmm_dimer_3js.sh -3js threejs_hmm_dimer -seed 3 -steps 16000 -stride 15 -splay 16 -gap 3.0 -nseg 12`

### 2026-07-18 — EXPLICIT HMM-LIKE MYOSIN DIMER built from the flagship explicit S2 motor (default-off; all 5 gates PASS)

First two-headed HMM-like myosin dimer built from `explicit-s2-l40`. NEW default-off architecture; the single-head
explicit model preserved BYTE-IDENTICAL (git-verified: only new files; `TwoBodyConverterMotor.java`/`MotorModel.java`
UNMODIFIED). CPU-only. Design/audit `docs/matsoa/EXPLICIT_HMM_DIMER_DESIGN.md`; report `docs/matsoa/EXPLICIT_HMM_DIMER_FINDINGS.md`.
- **Archaeology:** two disjoint motor worlds — World A (articulated 3-body `MotorStore`, ALL existing dimer/minifilament
  code) and World B (explicit `TwoBodyConverterMotor`, strictly single-head, no dimer/fork/shared-S2 notion). NO prior
  art for a physical shared tail anywhere (v1 + BoA + explicit): every prior "dimer" is two independent rods + coupling
  springs. ⇒ do NOT reuse any existing dimer class (all assume the obsolete `3m/3m+1/3m+2` articulated layout + `moveC`
  PAIRS springs). Clean new composition instead.
- **S2 audit (decisive):** `EA=4.2e-9 N, EI=7.2e-28 N·m²` already represent the PAIRED S2 coiled coil as one effective
  element (Adamovic–Mijailović–Karplus 2008 = the two-chain S2 subdomain; "free S2 coiled coil" in code; one beam/motor,
  no ×2). ⇒ the dimer's shared paired-S2 region REUSES EA/EI AS-IS, NOT doubled.
- **Topology (forked "Y" beam):** two explicit converter heads (each its own θ_s + pivot + F8, byte-faithful) whose
  pivots tie to a common junction via a SHARED paired-S2 beam forked from the 4G beam. Default: shared Ms=3 (30 nm) +
  branches Ma=Mb=1 (10 nm), splay 25° ⇒ 40 nm per-head path (= single-head L40), most of S2 shared. One coupled Newton
  step over `q={nd[1..NF],φ_A,ψ_A,φ_B,ψ_B}` (n=19): stretch analytic + two F8/converter Gauss–Newton blocks (single-head
  block ×2) implicit; bending+floor explicit (FD-oracle tangent) + node drag. All head↔head coupling flows through the
  shared beam DOF — no inter-rod springs, no atomics.
- **5 gates PASS (CPU):** (1) rest hold — gap 0.000 nm, rest force 0.001 pN; (2) stroke — both heads −7.64 nm/7.87 pN,
  symmetric, fork moves 0.11 nm; (3) single-head equivalence — dimer −7.64 nm/7.87 pN vs single −7.70 nm/7.92 pN (~0.8%
  stiffer, expected — both branches load the shared coiled coil); (4) shared-tail coupling — stroke A ALONE ⇒ head B
  induced Δ0.105 pN + pivot Δ0.101 nm through the shared fork (the new HMM physics); (5) ΣF 1.6e-12 pN self-balanced,
  CPU bit-reproducible. New: `ExplicitHmmDimer`, `ExplicitHmmDimerHarness`, `scripts/run_hmm_dimer.sh`.
- **Deferred (flagged):** GPU device path; MotorModel registry entry (kept out — would touch the exhaustive switches);
  dynamic gliding/walking (isometric only here); branch softening + nonzero fork rest angle (first retuning knobs); viewer.

### 2026-07-18 — CANONICAL ROLLOUT: half-open filament-segment ownership + 50 nm margin removed + quick density sweep

Rolled the validated half-open ownership fix through ALL two-body binding paths, removed the finite 50 nm exclusion,
kept a byte-identical legacy regression mode, and ran a short GPU density sweep. Base commit 5a74e86; `BoA-v1ref`
byte-clean. Report: `docs/matsoa/EXPLICIT_SEGMENT_MARGIN_ROLLOUT_FINDINGS.md`; plot `docs/matsoa/plots/rollout_density_sweep.png`.
- **CENTRALIZED behind one toggle `TwoBodyConverterMotor.LEGACY_OWNERSHIP`** (default false=canonical; `-Dsoftbox.legacyOwnership=true`
  or harness `-legacy`). Canonical = clamped-closest-point nearest-seg (`footC=clamp(foot,−half,half)`) + half-open
  `foot∈[−half,half)` + `bindArc=footC+half∈[0,segLength]` + machine-ε g7 (`BIND_EPS=1e-6`). Rolled into `nearestSeg2D`,
  `gate2D`, 7 g7 sites (`TwoBodyConverterMotor`), `matBindExplicit` (now `bindP[12]` mode, sentinel retired), `MatSoaSlice.matGeomGate`
  (+`packGeomGateParams`), `packExMat`. Interior points BYTE-IDENTICAL; only beyond-end/joint points change.
- **50 nm FINITE MARGIN REMOVED** (canonical ε=1e-6; 50 nm only in deprecated legacy). Framed as a discretization/ownership
  correction (restores continuous filament accessibility), NOT affinity/rate/fit/added-sites.
- **VALIDATION:** (§6.1) LEGACY byte-identical — `-traj` §7 1.3e-8/§8 4.9e-8, `-gliding` §8 mism=0 + §10 binds=9/firstDiv=178
  (exact pre-change). (§6.2/§5.3) CANONICAL — `-gliding` §8 **mism=0** (CPU≡GPU), invalid=0, recruitment↑ (binds 9→11).
  (§5.1) `JointMarginProbe` clean seg→seg handoff (g7ε PASS both sides, F8 continuous, no dead-zone, bends 0–30°).
- **§7 GPU DENSITY SWEEP (legacy vs canonical, ρ100–3000, 2 seeds, 23 min, 0 invalid):** recruitment 1.7–1.9× higher
  ρ200–1500 (meanBound 5.0 vs 2.9 @ρ700, 10.2 vs 5.4 @ρ1500); continuity ≥; **LEFT-SHIFT** (speed ρ400 2.18 vs 1.78);
  **ρ3000 plateau PRESERVED within ~4%** (3.96 vs 4.14 µm/s, occupancy 19.9 vs 11.1 ⇒ left not up). §10 dt: canonical NOT
  worse (bindRate dt→dt/2 +7.7% ≲ legacy +12%, onset F8 p99 flat 7.1, 0 invalid).
- **VERDICT: APPROVE canonical default** (all §11 conditions pass). Legacy kept for regression only; 50 nm deprecated.

### 2026-07-18 — Segment-end binding-margin: provenance + safe removal (`explicit-s2-l40`)

Provenance + zero-margin-safety study. New instrument `JointMarginProbe` (deterministic Brownian-off geometric +
bond-force sweep across one internal actin joint); canonical defaults UNCHANGED; `BoA-v1ref` byte-clean; production
untouched. Report: `docs/matsoa/EXPLICIT_SEGMENT_MARGIN_PROVENANCE_FINDINGS.md`; `RUN_LOGS/binddiag/JOINT_MARGIN_PROBE*.md`.
- **§A PROVENANCE:** the 50 nm exclusion = `g7 bindArc∈(margin,2·half−margin)`, `margin=0.05` a HARD-CODED LOCAL literal
  (not Constants/Tol), introduced in commit **e17b5a4** (2026-07-14, two-body-arc squash) already at 0.05, sole rationale
  the comment "interior material coordinate". **Unique to the two-body arc** — v1 `MyoMotor.checkFilSegCollision`
  (`alpha∈[0,1]`, binds anywhere on [0,L]) and inc-4a `BindingDetectionSystem` have NO such margin. Value 0.05 is an
  underived round buffer (28% of the half-segment). ORIGIN FOUND; rationale intent DIRECT, value UNKNOWN.
- **THE KEY FINDING — the margin MASKS an ownership-handoff gap:** `nearestSeg2D` (min-perp + `|foot|≤half+0.02`,
  first-min tie) keeps a segment owning world points PAST its joint (collinear ⇒ 0 switches over ±20 nm), so
  `bindArc>segLength` there ⇒ **even margin=0 fails g7 at/past the joint**. The 50 nm margin hid this by excluding the
  whole near-joint region. Half-open ownership (`foot∈[−half,half)`) hands off cleanly at the joint.
- **CONTINUITY/DEDUP:** world binding point + global material coord CONTINUOUS across the joint (only segment index
  switches); **F8 force CONTINUOUS across the joint** (world-site based; 4.0012 pN just-left=just-right, bends 0–30°);
  2 foot-interior candidates at the exact joint but argmin picks 1 ⇒ NO double-binding; deterministic ⇒ CPU/GPU identical.
- **§E SEGMENTATION-INVARIANCE (decisive):** ONLY margin=0 is invariant (100% bindable at 1×/2×/4×); **0.05 µm is
  catastrophic (0%/IMPOSSIBLE at ≥2×, since 2·margin>segLength)**; 0.0125 still shrinks with refinement. Zero-margin
  recruitment ∝ filament LENGTH not #joints (one owner per point). Criterion FAVOURS removal.
- **RECOMMENDATION: replace the margin with deterministic half-open ownership + machine-ε (~1e-6 µm), NOT a finite
  buffer.** Minimal patch = tighten `nearestSeg2D` foot test to half-open (the load-bearing fix) + set g7 margin→ε at
  ALL sites (CPU+GPU+mat). **CANONICAL DEFAULT CHANGE: NEEDS MORE WORK** — land the ownership fix first; do NOT zero
  `bindP[10]` alone (leaves the un-handed-off joint dead-zone). Pending approval; defaults unchanged.
- **FIX IMPLEMENTED + RE-VALIDATED (opt-in, default byte-identical):** `matBindExplicit` gains a **negative-margin
  sentinel** (`bindP[10]<0` ⇒ half-open + clamped-closest-point nearest-seg + `bindArc=footC+half` + ε margin; `≥0` ⇒
  exact legacy). Mirrored in `evalGates` + `-halfopen` + `JointMarginProbe`. **Validated:** (a) LEGACY byte-identical —
  `-traj` §7 Δnode 1.3e-8/§8 4.9e-8 PASS, `-gliding` §8 bind-identity mism=0 + §10 exact pre-change numbers; (b) HANDOFF
  clean — probe shows seg5→6 exactly at the joint, g7ε PASS both sides, no dead-zone; (c) **CPU≡GPU bit-identical**
  (half-open glide d400: v=−2.0328, mB=2.141, binds=39 on both); (d) RECRUITMENT default 2.46→margin0 3.89→**half-open
  4.13** bindRate (joint dead-zone closes, loo_inseg 1454→1198), onset F8 p99 flat 7.12, **invalid=0**. `nearestSeg2D`/
  `gate2D`/`MatSoaSlice` NOT yet changed (full rollout = separate step). Adoption (flip default) pending jba go.

### 2026-07-18 — Reach/preload/in-segment binding sensitivity (`explicit-s2-l40`) — the in-segment margin is the clean lever

Follow-on to the resolution study (which found reach + in-segment the recruitment limiters). Diagnostic/calibration
(canonical defaults UNCHANGED). Extended `ExplicitBindDiagHarness`: 3 params `-rbind/-preload/-segmargin` override
`bindP[0]/[4]/[10]` (no duplicated binding logic); `-mode contract` dumps the frozen contract; enriched recruit
(funnel/LOO/onset-torque/XB-extension/propulsive-dragging/continuity/rebind) + a GPU device-resident `-gpu` glide path
for the high-density plateau (bindP uploaded FIRST_EXECUTION — verified). Drivers `binddiag_run_{reach,combo,glide8,dtcheck}.sh`
+ `binddiag_reach_aggregate.py`. `BoA-v1ref` byte-clean; production untouched; **0 invalid / 0 solver-fail across all runs.**
Report: `docs/matsoa/EXPLICIT_BINDING_REACH_SENSITIVITY_FINDINGS.md`; contract `RUN_LOGS/binddiag/CONTRACT.md`.
- **§1 contract:** preload gate `kF8·conDist<2pN ⇔ conDist<2.0nm`; distance gate `conDist<6.5nm` (LOOSER ⇒ redundant).
  Gate `preload` (pre-bind conDist) ≠ realized onset F8 = `myoSpring·(tip−site)` post-cock (~6.3pN); SAME spring
  const (1e-9), different geometry. 12-pN break cap OFF in gliding.
- **DISTANCE = NO-OP** (byte-identical recruitment 2→5nm, both densities; preload always subsumes it).
- **PRELOAD = not a clean lever** (USEFUL-BUT-CHANGES-MECHANICS): loosening gives ≤+13% recruitment (ρ700) / none-or-
  negative (ρ200) BUT every step raises onset F8 (p99 7.1→8.3) + admits worse-geometry binds; tightening cuts recruitment.
- **IN-SEGMENT MARGIN = THE lever** (USEFUL, LOW MECHANICAL COST): 0.05→0.0125µm ⇒ **+57–79% recruitment** (meanBound
  0.77→1.24 ρ200 / 2.85→4.48 ρ700) with **onset F8 p99 UNCHANGED (7.16→7.11)**, continuity ↑, 0 invalid. Recovers
  physically-valid mid-filament sites the discretization end-margin excluded (window 43%→~86% of segment). Sweet spot
  ~0.0125 (margin=0 marginally less stable at ρ200: cont 0.70 vs 0.81 — joint-binding). §7 combos: margin-alone (c1)
  captures the full gain at zero onset-force cost; +preload only adds onset-force cost; distance byte-identical control.
- **§8 density panel (CPU 100-700 + GPU 1500-3000):** candidate **LEFT-SHIFTS** the density-velocity curve (faster +
  higher occupancy + better continuity ρ100-1500; ρ400 −1.94 vs −1.27 µm/s) with the **ρ3000 plateau PRESERVED** (~−4
  µm/s; candidate mB 18.3 vs def 11.6 ⇒ shifts left NOT up — Vmax-limited). **§11 dt:** candidate does NOT worsen
  dt-dependence (bindRate dt→dt/2 −0.4% vs default +12%). dragFrac unchanged.
- **RECOMMENDATION: reduce ONLY the in-segment margin 0.05→~0.0125µm** (single, mechanistically-motivated change; safe
  + beneficial); keep preload/distance. Adoption a separate sanctioned decision; defaults unchanged here.

### 2026-07-17 — Binding-search timestep-resolution + angular-gate sensitivity DIAGNOSTIC (`explicit-s2-l40`)

Diagnostic/calibration study (canonical defaults UNCHANGED). New file only `ExplicitBindDiagHarness` +
`scripts/run_binddiag.sh` + 3 fan-out drivers + `binddiag_aggregate.py`; deterministic CPU runner, byte-faithful to
`stepGlidingCPU` (the UNMODIFIED `matBindExplicit` decision; angular panel only re-parameterizes the existing `bindP`
phi/psi/theta thresholds). density{200,700}×seed{101,202,303}×dt÷{1,2,4} (abc) + 15-setting angular panel (recruit) +
reduced velocity panel (glide). `BoA-v1ref` byte-clean; production untouched; 0 invalid states.
Report: `docs/matsoa/EXPLICIT_BINDING_RESOLUTION_FINDINGS.md`; raw `RUN_LOGS/binddiag/`.
- **HEADLINE — angular gates are NON-binding for recruitment.** Over 2.6e7 eligible motor-steps @ ρ700 the
  leave-one-out sole-failure count is **phi=0, psi=1, theta=4** vs **preload 4679, in-segment 5464**. The limiter is
  **cross-bridge REACH (`preload<2 pN`) + IN-SEGMENT placement** (distance-coupled geometry), NOT orientation. Distance
  gate passes only 0.22 % of eligible steps; preload cuts the survivors ~10× (P=9.9 %); in-segment ~36× (P=2.7 %).
- **Part D1/E — angular panel 0.6×–2.0× (both densities):** bindRate within **±7 % (chaotic noise, non-monotonic)**;
  loosening admits ≈0 new binds (**phi/psi-only byte-identical to default**; theta the only marginally-active gate,
  +2 %). Onset F8 flat **6.2–6.6 pN**, p99 ≤7.2, **0 immediate-detach / 0 solver-fail / 0 invalid at every setting** ⇒
  loosening admits NO mechanically-poor attachments. **Keep phi/psi/theta = 25/25/20.**
- **Part A — typical head step @ production dt ≈ 1.6 nm med / 1.9 rms = 0.63× the 3 nm gate** (p99 ~4 nm); fastest
  coordinate vs its gate = **theta (p99 0.91× of 20°)**. Clamp node ≈0 (sanity ✓). Increments shrink with dt.
- **Part B/F — production dt MINOR-to-MATERIAL undersampling of BIND FLUX (not the search):** reliable measure = actual
  ρ700 bind flux **+12 % dt→dt/2, occupancy +8 %, CONVERGED by dt/2** (dt/4 adds nothing). Substep-interpolation
  missedFraction ~6 % but **dt-invariant** ⇒ partly a linear-path artifact; the substep-only misses are
  preload/in-segment-gated, never angular. Deterministic binding ⇒ every all-pass endpoint binds in 1 step (no
  multi-step near-gate dwell being stepped over). ⇒ **keep production dt for the search;** the ~12 % flux effect belongs
  to the standing **cross-bridge-substep** family (dt/2-resolved), not the geometric gate. **No angular recalibration
  campaign justified** — if recruitment is to rise, target reach/in-segment, not orientation.

### 2026-07-17 — Explicit motor campaign: free-binding throughput + explicit-vs-calibrated cost + density-saturation sweep

Three-phase GPU campaign on the persistent mat (`ExplicitCompleteMatHarness` new modes `-throughput`/`-throughputcal`/
`-sweep`). No physics change; `DEVICE_VALIDATED` stays false; bailout=false/fma=false; **0 invalid across ~90 GPU runs.**
Report: `docs/matsoa/EXPLICIT_CAMPAIGN_FINDINGS.md` (+ per-phase `EXPLICIT_{FREEBINDING_THROUGHPUT,VS_CALIBRATED_COST,
DENSITY_SWEEP}` docs, plots `docs/matsoa/plots/`).
- **A. Genuine free-binding no-cull throughput (GATE PASS):** all motors start unbound (device `matBindExplicit` each
  step), all N solved by `matS2SolveStep`, production residency, timing separated from science. GPU flat 1.87–2.19
  ms/step (launch-floor 1.82 + 0.040/1k; `matS2SolveStep` the sole N-scaling stage 0.51→0.86 ms), CPU linear ⇒
  **speedup 7.6× → 96.6×** (N=600→9000). All assertions hold (`processedMotorCount=N`, no full-state download, no fallback).
- **B. Explicit vs calibrated cost:** CPU **~21×** (flat across N); GPU **1.41×→0.80×** full-graph, **1.15×** Step-10-solve
  only at N=9000 ⇒ **GPU parallelism collapses the explicit penalty from ~21× to ≈1×**. Memory 2160 vs 184 B/motor.
  GPU crossover: explicit N≈600, calibrated N≈2100. (Calibrated default uses serial CSR — the fair comparison is
  solve-only; `-parcsr` closes the full-graph gap.)
- **C. Density-saturation sweep (both models, GPU, matched geometry):** velocity = LS slope of resident centroid·b̂
  (negative = pointed-first). ρ=100–3000 ×3 seeds, +explicit **3500 extension** (jba request; N=10500, no OOM).
  **Explicit plateau ≈ 4.0–4.2 µm/s at ρ≈3000–3500** (−4.205@3000, −4.013@3500, slight turnover; avgBound still climbing
  11→13); **calibrated plateau ≈ 2.9 µm/s by ρ≈2000**; **explicit/calibrated ≈ 1.42×** (Outcome C reproduced — explicit
  binds FEWER motors yet glides faster ⇒ higher per-motor propulsion). GPU d200/700/1500 reproduces the CPU explicit
  subset. **Force-balance decomposition (propulsive/dragging, ATP/µm) scoped as a follow-on** (per-motor port needed).
- **D. Controls:** half-dt (explicit) velocity **dt-robust** (Δ −0.1% @1500, −3.3% @3000; d200 −34.9% is low-occupancy
  sampling noise); **culling a bit-exact semantic no-op** (default vs `-nocull` Δ +0.0%, avgBound identical).
- **Recommendation:** explicit device path READY for throughput/exploration (fast, stable, dt-robust, culling-invariant,
  CPU≡GPU bind-exact); keep `DEVICE_VALIDATED=false` pending (a) a CPU-arbiter velocity cross-check at a plateau density
  (basin-arbiter rule) and (b) the explicit force-balance port. Working tree uncommitted.

### 2026-07-17 — binding "snap" QUANTIFIED (CPU-only side investigation) — NOT a bug

Quantified the viewer-observed filament translation at myosin binding (memory `binding-snap-observation`).
**CPU-only, no GPU/TaskGraph, did not disturb the running explicit density sweep** (`softbox/*.class` never
recompiled — harness built to a scratch classes dir; source archived `RUN_LOGS/binding_snap_cpu/BindingSnapHarness.java.txt`).
**Verdict: `SMALL CONVERGENT PASSIVE ATTACHMENT RELAXATION` — physical, not a coordinate/timestep artifact.**
The discrete bind (`stepGlideS2` L6810 / `matBindExplicit` L461) writes ONLY `boundSeg`+`bindArc` ⇒ **coordinate
discontinuity EXACTLY 0** (fil/beam/head/φ/ψ, both explicit & calibrated); the motion is the finite overdamped
onset of the F8 cross-bridge force relaxing over ~1 ms. **first-step ∝ dt, intercept ≈ 0 (5.6e-17 nm, R²=1.0)**
(the decisive test — a dt-independent jump would show a non-zero intercept); cumulative converges as dt→0
(explicit ~+2.3 nm, ≈0.48× the −5 nm stroke, sign + / backward, robust across a φ±20° orientation sweep 9/9 and
3 natural fixtures). **Onset |F8| ~6–10 pN is NOT bounded by the 2 pN converter-preload gate** (the F8 myoSpring
is stiffer). **Explicit vs calibrated (matched frame):** bind contract + onset + first-step + stroke identical;
the calibrated movable-pivot surrogate's *unloaded-attachment* transient is ~15× larger and geometry-sensitive
(pivot drifts under load) — a fidelity gap (its fit target was LOADED mechanics). In a Brownian run the explicit
~2 nm relaxation sits BELOW the ~16 nm/1 ms thermal wander ⇒ not a dramatic visible event. Method: drove the real
production system methods in real `stepGlideS2` order with bind/chemistry/stroke controlled externally; the one
re-implemented method is a verbatim `s2SolveM`/`supSolveM` copy with the beam-Brownian terms gated (throwaway
diagnostic, identical arithmetic). Report: `docs/matsoa/EXPLICIT_BINDING_SNAP_FINDINGS.md`; CSVs `RUN_LOGS/binding_snap_cpu/`.

### 2026-07-17 — viewer (cosmetic): separate motor-beam radius from Actin radius + optional helical-monomer actin rendering

Two `-3js` viewer additions (`sim_viewer_boa.html`; view-only, no physics/export change). **(1) Motor-beam
radius decoupled from Actin radius.** The two-body explicit/calibrated motor models emit their S2 beam / tail /
anchor / neck-lever through `TwoBodyConverterMotor`'s three `sg()` helpers into the **`segments` channel**, so
the "Actin radius" slider was scaling them (and any other `sg`-emitted cylinder). Each `sg()` segment is now
tagged `"motorSeg":true` (actin is emitted directly → untagged); the viewer picks `motorSegScale` vs
`actinScale` per segment and exposes a new **"Motor beam"** slider. Verified end-to-end (`-exp4g`): actin id 0
`motorSeg:false`, beam ids 1–7 `motorSeg:true`. **LEGACY frames** (written before the tag) are handled by a
viewer radius fallback (`isMotorSegment`): actin is always emitted at `Constants.radius`=0.0035 µm (incl. aged/
gliding), motor beam uses other radii ⇒ untagged segments with r≠0.0035 classify as motor-beam. So existing
frame sets separate correctly on reload without regeneration; the explicit tag wins when present. GlideFrame/GlideFrame2D already used the `myosins` channel
(rod/lever/motor scales) — unaffected. **(2) Helical actin monomer rendering** (`chkHelix` toggle + "Monomer
radius" / "Helix spread" sliders). When on, actin segments (not motor-beam) draw as a two-start helix of monomer
beads instead of a cylinder, faithful to the actin 13/6 genetic helix (v1 Env: 2.75 nm axial rise, π/0.036 rad·
µm⁻¹ pitch, 36 nm crossover, two strands π apart). Per-segment start phase reads an **optional** frame field
`helixPhase` (radians — the pointed-end φ₀ / "initial helical angle" from the azimuthal-binding bookmark,
`docs/AZIMUTHAL_BINDING_READINESS.md`), **default 0** since φ₀ is not yet emitted into frames. Close-up/video
only (120k-bead cap). Only harness change: the `motorSeg` tag on `sg()` (all three writers, byte-identical);
build ok, viewer JS syntax-checked.

### 2026-07-17 — EXPLICIT FREE BINDING ported to the GPU mat — first genuine explicit gliding on device

**Explicit motors now recruit, bind, stroke, and detach entirely on the persistent GPU mat — the first genuine
free-binding explicit gliding trajectory.** Contract finding (§1): explicit binding is DETERMINISTIC (8-gate
AND, no stochastic draw ⇒ no binding RNG, no RNG-stream shift); the "highest-risk" beam-init-at-binding is a
NO-OP (production binds from the current unbound beam state, only boundSeg+bindArc set). New device kernel
`TwoBodyBeamAnalyticGpu.matBindExplicit` (nearest-seg + gate2D + 8-gate over the beam geometry; `@Parallel`,
race-free); chemistry (`cycleLymnTaylor`) + cocking (`matCock`) reused on device. geom2D C/xH/xF8 depend only
on phi/psi (not thetaS) ⇒ one `matBeamGeom` serves both the bind gate and the mechanics. **§8 one-step replay:
device matBindExplicit ≡ production geom2D+nearestSeg2D+gate2D+8-gate EXACTLY (0/600 mismatches).** **§10
low-density gliding (N=600, density 200, 2000 steps): 9 binds / 8 detaches / 0 invalid; CPU-runner vs GPU
bit-close 178 steps then chaotic float-FMA (Lyapunov) decorrelation** — the CLAUDE.md gliding standard
(aggregate, not stepwise; no t=0 semantic divergence). 23-task device graph (matBeamGeom → matBindExplicit →
chem → cock → placeHead → mechanics); `mot.boundSeg` single source; device-resident; no host bind loop; no
silent fallback. No physics/salt/chemistry/solver change; DEVICE_VALIDATED false. Harness
`ExplicitCompleteMatHarness -gliding`; report `docs/matsoa/EXPLICIT_FREEBINDING_FINDINGS.md`. **NEXT:**
multi-seed three-density smoke + ensemble promotion gate (+ optional binding-snap diagnostics + production
culling via the validated matCull).

### 2026-07-17 — EXPLICIT complete-mat: stroke/detach/recoil + NO-CULL throughput — GPU up to 61× CPU-analytic

Two goals of the "free-binding gliding + throughput" increment delivered; the free-binding device port
(remaining) is scoped next. **Stroke/detach/recoil (§2):** the canonical relax→stroke(θ_s −30→+30)→hold→detach
→recoil sequence driven through the FULL shared coupling (real cross-bridge to a filament segment); CPU-runner
vs GPU agree (**maxΔnode 2.8e-8 µm**); stroke −0.9 nm / 11.5 pN peak on a reachable bound motor (smaller than
the isolated −7.7 nm because the filament absorbs the stroke — gate is CPU/GPU agreement, met). **No-cull
throughput (§8–§12):** culling disabled (all N processed by matS2SolveStep every step; CPU==GPU processed=N;
binding GATES unchanged — only the active-set shortcut removed), production-residency GPU graph (548 B up /
64 B down; no validation downloads in the timed interval), warm 150 + 300×3 reps median. **GPU is nearly flat
(~1.6–1.75 ms/step) while CPU scales linearly ⇒ speedup grows: 7.3× (N=600) / 30.3× (N=2100) / 61.4× (N=4500),
0 invalid.** matS2SolveStep (14-DOF beam solve) dominates the device kernel (0.51→0.61 ms of ~0.66–0.80 ms).
§12: ≥10× ⇒ routine explicit validation studies; GPU 0.15 s gliding @ N=4500 ≈ 1.8 min (CPU ≈ 1.9 h). New:
`ExplicitCompleteMatHarness -stroke`/`-bench` + production-residency graph flag. Report
`docs/matsoa/EXPLICIT_THROUGHPUT_FINDINGS.md`, `RUN_LOGS/explicit_completemat/COMPLETEMAT_BENCH.{md,csv}`.
No physics/salt/chemistry/solver change; DEVICE_VALIDATED false (promotion deferred). **NEXT:** port the
free-binding device stages (geom/nearest/gate/stochastic-bind over the beam geometry) → free-binding replay
gate → low-density gliding → three-density smoke → ensemble promotion gate.

### 2026-07-17 — EXPLICIT complete-mat: full graph composed, one pre-bound motor advances 300 steps GPU≡CPU (§5–§8, primary goal met)

**The complete explicit mat graph runs device-resident and one pre-bound explicit motor advances through ALL
shared GPU stages for 300 timesteps with CPU/GPU agreement — the increment's primary goal.** §7 one complete
step (18 stages: matBeamGeom → matPlaceHeadExplicit → bondForces → parallel CSR → segGather → chain → zconf →
brownian → integrate → orthoY → derive → matS2SolveStep → parallel reduce), GPU vs CPU-runner **maxΔnode
1.26e-8 µm** (Δbond 2.6e-18, ΔforceDotFil 0.0, ΔfilCoord 9.3e-10, ΔredOut 5.2e-11) — bit-faithful. §8 300-step
quiet trajectory: **max Δnode 4.9e-8 µm, NO divergence (bit-close throughout), bound count CPU=GPU=1**. Brownian
on (RNG matches). Device residency: beam SoA (nodes/sys) + frame/params + filament/body FIRST_EXECUTION resident;
per step only small counters up (the `-traj` run also downloads state for the CPU compare = validation reads;
production keeps redOut only). No calibrated substitution, no host per-motor mechanics loop, no silent fallback.
Controlled setup per the task: pre-bound single motor, binding disabled, chemistry fixed. The free-binding
cull/gate/chemistry stages (for actual gliding) are the next increment. Harness `ExplicitCompleteMatHarness -traj`;
reports `docs/matsoa/EXPLICIT_COMPLETEMAT_FINDINGS.md`, `RUN_LOGS/explicit_completemat/COMPLETEMAT_TRAJ.md`.

Prerequisites (§5/§6, same increment): the two new device stages the full graph needs, built + validated first.
`TwoBodyBeamAnalyticGpu.matBeamGeom` (device `geom2D` — beam-derived C/xH/xF8) + `matPlaceHeadExplicit` (device
`placeHead2D` — head sub-body at xH, uVec=normalize(xF8−xH), yVec=perp3) LOWER to PTX; CPU-mirror reproduces
production geom2D/placeHead2D **exactly (0.0 µm)**; GPU vs CPU-mirror 1.9e-7 (float body pose). **Key gotcha:**
the explicit `outGeom` layout ([3N]=xH,[6N]=xF8) is OPPOSITE the calibrated `matPlaceHead` ([3N]=xF8,[6N]=xH) ⇒
a distinct explicit kernel is required. §6: the device head pose fed into the SHARED byte-unchanged `bondForces`
gives bit-identical `bondData` (max|Δ| **2.6e-18**) — the F8h `matS2SolveStep` consumes matches production, no
dropped/duplicated force. Harness `ExplicitCompleteMatHarness`; report `docs/matsoa/EXPLICIT_COMPLETEMAT_FINDINGS.md`.
No physics/salt/chemistry/solver change; DEVICE_VALIDATED false; new files only.
**NEXT (§7–§11, unblocked):** compose the full explicit graph (calibrated `buildTrajGraph` with 3 stages swapped
+ matBeamGeom) over the explicit SoA + MotorStore body + FilamentStore → one-step CPU-vs-GPU vs `stepGlideS2`
(pre-bound) → multi-step quiet trajectory → stroke/detach/recoil → residency + N=1 timing.

### 2026-07-17 — EXPLICIT coupled gliding Stage-10 `matS2SolveStep` LOWERS + one-step-validated (the flagged risk RESOLVED)

The production gliding-coupled explicit Step-7 is ported to a device kernel that LOWERS to PTX — the central
uncertainty ("matS2Solve may not lower even flattened") is resolved. `TwoBodyBeamAnalyticGpu.matS2SolveStep` =
the validated `beamRelaxAnalytic` assembly (canonical `ExplicitBeamAnalytic` residual+Hessian — NO second
derivative impl) for ONE implicit Newton step, PLUS the mat Brownian forcing at salts 0x4811/0x4841/0x4842+m·7919
(via `brownTorqueD`, the 64-bit long wang-hash already proven to lower inside `matStep7`), PLUS the
`forceDotFil`/`forceMag` reaction writeback — a faithful port of `TwoBodyConverterMotor.s2SolveM`. F8h comes from
the shared `bondData` when `boundSeg≥0`. No beam energy/topology/params/converter/chemistry/binding/convergence/
salt change; DEVICE_VALIDATED false; no silent fallback (bailout=false, enable.fma=false). New files only
(`ExplicitMatSolveHarness`, `matS2SolveStep`+`brownTorqueD`); MatSoaSlice/production untouched.

**§1–§6 PASS** (harness `ExplicitMatSolveHarness`, on the REAL `buildS2Mat` gliding mat): §1 contract frozen
(`docs/matsoa/EXPLICIT_MATS2SOLVE_CONTRACT.md`); §2/§3 kernel + flat explicit mat SoA (no double[][], no
per-step alloc); §5 isolated lowering probe LOWERS + EXECUTES on 5 states (relaxed/high-axial/bend/taut/
post-stroke), 0 NaN/Inf; §6 one-step gate — CPU-mirror vs production `s2SolveM` = **1.1e-9 µm** (FP op-order,
Brownian ON ⇒ the mat-salt RNG stream matches to fp), GPU vs CPU-mirror = **9.3e-10 µm** (bit-faithful), Δphi/
Δpsi ~1e-15, forceDotFil/forceMag exact, 0 solver failures. A harness bug (perturbation moved the pivot node M,
breaking `nd[M]=A[m]`) surfaced + fixed — not a kernel issue. Report `docs/matsoa/EXPLICIT_MATS2SOLVE_FINDINGS.md`.
**NEXT (§7–§13, unblocked):** wire `matS2SolveStep` into `MatSoaSlice` (build-time dispatch calibrated vs
explicit) + the explicit mat SoA + a device `placeHead2D` (head body pose from the beam geom for `bondForces`) →
pre-bound single motor in the complete mat → stroke/recoil → short low-density gliding → smoke/throughput.

### 2026-07-17 — EXPLICIT single-head device-resident vertical slice — BUILT + VALIDATED (persistent beam SoA + dynamic trajectory on GPU)

The smallest complete explicit device-resident slice: persistent explicit beam SoA + build-time explicit
Step-7 dispatch + one validated dynamic single-head trajectory that stays on the GPU across 400 timesteps.
Reuses the VALIDATED analytic beam kernel `TwoBodyBeamAnalyticGpu.beamRelaxAnalytic` (NO second solver) with
**maxIt=1 per timestep = one production `s2Solve` implicit Newton step** (the beam relaxes over many steps ⇒
faithful drag-limited dynamics), + a NEW device reduction `beamObserve` (exact flat replica of
`ExplicitBeamAnalytic.{stretch,bend,floor}Energy` via device `dacos`) so the beam state NEVER leaves the
device to produce energy/contour observables. Trajectory = relax → stroke (θ_s −30°→+30°, the canonical
converter swing) → hold → detach (couple→0) → recoil, with the cross-bridge as a spring to a FIXED actin site
(imposed filament geometry; `F8h = couple·kF8·(xActin−xF8)` = the same F8h `bondForces` feeds `s2Solve`).
No beam energy/topology/params/F8-converter/convergence change; `DEVICE_VALIDATED` false; no silent fallback
(`-Dtornado.recover.bailout=false -Dtornado.enable.fma=false`). New files only (`ExplicitSingleHeadHarness`,
`beamObserve`, `scripts/run_explicit_singlehead.sh`); MatSoaSlice/production untouched; `BoA-v1ref` byte-clean.

**All §1–§10 gates PASS:** §2 SoA 2232 B/motor (flat, no double[][], no per-step alloc; N=1/600/2100/4500 =
2.2 KB/1.28/4.47/9.58 MiB); §3 CPU→device init EXACT on the 6 ICs (prestroke_adppi/poststroke_adp/high_axial/
bend/taut/mixed — nodes/q/frame/F8h Δ=0); §4 dispatch (explicit graph = relax+observe only, never calibrated,
unsupported request fails clearly); §5 lowering probe LOWERS (GPU vs CPU-mirror Δnode=1.1e-11 µm); §6
relaxation gate GPU-vs-FD **9.1e-9 µm**, 0 class changes, 0 new failures (shares the CPU-FD basin); §7/§8
unloaded trajectory **−7.70 nm working stroke, 7.92 pN peak force**, GPU-vs-CPU-analytic continuous 2.3e-6
(head disp/force), totalE bit-identical (1e-22 J), **solver-status mismatches=0** (the 2 bendDom-flag flips
are classification-boundary noise at stroke onset where both energies ~0 and the head disp agrees to 1e-6 nm);
§9 loaded (4 pN resist) effective stiffness ≈1.00 pN/nm, 0 failures; §10 residency CONFIRMED — nodes/sys
FIRST_EXECUTION never downloaded, **320 B in / 232 B out per step**, no host per-motor loop, no fallback.
Report `docs/matsoa/EXPLICIT_SINGLEHEAD_FINDINGS.md`; status `docs/matsoa/EXPLICIT_DEVICE_STATUS.md`.
**NEXT:** explicit GLIDING = the `matS2Solve` coupled Stage-10 mat port into `MatSoaSlice` (re-probe lowering
in isolation first; fallback = calibrated-GPU + explicit-Step-10-CPU).

### 2026-07-17 — MAT-SOA GPU: shared serial bottlenecks REMOVED (parallel CSR + parallel reduction), bit-identical, +49 % wall @N=9000; explicit beam kernel device-status re-confirmed

Priority 1 (remove the shared serial GPU bottlenecks) DONE + validated on the device-resident calibrated
mat-SoA path. Parts A–E in `MatSoaSlice` (only file changed; parallel paths opt-in via `-parcsr`/`-parreduce`/
`-paropt`; serial default byte-identical; no physics/param/RNG/chemistry/binding change; `DEVICE_VALIDATED`
stays false). **A (`-baseline`):** froze the double-device baseline; confirmed the target at N=9000 EXACTLY —
`matReduce` 43.7 % / `csrScatter` 22.4 % / `csrHist` 22.4 % (88.5 % in three single-thread-over-N kernels; box
3.0 µm² ⇒ N=600/2100/4500/9000, nSeg=12 const). Structural: wall ≫ device-kernel (20-launch floor) ⇒ the win
grows with N. **B (`-csranalyze`):** SURPRISE — the CSR (`boundSeg`→segment, nSeg=12) is *slowly changing*
(82–98 % no-change steps; ~0.2 assignments/step at N=9000); the serial cost is the loop-over-all-N, not the
change rate ⇒ **C2 (parallel device rebuild)** chosen (a host-cache would need a per-step boundSeg round-trip,
breaking residency). **C (`-parcsr`, C3 `-csrgate`):** wired the validated atomic-free counting-sort
`csrChunk*`; parallel CSR ≡ serial EXACTLY on every topology (empty/full/one-per-bin/endpoints/random/
N=9000-6368-bound/60 rapidly-changing) — exact offsets/membership, no drop/dup, bit-identical `segGather`.
**D (`-parreduce`, D4 `-redgate`):** hierarchical `matReduceBlocks`/`matReduceFinal` (block-partial + cheap
final over ~N/128 partials + nSeg-only COM); integer totals EXACT, COM bit-identical, Σload bit-identical
(incl. cancellation-dominated, NaN-in-unbound-excluded). **E (`-partE`) throughput:** paropt device-kernel
N=9000 **1.931→0.313 ms (6.2×; csrGroup 13×, reduceGroup 21×)**; wall **+20.8 / +32.4 / +49.3 %** at
N=2100/4500/9000 (−6.9 % at N=600 = +3-task launch floor, below the target regime). No observable regression:
CPU serial ≡ CPU paropt **BIT-IDENTICAL** (redOut/boundSeg/coord Δ=0, 500 steps); GPU-paropt vs CPU-paropt
**t=0 IDENTICAL** (only the same float-FMA decorrelation as serial). Report:
`docs/matsoa/SERIAL_BOTTLENECK_REMOVAL_FINDINGS.md`; CSVs in `RUN_LOGS/matsoa/`.

Priority 2 (integrate explicit into the persistent device path): the gating risk is RESOLVED. The isolated
analytic explicit beam GPU kernel (`TwoBodyBeamAnalyticGpu.beamRelaxAnalytic`) re-confirmed lowering +
validation in the current tree (GPU vs CPU-mirror Δ=0.0; C3 gate GPU-vs-CPU-analytic 2.5e-9 µm / vs-FD
9.1e-9 µm; 0 failures; ≈70× CPU-analytic; `-Dtornado.enable.fma=false` required) — satisfies the crux of
F4/G1/G3 (single-head bound relaxation). REMAINING (bounded next increment): F1–F3 explicit SoA + init +
build-time dispatch into the mat, the `matS2Solve` gliding-coupling Stage-10 port (re-probe lowering in
isolation FIRST; fallback = calibrated GPU + explicit-Step-10 CPU), G2 dynamic single-head, H explicit
gliding. Status/promotion: `docs/matsoa/EXPLICIT_DEVICE_STATUS.md`. **Part J:** `CALIBRATED DOUBLE GPU
VALIDATED BUT NOT PROMOTED`; `EXPLICIT GPU VALIDATED FOR SINGLE-HEAD TRAP ONLY`; **LARGE-SCALE STUDIES: NOT
READY** (explicit not yet end-to-end on device). NEXT BOTTLENECK: `matStep7` (FP64 5-DOF solve, now the top
device kernel) + the ~20-launch wall floor.

### 2026-07-16 — EXPLICIT CPU ANALYTIC SOLVER PROMOTED: wired into production gliding behind explicitSolver=fd|analytic, FD≡analytic validated, analytic made default (~7× CPU)

Wires the validated analytic explicit-S2 beam solver into the PRODUCTION CPU explicit steppers, validates FD-vs-analytic equivalence IN the gliding loop, and (all gates passing) makes analytic the CPU default with FD retained as the permanent oracle. Branch `explicit-analytic-production`. NO change to model ID / beam energy / residual / constraints / chemistry / binding / parameters. Report: `docs/explprod/EXPLICIT_ANALYTIC_PRODUCTION_FINDINGS.md`; logs `RUN_LOGS/explprod/`.

- **1.1 wiring (3 files + 1 test):** `TwoBodyConverterMotor.ExplicitSolver{FD,ANALYTIC}` + `explicitSolver` static. In `s2Solve` (single) AND `s2SolveM` (mat/gliding via `stepGlideS2`) ONLY the beam tangent branches: ANALYTIC = `ExplicitBeamAnalytic.beamTangentFree(...)` (exact energy Hessian), FD = frozen nested central diff. Residual/drag/F8/Brownian-salts+order/solveLin/apply/re-pin/endpoint-extraction/load-classification byte-IDENTICAL. `ExplicitBeamAnalytic.beamTangentFree` refactored to a **param-based single implementation** (Cmot overload delegates) ⇒ **no duplicated analytic code** (derivative gate reproduces exact pre-refactor numbers). `-explicitsolver fd|analytic` CLI pre-scan.
- **1.2 failure semantics preserved** (single Newton step/timestep, solveLin, finite-break, taut classification, forceDotFil/forceMag) — nothing improved/simplified.
- **1.3 gliding validation — FD≡ANALYTIC to displayed precision** (matched seeds, identical IC/RNG) at ρ=200/700/1500 µm⁻² × prod+half dt: velocity (−1.406/−3.074/−4.732 prod), avgBound, continuity, handoff, pDirected, transWander, **load-bearing/bending fraction (68/68/68% prod, 63/62/61% half) all identical**; ATP to ~1e-4; largest divergence 1e-3 (d1500-half aggregate LB 8.328 vs 8.327). 0 new failures, no basin mismatch, no systematic bias, bending-dominated population preserved. Deep 5110-config gate: FD_REPLICA≡s2Solve Δ=0, 0 basin mismatches, bending FD 464=AN 464 — PASS.
- **1.4 throughput:** isolated beam solve ×9.23 (70.0→7.6µs), full step ×7.96 (59.3→7.5µs), **gliding ×6.67/×7.05/×6.91** (wall s/sim-s at ρ=200/700/1500). Iteration count unchanged; 0 failures.
- **1.5 PROMOTED — analytic is the CPU default; FD retained as the permanent oracle** (`-explicitsolver fd`). Regression `ExplicitFdRegressionTest` PASS (FD selectable; FD s2Solve ≡ FD_REPLICA **max|Δ|=0** ⇒ FD branch byte-unchanged; selector round-trips; analytic 0 new failures). Post-flip: derivative gate identical, motor-regression A–F PASS (GateE stroke 7.27 unchanged, GateF serialize/restart), default gliding confirmed analytic (wall 389 vs FD 2170). **Committed on the branch for review before main.**
```
./scripts/run_lasertrap.sh -motor explicit-s2-l40 -glide      # now ANALYTIC by default (~7× faster)
./scripts/run_lasertrap.sh -motor explicit-s2-l40 -glide -explicitsolver fd   # the retained FD oracle
java softbox.ExplicitFdRegressionTest                          # 1.5 FD-availability regression
```

### 2026-07-16 — PART C: the analytic explicit-S2 beam GPU kernel LOWERS to PTX + runs on the RTX 5070 (≈70× CPU-analytic / ≈900× CPU-FD, batched)

The study's central question answered: **YES — with the nested-FD helper gone, the analytic explicit beam kernel LOWERS to PTX and executes on device**, bit-faithful to the CPU analytic solver. No beam physics/energy/topology/params changed; FD stays production default + physical oracle; `DEVICE_VALIDATED` NOT flipped; new files only; `BoA-v1ref` byte-clean. Report: `docs/explicit_jac/GPU_KERNEL_FINDINGS.md`; logs `RUN_LOGS/explicit_jac/gpu_{cpuvalidate,probe,gate,bench}.txt`.

- **C1 flat kernel** (`TwoBodyBeamAnalyticGpu.beamRelaxAnalytic`): per-thread beam relaxation (analytic residual + exact energy Hessian + flat 14×14 Gauss–Jordan), NO `double[][]`/`new`, per-thread flat `DoubleArray sys` scratch, runtime-bound loops, small helpers, device-safe `accurateAcos` (Math.acos doesn't lower), explicit convergence+singular flags. "One method, two runners" ⇒ CPU mirror bit-faithful. **Bug found+fixed via assembly-diff (`-debugasm`): fixed-node row sentinel `-1` aliased onto node-1 (`-1+p`=0,1 passed the r≥0 guard) ⇒ spurious cross-coupling; fixed with a large-negative sentinel.** Post-fix flat assembly ≡ `ExplicitBeamSolver.assemble` to ΔF~1e-24/ΔK~1e-15; full relax ≡ CPU-FULLY_ANALYTIC to 4.3e-14 µm.
- **C2 lowering probe (headline):** first attempt FAILED — but NOT node-count: PTX backend NPE in `PTXFMANode.generate` (a TornadoVM FMA-lowering bug; docs warn `tornado.enable.fma` "may cause issues"). **Fixed by a FLAG not an equation:** `-Dtornado.enable.fma=false`. Then **LOWERS + EXECUTES: YES**, status=0, finite, **GPU≡CPU-mirror bit-identical (Δ=0)**. Confirms: removing the nested FD collapses below the 600-node inline cap the FD `explicitBeamStep` (973 nodes) violated.
- **C3 device fixture gate** (10 golden fixtures, CPU-FD/CPU-analytic/GPU-analytic): GPU vs CPU-analytic ≤2.5e-9 µm (7/10 bit-identical; 2 soft-mode 800-iter fixtures ~2.5e-9 float op-ordering), GPU vs CPU-FD ≤9.1e-9 µm (enRel ≤1.2e-4, contourΔ ≤2.6e-8), **0 failures**, iteration counts match CPU — B4 converged-state-equivalence carries to device.
- **C4 microbench (solves/s; solve=full relaxation):** CPU-FD ~26 → CPU-analytic ~334 (**×12.8**) → GPU-analytic **473→23205** across batch 128→65536. At 65536: **×69 vs CPU-analytic, ×892 vs CPU-FD**, 0 failures, ~35 avg iters/solve (soft-mode tail to the 800 cap), scaling ×49 with batch (FP64 ~1/64 FP32 on the consumer RTX 5070 = the ceiling). **Isolated beam-solve GPU speedup class: ≥10× (≈70× vs CPU-analytic).**
- **C5-full/C6 GATED (honest):** the full `stepGlideS2` gliding loop is host-sequential with the same **mat-SoA blocker Part A found** (per-motor host `double[][]`, host-scalar cull/gate/bind) ⇒ end-to-end explicit gliding on device needs a separate mat-SoA increment, NOT buildable here. Isolated beam solve (C4) is the achievable, meaningful measurement; **projection: once the mat is SoA the beam solve stops being the bottleneck (was dominant per-motor cost AND the non-lowering kernel), now ~70× faster batched device-resident, end-to-end bounded by the lighter cull/gate/bind stages.**
- **Planner note:** `-Dtornado.enable.fma=false` is REQUIRED for this kernel on PTX (default FMA phase NPEs); it also tightens CPU↔GPU agreement.
```
./scripts/run_explicitgpu.sh -cpuvalidate    # CPU mirror ≡ CPU analytic solver (bit-faithful) — no GPU needed
./scripts/run_explicitgpu.sh -probe          # C2 lowering probe (device, no silent fallback)
./scripts/run_explicitgpu.sh -gate           # C3 device fixture gate (CPU-FD/CPU-analytic/GPU-analytic)
./scripts/run_explicitgpu.sh -bench          # C4 microbench (batch 128..65536)
```

### 2026-07-16 — EXPLICIT-S2 ANALYTIC NEWTON SOLVER: converged-state-equivalent to FD (B1–B6) → GPU gate (Part C) PASSED

CPU double-precision analytic Newton solver for the EXPLICIT_S2_L40 beam, built on the derivative-validated exact residual+Jacobian (`ExplicitBeamAnalytic`, prior commit). Swaps ONLY the beam tangent (frozen nested central-FD → exact analytic energy Hessian); frozen `s2Solve` UNTOUCHED (authoritative oracle + production default); **new files only**; no beam physics/energy/topology/params/chemistry/binding/model-ID changed. `BoA-v1ref` byte-clean. Report: `docs/explicit_jac/ANALYTIC_SOLVER_GATE_FINDINGS.md`; logs `RUN_LOGS/explicit_jac/{solver_gate,dyn_throughput}.txt`.

- **B1/B2 selection + flat solver:** `ExplicitBeamSolver.Mode{tangent,residual∈FD,ANALYTIC}` — `FD_REPLICA` reproduces `s2Solve` **bit-for-bit** (2800 configs, Δ=0); `ANALYTIC` = frozen residual + analytic Hessian (⇒ IDENTICAL fixed point); `FULLY_ANALYTIC` for GPU. `solveFlat` = fixed-size ALLOCATION-FREE 14×14 Gauss–Jordan on a flat `double[n*(n+1)]` (no 2D locals), deterministic singularity flag, NO ridge beyond the FD path's `aN=γ/dt`. FD stays the default (no call-site change; analytic reached only via the new files).
- **B3 single-step:** residual/RHS identical (Δ=0); tangent analytic−FD normwise 1.4e-6 (the removed `h=1e-5` truncation); per-step ΔE agrees 1.6e-14 J; `dq` differs up to 20% on stiff far-from-eq configs (expected — different-but-consistent step).
- **B4 CONVERGED-STATE GATE — PASS** (5110 configs: 10 golden fixtures + 5100 spanning axial low/high, taut, bending, near-floor, pre/post-stroke, assist/resist, buckled, random-valid): **0 physical basin mismatches**, **0 singular failures both**, not-settled 2325=2325 (Δ0, faithful slow soft modes — Lp≈180nm>L=40nm floppy beam), load-bearing pop FD 4646/464 ≡ AN 4646/464 (**bending-dominated preserved, 0 class mismatch**). One benign soft-mode drift (converged, Δpose 1.8nm but energyRel 1.8e-6 / reacRel 1.9e-5 / same class — same basin along a near-zero-stiffness bending mode). Un-converged configs TRACK to Δpose 1e-4µm / reacRel 2.4e-4. Full-stepper settle (stepS2 vs stepS2-analytic, 3000 steps) Δpose 7.4e-12µm.
- **B5 dynamics (Brownian ON, shared noise, 40 seeds × assist/zero/resist):** working stroke 2.65–2.67±0.26 nm, recoil, F8 axial (−5.0…−6.3 pN), torque — FD≡ANALYTIC distributions (paired max|Δ| ~1e-5 nm; mean-stroke relΔ ≤1e-6; 0 AN failures); load dependence reproduced; rapid 10nm displacement identical (Δ=0). Do-not-promote-on-static honored. (Multi-motor gliding-count/lifetime = next step; isolated stepS2 has no binding-kinetics call.)
- **B6 throughput:** isolated beam solve FD 68.0µs → ANALYTIC 7.2µs = **×9.4**; full stepS2 58.1→7.4µs = **×7.9**. Attribution: FD tangent = 25 `s2NodeForces` ⇒ **750 `s2BendEnergy` (acos/sqrt) evals/solve**; analytic = 0 nested evals. This is the cost + inlined-node/transcendental collapse that unblocks the merged `explicitBeamStep` GPU kernel (was over TornadoVM's 600-node inline cap).
- **VERDICT: the CPU analytic solver is converged-state-equivalent to FD — the gate that unblocks the explicit GPU path (Part C) is PASSED.** FD remains production default pending formal acceptance.
```
./scripts/run_explicitsolver.sh    # B3 single-step + B4 converged-state gate (FD vs analytic, ~5100 configs)
./scripts/run_explicitdyn.sh       # B5 stroke/recoil/force distributions + B6 FD-vs-analytic throughput
```

### 2026-07-16 — CANONICAL GLIDING VALIDATION: calibrated-s2-l40 vs explicit-s2-l40 over a matched gliding sweep + high-density force-balance amendment → OUTCOME C

Ensemble-validation study (NOT a recalibration): does the canonical `calibrated-s2-l40` reproduce the gliding regime, does `explicit-s2-l40` also sustain gliding, and how do they compare? **No motor-core / chemistry / gate / F8 / converter / tail parameter changed; no historical default changed.** New wiring only: `-motor <id> -glide` (unified assay over the validated `stepGlide2D`/`stepGlideSup`/`stepGlideS2` steps, UNCHANGED) reporting LS signed velocity + avgBound + load-bearing + continuity + handoff + transverse/angular wander + ATP/µm + active/step. `BoA-v1ref` byte-clean; production untouched. Report: `docs/TWOBODY_CANONICAL_GLIDING.md`; artifacts `RUN_LOGS/twobody_canonical_gliding/` (per-phase CSVs, `figures/`, `forcebalance/`); driver `scripts/run_canonical_gliding.sh` + `scripts/run_forcebalance.sh` + `scripts/plot_canonical_gliding.py`.

- **Phase 0** `-motor-regression` Gates A–F PASS + `-motor-compare` (shared core `max|Δ|=0`; registry ≡ frozen 4G/4F-L40 bit-identical); model identity logged on every run.
- **Phase 1 (full 2.0 s, 3 seeds):** calibrated glides **−2.327 ± 0.141 µm/s** ≈ the historical 4F no-slack ~−2.3 ⇒ canonicalization reproduces the regime (Outcome F excluded). Fixed-anchor baseline −0.305 (avgBound 0.30 = the low-recruitment fixture).
- **Feasibility (MEASURED):** wall s/sim-s ≈ fixed 158 / calibrated 303 / **explicit 10 574** ⇒ full explicit Tier A ~6 h/seed = **Outcome E**; explicit run as staged (0.05/0.2/0.5 s ⇒ converges −3.25 µm/s, load-bearing 67–68%) + reduced Tier B (8 seeds, −3.249 ± 0.239).
- **Density response (100→1500):** calibrated onset ~700/µm² (continuity>0.9), plateau ~−2.4…−2.7; fixed-anchor never reaches continuity (caps 0.52); explicit subset {200,700,1500} = −1.42/−2.64/−3.78 (1.2–1.4× calibrated, ratio grows). **Length sweep:** velocity length-INDEPENDENT (−2.1…−2.5 over 1→8 µm), angular wander ↓14×. **dt-converged** (half-dt −2.43 vs −2.46).
- **Outcome C** (velocity same order, mechanism differs) + layered **Outcome B** (explicit ~1.2–1.4× faster; **load-bearing 67–68% explicit vs 100% calibrated** — the surrogate's symmetric-stiff axial cannot express the explicit beam's ~⅓ bending-dominated attachments). **Recommendation: `calibrated-s2-l40` for routine production/transport (43× cheaper, GPU-friendly); `explicit-s2-l40` for periodic validation + any attachment-state / load-sharing claim; `fixed-anchor` for strongly-supported assays only.**
- **AMENDMENT — high-density saturation + propulsive force balance (calibrated).** `-forcebalance`: per-bound-motor F8-on-actin projected onto the glide axis ⇒ propulsive/dragging/neutral (band 0.05 pN) + impulse/work integrals. Density {100→4000}. **Speed SATURATES (~−2.9 by 2000/µm²; Hill Vmax 3.09/K 301/n 1.16 R²0.996; sat+inhibition Ki≈3.5e4 negligible ⇒ NO decline).** Mechanism: **not a propulsive-count ceiling** — recruitment adds pulling AND dragging in ~53:45, so **net force plateaus ~1.2 pN while bound count quadruples (4.8→20.4)**; force/propulsive-motor falls 1.87→1.63 pN; drag fraction rises 39%→45%; **ATP/µm ↑2.6× for the same speed** (crowded-regime tug-of-war inefficiency). **Controls at 3000/µm²: enlarged cull ×2 AND ×4 byte-identical to baseline** (misses nothing reachable; 6476 vs 1365 candidates), half-dt reproduces, 2.0 s (matx20) confirms −2.879 ± 0.008 ⇒ genuine opposing strain, not artifact. 7 figures.
```
./scripts/run_lasertrap.sh -motor calibrated-s2-l40 -glide -density 1000 -matx 12 -dur 2.0 -seeds 3   # production gliding
./scripts/run_lasertrap.sh -motor explicit-s2-l40  -glide -density 1000 -matx 12 -dur 0.5 -seeds 1    # mechanistic reference (Outcome E at scale)
./scripts/run_lasertrap.sh -motor calibrated-s2-l40 -glide -forcebalance -densset                     # high-density force balance
```

### 2026-07-15 — CANONICALIZATION: promote the frozen L40 two-body motor models to stable, selectable implementations (descriptor + registry layer)

Code-architecture + validation (NOT a new calibration study). Promotes the two frozen L40 models to stable, documented, directly-selectable motor implementations; retains `FIXED_ANCHOR` as the strongly-supported assay fixture — via a **descriptor + registry layer** over the existing validated core (per jba's decision: NO full `CommonMotorCore`/`MotorFixture` OOP extraction — the core is already shared, only the tail fixture differs in `Cmot`). New files only + additive glue; **no validated physics touched**; historical `-exp4*` runs byte-identical (one banner line added). `BoA-v1ref` byte-clean; production untouched.

- **New:** `softbox/MotorModel.java` (the registry: 3 models — `FIXED_ANCHOR` / `EXPLICIT_S2_L40` / `CALIBRATED_S2_L40` — as **immutable descriptors**: frozen params + provenance + solver/cost metadata + CPU/GPU paths + serialization id + viewer representation + known limitations; the single source of truth) and `softbox/MotorObservable.java` (unambiguous stiffness/force observable names; `k_ext` deprecated into `externalCrossbridgeStiffness`/`pivotAxialTangent`/`freeTipBendingStiffness`).
- **Additive in `TwoBodyConverterMotor`:** `buildBoundMotor(MotorModel,dt)` — the ONE centralized model→`Cmot` builder, dispatching to the existing validated builders (`buildBoundS2` / `buildBoundSup`+frozen `CAL_*` / `buildSup(...,false)`) and rejecting incompatible combos; `applyCalibratedFrozen`, `assertFrozenParamsConsistent`, `runMotorModel`/`runMotorRegression`/`runMotorCompare`. Frozen calibrated params = the documented 4I FIT OUTPUTS (k_ax 105 / k_tr 0.026 / rMax 20.3 / symmetric-stiff), NOT the stale line-7127 seed; `run4i`'s live refit unaffected.
- **Dispatch:** `-motor {fixed-anchor,explicit-s2-l40,calibrated-s2-l40}`, `-motor-regression`, `-motor-compare` in `LaserTrapHarness`; historical `-exp4f/g/h/i` retained as reproduction aliases (resolve through the same registry, print a resolved-model banner, run the unchanged builder).
- **Regression (`-motor-regression`, Gates A–F all PASS):** A frozen-param consistency (descriptor == live `EXP4G_*`); **B common-core identity `max|Δ|=0`** (all 3 share `{kF8,kconv,kbind,lb,γφ,γψ,ψ_actin}`); **C EXPLICIT registry≡frozen-4G-L40 builder bit-identical**; **D CALIBRATED registry≡frozen-4F-L40 builder bit-identical**; E live stroke explicit 7.27 / calibrated 6.90 (= doc); F serialize round-trip + `explicit↮calibrated` restart rejected. Default policy: no historical default changed; new configs declare `-motor`; templates may default to `calibrated-s2-l40`; `EXPLICIT_S2_L40` never the universal default (cost); `-gpu` for the CPU-only explicit model refused (never silently swapped).
- **Docs:** `docs/MOTOR_MODELS.md`, `docs/MOTOR_MODEL_EXPLICIT_S2_L40.md`, `docs/MOTOR_MODEL_CALIBRATED_S2_L40.md`, `docs/MOTOR_MODEL_SELECTION.md`, `docs/MOTOR_MODEL_VALIDATION_MATRIX.md`, `docs/TWOBODY_CANONICAL_MODELS.md` (final report). Outputs: `RUN_LOGS/twobody_canonicalization/` (regression + comparison + per-model characterization CSVs, with provenance headers). Full `MotorFixture` OOP extraction DEFERRED until a 4th fixture / duplicated tail logic / GPU polymorphism / checkpoint difficulty arises.
```
./scripts/run_lasertrap.sh -motor calibrated-s2-l40    # production selection (logs resolved model + full fixture config)
./scripts/run_lasertrap.sh -motor-regression           # Gates A–F  |  -motor-compare  → cross-model table
./scripts/run_lasertrap.sh -exp4g   # unchanged historical alias (EXPLICIT_S2_L40)
```

### 2026-07-15 — EXPERIMENT 4I: calibrate the cheap 4F pivot surrogate DIRECTLY to the explicit 4G S2 beam — OUTCOME B (faithful mechanics, modest ensemble drift)

Default-off `-exp4i` / `-twobody-s2-surrogate-calibration`, **CPU-only**. Derives the 4F reduced-pivot-law parameters FROM the 4G mechanistic beam so a large sim can use 4F as a directly-linked surrogate for 4G. **The surrogate = the validated 4F `supForce` law + params fitted to 4G + ONE optional smooth Euler compression-buckling branch, ALL gated behind `CAL_ON` (default false) ⇒ 4F AND 4G stay byte-identical (Gate 1, max|Δ|=0).** Validated head/converter/lever/F8/gate/Lymn–Taylor chemistry+constants/RNG/filament mechanics/`BoA-v1ref` UNTOUCHED (new methods only; the `supBuckle*` fields read only by the guarded branch). `BoA-v1ref` byte-clean; production untouched. Report: `docs/TWOBODY_4G_TO_4F_CALIBRATION.md`; deliverables `RUN_LOGS/twobody_4g_to_4f_calibration/` (8 CSVs + `INDEP_VALIDATION/` package for a fresh session).

- **The ONE common coordinate (§2, the 4H lesson):** both models compared in the PIVOT displacement `d=P−P0` + the PIVOT REACTION force — 4G via `s2RelaxHold` (interior beam relaxed, both ends pinned); 4F via `supForce`. NOT 4G pinned-tip vs 4F external-lever (different generalized coordinates). Transverse sampled **free-axial** (`calS2SampleTrans`: pivot pinned transverse, axial FREE to foreshorten) — pinning full-3D engages the fixed-contour STRETCH (the 4H `kTrans` artifact), not the bending a free pivot feels.
- **Phase A/B (fit at L40, train split):** k_ax=105 pN/nm (= ks/M = EA/L, EXACT); k_tr=0.026 pN/nm (free-axial bending ≈3EI/L³); rMax=20.3 nm (visited envelope). δ DROPPED (4G holds no rest slack — it straightens). Effective potential separable ⇒ symmetric tangent; passive ∮F·dl≈−5e-29 J (conservative).
- **§6 compression = a LENGTH-dependent asymmetry; L40 does NOT realize it.** 4G-L40 compression stays STRAIGHT-STIFF (the documented 4G §6 probe limitation; Euler crit 4.4 pN = 0.04 nm), and motors load the tail in TENSION anyway ⇒ the frozen L40 block reproduces 4G-realized = SYMMETRIC-STIFF compression. The Euler buckling (crit ∝1/L²) is a LONGER-beam feature, enabled+validated at L60 (Phase D). Faithful to 4G's own finding ("slack-to-taut relocates to buckling, appears only at L60").
- **Phase C — mechanical calibration ESSENTIALLY EXACT:** frozen-test force-vector error median 0.0% / p95 4.3% (VISITED); axial tangent 0.0%; visited transverse 3–4% — all PASS. stroke 6.90 vs 7.27 (−5%), pivot recoil identical (0.007). **BUT search rmsLat 7.6 vs 10.8 (−29%) + capture 357 vs 576 (−38%) DRIFT** — mechanically-derived k_tr gives a tighter search than 4G's actual wandering (a genuine ~1.5× mechanical-vs-observable ambiguity; softening k_tr→~0.017 recovers search at a small force cost). k_ext 0.64 vs 0.99 = the fixture-observable offset 4G §6 already flagged (both stiff/load-bearing).
- **Phase D — length transfer:** k_ax `1/L` scales EXACTLY at L20 (class B) but overpredicts 2× at L60 (70 vs 35.5 measured, class C — the longer beam's bending compliance softens the axial). k_tr `1/L³` within 18–31%. L60 buckling demonstrated (F_crit 1.97 pN, regime agreement 89%). ⇒ single transferable form NOT established across all L (downward to tweezers L20 = B; upward to exposed L60 = C).
- **Phase E — reduced mat (validation, NOT calibration):** cal-4F avgBound 1.73 vs 4G 1.53 (+13%, PASS ±15%), continuity 0.82 vs 0.80 (PASS), bind rate 1.55 = 1.55 (exact). Over-counts LOAD-BEARING (1.73 vs 1.03) — symmetric-stiff ⇒ always-taut (100% vs 4G 67%).
- **Phase F — cost:** cal-4F **1.34 µs/step vs 4G 12/58/157 µs at L20/40/60 = 9–117× cheaper** (43× at L40), identical to orig-4F (+1 softplus branch), analytic force + analytic diagonal tangent ⇒ GPU-friendly.
- **OUTCOME B ⇒ RECOMMENDATION: ADOPT calibrated 4F-L40 for LOAD/force-dominated production (gliding, contraction)** with documented uncertainty + periodic 4G spot-checks. Caveats: (1) search envelope ~30% tight ⇒ soften k_tr for recruitment-dominated studies; (2) retain a distinct L60 fixture (form does not transfer upward). No canonical setting changed; overlay default-off.
```
./scripts/run_lasertrap.sh -exp4i -out RUN_LOGS/twobody_4g_to_4f_calibration/csv   # full calibration (CPU, ~35 min)
./scripts/run_lasertrap.sh -exp4i -smoke                                            # quick smoke (L40 only)
```

### 2026-07-15 — EXPERIMENT 4H: blinded single-motor laser-tweezers validation of the 4G explicit-S2 model (PRODUCER; no verdict)

Default-off `-exp4h` / `-twobody-tweezers-blinded`, CPU-only. PRODUCER role: executed a preregistered blinded experiment + exported complete data for a separate analyst; **no scientific interpretation written**. Validated head/converter/lever/F8/gate/Lymn–Taylor chemistry+constants/RNG/filament mechanics/fixed-anchor reference/`BoA-v1ref` UNTOUCHED (new methods only; `g4*` fields read only by `s2*`/`h4*`). `BoA-v1ref` byte-clean. Report: `docs/TWOBODY_TWEEZERS_4H_PRODUCER.md`; export `TWEEZERS_4G_BLINDED/`; key `UNBLIND_KEY_DO_NOT_GIVE_ANALYST.json` (repo root, outside export).

- **Gate 0 (bending calibration) — RESOLVED: retain CURRENT_4G only (one blinded block).** The ~4–5× `kTrans` "excess" is a PROBE-DEFINITION artifact — the probe pins the tip's full 3D position (incl AXIAL), forbidding bending foreshortening, so a transverse displacement engages the fixed-contour STRETCH (free-tip axial ≡ EA/L, resolution-exact 70–420 pN/nm). The bending EI is CORRECT: the clamped-FREE (force-controlled, free-tip) endpoint stiffness CONVERGES to the continuum 3EI/L³ under l0 refinement (L=40: 0.71→0.84→0.91× at l0=10→5→2.5 nm). No material/EI correction justified. `gate0_bending_calibration.csv`.
- **Blinding:** the 4 fixtures (one rigid-support reference + three explicit-S2 of distinct free length) permuted to anonymous labels A/B/C/D by a withheld seed; mapping+seed only in the key (verified: NO label→identity string in any export file; the manifest states the design generically with identities WITHHELD).
- **Assay 1 (unloaded event-resolved stroke, trap 0.05):** ≥200 accepted events/label DONE (A/B/C/D = 200/200/200/200 bound). Every listed observable recorded per event incl nonproductive/censored (retained via `failClass`): bind/stroke/release/detach steps, dwell/Pi-release times, converter rotation, head/filament/pivot displacement + recoil, S2 contour/e2e/curvature/bending energy/axial strain+energy, F8 ext/force, substrate reaction peak+final, completion. `event_data.csv` (800 events), `force_displacement.csv`, 12 trajectories.
- **Assay 2 (local bound-state stiffness):** pre/post-stroke × loads {0,1,3} pN × perturbations {0.25,0.5,1.0} nm, central slopes + hysteresis + MATCHED-POSE fixed-anchor eval + component tangents (F8, converter, bind, S2 axial EA/L, trap). `local_stiffness.csv` (72), `component_tangents.csv` (24). The k_ext diagnostic is exported (S2 labels measure ≈0.99, matched-pose fixed ≈0.62) for the analyst — producer does NOT interpret.
- **Assay 3 (force clamp):** loads {0,0.5,1,2,3,4,5,−0.5,−1,−2} pN, ≥100 events/label/load DONE (40 cells × 100). Aggregates: strokeProb, displacement dist, latency, lifetime, completion, recoil, tension/compression fractions, bending, work, detachment-pathway counts. `force_clamp.csv`.
- **Assay 4 (trap sweep):** traps {0.02,0.05,0.10} pN/nm — unloaded stroke + post-stroke local stiffness. `trap_sweep.csv` (12).
- **Numerical controls — all pass/observational:** fixed-seed restart bit-identical; contour conserved (≤0.011 nm); beam force balance ≈0 (≤8e-13 pN); zero S2 force on actin (by construction); no nucleotide/binding material switch; polarity covariance; half-dt deterministic-stroke replication; free-tip segmentation convergence; compression-buckling probe (observational). `numerical_controls.csv`.
- **Export:** `checksums.sha256` over 21 files (all verify). Structural `NaN`/`inf` in the rigid-reference fixture's S2-specific columns (EA/L→∞; empty S2 strain) are documented absences, NOT failures. Completion: ALL preregistered runs completed; NO missing data; NO numerical failures.

### 2026-07-15 — EXPERIMENT 4G: MD-informed EXPLICIT fixed-contour S2 geometry — OUTCOME A (partial): decoupling emerges from geometry; slack-to-taut relocates to buckling

Default-off `-exp4g` / `-twobody-explicit-s2`, **CPU-only** (the two-body arc is CPU-only; disclosed). Tests whether 4F's search-mobile/load-bearing **decoupling** emerges from an **explicit fixed-contour S2 coiled coil** rather than 4F's two PRESCRIBED Cartesian springs. The free proximal S2 (L∈{10,20,40,60} nm) is a discretized **extensible-elastica beam** (M=L/10 segments, stiff per-segment stretch ks, finite per-joint bending kb), clamped at a supported emergence point (position + tangent — the support does NOT rotate), distal node = the validated motor pivot. **No active stroke, no actin interaction, no nucleotide dependence.** Coupled `(3M+2)`-DOF linearly-implicit solve {nodes, φ, ψ} with a **full numeric beam tangent** + the F8/converter/bind coupling. `g4On=false` ⇒ `stepS2` delegates to `stepC` **bit-identical (max|Δ|=0)**. **Validated head/converter/lever/F8/gate/Lymn–Taylor chemistry+constants/RNG/filament mechanics/`BoA-v1ref` UNTOUCHED** (new methods only; `g4*` fields read ONLY by `s2*`/`stepS2`/`s2SolveM`). Verified: only `TwoBodyConverterMotor.java` (+1 dispatch line) modified; `BoA-v1ref` byte-clean (0 changes). Deliverables: `docs/TWOBODY_MD_INFORMED_S2.md`, `RUN_LOGS/twobody_md_informed_s2/`, `scripts/twobody4g_analyze.py`, 5 viewer dirs `threejs_twobody4g_{search,capture,stroke,mat,compare4f}` (render the ACTUAL explicit S2 segments, coloured blue=slack/compressed→red=taut/tensioned).

- **§2 MD map (AMK 2008 + Brizendine 2021):** K_ax(60)≈70 pN/nm, k_lat(60)≈0.01 pN/nm; clamped-free cantilever scaling K_ax∝1/L, k_lat=3EI/L³. ⇒ material constants EA=4.2 nN, EI=7.2e-28 N·m² (**Lp≈175 nm**), per-seg ks=420 pN/nm, kb=7.2e-20 N·m. Not tuned to gliding velocity (starting constraints).
- **§1 references (Gate 1/2):** fixed anchor (6.91/0.645/0), 4E free tail (1.07/0.010/−6.74), 4F no-slack (6.92/0.641/0.07), 4F short-slack (6.74/0.600/0.15) all reproduced. `stepS2(g4On=false)` ≡ `stepC` bit-identical.
- **§3/§6/§10 geometry:** the beam **conserves contour** (≤0.01 nm under stroke + bending) and is **STRAIGHT at rest** — a stiff-stretch fixed-contour beam does **NOT hold a rest slack** (it straightens and repositions the pivot; the soft F8 cannot hold P against straightening). **Emergent anisotropy matches the MD scaling:** axial tension k = ks/M ∝1/L (420/210/105/70 pN/nm exact); soft-transverse bending k ≈∝1/L³ (8.84→1.21→0.17→**0.052** pN/nm, → the MD k_lat≈0.01 for L=60). Tension/compression **asymmetry via Euler buckling** at L=60 (kComp 0.68 ≪ kTens 70, 100× soft; crit=π²EI/L²). **The slack-to-taut is NOT a rest property — it relocates to compression buckling.** (Found+fixed a real bug: stretch-only-tangent + explicit bending froze the beam at a 360 pN non-equilibrium; the full numeric tangent — stretch AND bending implicit — gives the true equilibrium, contour exactly L, net force 0.)
- **§5/§8 SEARCH vs LOAD (decisive, single-motor):** **DECOUPLED for L≥40 nm** — stroke **105 %**, k_ext **154 %** (0.99; the stiff beam is effectively rigid along the load axis ⇒ k_ext near the F8-limited value, a flagged fixture offset ABOVE the rigid-anchor 0.645, not a series-compliance loss), pivot recoil **≤0.01 nm**, capture **576/864 nm²**, search rmsLat **10.9/16.1 nm**. **Short S2 (L≤20) = stiff link** (full transmission, small capture = the tweezers/strongly-supported boundary condition). L is the assay boundary-condition knob (tweezers↔gliding-search), motor core unchanged.
- **§9–13 dense mat (CPU, REDUCED scale — DISCLOSED: 2.5×0.6 µm @ 400/µm², N=600, 0.06 s ×4 ep, short S2; per-motor (3M+2) beam solve makes the full 4×1@1000 mat impractical on 1 CPU core; GPU is the follow-up, gated on parity):** explicit S2 recruits **3.3–4.3×** more chemically-bound motors AND they are **load-bearing** (100 % taut at L≤20; 69 % at L=40) — the opposite of the 4E trap (more binding AND more force). Continuity 0.33→0.80.
- **§14 controls all PASS:** emergent-tangent consistency (rel err 0), action–reaction (Σ internal + node-0 reaction ≈0; beam acts on P↔substrate, **0 force on actin**; filament sees F8 only), **NO binding-state/nucleotide stiffness switch** (beam ks/kb/l0/contour identical bound vs unbound — the §17.6 requirement), polarity/rotation covariance, fixed-seed bit-identical. **§15 dt:** stroke/k_ext/recoil/contour-drift dt-invariant over {5e-6,2.5e-6,1.25e-6}; fastest mode (stretch τ≈1.1e-8 s) handled implicitly.
- **CONTROLLING OUTCOME A (partial):** the decoupling **emerges from explicit geometry with no prescribed springs** (the MD 1/L stretch vs 1/L³ bending anisotropy), reproducing 4F Outcome A for exposed S2; it is NOT Outcome E (4F did not need an artificial force law). The one honest correction: 4F's *rest slack-to-taut* does not survive a stiff beam — it relocates to a compression-buckling asymmetry. **Recommendation: retain BOTH the explicit MD-informed S2 (gliding/exposed-tail model, L≥40) and the fixed anchor (tweezers/strongly-supported model) as assay-conditioned variants.** No canonical change; 4F stays a valid phenomenological fit. Follow-ups (not done): GPU full-mat production (after parity), a torsional S2 DOF, resolving the k_ext>fixed fixture offset.

### 2026-07-15 — EXPERIMENT 4F: supported two-region tail (search-mobile, load-bearing) — OUTCOME A: CLEAN DECOUPLING

Default-off `-exp4f` / `-twobody-supported-s2-tail`, CPU-only. The follow-up 4E flagged ("a state-dependent catch-stiffening tail"). 4E failed because its passive tail was **isotropic** — the softness that enlarged the capture volume (search) was the *same* softness that absorbed the power stroke (load). **4F fixes this with an ANISOTROPIC + NONLINEAR tail (still passive, still nucleotide-INDEPENDENT — no state switch).** The movable pivot P is held by TWO separate elements about rest P0=A: (1) a **SUPPORTED DISTAL TAIL** — a slack-to-taut AXIAL law along the load axis b̂ (soft within a slack δ, TAUT/stiff beyond; qL=(P−P0)·b̂ = the spec tension coordinate; tension/compression asymmetric; substrate floor); (2) a **FLEXIBLE PROXIMAL S2 HINGE** — a soft TRANSVERSE (econv,ê_up) search spring with smooth finite-extension (bounds inversion). 5-DOF linearly-implicit solve `(A_drag+K)Δq=F` reusing the validated 4E structure, with the anisotropic-nonlinear force + its analytic tangent in K. `supOn=false` ⇒ `stepSup` delegates to `stepC` **bit-identical**. **Validated head/converter/lever/F8/gate/Lymn–Taylor chemistry+constants/force-ordering/RNG/filament mechanics/`BoA-v1ref` UNTOUCHED** (new methods only; `sup*` fields read ONLY by `supForce`/`stepSup`/`supForceM`/`supSolveM`). Verified: only `TwoBodyConverterMotor.java` (+1 dispatch line) modified; 4E re-runs Gate-1 bit-identical + TRADE-OFF; BoA-v1ref byte-clean. Deliverables: `docs/TWOBODY_SUPPORTED_S2_TAIL.md`, `RUN_LOGS/twobody_supported_s2_tail/`, 6 viewer dirs `threejs_twobody4f_*`.

- **§1 references (Gate 1/2):** fixed anchor reproduced (stroke 6.91, k_ext 0.645, recoil 0); 4E free tail reproduced (stroke 1.07, k_ext 0.010, pivot give −6.74). `stepSup(supOn=false)` ≡ `stepC` **max|Δ|=0**.
- **§5 the ONE licensed stiffness refinement:** k_ext saturates at the fixed-anchor ceiling by **k_taut≈20 pN/nm** (74→99→(91) % over k_taut 10/20/40 — the 40 dip is paired-estimator noise). Since **search is transverse, k_taut does NOT affect search** — it only sets axial load transmission. Selected k_taut=20 (minimal sufficient). No motor/gate/kinetic constant touched; only δ varies across conditions.
- **§4/§8 SEARCH vs LOAD (decisive, single-motor):** no-slack (δ=0) / short-slack (δ=1.5): stroke **100 % / 98 %**, k_ext **99 % / 93 %**, pivot recoil **0.07 / 0.15 nm**, capture area **783 / 1110 nm²** (fixed = zero-width line). Mod/excess-slack (δ≥3.5): stroke ≤77 %, k_ext ≤11 %, recoil ≥1.8 nm — the stroke falls INSIDE the slack and is absorbed (the 4E regime, included by design as the failure edge). Sharp transition between δ=1.5 and 3.5.
- **§9–11 dense mat (4000 motors, 1000/µm², active-set UNION cull ⇒ ~450 solved/step of 4000 — CPU-tractable, NO GPU port needed, same method as 4D-ii):** recruitment fold (avgBound vs fixed 0.62): noslack **8.10×**, short **8.29×**, mod 7.82×, excess 7.32×. **The §11 distinction (LOAD-BEARING = pivot taut, kAxTan≥2 pN/nm):** noslack load-bearing **5.02 (100 % of bound = 8.1× more than fixed)**, short 3.23 (63 %), mod 1.73 (36 %), **excess 0.80 (18 %, ≈ the fixed 0.62 — recruits but INERT, the 4E trap)**. So the low-slack tail delivers a genuine multi-fold increase in LOAD-BEARING (not merely chemically-bound) attachments; excess-slack does not.
- **§14 controls:** Jacobian≡force (central-diff), action–reaction (0 tail force on actin — the tail acts only on P↔substrate; the filament sees the motor ONLY through F8), hinge-locked (kSoftTr×1000 → capture 1110→35 nm² ⇒ search freedom drives capture), fixed-seed bit-identical, polarity/rotation covariant. **§15 dt:** stroke/k_ext/recoil dt-invariant over {5e-6,2.5e-6,1.25e-6}. No penetration/inversion/blowup.
- **ALL 12 GATES PASS. CONTROLLING OUTCOME A** — the first tail that recruits AND preserves the single-molecule mechanics; a clean recruitment-map shift satisfying the CURRENT_STATE §5 requirement 4E violated. **Recommendation: provisionally ADOPT the supported tail (short slack δ=1.5 nm, k_taut=20 pN/nm) as a non-canonical candidate; test with a longer filament.** No canonical change (a non-canonical prototype). GPU decision (jba): CPU active-set cull chosen — a full GPU port of the two-body pipeline is unnecessary for tractability.

### 2026-07-14 — EXPERIMENT 4E: passive myosin-TAIL geometry as a recruitment mechanism — TRADE-OFF (recruitment gain and stroke loss share the same compliance)

Default-off `-exp4e` / `-twobody-tail-recruitment`, CPU-only. Replaces the two-body motor's FIXED calibration anchor with a passive compliant **tail** (rod S→movable pivot P, rest length lTail, stretch k_tail, bend κ_tail toward
tHat=ê_up); P becomes a 3-DOF movable point, advanced by a 5-DOF linearly-implicit solve `(A_drag+K)Δq=F` that generalises the validated 2×2 φ,ψ solve (F8 Gauss–Newton stiffness now couples the pivot). Rest `P=S+lTail·tHat=A`
⇒ pre-stroke pose unchanged; reduces to the fixed anchor as lTail→0 or stiffness→∞. **Validated motor/converter/lever/F8/gate/Lymn–Taylor chemistry+constants/force-ordering/RNG/`BoA-v1ref` UNTOUCHED** (new methods only; tail
fields read ONLY by stepTail/stepGlideTail, never stepC/stepGlide2D). Verified: only `TwoBodyConverterMotor.java` (+1 dispatch line) modified; the 5 canonical files + BoA-v1ref byte-clean; 3C reproduces its k_ext limits, 4A
0-forbidden. Deliverables: `docs/TWOBODY_TAIL_RECRUITMENT.md`, `scripts/twobody4e_analyze.py`, `RUN_LOGS/twobody_tail_recruitment/`.
- **Q1 audit (Gate 1):** the current effective surface-anchor→lever-pivot distance = **0.00 nm** — the anchor IS the pivot (C=A+L_B·ûB, φ pivots about fixed A ⇒ NO tail). Fixed baseline reproduced exactly: k_ext=0.645, stroke
  6.91, transverse 0.09, preload 0. `stepTail(tailOn=false)` delegates to stepC **bit-identical** (max|Δ|=0).
- **Q2 capture volume (Gate 4):** grows STRONGLY with lTail — free tail (κ=4, ±60° swing) footprint 0→148→445→1491→5381→**20363 nm²** and lateral reach 0→…→**138.6 nm** for lTail 0/5/10/20/40/80. The fixed-anchor motor has
  **zero transverse capture width** (a line); the tail gives the 2D footprint. **Growth REQUIRES the free swing** (stiff-bend κ=400 → ±8° cone → ~20× slower growth).
- **Q3 recruitment (Gate 5, moving-filament mat, free tail):** avgBound fixed **0.230 → 10nm 1.320 (5.74×)** → 20nm 0.965 → 40nm 0.641 → 80nm 0.454; continuity 0.20→0.69; binds/mot/s 1.56→9.30. **YES the tail increases binding
  rate, mean bound, continuity — peaks at a SHORT ~10nm tail**, declines for longer (pivot wanders off the actin plane).
- **Q4 series compliance:** dominated by the **BENDING κ_tail, not stretch k_tail** (the stroke is AXIAL, the tail TRANSVERSE ⇒ k_tail nearly irrelevant). k_ext(lTail, k=2): κ=400 → 0.645/0.62/0.56/0.39/0.18/0.06; free κ=4 →
  0.645/0.13/0.038/0.010/0.003/0.0006. **Even a stiff-bend 20nm tail drops k_ext 39%**; a free 20nm tail 98%.
- **Q5 stroke absorption:** YES, progressively. Delivered stroke (free κ=4): 6.9→4.75→2.75→**1.07**→0.32→0.08 nm; the pivot **recoils barbed-ward** instead of the actin advancing (at 20nm free: pivot give −6.74nm, actin +1.07).
  A stiff-bend tail resists (6.36nm at 20nm) but an 80nm stiff tail still loses 58%.
- **Q6 pathology (Gate 6):** no blow-up/buckling/tangling; the F8 gate keeps captures stereospecific. Tilt moderate at the optimum (10nm avgTilt 42°, occasional maxTilt 138° = brief short-tail near-inversion, flagged). **The real
  "pathology" is the OPPOSITE of strain: mechanically WEAK captures** (k_ext ~0.01, stroke ~1nm), not over-strained ones.
- **Q7 verdict (Gate 7 CHECK — the crux):** **NO single passive tail both recruits well AND preserves the mechanics.** The recruitment gain (free swing → capture volume) and the stroke loss (same compliance absorbs the axial
  load) share ONE cause. Stiff-bend preserves the stroke but ±8° swing ⇒ little recruitment; free recruits 5.7× but collapses k_ext to 0.010 / stroke to 1.1nm. **Recruitment operating point (20nm free): stroke 1.07nm, k_ext
  0.010, 98% series compliance ⇒ mechanics COLLAPSED.** A recruited motor is bound-but-inert ⇒ more-bound ≠ more-force.
- **CONTROLLING OUTCOME: TRADE-OFF** (not a free win). Connects to CURRENT_STATE §5: the tail IS a leftward recruitment-map shift but VIOLATES the §5 requirement that a clean recruitment-map change preserve intrinsic single-motor
  mechanics. **What would work (not built): a state-dependent catch-STIFFENING tail** (floppy for search, rigid on load) — a passive linear element cannot decouple the search and load modes. **No canonical change; fixed anchor
  stays the reference.**

### 2026-07-14 — EXPERIMENT 4D-ii: full-length active-motor coverage on the dense 2D mat (audit + correction) — the defect was VIEWER-ONLY; simulation cull was already contour-complete

Audit + correction of 4D's candidate-selection + rendering geometry (the 4D viewer showed articulation concentrated at the filament MIDPOINT). Default-off `-exp4d2` / `-twobody-fullcoverage-mat`, CPU-only; **motor, chemistry,
gate, filament, density, constants, `BoA-v1ref` untouched**; the new sim cull + viewer fix are GATED so `-exp4d` is byte-identical (cullMode=0 default, fullViewer=false). Deliverables: `docs/TWOBODY_FULLCOVERAGE_MAT.md`,
`scripts/twobody4d2_analyze.py`, `RUN_LOGS/twobody_fullcoverage_mat/`, viewer `~/Code/SoftBox/threejs_twobody4d2_{fullcoverage,bruteforce_check}`.
- **PHASE 1 DIAGNOSIS (5-set audit):** chemistry-active = ALL N (no cull); binding candidates = 4D whole-chain AABB(all 12 seg)+30nm on the ANCHOR = **contour-complete (NOT the bug)**; force-active = bound only (unchanged);
  **viewer articulated = `|anchor.x − filament MIDPOINT| < 0.6µm` window ⇒ CLIPPED the ends of the 2.1µm filament = THE BUG (case 2 viewer-only + case 5 center-coordinate)**; viewer posts = the rest.
- **PHASE 2 FIX:** grid-accelerated per-segment UNION cull — a motor is a candidate iff its SITE is within queryR of ANY live segment (shortest clamped distance, not filament-center); used for both the sim cull (cullMode=1)
  and the viewer articulation (no midpoint window). **queryR=30nm DERIVED** (F8 swing ~5 + head ~4.5 + gate 6.5 + margin 5 ≈ 21, ×safety).
- **PHASE 3 brute-force validation (4000-motor brute):** **(a) COMPLETENESS — 50 new bindings, MISSED by the union cull = 0** ⇒ the cull omits NO brute-accepted binding (the required result). (b) avgBound brute 0.796 vs union
  0.992 (Δ flips sign across runs ⇒ chaotic sampling noise, not a freezing bias — the active-set freezes far-motor search ⇒ chaotic divergence, statistical-equivalence standard not bit-identity). **PASS.**
- **PHASE 4 coverage:** **12/12 segments covered (100%)**, longest uncovered run 0, per-segment 9–18 candidates; end/mid ratio 0.61 (a GEOMETRIC effect — mid-segments flanked both sides — NOT a culling artifact; both ends
  well-covered). Bound motors spread across the contour.
- **PHASE 5 dense viewer:** mat enlarged to 4×1µm (4000 motors, density UNCHANGED) so the contour stays over the lawn (filament x∈[−1.19,0.86] vs mat [−2,2]). **Viewer fix VERIFIED:** articulated motors span x∈[−1.34,0.99]
  (full contour), **253 articulated near the ends** (|x−mid|>0.7µm) where the 4D midpoint rule gave 0; all 4000 rendered (~620 articulated + ~3380 posts).
- **CLASSIFICATION: correction complete; defect was RENDERING-ONLY.** 4D's simulation candidate set was already contour-complete; the midpoint concentration was a viewer articulation bug. The 4D scientific conclusions STAND;
  this hardens the cull (per-segment union, brute-validated) + fixes the viewer. **NEXT: the post-4D continuity/velocity study on the (now audited) 2D-mat assay, or a longer 8–15µm filament.**

### 2026-07-14 — EXPERIMENT 4D: flexible filament gliding over a dense 2D myosin mat — FEASIBILITY DEMONSTRATED (glides pointed-first, multi-section engagement, contour conserved); flexible ≈ rigid at canonical actin stiffness

Corrects 4C's assay limitations (rigid rod in a narrow doubly-confined strip) WITHOUT changing the motor: a genuinely FLEXIBLE chain filament (nSeg=12, ~2.11 µm, canonical `ChainBendingForceSystem` F3+F4 bending
+ full Brownian, free ends, z-ONLY surface ⇒ x/y/rotation/bending FREE) glides over a TRUE 2D motor lawn (ρ=1000/µm² over 3.0×1.0 µm ⇒ N=3000 motors). Non-canonical, default-off `-exp4d` / `-twobody-flexible-mat-gliding`,
CPU-only; **two-body motor, canonical chemistry+constants, chain law, RNG, force order, `BoA-v1ref` untouched** (new `Glide2D` path; 4B/4C `Multi`/`stepMulti` unchanged). Deliverables: `docs/TWOBODY_FLEXIBLE_MAT_GLIDING.md`,
`scripts/twobody4d_analyze.py`, `RUN_LOGS/twobody_flexible_mat_gliding/`, viewer `~/Code/SoftBox/threejs_twobody4d_{flexible_active,flexible_control,flexible_nobind,rigid_active}` (chain + 3000-motor lawn).
- **APPARATUS (canonical chain reused):** `FilamentStore(12)` straight along +x (MONOMER_CT=64, segLen 0.176 µm), `ChainBendingForceSystem` F3 link + F4 bending (canonical actin Lp≈17 µm — NOT softened), rot-Brownian on end
  segments only; z-only confinement `−kz·z` per segment (kz=2 pN/nm); step zero→brownian→chain→gather→z→integrate ONCE→derive (verified). Motors bind the NEAREST segment (local tangent for the material coord + signed force
  via `bondForces`); the CSR gather (keyed by boundSeg, general over nSeg) sums reactions per segment. **Active-set spatial cull:** only ~377 of 3000 motors (within the filament bbox+30 nm) run mechanics/step. Rigid-rod mode
  (1 segment) = condition D. **Verified: contour conserved (2.106=2.106), forces to correct segment/material coord, once/step integration, no stale rigid axis** (orientation gate uses the lab frame — a flagged approximation
  valid for the bend<1° semiflexible filament).
- **RESULT — FEASIBILITY DEMONSTRATED (primary dt=2.5e-6, 6 ep × 0.5 s):** (1) recruited to the dense 2D mat — avgBound 0.38, continuity 0.30 (**better than the 4C strip 0.15** at the same density; 2D lawn ⇒ more reachable
  motors); (2) **pointed-first polarity** (per-stroke disp·p̂ +1.08 nm flex / +1.88 nm rigid); (3) **flexibility does NOT increase availability — flexible ≈ rigid** (avgBound 0.379 vs 0.388) because canonical actin at 2 µm is
  nearly rigid (bend 0.25°, e2e/contour 0.986) — honest physics, not softened; (4) bends gently + explores laterally (yExplore 112 nm) WITHOUT leaving the surface (RMS z 1.1 nm), contour conserved, no buckling; (5) **multi-section
  engagement — up to 7 distinct segments bound to independent motors at once** (mean 1.24); (6) no snagging/buckling/conflict (joint gaps bounded ~9.6 nm); (7) flexible vs rigid: same recruitment + both pointed-first, but
  **flexible per-stroke COM displacement is SMALLER** (compliance absorbs the stroke into local bending — the filament-level compliance story). **Both controls clean:** B(no-motor) avgBound 0/vel~0, C(binding-disabled, full
  mat) avgBound 0/vel~0 — the anchor lawn creates NO directed motion. 0 forbidden transitions. dt-stable (polarity/bending/stroke); engagement carries the ~15% coarse-dt bias.
- **CLASSIFICATION: feasibility positive; 4C assay limitations corrected.** The 2D-mat + flexible-chain assay is realistic and works; the flexibility effect on recruitment is small at canonical stiffness (2 µm actin is stiff).
  **NEXT (recommended, NOT started): a continuity/velocity study on the validated 2D-mat assay** (velocity vs reachable-count/duty, toward a regression vs the fine-dt canonical curve) — OR, to isolate a real flexibility effect,
  **a longer filament (8–15 µm, Lp/contour<1)**. Keep dt ≤ 5e-6.

### 2026-07-14 — EXPERIMENT 4C: first low-density gliding of the cycling two-body motor — FEASIBILITY DEMONSTRATED (recruitment + pointed-first polarity + completing strokes); motion recruitment-limited

The first FREE-filament gliding tests: a free Brownian filament glides over a sparse bed of INDEPENDENT cycling 4A two-body motors. Reuses the 4B `Multi` machinery VERBATIM (per-motor 4A cycle, canonical CSR gather, ONE
filament integrate/step) + two changes: (i) filament Brownian ON (`filBrown`); (ii) the restoring end-traps become a SURFACE — axial (glide) FREE (kAx=0), transverse y,z softly confined to the motor plane (kTr=2 pN/nm).
Non-canonical, default-off `-exp4c` / `-twobody-lowdensity-gliding`, CPU-only; **4A motor, canonical kinetics, RNG, force order, and `BoA-v1ref` untouched** (5 canonical files byte-clean; 4B byte-identical — the `filBrown`
line is guarded off). Deliverables: `docs/TWOBODY_LOWDENSITY_GLIDING.md`, `scripts/twobody4c_analyze.py`, `RUN_LOGS/twobody_lowdensity_gliding/`, viewer frames `~/Code/SoftBox/threejs_twobody4c_{control,low,medium,highlow}`.
- **APPARATUS (canonical gliding, reused):** density motors/µm² → `nMot=density·bedX(2.6µm)·bedY(±8nm strip)` (250/500/1000 ⇒ 10/21/42); random anchors placed by the 3E construction to reach `(ax,ay,0)`; a motor binds
  only when the gliding filament passes within the 3E gate reach (recruitment EMERGES from the gate). Filament = 1µm rigid rod, Brownian ON; surface = `applyTraps3D` kAx=0/kTr=2 (transverse pin, axial glide); force via the
  CSR gather; **filament integrated ONCE/step after summation** (verified). Velocity = net-displacement rate + the Brownian-FREE per-stroke directed displacement·p̂ (polarity); OLS-slope kept as a noise-dominated diagnostic.
- **BUG FOUND+FIXED:** `stepMulti` never advanced the FILAMENT RNG step index ⇒ with Brownian ON, `BrownianForceSystem` redrew the SAME force every step ⇒ a spurious constant ~165 µm/s DC drift (visible even in the
  0-motor control). Fixed by advancing `fil.counts` each step (guarded by `filBrown` ⇒ 4B byte-identical). Post-fix control = proper bounded Brownian (COM ±60 nm/0.2s, D_par≈0.031 µm²/s, net vel ~0).
- **RESULT — FEASIBILITY DEMONSTRATED (primary dt=2.5e-6, 8 ep × 0.20 s):** (1) recruitment YES, scales with density — reachable 7/16/32, avgBound 0.047/0.093/0.169; (2) **polarity POINTED-FIRST at every density** —
  per-stroke directed disp·p̂ **+3.19/+3.34/+3.32 nm** (Brownian-free, dt-stable); (3) motion INTERMITTENT — continuity (frac ≥1 bound) 0.05/0.08/0.15, longest gap 200→160→64 ms (shrinks with density); (4) continuity needs
  MORE than 1000/µm² (limited by the low single-motor duty ~0.013, search+recovery-dominated — the 4B carry-forward); (5) **stroke completion ≈1.0** (0.99/0.99/1.01) — strokes complete before ADP release/detachment;
  (6) drift/rotation minimal — RMS z/y ~1 nm, tilt 0.1° (well confined, no contact loss); (7) polarity+completion dt-stable, avgBound carries the ~17% coarse-dt variation. **0 forbidden transitions; control ≈0.** Net velocity
  Brownian-noise-limited at low duty (the per-stroke disp is the robust signal). Phase-1 `-3js` frames (control/low/medium/highlow, ~1500 frames each) written for direct inspection.
- **CLASSIFICATION: feasibility positive, motion recruitment-limited** (not force-limited) — the cycling two-body motor glides a free filament in the correct polarity with completing strokes + clean mechanics; sustained
  continuous gliding is not reached at ≤1000/µm² (low duty). **NEXT (recommended, NOT started): a focused recruitment/continuity study** (continuity vs reachable-count / duty at higher density or wider reach) to find where
  coverage becomes continuous, THEN a proper gliding velocity vs the fine-dt canonical curve as a REGRESSION. Keep dt ≤ 5e-6.

### 2026-07-14 — EXPERIMENT 4B: sparse multi-motor (N=1..4) composition of the 4A cycle — OUTCOME A (independent composition); proceed to low-density gliding

N∈{1,2,3,4} INDEPENDENT 4A two-body motors share ONE trap-held filament, interacting ONLY through the shared filament mechanics + the canonical CSR force gather — NO motor–motor coupling, NO shared chemistry, NO
cooperative rates, NO tuning. Non-canonical, default-off `-exp4b` / `-twobody-sparse-multimotor`; **4A motor, canonical kinetics, joint arithmetic, force order, RNG, and `BoA-v1ref` untouched** (5 canonical files
byte-clean). Deliverables: `docs/TWOBODY_SPARSE_MULTIMOTOR.md`, `scripts/twobody4b_analyze.py`, `RUN_LOGS/twobody_sparse_multimotor/`.
- **ARCHITECTURE (reused, audited):** ONE `FilamentStore(1)` (trap-held, Brownian off, moves under motor load) integrated ONCE/step; ONE `MotorStore(N)` (motor m head at slot 3m+2; per-motor boundSeg/bindArc/
  nucleotideState/forceDotFil/state); `cycleLymnTaylor` per-motor (wang-hash keyed on m ⇒ independent chemistry streams); `CrossBridgeSystem.bondForces` writes bondData[m·STRIDE], the CSR gather (histogram/scan/
  scatter/segGather keyed by boundSeg) sums every bound motor's seg reaction into fil.forceSum — order-independent, no atomics, no double-count. Per-motor generalized coords (φ_m,ψ_m): bound → the 4A F8 implicit
  solve, free → the 3E Brownian search (independent salt per motor). Binding = the 3E gate, ADP·Pi-only, from the PRE-integration filament state; latches live pose + material coord (no teleport). Detach zeroes only
  motor m's bondData row.
- **GEOMETRY (fixed pre-production):** filament half 0.5 µm; anchors below the filament at axial spacing 0.15 µm (transverse 0), interior sites; none begin bound; barbedDir NOT in the stroke sign. Traps 0.05 pN/nm
  dual-end (3F/4A value, restoring ⇒ NO net translocation — a trapped assay, not gliding). dt primary 5e-6, subset 2.5e-6.
- **RESULT — OUTCOME A (independent composition), 24 ep × 300k steps/N:** per-motor bound fraction **FLAT with N** (0.0126/0.0123/0.0127/0.0123); mean bound ∝ N; ADP·Pi dwell 0.10 ms, ATP-free 10.0 ms, **ADP dwell
  ~1.25 ms FLAT with N (NO catch-locking)**; native stochastic stroke **~2.9 nm flat** (vs clean-capture 6.9 nm; smaller/broader as 4A); **productive 72% flat**, near-zero/backward 5–6% flat; **0 forbidden, 0 stalls,
  0 numerical instability** at every N. Occupancy near-independent-binomial with a SMALL filament-mediated positive co-binding correlation (P(≥2) ~2× binomial but tiny absolute, ≤0.0017) — mechanical, NOT biochemical
  cooperativity. mean |motor force| 0.65 pN flat; longest co-bound 3.1 ms (transient).
- **CONTROLS (all pass):** N=1 reproduces 4A; **force balance Σ_i F_{i,∥} = gathered filament force to ≤8.7e-7 pN** (order-independent, no double-count); **inactive-neighbor: N=4 with only motor0 active gives the
  active motor's bound frac 0.0125 vs N=1 0.0126, Δ=0.0001** (idle motors don't perturb chemistry/force); **fixed-seed bit-identical**; index/anchor-permutation ensemble-invariant; catch-modulated ADP release tracks
  the UNCHANGED canonical onADP·⟨g(F)⟩ at all N (dominant +0.25 pN bin matches to a few %). Polarity: net disp trap-nulled ⇒ read from the pointedward productive fraction + inherited 3C/3D covariance.
- **dt-convergence (N=2, 5e-6 vs 2.5e-6):** composition/independence dt-STABLE; ADP dwell 1.26→1.05 ms (bound frac 0.0137→0.0161) keeps the inherited 4A ~17% coarse-dt release-dwell bias (converging); native stroke
  dt-stable (2.84→2.90 nm). Both dt give Outcome A. **All 11 pass criteria met.**
- **NEXT (recommended, NOT started): low-density single-filament GLIDING** — free the filament (surface/bed, small carpet), measure velocity vs the fine-dt canonical curve as a REGRESSION (not a fit). Carry-forward:
  native stroke 2.9 nm < clean 6.9 nm; low duty ~0.013 is search+recovery-dominated (gliding will be recruitment-limited); use dt ≤ 5e-6.

### 2026-07-14 — EXPERIMENT 4A: canonical nucleotide cycle ported onto the two-body motor — FULL PASS (single-molecule cycle closed; 3E/3F mechanics preserved)

Closed the minimal stochastic biochemical cycle of the validated 3C–3F two-body motor by **REUSING the canonical `NucleotideCycleSystem.cycleLymnTaylor` kernel VERBATIM** over the two-body motor's own
1-motor `MotorStore` — NO second chemistry framework, NO new rate constants, NO renamed states. The two-body mechanics (`stepC` bound / `stepU` search / the 3E gate) are the thin mechanical ADAPTER.
Non-canonical, default-off `-exp4a` / `-twobody-cycle`; **canonical motor, production defaults, joint arithmetic, force order, RNG, and `BoA-v1ref` untouched** (`NucleotideCycleSystem`/`MotorStore`/
`CrossBridgeSystem`/`GlidingHarness`/`CanonicalMotorHarness` byte-clean). Deliverables: `docs/TWOBODY_BIOCHEMICAL_CYCLE.md`, `scripts/twobody4a_analyze.py`, `RUN_LOGS/twobody_biochemical_cycle/`.
- **PHASE 1 (source map, traced not commented):** the ratified `-lymntaylor` cycle — states NONE/ATP/ADPPi/ADP (`MotorStore:145`); rates `setNucParams` (atpOn 2e4, onATP/offATP 100, onPi 1e4/offPi 0,
  onADP/offADP 1e3); ADP→NONE = onADP·g(F), g=αCatch·e^(−F·xCatch/kT)+αSlip·e^(+F·xSlip/kT) (`setKinParams`, unchanged); **bind ONLY in ADP·Pi** (welded `ADPPI_BIND`); **cocking isCocked()=!isADPPi**;
  **F = forceDotFil = Dot(F8_head, seg.uVec)** (`CrossBridgeSystem:204`, bondData[12]) — the SAME quantity+sign the canonical bond kernel writes; **one-step-stale** force; ATP-binding IS detachment (NONE→ATP).
- **ADAPTER:** θ_s (converter target) switched by state via `isCocked` — ADP·Pi = −30° (uncocked), else +30° (cocked) ⇒ the Pi-release ADP·Pi→ADP swing IS the validated +60°/6.9 nm 3D/3F stroke (emergent,
  no direct position write). forceDotFil copied from `cm.bondData[12]` each step; binding = the 3E stereospecific gate gated on `state==ADPPi`; detach drops the bond (`bondForces:100` `if(s<0) continue`),
  φ/ψ/A preserved (no teleport); recovery = off-fil ATP→ADPPi (re-primes/uncocks the lever) → waits primed in ADP·Pi → Brownian rebind. Order matches canonical gliding **bind→cycle→bond/integrate**.
- **PHASE 3 (single-motor, all PASS):** (A) 6 cycles, **0 forbidden transitions**, actin walks pointed-ward ~5 nm/cycle. (B) 40 ep × 400k steps: **915 full cycles, 0 stalls, 0 NaN, 0 forbidden**; dwells
  NONE-bound 0.050 (canon 0.050), ADP·Pi-bound 0.097 (0.100), ATP-free 9.66 (10.0), ADP-bound 4.40 ms (load-modulated). (C) **force-clamp catch-slip**: +barbed/opposing → forceDotFil>0 → **catch (slower)**,
  assisting → forceDotFil<0 → **slip (faster)** — sign ESTABLISHED from geometry+force flow; censoring-aware measRate tracks canonical onADP·⟨g(F)⟩ (excess over g(⟨F⟩) = Jensen thermal-fluctuation term,
  NOT re-tuning; xCatch untouched). (D) ATP detach n=200: latency 0.053 ms (canon 0.050), via NONE→ATP 200/200, bond removed ONCE 200/200, no pos-jump 200/200, **zero residual F8** 200/200. (E) recovery/
  rebind n=40: recovered→ADP·Pi 40/40, rebound 40/40, 2nd stroke pointed-first 39/40 (multiple cycles, no manual reset).
- **PHASE 4 (mechanics protected, cycle ON, n=118):** capture 0.983, cap preload 1.49→relaxed 0.10 pN, **stroke 6.90±0.04 nm**, transverse 0.10 nm, **k_ext 0.624 pN/nm**, force·b̂ −0.664 pN, pointed 118/118
  — every 3E/3F observable AT baseline. **No mechanical regression** (adapter reuses `stepC`/the 3E gate; the chemistry only KEYS the same θ_s switch 3F applied manually).
- **PHASE 5:** max per-step transition prob 0.40/0.20/0.10/0.05 (<1) at dt {2e-5..2.5e-6}; ADP dwell converges dt→0 (rate 721/731 /s at the two finest, ~1% apart; production 1e-5 ~28% high — the known
  coarse-dt bias); **fixed-seed bit-identical, different seed differs**; executed order reported; 3C/3E/3F byte-identical. **Classification: FULL PASS** (all 10 pass criteria).
- **NEXT (recommended, NOT started):** begin **sparse multi-motor cycling** (2–4 independent cycling two-body motors, one filament, no gliding-density sweep) — the catch-slip law is already validated here, so
  a deeper catch-slip run is redundant and there is no integration defect to repair. Flags (not defects): bound-ADP dwell is load-modulated (~4.4 ms resting-strain catch); τ-avg left at ratified default
  (instantaneous); force-cap detachment diagnostic kept OFF.

### 2026-07-14 — EXPERIMENT 3G-B: REALISTIC-ONLY tweezers HOLDOUT — step+polarity survive twin-free; stiffness becomes weakly identifiable (twin-free pipeline hides a real systematic)

The 3G-A-recommended follow-up: a small SEALED **realistic-only** optical-tweezers holdout (NO ideal twins) with a BETTER perturbation protocol, analysed once by a FROZEN strategy, to test whether
the developed analysis recovers step / pre&post stiffness / polarity without the noise-free twins that assisted 3G-A. Non-canonical, default-off `-exp3gb`; canonical + `BoA-v1ref` untouched.
Deliverables: `docs/TWOBODY_BLIND_TWEEZERS_HOLDOUT.md`; frozen pipeline `scripts/frozen_tweezers_holdout_analysis/` (+SPEC+hashes); sealed pkg + truth + scorecard + census `RUN_LOGS/twobody_blind_tweezers_holdout/`.
- **FROZE THE ANALYSIS FIRST** (before generating): copied the 3G-A analyst pipeline verbatim, removed ONLY the ideal-twin code paths (every threshold/filter/exclusion/estimator preserved),
  wrote `FROZEN_ANALYSIS_SPEC.md`, hashed. Validated it reproduces 3G-A's realistic numbers. The pre/post-difference verdict uses the analyst's OWN ideal-free criterion (0.15 pN/nm inversion resolution).
- **HOLDOUT** (`-exp3gb`, fresh seeds, restart bit-identical): 75 stroke + 18 bound-no-release + 27 controls + 3 calibration; k_ax 0.02/0.05/0.10; 5 preloads {−1,−0.5,0,+0.5,+1}. Improved perturbation =
  common-mode trap **steps HELD ≥5.5·τ_det** (23/9.2/4.6 ms), **force-matched** amplitudes, 2 amps + sign. Realistic traces ONLY; truth computed off-trace (never saved as a readable trace).
- **DESIGN FINDING (fixed):** held steps ADJACENT to the stroke make the frozen stroke-detector (tuned on 3G-A short spikes) latch onto the held-step relaxation TAILS → step failed (−3.0 vs 7.85).
  Root-caused (detector fired at 45ms, true stroke 153ms), redesigned so the stroke sits in a LONG QUIET stable dwell with perturbations POST-stroke only, separated → level-A detection 25/25.
- **BLIND run by a SEPARATE CC session** (no source/truth access), verified after the fact by a transcript **CENSUS** (`private_truth/census_blind_session.py`) = CLEAN (touched only the handoff dir);
  frozen pipeline re-verified UNMODIFIED (12/12 hashes), 142 sealed files intact. [jba correctly required a real separate session + post-hoc census rather than a same-machine sub-agent.]
- **SCORECARD vs external k_xb truth (NOT the 1.0 F8 spring):** step **7.00 [6.53,7.44]** vs 7.85 (−11%, CI narrowly misses; robust ±0.04nm to cal, 0.6nm over 14× k_post); **k_pre 0.577 [0.221,0.934]**
  (−10%, CI covers); **k_post 0.651 [0.595,0.708]** (+4%, CI covers); **pointed-first** ✓ (55/59); pre/post diff correctly **NOT identifiable**. Detection 58/75 (level A/B 81%, C 29%); 5/21 control false-attach, 0 false strokes.
- **THE REAL FINDINGS (blind analyst, running the frozen method unchanged then diagnosing read-only):** (1) held steps break the attach detector's mask→interpolate → **5 false attachments** (f_att=0.30
  zero-FP point doesn't transfer from short pulses); (2) the E0 systematic-floor stage **silently NaNs 11/21 controls** (measured detached chunk var 15.5 > model ceiling 11.8 at level A — the realistic
  variance model under-predicts by ~30%, drift residual), so the k_post floor is unmeasured AT level A and is −0.14 where checkable (level C); (3) force-matched held steps are **sub-thermal** (disp
  1.5/0.6/0.3nm vs sd 11/6.5/4.4) → the improved perturbation did NOT rescue stiffness (E2 dead), stiffness rests on variance+mean-shift.
- **IDEAL-TWIN VERDICT:** step + polarity (DC observables) survive twin-free unchanged; the **stiffness loses its forward-model validation** — the 30% variance-model gap would be immediately visible
  as a twin-vs-realistic mismatch but surfaces twin-free only as a silent NaN + an under-estimated systematic floor. "A twin-free package leaves the DC observables intact and quietly guts the
  variance-based ones." Point estimates landed within CI by E1/E3 robustness, NOT because the twin-free pipeline could prove them.
- **DECISION:** main 3G-A conclusions (step ≈7nm, stiffness ≈0.6, pointed-first, tiny pre/post diff unresolved) SURVIVE without twins, but post-stroke stiffness is weakly identifiable with an
  unmeasured systematic. Two named, fixable frozen-pipeline failures (held-step/attach mask; E0 variance-ceiling NaN) ⇒ a co-designed **newly-blinded future test** (drift-aware variance model +
  held-step-aware detector). No canonical/model change. Full-scale digital twin still waits on the closed stochastic biochemical cycle (per 3G-A synthesis).

### 2026-07-14 — FINE-dt FREE-GLIDING DENSITY SWEEP: canonical curve is CLASS-B bounded-approach, already biological at ρ≈2000; fine dt's real effect is de-biasing production bistability (NOT the mean)

Directly measured the canonical free-gliding velFitX–density curve at production dt=1e-5 vs fine dt=5e-6 (matched 0.6 s, matbox-50, coltol-8), to answer whether the fine-dt curve
plateaus — **without** inferring from the V₀/1.4 closure. Ran on a **pristine build of commit f537972** (the FINE-dt V₀ reference) in an isolated worktree so jba's uncommitted
J2/orthogonalizeY WIP stayed untouched and the numerics matched the clamp reference. GPU primary + deterministic CPU basin arbiter; **51 runs, 0 NaN**. Deliverables:
`FINE_DT_FREE_GLIDE_PLAN.md`, `FINE_DT_FREE_GLIDE_RESULTS.md`, `FINE_DT_FREE_GLIDE_figure.png`, `scripts/finedt_{benchmark,free_glide_sweep,conv_extension}.sh` + `scripts/finedt_analyze.py`,
raw `RUN_LOGS/finedt_cells/`. Canonical stack UNMODIFIED; no parameter changed; `BoA-v1ref` byte-clean.
- **THE MEAN BARELY MOVES:** |ΔV(5e-6−1e-5)| < 3% across d1000–6000; significant −12% only at d500. **The −19% clamp-V₀ shift does NOT transfer to free glide** (measured, not assumed) —
  because two individually-non-converged channels **compensate**: fine dt raises occupancy (avgB) but lowers per-bound efficiency (velPerBound), net ≈0 on velFitX. Confirmed low AND high density.
- **THE REAL FINE-dt EFFECT = de-biasing production BISTABILITY at high ρ:** at d8000 production seeds scatter 9.03/10.90/**13.84** (spread 4.81; s0=13.84 has fullMat=YES ⇒ a genuine
  fast basin, not coverage), fine dt collapses to 8.99/8.99/9.13 (spread **0.15**, ~32× variance cut). The one clean-coverage production seed (9.03) = the fine-dt value. **CPU arbiter refutes
  the GPU fast basin** (CPU d8000@1e-5 s0 = 9.93 vs GPU 13.84) ⇒ 13.84 is a GPU last-bit basin-tip artifact (the CLAUDE.md hazard); production d8000 is un-fittable (MM V∞ CI [13.6, **223**]),
  drop it → V∞=14.04 = the fine-dt asymptote. **Fine dt is REQUIRED to characterize the dense curve.**
- **SATURATION = CLASS B (bounded approach), fine-dt arm:** MM (Hill n≈1) strongly preferred (AICc −12 vs linear/power/log); **V∞=14.1 [13.4,14.6]**, **ρ½≈4565** [3931,5137], LOO-stable. BUT
  sampled only to **64% of V∞ at d8000** (top increment +13% ≫ noise) ⇒ V∞ is a model extrapolation ABOVE the data; directly observed top = **9.0 µm/s**. Not A (top increment material), not
  C (curvature resolved), not D (velPerBound decline is real tug-of-war, avgB rising — no engagement collapse), not E.
- **dt=5e-6 IS converged (Q4):** the apparent high-ρ 5e-6→2.5e-6 climb (+8% at d4000, 2 seeds) **did NOT survive the 1.25e-6 check** (d4000 ladder 6.41→6.35→6.97→**6.70**; the +9.7% reversed
  −3.8%; 1.25e-6 seeds straddle 6.37/7.04) — a small-sample chaotic fluctuation, not a systematic drift. The 1.25e-6 point did its job (refuted a spurious signal). velFitX converged within the
  ~±5–10% seed envelope; class E NOT supported.
- **BIOLOGY (Q5):** the unmodified fine-dt curve crosses biological ~4 µm/s at **ρ≈1800–2000** (physiological mat density). **The canonical model is ALREADY in the biological operating range —
  no xCatch or J2 intervention is motivated to reach biological velocity.** The open item is numerical (bistability at production dt), not physical; V₀/1.4 (9.5) and V₀ (13.3) bracket the
  in-range top (9.0) and extrapolated V∞ (14) only coincidentally.
- **matbox-50 control:** benign no-op at d2000 (ON 4.52 / OFF 4.38, within noise); the d8000 ON/OFF gap is the same production basin-tip, not a chamber effect. matbox fixes the y-coverage escape
  (established sweep VIOLATED at d8000) but NOT the free-x-runway graze at fast high-ρ glide (marginal flags d6000–8000, fine-dt YES/VIOLATED seeds agree ⇒ non-corrupting). Benchmark: GPU
  306→130→40 steps/s (d500→8000), CPU ~11× slower; 3 GPU seeds practical, 4 not.

### 2026-07-14 — EXPERIMENT 3G-A: fuller SEALED blinded optical-tweezers dataset GENERATED (supersedes 3G's package); NO analysis; NO canonical change

Rebuilt the 3G blind challenge to the fuller spec (`-exp3ga`/`-twobody-tweezers2`, default-off). **GENERATED + SEALED ONLY — no blinded analysis, no step/stiffness estimation
here** (blinding genuine). `RUN_LOGS/twobody_blind_tweezers/{PREREGISTRATION.md, blind_package/, private_truth/, generation_and_audit.log}`; report `docs/TWOBODY_BLIND_TWEEZERS_GENERATION.md`.
3C/3D/3E/3F byte-identical; `BoA-v1ref` clean; canonical untouched.
- **Frozen truth definitions (external, not assigned constants):** event step (pre→post COM plateau); unloaded step (zero-preload intercept + compliance-free zero-trap-stiffness
  intercept ≈7.9 nm); apparent stiffness (raw follow fraction); **crossbridge stiffness k_xb=2k_ax(Δ−δ)/δ** measured BOTH sides — **pre-stroke ≈0.64, post-stroke ≈0.62 pN/nm** (small
  real pre>post); truth is k_xb NOT the assigned F8 spring (1.0).
- **Matrix:** 165 stroke events (55/stiffness ≥50) at k_ax{0.02,0.05,0.10}×preload{−1,−0.5,0,+0.5,+1 pN, assist/zero/oppose} + 15 bound-no-release (attach,no-stroke, unlabeled in
  raw_traces) + 21 controls (9 no_motor / 6 motor_present / 6 no_motor_perturbation_calibration) + 3 long calibration. **Two-sided perturbations** (pre-stroke ADP·Pi + post-stroke
  ADP dwells) at amplitudes 1/2/3 nm × timescales ~3 ms & ~0.6 ms. Two datasets: ideal_observable_only (50 kHz noise-free) + instrument_realistic (20 kHz + 3 kHz LP + 0.8 nm noise +
  2.5 nm drift + ±10% calib), paired by trace ID in the specified subtree layout.
- **Physics (generator-side):** step scales with trap stiffness (7.5/6.9/6.0 nm = compliance division of intrinsic ~8 nm), weakly load-dependent (~1%/pN, honest not inflated);
  attachment=variance drop; deterministic k_xb clean-linear. Recovering step/stiffness from thermal+instrument noise is the analyst's identifiability question — NOT pre-judged.
- **Validation:** natural stereospecific capture (every event); polarity-correct (165/165 pointed-first); pre-transition trap force ~0 at preload 0; perturbations linear (≤0.5 nm bead);
  **restart reproducible (bit-identical)**; copy-without-repo; leakage audit CLEAN (no forbidden fields/names; honest control labels; randomized tr_<hash> IDs); MANIFEST_SHA256 verifies (412 files).
- **PENDING (separate session):** independent analyst (blind_package ONLY) → analyst_results.json → `python3 private_truth/unblind_compare.py` → `docs/TWOBODY_BLIND_TWEEZERS.md`.
  NO detachment/catch-release/ensemble until the blinded result is reviewed.

### 2026-07-14 — EXPERIMENTS 3F/3G: native Pi-release stroke on natural captures (3F) + blinded optical-tweezers challenge GENERATED & SEALED (3G); NO canonical change

**3F (Pi-release stroke, `-exp3f`/`-twobody-pistroke`):** extends 3E — search→ADP·Pi capture→pre-stroke relax→ADP·Pi→ADP (θ_s −30°→+30°, the FIXED material-frame ordering of
3C–3D, an absolute target, NOT from barbedDir)→post-stroke dwell — on NATURALLY captured motors (not reconstructed ideal). NO ADP-release/ATP/catch-slip/recovery/gliding/ensembles.
Default-off; 3C/3D/3E byte-identical; `BoA-v1ref` clean. Report `docs/TWOBODY_PI_STROKE.md`; artifacts `RUN_LOGS/twobody_pi_stroke/`.
- **PRELOAD DISTINCTION (resolved before any blinded data):** **capture** preload = F8 bond force at latch = **1.49±0.39 pN**; **relaxed** preload = after the passive ADP·Pi
  relaxation = **0.10±0.03 pN** (~15× drop — the pose relaxes the bond onto the material site); **pre-transition TRAP force** = the AXIAL force the trap reads = **−0.03±0.15 pN
  (~0)** because the relaxed F8 bond is nearly PERPENDICULAR to actin ⇒ ~0 axial projection. So the externally-observable pre-stroke tension is ~0 (a clean force-free step baseline).
- **118/118 natural captures RETAIN the 3D mechanics:** axial **6.90±0.04 nm**, transverse 0.10±0.06, force-on-actin·b̂ **−0.66±0.15 pN (pointed)**, k_ext(ADP) 0.624±0.004 pN/nm,
  load-sensitive (6.90→6.67 nm @2pN opposing), stable dwell (<0.5 nm drift). Chemistry-integration (the ADP·Pi→ADP switch) VALIDATED on real captures.
**3G (blinded tweezers GENERATOR, `-exp3g`/`-twobody-tweezers`):** a Langevin dual-trap actin-dumbbell (filament between 2 endpoint traps, filament Brownian ON) driven by natural
captures + the 3F Pi-stroke. **GENERATED + SEALED ONLY — this session does NOT analyze** (blinding kept genuine). `RUN_LOGS/twobody_blind_tweezers/{blind_package,private_truth}`.
- 48 events (×2 datasets: `ideal_observable_only` 50 kHz noise-free + `instrument_realistic` 20 kHz, 3 kHz low-pass, 0.8 nm noise, 2.5 nm drift, ±10% calib) at k_ax {0.02,0.05,0.10}
  × preload {0,1 pN} × 8, + 3 long calibration traces + 3 no-motor controls. Randomized IDs (`tr_<hash>`), SHA-256 manifests in both dirs.
- **Blinding verified:** blind exports ONLY {t, bead1, bead2, trapL_cmd, trapR_cmd} + calibrated k + polarity marker + sampling/filter metadata; NO binding/Pi times, chemical states,
  angles, head coords, F8 ext, assigned stiffness, or expected step leak; private truth not referenced from the package.
- **Physics (generator-side): calibration recovers k by equipartition (0.021/0.056/0.102); attachment = clear variance drop (~6.9→2.6 nm rms @0.05); pointed-first step ~7 nm
  matches noise-free truth; step scales with trap stiffness (7.5/6.9/6.0 nm @0.02/0.05/0.10 = compliance division of an intrinsic ~8 nm stroke); kext_true≈0.62 (NOT the F8 spring 1.0).**
- **PENDING (separate session):** independent analyst (blind_package ONLY) → `analyst_results.json` → `python3 private_truth/unblind_compare.py` → `docs/TWOBODY_BLIND_TWEEZERS.md`.
  Analyst prompt `blind_package/BLIND_ANALYST_PROMPT.md`; notes `RUN_LOGS/twobody_blind_tweezers/GENERATION_NOTES.md`. **No detachment/catch-release/ensemble until the blinded result is reviewed.**

### 2026-07-14 — EXPERIMENT 3E: Brownian + stereospecific binding capture (frozen ADP·Pi) — binding naturally recruits the 3D +30° basin; chemistry LICENSED; NO canonical change

Adds normal Brownian motion + a stereospecific binding SEARCH to the two-body motor, frozen in the ADP·Pi pre-stroke state, and shows it NATURALLY recruits poses at the
validated 3D basin WITHOUT snapping/reconstructing. Default-off `[NON-CANONICAL TWO-BODY PROTOTYPE]` (`softbox/TwoBodyConverterMotor.java`, `-exp3e`/`-twobody-capture`); NO Pi-
release/stroke/ADP/ATP/catch-slip/gliding; NO canonical change; `BoA-v1ref` byte-clean; **3C & 3D preserved byte-identical** (3E is new methods only). CPU-only ≈7 s. Report
`docs/TWOBODY_BINDING_CAPTURE.md`; artifacts `RUN_LOGS/twobody_binding_capture/` (+ `PREREGISTRATION.md`, `exp3e_summary.png`).
- **SEARCH:** the neck-lever Brownian-SWINGS about the FIXED tail anchor ((φ,ψ) diffuse under FDT torques + converter spring on θ=ψ−φ; common swing free). The converter SLAVES
  ψ≈φ+θ_s (θ_s=−30°) ⇒ near φ≈30° the head presents ψ≈0 at the actin site — the stereospecific basin. Trap-held filament (Brownian off). All gates in the LOCAL ACTIN MATERIAL
  FRAME (via bhat/eup/econv ⇐ Rm) ⇒ rotation-covariant, no world-axis bias. NAMED explicit tolerances (dist 3nm, ψ<25°, φ<25°, θ<20°, preload<2pN, E<15kT), NOT tuned to a rate.
- **LATCH not snap:** on all-pass, latch boundSeg + bindArc = the CURRENT material coordinate, KEEP (φ,ψ); the F8/converter/bind potentials then relax it (θ_s frozen, no Δθ). No
  teleport, no coord change, no setting φ=30°.
- **STUDY (260 dilute multi-seed episodes):** 252 captures (96.9%); capture pose **φ=29.0±11.2° ψ=−1.1±8.3°** (AT the +30°/0° basin), E=1.9±1.8 kT, preload 1.46 pN, bindArc
  499±3 nm interior, **0% implausible (E>15kT)**; genuine search (capture-time 632±2806 steps, tail ~24k). Rejection-by-gate: the orient(ψ)/lever(φ)/energy gates do the selecting.
- **REPLAY (separate, 140 native captures + 3D Δθ=60° stroke):** **140/140** pointed-first, 5-8nm axial (6.91±0.05), ≤2nm transverse (0.12±0.07), stiffness 0.5-2 (0.644±0.004),
  low preload, load-sensitive ⇒ native captured poses PRESERVE the 3D mechanics. The basin is REACHED by binding, not imposed.
- **CONTROLS:** spatial-only (orient gates OFF) → 100% accept but poses scatter (φ=±66° ψ=±63°) + **28.3% implausible** (E up to ~1000 kT) = why stereospecificity matters (rejects
  non-physical bonds); narrow(±8°)/broad(±55°) control capture SPREAD/realism but NOT the replayed stroke (relaxation basin absorbs the spread ⇒ 6.90-6.91 nm across all windows);
  polarity+rot90+rot3D acceptance ALL 0.983 (covariant, no world-axis); restart bit-identical; timestep — acceptance ≈dt-robust, relaxation dt-EXACT (φ→30.0°/ψ→0.0°/conDist→0).
- **DECISION:** binding naturally recruits the basin; tolerance width does NOT strongly control stroke/stiffness (relaxation-basin-absorbed); native captures preserve 3D mechanics
  ⇒ **the search is ready for the ADP·Pi→ADP transition — chemistry integration LICENSED as the next experiment.** **No canonical change; production defaults + `BoA-v1ref` unchanged.**

### 2026-07-14 — EXPERIMENT 3D: axial-stroke geometry remapping of the 3C two-body motor — Outcome A (geometry alone solves it); chemistry LICENSED; NO canonical change

Realigns the 3C lever swing so the arc SAGITTA (transverse) cancels, hitting the target 5–8 nm axial with ≤1–2 nm transverse. Default-off `[NON-CANONICAL TWO-BODY PROTOTYPE]`
(`softbox/TwoBodyConverterMotor.java`, `-exp3d`/`-twobody-axial`); NO chemistry/binding/detachment/catch-slip/gliding; NO canonical change; `BoA-v1ref` byte-clean; **3C preserved
byte-identical** (build3c refactored into a parameterized build3core with 3C-constant defaults + an η DOF gated off in stepC ⇒ all 7 3C CSVs reproduce bit-for-bit). CPU-only ≈6 s.
Report `docs/TWOBODY_AXIAL_GEOMETRY.md`; artifacts `RUN_LOGS/twobody_geometry_search/` (+ `PREREGISTRATION.md`, `exp3d_summary.png`).
- **MECHANISM (the whole result):** the 3C transverse (~6 nm) is the lever ARC SAGITTA — its swing (φ:−30°→−88°) sits entirely on the pointed side of vertical. In the strong-binding
  limit a lever point moves axial=L_B(sinφ_post−sinφ_pre), transverse=L_B(cosφ_post−cosφ_pre). **Symmetrizing the swing about the vertical (φ_pre=Δθ/2)** ⇒ transverse=0,
  axial=−2·L_B·sin(Δθ/2). Pure GEOMETRY: only the PRE-STROKE lever lean moves (−30°→+30°); the FIXED motor-frame Δθ SIGN is unchanged (barbedDir still out of target/torque/routing).
- **STAGE 1 (kinematic Pareto):** the symmetric prediction is EXACT — along φ_pre=Δθ/2 transverse≡0. Feasible Pareto front = that line: (20°,40°)→5.5, (25°,50°)→6.8, (30°,60°)→8.0 nm
  axial, all transverse 0. Refine picks **φ_pre=+30°, Δθ=60°** (keeps 3C's converter stroke ⇒ the ONLY change is the re-aim). [Fixed a false-positive overlap gate: head-center-near-
  filament-axis is normal binding contact, NOT an overlap — the real check is the head crossing to the filament's far side + head/anchor interpenetration.]
- **STAGE 2 (full mechanics, leader φ_pre=+30°/Δθ=60°, ref k_F8=1/κ_conv=128/κ_bind=512):** **k_ext=0.645 pN/nm** (bracket 0.45–1.40; skeletal), **stroke=6.91 nm** (3C 3.62),
  **transverse=0.09 nm** (3C 6.02 — ~65× down), **preload≈0**, iso-stall 4.78 pN, τ≈0.20 ms. Δφ=−57° (lever swing)/Δψ=+0.8° (head actin-aligned) = the lever-arm mechanism.
  **Load** (opposing→barbed): stroke 6.91→4.57 nm, completion 0.96→0.71, genForce→4.84 pN (load-sensitive, no servo; transverse ≤1.9 nm at 5 pN). **Polarity:** force-on-actin pointed,
  glide pointed-first; swap reverses world/preserves relative; rot90 & rot3D covariant. 7 candidates all in-band + handedness OK.
- **STAGE 3 (η) NOT NEEDED:** geometry solved both requirements. Bounded T1-passive `[COARSE-GRAINED TRANSVERSE REGISTRATION]` probe on the 3C geometry (illustrative only) reduces
  its 6.02→3.22 nm transverse at soft k_η=0.1 pN/nm — a partial, softness-dependent absorption; the symmetric geometry removes the sagitta at source with zero added compliance ⇒ not adopted.
- **TIMESTEP/LEDGER:** external stroke/transverse/peak+plateau force/angles **dt-INVARIANT** to <0.001 nm across {5e-6…5e-7}; work-ledger residual converges O(dt) (0.39→0.10) — the same
  fast-lever discrete-dissipation artifact as 3C, NOT a leak; fixed anchor does zero work (never integrated).
- **OUTCOME A / chemistry LICENSED** on this geometry (add binding/ADP·Pi→ADP Δθ-switch/ADP-release/ATP-detach one at a time; fine-dt gliding = regression target). Caveats: k_ext≤k_F8;
  transverse grows modestly under heavy load; fast lever needs finer dt for the ledger only; fixed anchor still defers substrate compliance. **No canonical change; production defaults + `BoA-v1ref` unchanged.**

### 2026-07-13 — EXPERIMENT 3C: topologically faithful 2-DOF head–converter–lever motor + material-frame handedness — Outcome B (viable AFTER flipping the material-frame ordering; the earlier stroke was BACKWARD); chemistry LICENSED; NO canonical change

Replaces the 3A/3B PINNED CAM (fixed neck-lever + single arm swinging about a fixed pivot; stroke sign taken tautologically from b̂) with the intended head–converter–lever
topology, and decides handedness from MEASURED pre/post trajectories. Default-off `[NON-CANONICAL TWO-BODY PROTOTYPE]` (`softbox/TwoBodyConverterMotor.java`, `-exp3c`); NO chemistry;
NO canonical change; FDT bit-unchanged (Gate 1); `BoA-v1ref` untouched. CPU-only ≈1.9 s. **ALL 26 gates PASS.** Report `docs/TWOBODY_TOPOLOGY_CORRECTION.md`; artifacts `RUN_LOGS/twobody_topology/`.
- **TOPOLOGY:** Body A = ellipsoid motor domain 9×5.5×4.5 nm carrying MATERIAL points r_F8=(3.5,1.5)/r_conv=(−3.5,−1.5) nm, |Δ|=7.6 nm (NO rod, NO head-arm body); Body B = neck-lever
  L_B=8 nm rotating (orientation FREE) about a FIXED-POSITION anchor. Generalized coords φ (lever about anchor), ψ (head); converter joint CLOSED by construction (C=A+L_B·ûB(φ);
  x_H=C−R(ψ)r_conv; x_F8=C+R(ψ)(r_F8−r_conv)), θ=ψ−φ, U_conv=½κ_conv(θ−θ_s)². Passive stereospecific U_bind=½κ_bind(ψ−ψ_actin)². Production F8. LINEARLY-IMPLICIT 2×2 with the F8
  Gauss-Newton stiffness k·J⊗J (REQUIRED — the tiny head makes the F8/head mode τ<dt otherwise).
- **HANDEDNESS (load-bearing, non-tautological):** Δθ FIXED in the motor frame (b̂ used ONLY in binding pose + analysis — access audit: postTargetSel=0, converterTorque=0, routing=0
  ⇒ Gate 8). MEASURED: original Δθ=−60° ⇒ F8·b̂=+7.60 nm BARBEDWARD (biologically REVERSED); corrected by FLIPPING the material-frame ordering (Δθ→+60°, Outcome B — NOT force/displacement
  ×−1) ⇒ F8·b̂=−3.98 nm POINTEDWARD, filament glide·p̂=+3.62 (pointed-first). **The earlier 3B/legacy stroke direction was BACKWARD.**
- **LEVER-ARM MECHANISM (M2):** strongly-bound head (κ_bind≳128) expresses the stroke as NECK-LEVER SWING (Δφ≈−58°, Δψ≈0) with the head actin-aligned — the biological lever swing;
  free head (κ_bind=0) splits (Δφ−24°/Δψ+34°, the soft regime). **Passive k_ext free-head 0.008 → bound-head 0.954 pN/nm** (skeletal for κ_bind≳128). Active stroke 3.62 nm, load-sensitive
  (→1.85 at 5 pN), preload 0, no servo. Ledger converges O(dt) to 3.1% @2.5e-7 (fast lever/converter discretization, not a leak).
- **LEGACY compare (M5):** corrected3C k_ext=0.64/Δφ=−57.6°(swings)/glide+3.62(POINTED); legacyCam k_ext=0.99/Δφ=0(frozen)/glide−0.43(BARBED) — **the cam and the articulated motor have
  OPPOSITE handedness for the same Δθ** (why the 3B tautology hid the reversal).
- **RENDERING:** typed `objects` JSON (physical_body/physical_bond/diagnostic_vector, each labeled; role NOT from color/width/order); the 3B "long diagonal line" was the pinned-cam
  head-arm (converter→F8 rod) — REMOVED (the ellipsoid material points encode the separation). 10 typed `-3js` sequences.
- **⇒ OUTCOME B (clearly corrected, on the CORRECTED topology not the legacy cam) ⇒ chemistry integration LICENSED** (add binding/nucleotide-target-switch/detachment/gliding one at a
  time on this faithful + polarity-correct prototype; fine-dt gliding = regression NOT fitting target). Caveats: large lever-arc transverse ~6 nm (flatter geometry later); fast converter
  needs finer dt; fixed anchor defers substrate compliance. NO canonical change.

### 2026-07-13 — EXPERIMENT 3B: biological two-body geometry remap + EXPLICIT actin polarity — Outcome A (scaled + polarity-correct); chemistry LICENSED; NO canonical change

Remaps the Exp-3A two-body prototype to a defensible coarse-grained myosin geometry AND makes actin barbed/pointed EXPLICIT in state/logs/JSON/viewer/tests. Default-off
`[NON-CANONICAL TWO-BODY PROTOTYPE]` (`softbox/TwoBodyConverterMotor.java`, `-exp3b`); NO chemistry/binding/gliding added; NO canonical change; FDT bit-unchanged (Gate 1);
`BoA-v1ref` untouched. CPU-only ≈1.1 s. **All 20 gates PASS.** Report `docs/TWOBODY_GEOMETRY_POLARITY.md`; artifacts `RUN_LOGS/twobody_geometry_polarity/`.
- **POLARITY AUDIT (executed code, Part V):** UNAMBIGUOUS — end1=coord−½L·uVec, end2=coord+½L·uVec; bindArc(s) increases end1→end2; **barbed=end2=+uVec, pointed=end1=−uVec**
  (`AxLockGateHarness`/`AgingHarness`/`directedSwing` "pointed→barbed"); canonical glide=pointed-first(−uVec)="correct". ⇒ **Outcome C refuted.** Exp-3A's +θ stroke dragged
  the filament +x=BARBED-first=biologically BACKWARD ⇒ 3B defines the working stroke via the stored b̂ (sweep F8 point toward pointed=−b̂).
- **GEOMETRY REMAP (Gates 2/3):** motor-domain ellipsoid 9×5.5×4.5 nm (semi-axes 4.5/2.75/2.25, hydro r≈4.6 nm) · **R_A=8 nm** (converter→F8 arm, DISTINCT from motor size) ·
  neck–lever **L_B=8 nm** (renamed; NOT S2/tail) · rigid calibration anchor. General-frame build (bhat/eup/econv) ⇒ arbitrary orientation.
- **PASSIVE (remapped):** rigid α=1.000 (Gate 14); k_ext = series(k_F8, κ/R_A²) EXACT after remap (resid ~1e-5), monotonic 0→k_F8 (κ=64→0.500, 576→0.900, ∞→1.000);
  trap+dt invariant (Gates 15/18). Active stroke pointed-directed 2.6–6.2 nm ~90% geometric, completion 0.96 (Gate 16).
- **POLARITY MECHANICS (measured dot products vs stored b̂/p̂):** **P1** clamped: F on actin·b̂=−3.518 pN (POINTED, Gate 9), F on motor·b̂=+3.518 pN (BARBED, Gate 8),
  Newton-exact · **P2** free filament glide·p̂=+4.388 nm (POINTED-FIRST, Gate 10) · **P3** swap b̂ (geometry fixed) ⇒ world −4.388→+4.388 REVERSES (Gate 11) · **P4** rotate
  assay 90°+3D ⇒ glide 4.388 / force −3.518 BIT-IDENTICAL to unrotated (COVARIANT, Gate 12) · **P5** reverse target ⇒ −4.388 (nonbiological sign control) · **P6** load vs b̂:
  completion resist 0.821<free 0.959<assist 1.081 (Gate 17). **⇒ Gate 13 no-world-axis-bias PASS** (depends only on stored b̂ + geometry, not ±x).
- **LEDGER (Gate 19):** the remapped converter is FASTER (γ_θ ∝ R_A²; R_A 10→8 shrinks γ_θ ⇒ τ_conv<dt for stiff κ) ⇒ the coarse-dt work residual is a DISCRETIZATION
  artifact (explicit F8-torque lags), converging 0.003→**0.0017** as dt→0 (κ=64); filament-rot dissipation=0 (centred attach). A real remap consequence (finer dt for stroke
  dynamics), NOT an energy leak.
- **Geometry controls:** R_A 6/8/10 → k_ext 0.780/0.667/0.561, glide 5.91/4.39/3.50 nm, force −4.99/−3.52/−2.75 pN — R_A trades stiffness↔stroke; **polarity signs invariant.**
- **Viewer/JSON (Gates 4/5/6/20):** every `-3js` frame carries an explicit `"polarity"` block (barbed/pointed coords+dirs, material-coord direction, motor-step/force-on-actin/
  glide vectors + b̂/p̂ projections) + distinct endpoint SHAPES (barbed broad cap / pointed narrow) + arrows; 8 matched sequences; serialization exact (P0).
- **The two-body kinematic decomposition DIFFERS from canonical (fixed neck-lever + swinging F8 grip vs canonical fixed grip + swinging lever) but the OBSERVABLE is identical**
  (force on actin pointed, glide pointed-first). **OUTCOME A ⇒ chemistry integration LICENSED** (add binding/nucleotide/detachment/gliding one at a time on this scaled +
  polarity-explicit prototype; fine-dt gliding = regression target). Caveats: k_ext≤k_F8 ceiling; stall F8-limited; rigid anchor (real substrate compliance deferred); faster
  converter needs finer dt. NO canonical change.

### 2026-07-13 — EXPERIMENT 3A: two-body converter motor, optical-trap characterization — Outcome A (VIABLE); NO canonical change

First replacement-motor prototype. A DEFAULT-OFF `[NON-CANONICAL TWO-BODY PROTOTYPE]` (`softbox/TwoBodyConverterMotor.java`, `-exp3a`): head + fixed lever-tail,
ONE converter DOF θ with elastic potential ½κ_θ(θ−θ_s)², production F8 (align OFF), rigid anchor — **NO J1/J2/F9/F10/AXLOCK/DIRSWING/XB_IMPLICIT2**. CPU-only ≈1.3 s.
**New file + 1-line dispatch; NO tracked/canonical source changed; FDT bit-unchanged (Gate 1 PASS); `BoA-v1ref` untouched.** Report `docs/TWOBODY_CONVERTER_TRAP_CHARACTERIZATION.md`;
artifacts `RUN_LOGS/twobody_converter/`. All 16 gates PASS.
- **Design:** a rigid head arm of radius R_A=10 nm pivots about a FIXED converter point P (=rigidly-anchored lever-tail's proximal end); F8 attach at radius R_A; θ the single
  in-plane coordinate (roll/out-of-plane KINEMATICALLY locked, yVec≡ŷ ⇒ 1 DOF, no ball joint, no hidden mode). Converter integrated SEMI-IMPLICITLY (unconditionally stable
  all κ; κ→∞ ⇒ θ→θ_s rigid limit). Effective converter stiffness at the F8 point = κ_θ/R_A². F8 = production `bondForces`, material-latched bindArc (never relatched).
- **Stage 0/1:** zero preload exact (F8=0, convTorque=0); rigid converter (θ frozen) reproduces the Exp-2B fixed-head reference **α=1.000** (Gate 4). ⇒ Outcome F (hidden
  compliance) REFUTED, force routing correct.
- **Stage 2/3 — the two-body motor is a CLEAN EXACT SERIES SPRING:** k_ext = 1/(1/k_F8 + R_A²/κ_θ), matching measured to ~1e-5. Monotonic 0 (κ=0, the free-rotating sphere)
  → k_F8 (κ→∞, fixed head). **k_ext ≤ k_F8 (F8 is the stiff series ceiling).** @k_F8=1: κ=100→0.500, κ=1000→**0.909 pN/nm (skeletal band)** vs the canonical three-body ~0.02.
  Trap-invariant (k_motor=0.500 flat). Gates 5/6/7/12 PASS. (One stiff-F8/soft-converter corner ill-conditioned → small negative k_ext, reported not clipped.)
- **Stage 4 — finite external stroke:** a θ_s: θ_pre→θ_post shift (NOT a trajectory/servo/re-aim/relatch) sweeps the F8 point, dragging the material-latched filament. External
  stroke 2.5–8.1 nm (~90% of geometric R_A·sinθ_post); **completion RISES with κ (99% at κ=1000)**. Gate 8.
- **Stage 5 — load/stall:** opposing force clamp 0–5 pN drops converter completion **0.92→0.12** (Gate 9), generated force rises to match; NOT a servo (Gate 10); fully
  reversible. Isometric stall **2.6 pN — F8-COMPLIANCE-LIMITED** (half the rigid κΔθ/R_A=5.24 bound; ceiling k_F8·R_A·sinθ_post≈5 pN). Under a constant-force clamp the filament
  stroke is ~isotonic (load pre-deflects the soft converter); the stall shows in COMPLETION + isometric force.
- **Ledger (Gate 14):** active-stroke ΔU_target = ΔU_conv+ΔU_F8+ΔU_trap+dissipation, **residual 0.2%** — the injected converter free energy is mostly DISSIPATED by the head
  swinging through γ_θ (adding converter rotational dissipation was required to close it; was 0.65 without). Timestep dt-invariant (Gate 13); sign reverses (Gate 15); 6 `-3js` (Gate 16).
- **THE HEADLINE — Outcome A (VIABLE) + Outcome D (tradeoff) REFUTED:** a stiff converter (κ≳300 pN·nm/rad²) simultaneously gives skeletal-range stiffness (0.75–0.91·k_F8) AND a
  near-complete load-sensitive stroke (both RISE with κ — no conflict). The two-body reaches ~0.9 pN/nm (vs canonical ~0.02) because it has ONE compliance + a RIGID anchor —
  realizing the Exp-2A "collapse to a stiffer two-body" recommendation and the Exp-2B fixed-head finding. **DECISION: PROCEED to chemistry integration** (converter stiff, k_F8
  chosen for the target combined series stiffness; fine-dt gliding = regression target, not fitting target). NO canonical change made. Caveats: k_ext≤k_F8 ceiling; stall
  F8-compliance-limited; rigid anchor (real substrate compliance deferred — the next series-compliance term).

### 2026-07-13 — EXPERIMENT 2B: fake-coupler stiffness-transfer ladder — Outcome A (exact F8 recovers ~100%); the 1.0→0.65 loss is HEAD-SIDE compliance, NOT F8 geometry; NO model change

Deliberately non-biological diagnostic: how a coded F8 spring becomes the blinded-inferred stiffness as we add, one at a time, 3D geometry, bond orientation,
material attachment, filament translation/rotation, off-axis torque, trap compliance, and a fixed spherical head — and where the settled Exp-2A **1.0→0.65**
(H8 frozen-motor / F8-only) loss localizes. CPU-only, ≈3.5 s. **New behaviour ONLY in new `softbox/LaserTrapFakeCoupler.java` + a 1-line `-exp2b` dispatch in
the untracked `LaserTrapHarness` + `scripts/lasertrap_fake_analyze.py`; NO tracked/canonical source changed; FDT regression bit-unchanged (Gate 1 PASS);
`BoA-v1ref` untouched; default-off, `[NON-CANONICAL FAKE COUPLER]`-labelled.** Report `docs/LASER_TRAP_FAKE_COUPLER_LADDER.md`; artifacts `RUN_LOGS/lasertrap_fake_coupler/`.
- **Exact F8 (Gate 3):** every F8 arm calls the PRODUCTION `CrossBridgeSystem.bondForces` with the F9/F10 alignment coeff = 0 (`xbParams[2]=0`) ⇒ the pure
  **zero-rest-length** Hookean spring `F=myoSpring·(site−tip)` + its exact R×F torque, NOT reimplemented. Head = a frozen (or, F7, freely-rotating-about-a-pinned-
  centre) MotorStore head sub-body; seg reaction via the production CSR `segGather`; traps = validated `applyTraps3D`; blinded paired-±step estimator (Exp-2A).
- **THE STRUCTURAL FACT:** F8 is zero-rest ⇒ its linear stiffness tensor is ISOTROPIC `k·I` ⇒ orientation/preload/off-axis-torque cost NOTHING at linear order; any
  loss must be MOTION of the parts. The ladder measured this instead of assuming `cos²θ`.
- **Transfer curve F0/F1/F6 (trap 0.05):** α = k_blinded/k_assigned = **1.000** for k_F8 ≤ 1.5; at k ≥ 2 k_motor is **UNIDENTIFIABLE** (follow<5%, trap-limited —
  reported NaN not clipped, Exp-1b Outcome D); k_obs saturates toward k_trap (instrument limit, NOT coupler saturation). **F0 (scalar spring) ≡ F1 (axial F8) ≡ F6
  (fixed sphere)** — all recover 100%.
- **Localization (native stage-E, k=1; bonds span 13–157°, 2–7 nm, n=48):** F1 axial 1.000 · **F2 orient 1.0000 · F2 +native preload 1.0000 · F3 +filament rotation
  1.0000 · F4 off-axis z-bond ¼/⅛L rot-ON 0.9999/0.9995 (filRot 0.4–0.5°, torque ~1e-22 N·m) · F5 torque-cancel 1.0000** — every pure-F8 geometry recovers full k.
  **ONLY F9 (canonical frozen motor = Exp-2A H8) = 0.6534.** ⇒ the 0.65 loss is NOT F8 spring/orientation/preload/attachment/torque/filament-rotation; it is the
  **head-side canonical machinery** (F9/F10 alignment torques + XB_IMPLICIT2 coupled solve) that F9 carries and the pure-F8 arms omit.
- **Spherical head (the mechanism, direct):** **F6 fixed = full k**; **F7 free-rotating = α 0.48→0.14→0.042, k_motor SATURATES ≈0.17 pN/nm** as k_F8 rises (a
  fixed-magnitude head-rotation compliance in series — the many-body analog of the canonical body); **F8 orientation-restrained → recovers F6** (validates the
  rotational reading). ⇒ **Outcome G + E.**
- **Is 0.65 constant?** NO. Fixed-F8 arms α=1.000; the head-compliance analog (F7 / real motor) α FALLS with k (saturates) ⇒ 0.65 is one point on a saturating curve,
  not a transmission constant. **B/C/D/H all REFUTED; controlling = A, with G+E as the loss mechanism.** Confirms & mechanistically explains Exp-2A Outcome E.
- **Closure/dt/Brownian:** F1 centred net force/torque = 0, work-ramp resid 2.3e-6 (Gate 13); F1 & F6 dt-invariant (Gate 12); Brownian F1/F6 mean-Ftrap~0 rms~0.2 pN,
  F7 rectifies (~0.28 pN), |F8|~2.4–3.3 pN light-head inflation (detachment off ⇒ high-F overrepresented; NO 12 pN cap referenced). 8 `-3js` sequences (Gate 14).
- **DECISIONS:** fixed spherical head (F6) is the clean full-stiffness reference for a two-body prototype; a rolling head NEEDS an explicit orientation potential
  (F7 too soft); stiffen the head/body pathway BEFORE touching F8 (F7 saturation ⇒ raising F8 alone can't overcome a compliant head). **NO canonical F8 change made
  or recommended.** Recommendation for the anchor/two-body study recorded in the report §13.

### 2026-07-13 — EXPERIMENT 2A: native-pose DYNAMIC compliance localization (time-resolved trap + one-DOF holds) — Outcome E (distributed), F8 is skeletal-stiff; NO model change

First step of the mechanical-stiffness intervention study: localize WHICH freedom causes the Exp-1b softness before adding any spring. CPU-only,
**new behaviour only in untracked `LaserTrapHarness` (`-exp2a`) + `scripts/lasertrap_localization_analyze.py`; no tracked/canonical source changed; FDT
regression bit-unchanged (Gate 1 PASS); `BoA-v1ref` untouched; default-off.** Full run ≈30 s (40 snapshots/stage, n=20 used). Report
`docs/LASER_TRAP_COMPLIANCE_LOCALIZATION.md`; artifacts `RUN_LOGS/lasertrap_compliance_localization/`.
- **Time-resolved blinded estimator** `k_obs(t)=ΔF_trap/Δx_cmd` (paired ±) + compliance-corrected `k_motor(t)=paired ΔF-slope/paired filament-follow-slope`
  (NaN, not clipped, when follow<5%). **Diagnostic HOLDS H0–H8** = exact kinematic projections pinning ONE DOF to its captured value each step, reporting
  reaction force/torque/work; `[NON-CANONICAL DIAGNOSTIC HOLD]`, default-off, NOT models.
- **Stage 1 (Gate 2) — estimator VALIDATED:** motor-free peak `k_obs`=k_eff exactly, plateau→0; **known scalar-spring recovered to 100.0% across 3 springs×3
  traps, FLAT vs trap** ⇒ the Exp-1b trap-dependence is genuine multibody ill-conditioning, NOT estimator failure; synthetic reproduces Exp-1 (0.0019/0.0040).
- **Stage 2 baseline:** early `k_obs@10µs`≈0.099≈k_trap (the INSTRUMENT, not the motor) decaying to the soft plateau ⇒ **Outcome A (bandwidth) REFUTED**
  (no stiff-early MOTOR mode); plateau stiffens ~1.6× A→E; trap-dependence persists (Outcome-D caveat); native pose persists (frozen-relaxed ≈ minimal-settle); linear.
- **Stage 3 holds (compliance-corrected `k_motor`@plateau, mean B,E):** H0 0.019 · **H2 rod-rotation(anchor pivot) 0.054 (leading single DOF)** · H7 rigid-chain
  0.027 · **H8 frozen-motor/F8-only 0.653 — INSIDE skeletal 0.5–2!** ⇒ **F8 + attachment geometry are NOT the ceiling (Outcome F REFUTED)**; the softness is the
  **~34×-softer articulated body IN SERIES with F8**. J1/J2/head holds ≈0 (reaffirms J2-null); even locking all internal articulation (H7) recovers ~1% of the
  H0→H8 gap; H2 alone ~5%. **Holds quasi-neutral** (reaction work ~1e-18–1e-20 J, H2 injects 0 force) ⇒ genuine transmission change, not immobilization (Gates 5,10).
- **Gates:** G1–G11 all PASS (G8 H2 improves across full trap bracket; G9 dt-stable, H8 +3.5% reported). Telemetry: motion taken up by anchor extension + F8, joints small.
- **OUTCOME E (distributed architectural compliance)** with B flavour (rod pivot about the tail anchor = leading single contributor). **Ranked next:** (1) rod-orientation
  restraint about the anchor (cheap/interpretable/partial); (2) tail-anchor trans+rot stiffening; (3) **simplified two-body spherical-head prototype — LICENSED** (no single
  hold, nor the internal rigid-chain, reaches skeletal; only whole anchor/rod-body rigidification does — but F8 itself is already skeletal-stiff, so the two-body job is to
  remove the series articulated-body compliance, NOT fix F8); (4) J1/J2 transmission NOT recommended; (5) attachment geometry NOT the limiter. **No intervention implemented.**

### 2026-07-13 — EXPERIMENT 1b: native-pose BLINDED optical-trap stiffness — Outcome D (not uniquely identifiable) over B (canonical soft mode); NO model change

Measurement/identifiability follow-up to Exp-1's flag that its synthetic vertical pose (J2=0°/62.9° collinear) is non-native. CPU-only,
**new files only — `git diff` on tracked source EMPTY** (canonical untouched; `BoA-v1ref` untouched; default-off). Extended `LaserTrapHarness`
(`-nativegen`,`-exp1b`); `LaserTrapSystem` reused. Four ordered stages: generate native poses → snapshot A–E → blinded 3D-trap replay → analyse.

- **Native generation (Gate 2):** composed the EXACT canonical stepOrig WITH binding/cycle/release ON (Lymn-Taylor, ADP·Pi-only bind), filament
  velocity-clamped v=0, **dilute 64-motor bed** (clamped filament ⇒ independent single-molecule episodes, the episode-kernel trick — the unbound
  free-jointed arm floods a 0.1 µm sphere so 1-motor binding is diffusion-limited). Canonical geometry (anchor −0.05, fil z=0). 60 snapshots/stage × 4 seeds.
- **Gate 4 coordinate reconciliation:** SAME atan2 unsigned J2 formula as the native audit + Exp-1; native means **A/ADP·Pi 104°, E/ADP 142°**
  (match audit 103°/122°); Exp-1's **0°/62.9° = collinear synthetic assembly**, non-native. Same formula, different poses.
- **Gate 3 restart fidelity PASS; Gate 6 power PASS.**
- **BLINDED stiffness (external observables only; k=ΔF_trap/Δx_fil):** median **A 0.0154 → E 0.0310 pN/nm** (stiffens ~2× with age, tracks J2),
  broad (p5–p95 ~0.002–0.056), fracNeg 2–7%, 0 unstable. **Native ~8× stiffer than synthetic (0.0019/0.0040) — refutes a pure synthetic artifact —
  but still 16–65× below skeletal (0.5–2 pN/nm); ~0% of events reach skeletal.**
- **Gate 7 trap-invariance FAIL ⇒ Outcome D:** compliance-corrected k = 0.017/0.025/0.029 at trap 0.02/0.05/0.10 pN/nm (49% spread) — the motor is
  comparable-to-softer than the trap ⇒ correction ill-conditioned ⇒ NOT uniquely identifiable. **Gate 8 timestep PASS (0.3%).** Gate 10: native
  pose PERSISTS (drift ~2 nm); native-instantaneous ill-posed (relaxation transient), relaxed is the identifiable value.
- **Secondary (unblinded AFTER freezing primary):** within stage E, r(k,anchorExt)=+0.37, r(k,|F8|)=+0.37, r(k,J2)=−0.18…−0.28 ⇒ tail-anchor +
  F8 load are the leading compliance predictors (the anchored body pivots; consistent with Exp-1 + episode kernel). Brownian |F8| median 3.4 pN,
  p99 7.5, tail ~8.9 pN (thermal rectification; detachment OFF ⇒ high-force overrepresented; NO 12 pN cap in canonical, `-forcecapdetach` is separate).
- **OUTCOME D (not uniquely identifiable) over B (canonical soft mode), C flavour (pose/age spread), NOT A (native≠synthetic-artifact).** Gates 1–6,8,9,11
  PASS; G7 FAIL (=the Outcome-D signal); G10 reported. **NO model change.** Intervention is scientifically motivated but NOT implemented; ranked
  candidate compliance sources (tail-anchor pivot #1, articulated J1/J2 #2, F8 projection #3) for a later one-factor default-off study gated on the
  blinded trap observable. Report `docs/LASER_TRAP_NATIVE_POSE_STIFFNESS.md`; prereg+log+CSV+figure `RUN_LOGS/lasertrap_native/`; viewer `threejs_native_*/`.

### 2026-07-13 — EXPERIMENT 1 (+Stage 0b): 3D trap + passive forced-bound canonical-motor compliance — CONDITIONAL PASS; Exp-2 licensed

Ordered two-stage compliance measurement, CPU-only (GPU reserved for the fine-dt sweep). **New files only — `git diff` on tracked
source EMPTY** (no canonical/production file touched; `BoA-v1ref` untouched). Extended `LaserTrapSystem` (`applyTraps3D`: vector
diagonal-tensor trap, kTr=0 recovers the axial-only Exp-0 law) + `LaserTrapHarness` (`-0b`, `-exp1`).

- **Stage 0b (3D trap dumbbell, no motor) — all 6 tests PASS:** k_effAx=2kAx, k_effTr=2kTr, **kθ=kTr·L²/2·1e-6 matched to 0.1%**,
  translational covariance FDT-correct (axial 1.00/transY 0.97/transZ 0.87), angular sub-thermal by the known **BRotCoeff=0.5** knob
  (reported, NOT gated on naive kT/kθ), deterministic axial τ dt-invariant 0.10%. Pretension 5 nm (0.25 pN) stabilizes orientation
  (kθ rises) without changing axial k_eff (Gate 4).
- **Experiment 1 — EXACT canonical composition (Gate 5 by construction):** the `GlidingHarness.stepOrig` mechanics subset (joints→
  anchor→bondForces[F8/F9@90/AXLOCK]→applyHeadForce→directedSwing→integrate→XB_IMPLICIT2 couple) with the springs baking verbatim;
  passive = forced-bound at the material midpoint (boundSeg=0, bindArc=½segLen, material-latched), binding/release/cycle removed,
  nucleotide frozen (DIRSWING retained as the fixed state's potential). NO surrogate motor equations.
- **Key results:** both states equilibrate to plateau (ADP·Pi F8=0.153 pN lever-0°; **ADP F8=0.320 pN, DIRSWING→lever-60° J1=59° J2=63°**).
  Force–displacement LINEAR/SYMMETRIC (±0.5–4 nm). **k_motor,eff = 0.0019 (ADP·Pi) vs 0.0040 (ADP) pN/nm — +113%, ADP ~2.1× stiffer**
  (state-dependent compliance differs measurably). **Series identity k_obs=1/(1/k_trap+1/k_motor) EXACT (resid 0.000) ⇒ whole-motor
  stiffness cleanly IDENTIFIABLE** (Gate 11). Timestep dt-invariant 0.03% (Gate 9). Pretension-independent (1/5/10 nm). **Absolute
  stiffness ~100–1000× SOFTER than skeletal (~0.5–2 pN/nm)** — dominated by the anchored articulated body PIVOTING about the tail
  anchor (near-vertical F8 bond; the filament follows the command ~98%, F8 barely changes, head-chain translates with it); a real
  finding with a geometry caveat (may not represent the load-bearing engaged cross-bridge). **J2 accommodates (~0.65°/nm; 63° in ADP)
  but does NOT set incremental stiffness ⇒ reinforces the settled near-neutral-hinge result.**
- **Controls:** axial-only trap gives **0 stiffness** (filament escapes transversely) vs 3D 0.0018 — materially different, 3D essential.
  Brownian: deterministic |F8|=0.15 pN vs stochastic-mean 3.54 pN = light-sphere-head thermal RECTIFICATION (magnitude), not a basin shift.
- **Gates:** G1–G7,G9,G10,G11 **PASS**; **G8 energy CONDITIONAL** (multibody rotational/joint-mover dissipation not captured; force/disp
  closure exact). **Outcome CONDITIONAL PASS.** Conditions carried to Exp-2: (a) absolute stiffness geometry-dependence (§7.1), (b) energy
  closure approximate. **Experiment 2 (deterministic active working-stroke) LICENSED.** Report `docs/LASER_TRAP_PASSIVE_MOTOR_COMPLIANCE.md`;
  prereg+logs+CSVs+figure `RUN_LOGS/lasertrap_motor/`; viewer `threejs_lasertrap_motor_{adppi,adp}/`. `run_lasertrap.sh -0b|-exp1`.

### 2026-07-13 — EXPERIMENT 0: virtual optical-trap FILAMENT calibration assay — all 7 gates PASS; CONDITIONAL PASS (Exp-1 licensed)

Setup-validation experiment BEFORE any motor: prove the optical-trap geometry, force balance, thermal equilibrium,
relaxation, timestep behaviour, energy accounting, logging, and visualization are correct. **No motor / chemistry /
binding / crosslinker / turnover.** **CPU-ONLY** (GPU reserved for the fine-dt gliding sweep, ~89% util; the harness
refuses `-gpu`). **New files only — `git diff` on tracked files EMPTY** (canonical bytecode unchanged; `BoA-v1ref`
untouched): `softbox/LaserTrapSystem.java` (endpoint trap force+torque, the `ContainmentSystem` r-in-metres
convention), `softbox/LaserTrapHarness.java`, `scripts/run_lasertrap.sh`, `scripts/lasertrap_analyze.py`.

- **Scene:** ONE rigid actin rod (`FilamentStore` n=1, L≈1 µm) between two axial-projected harmonic traps on the
  derived endpoints (`F=−k[(x−x0)·f̂]f̂`), composing the SHARED drag/Brownian/rigid-rod-Langevin/derive systems.
  Rotation LEFT FREE and MEASURED (not suppressed). A single rigid segment cannot carry internal strain ⇒ A2 trivially
  clean. The optional `applyAxisPrep` orientation term stayed **OFF** (not needed).
- **Analytic backbone (derived, not assumed):** the two endpoint x-offsets ±(L/2)u_x cancel in the force sum ⇒
  `F_net=−(k_L+k_R)(x_c−x_eq)` orientation-independent ⇒ **k_eff = k_L+k_R** (NOT one trap stiffness), effective drag
  = γ_∥, `⟨δx²⟩=kT/k_eff`, `τ=γ_∥/(1e6·k_eff)`, `x_eq=F/k_eff`.
- **Phase A (deterministic):** A1 net/torque = 0, no drift; A2 follows to ≤1.2e-7 µm, internal strain 0; A3 tension =
  k·d EXACT with correct signs, net 0; A4 τ_meas 1.31344 ms vs pred 1.31844 ms (0.38%); A5 x_eq=F/k_eff <0.001%,
  **R²=1.0000000**, linear both signs. Deterministic dt-ladder: τ 1.31344→1.31594→1.31719 ms (→1.31844), **finest-two
  |Δτ|/τ = 0.09%** (noise-free timestep leg); k_eff invariant <0.003%.
- **Phase B (thermal, canonical Brownian, 8 paired seeds × dt{1e-5,5e-6,2.5e-6} × 0.3 s):** equipartition var/var_pred
  = **0.985 ± 0.018 (n=24)**; timestep paired Δvar/var_pred (finest two) = −0.050±0.032 (within noise, reported
  directly). Angular excursion 3.4–7.1° RMS, transverse 0.1 µm RMS — no tumbling/escape (axial-only traps don't confine
  transverse/orientation; a real 3D bead trap would).
- **Phase C (step recovery):** 2/5/8/11 nm × 3 stiffnesses — raw step fully recovered, peak force = k_eff·step, τ∝1/k
  (3.29/1.31/0.654 ms). Observation operator (moving-avg 50 + downsample 20) kept SEPARATE from raw, NOT tuned.
- **Energy (Gate 7):** free-relax ΔU = dissipation (residual 0.38%); differential ramp W_center = ΔU + dissipation
  (residual 0.0%).
- **Gates:** G1 default-path (empty diff + FDT CPU regression unchanged) · G2 force balance · G3 equipartition · G4
  relaxation · G5 timestep (deterministic 0.09% + thermal within noise) · G6 viz (230 `-3js` frames, dumbbell + traps +
  attachments + connectors + scale in the EXISTING viewer schema; geometry numerically verified: 0→+40→0 nm) · G7
  energy — **all PASS.**
- **Outcome: CONDITIONAL PASS.** All gates green; the ONE carry-forward condition is that axial-projected traps do NOT
  confine transverse/orientation and a forced-bound motor loads those DOF ⇒ Exp-1 must choose full-3D traps / weak axis
  prep / monitored-free explicitly (do NOT tune it). Single-rod idealization + provisional stiffness bracket
  (0.02/0.05/0.10 pN/nm, NOT biological) are the other carry-forward notes. **Experiment 1 (passive forced-bound motor)
  LICENSED.** Report `docs/LASER_TRAP_FILAMENT_CALIBRATION.md`; figure `RUN_LOGS/lasertrap/lasertrap_summary.png`;
  prereg + logs + CSVs `RUN_LOGS/lasertrap/`. Runner CPU, ~1.2 s full assay; no canonical default changed.

### 2026-07-12 — FINE-dt V₀ REFERENCE: canonical rigid-clamp force zero is operationally converged at ≈13.3±0.5 µm/s; production dt overestimates it by +2.7 µm/s (+20%)

Well-powered follow-up to the under-seeded timestep ladder in `TIMESTEP_SERVO_AUDIT`. **Measurement-only — NO physical-model or production-setting change:** ran the existing default-off CPU `-vclamp` harness at dt={1e-5, 5e-6, 2.5e-6, 1.25e-6} s with the canonical `SPHEREHEAD+AXLOCK+DIRSWING+XB_IMPLICIT2+LYMN_TAYLOR` stack; F9 frozen at 90°, DIRSWING 0°→60°, J1/J2 native angular springs off; `BoA-v1ref` untouched. Used the validated d2000/matbox50 compact clamp, **constant 80 ms physical duration** with constant 26.7 ms physical warm-up, step counts 8k/16k/32k/64k, **8 paired seeds identical across every arm**, and a refined near-zero velocity grid v={10,12,13,14,15,16,18} µm/s (+8 for production): 232 runs total.

* **Fixed-velocity convergence — decisive anchor:** production→5e-6 lowers f̄_available significantly at v=12/14/16 by approximately −0.07/−0.07/−0.08 pN, whereas both subsequent halvings are statistically unresolved at all three velocities. The three fine force–velocity curves are mutually near-coincident; the production curve is shifted upward.
* **Joint local fit f=a+bv, V₀=−a/b:** **16.07 [15.23,17.60]** µm/s at dt=1e-5 → **13.53 [12.58,14.66]** → **13.01 [12.43,13.55]** → **13.41 [12.76,14.21]** at the three fine timesteps. The fine estimates overlap, span only 0.52 µm/s, and are stable to leave-one-seed-out, dropping either outer velocity, and five alternative fit windows.
* **Canonical numerical statement:** over the tested fine-timestep range, the rigid-clamp force zero is operationally stable at **V₀_fine≈13.3±0.5 µm/s**. The routine production timestep gives **V₀_prod≈16.1 µm/s**, an upward bias of **ΔV₀≈+2.7 µm/s (+20%)**, exceeding the pre-registered ±2 µm/s tolerance. Production dt remains useful for routine qualitative work, but its quoted V₀ is not numerically converged.
* **Mechanism of the dt shift @v=12:** as dt decreases, mean bound count rises **3.98→5.39**, lifetime rises **0.52→0.63 ms**, attachment frequency falls **1514→1308 s⁻¹**, and net episode impulse falls **+0.087→+0.030 pN·ms**. Finer dt therefore gives **more and longer attachments but less net forward impulse per attachment**. The isolated DIRSWING stroke is already dt-converged; the residual bias lies in sustained cross-bridge force during continuous sliding.
* **Interpretation:** a finite force zero exists at every timestep, so the model’s capacity for density-dependent gliding saturation is unchanged. Refinement moves the quantitative ceiling downward but does not remove the ceiling. Do **not** infer the asymptotic free-gliding plateau by dividing clamp V₀ by the prior ~1.4 finite-density force-balance discrepancy; measure the free-gliding plateau directly.
* **Status:** **resolved fine-timestep reference**, not a formal proof of the mathematical dt→0 limit. Report the empirical result as **13.3±0.5 µm/s over dt≤5e-6 s**, and attach the +2.7 µm/s timestep bias wherever the production value ≈16 is quoted. No routine dt change made. Report: `docs/FINE_DT_V0_REFERENCE.md`; figure: `docs/FINE_DT_V0_REFERENCE.png`; raw logs: `RUN_LOGS/v0fine/`; pre-registration: `RUN_LOGS/v0fine/PREREG.txt`.


### 2026-07-12 — FINE-dt V₀ REFERENCE: converged rigid-clamp force-zero = 13.3 [12.8,13.8] µm/s; production dt biases V₀ +2.7 (+20%) HIGH (Outcome A; E rejected)
Well-powered follow-up to the servo audit's under-powered Part-6b V₀ ladder ("~13±2", n=2–3). **Measurement-only —
NO code change** (ran the existing default-off `-vclamp` harness at 4 timesteps; motor model / rates / force laws /
kinetics / production dt all unchanged; `BoA-v1ref` untouched; CPU basin arbiter). Canonical stack confirmed default
(SPHEREHEAD+AXLOCK+DIRSWING+XB_IMPLICIT2+LYMN_TAYLOR; F9 frozen 90°, DIRSWING 0°↔60°, J1/J2 angular off). d2000
compact clamp bed + matbox 50 (the validated FORCE_VELOCITY geometry), **80 ms physical window held constant**
(warm-up=M/3 ⇒ constant *physical* equilibration — the Part-6a lesson), steps ∝1/dt (8k/16k/32k/64k), **8 paired seeds
identical across arms**, v∈{10,12,13,14,15,16,18}(+8 prod). 232 points, ~7.5 core-h.
- **Fixed-velocity paired convergence (the robust anchor):** Δf̄(dt→dt/2) paired within seed — the **1e-5→5e-6 drop is
  SIGNIFICANT** at v=12/14/16 (−0.07/−0.07/−0.08 pN), but **5e-6→2.5e-6 and 2.5e-6→1.25e-6 are BOTH non-significant**
  (CIs span 0). Force converged by 5e-6.
- **Joint local linear fit** f=a+bv → V₀=−a/b, paired-seed bootstrap: **16.07 [15.2,17.6] (1e-5) → 13.53 → 13.01 →
  13.41 [12.8,14.2] (1.25e-6).** Three fine arms compatible (spread 0.52, overlapping CIs) ⇒ plateau. Stable under
  leave-one-seed-out, drop-lowest-v, drop-highest-v, and across 5 fit windows (fine arms ±0.45).
- **dt-limit models:** Model A (plateau over finest 3) = 13.32 SELECTED (fixed-v force flat below 5e-6). Model B
  first-order intercept 12.4, Model C p=2 intercept 13.0 — both bound the reference in [12.4,13.0]; 4 levels don't
  justify a free exponent. **Reference V₀_fine = 13.3 [12.8, 13.8] µm/s** (combined paired bootstrap 13.43 [13.20,13.67],
  widened for the between-arm+window systematic).
- **Production bias ΔV₀ = +2.68 [+1.60,+4.18] µm/s (+20%) ⇒ EXCEEDS the pre-registered ±2 tolerance ⇒ Outcome E
  (production adequate) REJECTED.** **Outcome A (resolved fine-dt reference).**
- **Mechanism (dt→0 @v=12):** N_bound RISES 3.98→5.39, lifetime 0.52→0.63 ms, J_attach FALLS 1514→1308, net episode
  impulse FALLS into drag +0.087→+0.030 — more/longer attachments, less net forward impulse per attachment = the
  cross-bridge sustained-force-under-sliding (duty) ceiling, NOT the stroke (the stroke is dt-converged, servo-audit
  Part 6a). Confirms the servo-audit decomposition at 8× power.
- **Consequence (informational):** V₀_fine/1.4 ≈ 9.5 µm/s operative free-glide ceiling (vs 16/1.4≈11.4 at production dt)
  — nearer biological Vmax~8 (ζ_eff flagged approximate: measured at production dt). Fix to earn 13.3 in production =
  the standing cross-bridge SUB-STEP, NOT a routine dt cut (1.25e-6 = 8× wall). Report `docs/FINE_DT_V0_REFERENCE.md` +
  `.png`; raw `RUN_LOGS/v0fine/`; pre-reg `RUN_LOGS/v0fine/PREREG.txt`. Extends `docs/TIMESTEP_SERVO_AUDIT.md`,
  `docs/FORCE_VELOCITY_TEST.md`, `docs/FORCE_BALANCE_CLOSURE.md`.

### 2026-07-12 — TIMESTEP & SERVO-WORK AUDIT: canonical DIRSWING is a CONVERGED FINITE STROKE (not a servo); production-dt V₀ is ~25–45% HIGH (Outcome A + E, C-rider; B refuted)
Audited whether canonical DIRSWING is a converged finite stroke or a dt-dependent active servo, and whether the
production-dt mechanics are timestep-converged. New default-off byte-identical instrumentation (`-vclamp 8` FVROW
`fbar_avail=0.13541` unchanged): **`-servoaudit`** — deterministic single forced-bound motor (all Brownian off), the
only clean substrate (zeroing motor Brownian in the CARPET kills binding — thermal search is what reaches the
filament); per-step rotation-vector distributions, per-channel MIDPOINT signed work, cumulative DIRSWING work vs age,
closed-cycle perturbation. Plus **`-detmotor`** and a stochastic-`-vclamp` **V₀ dt-ladder** (1e-5→1.25e-6, seeds).
- **DIRSWING = CONVERGED FINITE STROKE (Outcome A).** ~98% of its work is done in the first 0.1 ms after ADP·Pi→ADP
  (95%-acquisition at 0.06 ms; post-acquisition remainder ~4–5%); cumulative W_DIR plateaus (~5.15 kT). It is a FIXED
  rotational spring (springs `swingParams[4]=−refDt` ⇒ dt cancels to refDt) — target-active, but a target that stays
  active is NOT a servo.
- **SERVO REFUTED (Outcome B).** Closed-cycle displacement challenge (out→hold→back→hold ×2, amp 4/8/12 nm): net
  DIRSWING work over the closed cycle is small, **≤0 (dissipative), dt-stable, NEVER net-positive** (−0.008/−0.038/−0.094
  kT @1e-5, essentially unchanged to 1.25e-6). No repeated net-positive energy injection.
- **Per-step rotation is a benign ∝dt discretization artifact (Outcome E).** Lever max/step 13.03→6.59→3.31→1.67 as dt
  halves (exactly ∝dt); the physical-time trajectory converges. Bounds the prior doc's "±30°/step thermal-off" head
  jitter (deterministic-constraint part ≤13°/step, dt-vanishing; rest was thermal). Estimator artifact (F) ruled out
  (robust rotation vectors + midpoint work). Deterministic run also REMOVES the head-jitter confound the disambiguation
  PART 4 flagged: clean NET channel work — DIR R=1.00/W⁻=0 (one-time conversion), F8 R=14.3 (reversible bond breathing,
  net≈0), F9 net-negative ⊥-maintenance, F10 net-positive plane reorientation.
- **Pose / single-motor force / stroke-work CONVERGE** (θ_J1 49.9°, |F8| 2.57 pN, cumW_DIR ~5.15 kT flat to <1% over 8×
  dt) — once the pre-stroke equilibration is held at constant PHYSICAL time (constant STEP-count gives a spurious ±8%
  non-monotone from the slow post-stroke settling mode — an equilibration-window artifact, not mechanics).
- **ENSEMBLE V₀ is NOT dt-converged (Outcome C rider).** f̄_available(v) zero-crossing: **17.8 (1e-5)** → noisy **~13±2**
  (11.8/15.3/12.4) at finer dt — a ~25–45% production-dt overestimate. Robust fixed-v read: at v=16 the carpet still
  DRIVES forward (+0.028 pN) at 1e-5 but is in NET DRAG (−0.01…−0.13 pN) at ALL finer dt. Decomposed: occupancy Nbound
  RISES as dt→0 (0.54→0.75) yet per-bound drive FALLS → the shift is the **cross-bridge sustained-force-under-sliding /
  duty dt-ceiling** (`dt-faithful-ceiling`, `gliding-reconvergence`), NOT the stroke (the static single-motor stroke
  converges). Recommended fix = the standing cross-bridge sub-step, NOT a DIRSWING change.
- **Verdict:** no persistent-servo behavior and no stroke-mechanics non-convergence ⇒ **do NOT replace DIRSWING.** The
  quantitative gliding ceiling remains dt-unconverged at production dt (localized to the cross-bridge duty clock).
  Audit-only; canonical model unchanged; `BoA-v1ref` untouched. Report: `docs/TIMESTEP_SERVO_AUDIT.md`; code
  `-servoaudit`/`-detmotor` in `GlidingHarness`; runs `RUN_LOGS/servo_ladder_eqconst.txt`, `RUN_LOGS/servo_full_1e-5.txt`,
  `RUN_LOGS/v0_ladder.txt`; `scripts/run_servo_v0_ladder.sh`.

### 2026-07-12 — CANONICAL STROKE DISAMBIGUATION: ONE power stroke (DIRSWING), NOT two; F9 is a FROZEN-90° ⊥-maintainer — and the PLATEAU_ORIGIN_AUDIT "F9-dominant stroke" was a 120°-vs-90° DIAGNOSTIC BUG (Outcome A + E)
Resolved a suspected inconsistency: the code audit said SPHEREHEAD freezes F9 at 90° with DIRSWING the stroke, but
PLATEAU_ORIGIN_AUDIT reconstructed a dominant nucleotide-switched 90°→120° F9 "stroke." Audited the LIVE production
kernel (`-strokeaudit`, default-off byte-identical: snapshots the exact pose `bondForces` uses, reads the actual
`bondData` it wrote, reconciles per channel).
- **LIVE-CONFIRMED (v=0 AND v=16, every step): `xbParams[9]=f9Frozen=1` ⇒ `restF9=90°` in ALL nucleotide states.**
  Recompute of the head torque with restF9=90 matches live `bondData[3..5]` to **0.0000 pN·nm**; restF9=120 is off by a
  fixed **52 pN·nm**. **F9 is nucleotide-INDEPENDENT — the ⊥-maintainer, NOT a stroke.**
- **DIRSWING is the SOLE nucleotide-triggered stroke:** its lever target switches **0°→60° exactly at ADP·Pi→ADP**
  (`swRest` 0→60 at the transition step, `swErr` then decays 88°→10° over ~0.1 ms = the lever swinging). J1 angular
  converter is OFF (`jointParams[3]=0`, replaced by DIRSWING). **⇒ ONE stroke, not two. Outcome B (two strokes) REFUTED.**
- **PART 4 work:** raw τ·ω confounded by head-jitter (both channels large), but DIRSWING work is **front-loaded**
  (pre+stroke 136 ≫ plateau 22, transition-active) vs F9 **duration-proportional** (plateau 112, ongoing constraint);
  the decisive discriminator is the target change (DIRSWING yes / F9 no).
- **OUTCOME A (one stroke) + OUTCOME E (my prior diagnostic bug).** `plateauBalance()` used `cocked?120:90` ignoring
  `f9Frozen` ⇒ inflated T9 62→ (true) **24 pN·nm**, F9 dev −35°→ (true) **−5.9°**. **FIXED** (reads f9Frozen; live d90=0).
  **The "F9-dominant stroke" claim is RETRACTED**; corrected, F8's counter-torque is **F9-⊥ (24) + AXLOCK (23)
  co-dominant**, neither a stroke. **PLATEAU_ORIGIN_AUDIT structural conclusions SURVIVE** (constraint-set, thermal-scale
  ~2.3 kT, frustrated stroke, AXLOCK load-bearing, the 3 fidelity levers) — only the F9 mislabel was wrong. PART 5
  two-stroke ablation NOT triggered (F9 not a stroke). **Audit-only; `BoA-v1ref` untouched.** Report:
  `docs/CANONICAL_STROKE_DISAMBIGUATION.md`; correction banner on `docs/PLATEAU_ORIGIN_AUDIT.md`; code `-strokeaudit` +
  `plateauBalance()` fix in `GlidingHarness`.

### 2026-07-12 — PLATEAU-ORIGIN AUDIT: the V₀-setting prestress is a CONSTRAINT-SET, thermal-scale, FRUSTRATED-F9-stroke residual (largely honest emergent mechanics; 3 named idealization levers)
Follow-up to EPISODE_KERNEL: what MAINTAINS the bound-ADP forward F8-strain plateau that sets V₀, and is it defensible?
Extended `-epkernel` with a **pose-derived plateau-band force/torque/energy balance** (`plateauBalance()`: re-computes
the exact canonical-stack torques — bondForces F8/F9/F10-AXLOCK, directedSwing, MotorJointSystem J1/J2, TailAnchor — from
the body pose; touches NO kernel ⇒ default-off **byte-identical**, PART-1 completeness identity unchanged). Grid v=0,16 ×
neck 40/60/80 × 4 seeds. **Framing correction carried:** m_f is survival-conditioned; no causal mechanics/kinetics split
re-asserted.
- **CONSTRAINT-SET, not stroke-set (decisive):** the whole balance RE-EMERGES across a **1.9× nominal neck-swing change**
  (F8 |F| 3.95/3.99/4.00, F9 torque 62/63/64, AXLOCK 23/23/23, dev9 −35/−36/−37, devAx 26/25/25 — all flat). Only Tsw
  (smallest term) and devJ1 (no restoring torque) track neck. Torque-level confirmation of the kernel's neck-angle
  disconnection.
- **Dominant torque = F9** (the nucleotide rest-angle switch 90°→120° = the modeled power stroke, T9≈62 pN·nm), balanced
  by F8-restoring (TH≈33) + **AXLOCK** (hF10≈23, 37% of counter-torque) + a near-complete swing (≈6). J1 angular converter
  is OFF (jointParams[3]=0, replaced by DIRSWING) ⇒ Tj1=0 (faithful, verified vs sc.jointParams).
- **The F9 stroke is FRUSTRATED:** the bound head sits ~85° (F8-anchoring + AXLOCK win), NOT the 120° target ⇒ the nominal
  reorientation is ~fully absorbed; residual = a SMALL forward strain (**0.82 pN axial of a 79%-transverse 3.95 pN**),
  storing only **~2.3 kT**. NOT a large artificial preload. d_relax≈0.7nm ≪ d_peak≈6nm because the free J1/J2 rotational
  hinges (angular springs off) let the lever/rod recoil + F8 holds the bound head → the stroke isn't held.
- **Verdict — primarily OUTCOME 1 (honest emergent mechanics):** dominated by a PHYSICAL mechanism (F9 stroke),
  thermal-scale, re-emergent ⇒ V₀≈16 is a fairly honest consequence of the modeled stroke; NO single idealized artifact,
  NO smoking gun. **3 named, licensed fidelity-preserving levers (NOT built):** (A) AXLOCK's lab-n̂=+Z axial-plane lock
  (gliding-assay idealization, co-sets forward directedness) → make it physical/compliant; (B) the dt-dependent fracMove
  F9/AXLOCK torques (∝1/dt, magnitude un-converged) → dt-converge (dt line); (C) the free J1/J2 hinges (lever-arm doesn't
  hold the stroke) → a stiff transmitting lever. Primary Vmax lever stays the catch-slip shape (VMAX_SENSITIVITY).
- **PART 3 (statistical debt closed):** paired per-seed xCatch ΔV₀ = **−8.65 [−10.14, −7.17]** (bootstrap; all 4 seeds
  −6.7…−10.6, dwarfs seed SD 1.80). **Audit/logging only; no constraint change; `BoA-v1ref` untouched.** Report:
  `docs/PLATEAU_ORIGIN_AUDIT.md`; code `plateauBalance()`+PLATROW in `GlidingHarness`; runs `RUN_LOGS/2026-07-12_plateau_grid.txt`.

### 2026-07-12 — EPISODE-KERNEL ACCOUNTING: V₀≈16 is a bound-state F8-STRAIN BALANCE carried by the force WAVEFORM, not d/τ, not lifetime; the nominal stroke is DECOUPLED from the effective d_eff
"Explain the ceiling, don't correlate with it." Built the full AGE-RESOLVED episode kernel (`-epkernel`, additive to the
`-vclamp`/`-prestroke` clamp; default-off **byte-identical**, completeness identity Σbins≡completed+censored idErr ≤
5e-15 across all runs ⇒ no force dropped): per attachment-age `a` → survival `S(a|v)`, age-conditioned mean glide force
`m_f(a,v)`, F8 tip−site strain, converter angle, per-state nucleotide fraction, catch-slip hazard; per episode → T,
ADP-lifetime, sign-reversal age/distance, I₊/I₋/net, effective actin-level working displacement d_peak/d_relax, bind &
stroke-onset snapshots. CPU deterministic, d2000 `-matbox 50`, v=0…20, 4 paired seeds.
- **RECONSTRUCTION GATE PASS:** `⟨I(v)⟩ = ∫S·m_f da` reproduces the measured per-episode impulse (0.1–2 %) and its zero;
  kernel V₀ 15.98 ≡ measured 15.92 ≡ force-f̄ zero 16.00.
- **NESTED-MODEL VERDICT: only Model 3 (measured kernel) survives.** Model 1 `d_eff/T̄` ≈ 8.9 and Model 2
  `2d_eff·E[T]/E[T²]` ≈ 9.2 both FAIL at the low-v anchor (they only "match" 16 if fed the v=16 self-consistent values —
  circular). Why: the **force waveform is a two-phase transient+plateau, NOT `k(d−vt)`** (a fast stroke spike absorbed in
  ~0.05 ms + a sustained bound-ADP plateau); the **dwell is not exponential and reshapes with v** (CV 0.96→0.75).
- **DECISIVE COUNTERFACTUAL — the WAVEFORM carries V₀, survival only SCALES:** freeze S at its v=0 shape, let only
  `m_f(a,v)` move ⇒ impulse zero stays **V₀=16.1**; freeze `m_f` at v=0, let only S move ⇒ impulse **never crosses zero**
  (survival shortening drops magnitude ~40 % but makes no zero). ⇒ V₀ is a **force/cross-bridge-strain balance**: the
  sustained ADP-plateau holds a net-forward F8 strain (~+0.5 pN at v=0) that the sliding-induced resistive strain erodes
  to zero at v≈16 (strain `mrel` tracks `m_f` one-for-one).
- **The nominal stroke is DECOUPLED from the effective d_eff (PART 3, Claude's hypothesis CONFIRMED):** d_peak ≈ 6 nm but
  **d_relax ≈ 0.7 nm** (compliant body absorbs ~85 % — the per-episode view of `STROKE_COMPLETION_STRAIN_TEST` PART 1); a
  **1.9× nominal neck-angle swing (40°→80°) moves d_eff ~2 % and V₀ < 10 %.** xCatch (2.5→1.0 nm) drops V₀ 16→7.8 with
  **d_eff unchanged**, by **steepening `m_f(a,v)`** (lower catch-force-sensitivity ⇒ resistive back-strained heads persist
  ⇒ survivor-conditioned force falls faster with v). ⇒ **xCatch is the dominant lever because it is the knob on the
  survivor-conditioned force waveform** — unifying `VMAX_SENSITIVITY_25C` (catch-slip shape dominant) with the waveform
  finding. **Logging only (PART 3 existing flags); no model change; `BoA-v1ref` untouched.** Report:
  `docs/EPISODE_KERNEL_ACCOUNTING.md`; code `-epkernel` in `GlidingHarness`; runs `RUN_LOGS/2026-07-12_epkernel_*.txt`.

### 2026-07-11 — STROKE-COMPLETION-vs-STRAIN TEST: load-dependent completion is the c·f̄ AMPLITUDE null, NOT a V₀ lever (measure-before-build → DON'T build)
Does strain-dependent stroke COMPLETION move the force–velocity ZERO (a real, fidelity-preserving V₀ lever) or only
scale AMPLITUDE (the c·f̄ null that worsens the density problem)? The one hypothesis surviving `PRESTROKE_DISTORTION`.
**Verdict: OUTCOME 2 — it does NOT move the zero; it mildly scales amplitude. Do not build** (nor the Option-4
converter re-architecture it would take to test a lever this shows is null).
- **PART 1 prerequisite (does the EXISTING stroke already stall under load?) — NO, it completes FULLY at every load.**
  New `-strokeload` (single-motor quasi-static, default-off byte-identical) + a read-only converter-completion
  accumulator in the `-vclamp` clamp (θ_J1=∠(û_lever,û_head), 60°=full; FVROW byte-identical). Canonical DIRSWING
  completion is **flat at ~100–108 % of 60° across v=0→20** (65.2°→60.0°, only ~8 % decline). Quasi-static: a static
  filament offset ±24 nm is **ABSORBED** by the compliant J1/J2/anchor springs (|s_ax|<0.08 nm, segFx≈0.05 pN) ⇒ the
  stroke force is **transient**, completion held ~98 % — so the load-dependence read MUST be the sliding clamp, not a
  static offset. ⇒ DIRSWING's "perfect axial advantage": no existing partial-completion to duplicate or strengthen.
- **PART 2 decisive cut (`-strokecomp E*`: θ_eff=θ_u+(θ_c−θ_u)·exp(−max(0,s_res)/E*), s_res=(tip−site)·f̂; default-off
  byte-identical) — the ZERO does NOT move (multi-seed).** f̄_available(v) grid, canonical vs E*=4/2/1, d2000 `-matbox
  50`. **3-seed V₀: canonical 15.1, E*=2 14.8 (Δ−0.2 n.s.), E*=1 13.8 (Δ−1.3, < 1 SD n.s.)** — the single-seed E*=1
  "11.9" was a **seed-0 low draw** (seeds 1,2: 14.1, 15.2). The **v=0** (no v-load) force is mildly cut −7/−11 %
  (amplitude present at zero velocity) and completion cut as a **parallel down-shift** (65°→48°, same shallow slope,
  NOT steepened) that barely moves f̄ ⇒ lever-completion is a **weak, loosely-coupled** force handle. Low-load in-spec
  check FAILS: every arm degrades the unloaded stroke without buying a robust V₀ shift.
- **Root cause:** the F8 axial strain the knob keys on is dominated by the **stroke's own tip-advance** (s_res>0 at
  v=0), so throttling completion is a **negative feedback on the productive stroke**, firing at all v ⇒ uniform
  amplitude, not zero-movement. The velocity-driven strain increment is tiny (`f8ax` −0.93→−1.43 nm, v0→20). ⇒ V₀≈16
  is a **STATIC over-drive** (stroke size / duty / rigid-clamp), matching `FORCE_VELOCITY_TEST`/`FORCE_BALANCE_CLOSURE`.
  `BoA-v1ref` untouched; production byte-identical. Report `docs/STROKE_COMPLETION_STRAIN_TEST.md`; raw
  `RUN_LOGS/2026-07-11_strokecomp_sweep.txt` + `_seeds.txt` + `strokecomp_analyze.py`.

### 2026-07-11 — PRE-STROKE DISTORTION ANALYSIS: no competence metric earns a geometry-gated commitment step (BAIL — honest negative)
Does a pre-stroke strain/competence metric justify a mechanically-gated stroke-commitment ("bailout") step — i.e. does
pre-stroke distortion **(a) rise with sliding velocity AND (b) predict unproductive episodes at FIXED velocity**, or
would a gate be an efficiency-reducer dressed as mechanism? **Verdict: BAIL** — the gate is NOT the missing mechanism.
- **STEP 0 — RE-RUN required.** Existing head-swing logs have the episode *outcome* only as an **aggregated mean**
  (`Iattach`) + commanded geometry (`-swingdiag`); **no** pre-stroke mechanical variables and **no per-episode pairing**
  ⇒ Q2 impossible from existing data. New `-prestroke` (additive, default-off **byte-identical**, FVROW verified): at
  each episode's first ADP·Pi→ADP transition capture the PRIMARY sign-only **virtual axial work** `whead=wsw+wf9`
  (`w=(τ̂×û_head)·(−x̂)·angle`, >0 productive; the **F9 head-reorientation is the productive channel**, stroke ∝
  HEAD_LEN — a first cut on the `directedSwing` lever channel was uniformly-signed, the 87°-artifact trap, avoided) +
  ΔU_stroke, F8 axial strain, J1 misalignment; paired with the episode net impulse. DIRSWING arm, v={0,2,4,8,12,16,20}
  ×seeds0–3, 12k steps, d2000 `-matbox 50`. **15 586 episodes**; FVROW reproduces V₀≈16 (setup validated).
- **THREE-QUESTION VERDICT (no metric passes all three as *mechanism*).** **Q1 (worsen with v): NO** for the virtual
  work — `wf9` incompetent-frac FLAT 0.020→0.029 (v0→20) ⇒ a **static filter, not a saturation mechanism** (can't lower
  V₀). **Q2 (predict at fixed v): YES (weak–moderate)** — within-v r(`wf9`,imp)≈0.30–0.36 (real, n≈2200), r(`f8ax`)≈0.28,
  r(`whead`)≈0.10. **Q3 (v0 population): YES** — frac(whead>0)=0.52, frac(wf9-productive)=0.98 (not an axis artifact).
  The only metric that **grows with v is F8 axial strain** (−0.93→−1.43 nm) — but that is cross-bridge **LOAD, not
  assembly distortion**; a gate on it duplicates the existing force-dependent catch-slip release + 12 pN break cap
  (efficiency-reducer, not new mechanism) and targets the wrong tail.
- **VARIANT-B RECONCILIATION (decisive).** Per-episode impulse ceiling is a **UNIFORM decline via collapse of the
  PRODUCTIVE tail** — p90 1.73→0.51 (Δ−1.22), p50 +0.12→−0.12 (zero @v≈16=V₀), **p10 only −0.34→−0.59 (Δ−0.25)**; ~⅘ of
  the change is in the upper half. **No emergent gate-able incompetent sub-population.** A *pre-stroke* gate cannot
  rescue productive episodes losing steam mid-attachment. Matches `FORCE_BALANCE_CLOSURE.md` PART 2 (impulse crosses
  zero at V₀, intrinsic to one attachment, not recruitment-masked).
- **⇒ Geometric commitment gating is NOT the missing mechanism; the ~1.4× over-Vmax is the STATIC over-drive
  (stroke/duty/rigid-clamp geometry), not a velocity-gated commitment step.** Three-arm follow-up + soft-`k_eff(ΔU/E*)`
  form left UNBUILT (ΔU_stroke flat with v, r≈0.13). No gate built. `BoA-v1ref` untouched. Report:
  `docs/PRESTROKE_DISTORTION_ANALYSIS.md`; raw `RUN_LOGS/2026-07-11_prestroke_grid.txt` + `prestroke_analyze.py`.

### 2026-07-11 — HEAD-FRAME SWING vs DIRSWING (force–velocity): H2 static penalty, NOT the fidelity path — the deferred-Stage-2 alternative FAILS
The accepted head-frame-swing experiment (does a less-idealized stroke lose **axial** productivity as the filament
slides ⇒ lower V₀ *through more realistic geometry*?). Single factor: swap `directedSwing` (swing ref f̂ = filament
axis) → the pre-existing `directedSwingHeadFrame` (swing ref ŷ_head×û_head = head frame), canonical stack otherwise
fixed. New flags `-headswing` (selector) + `-swingdiag` (additive commanded-geometry diagnostics: q_DIR, q_HF,
off-axis ∠(p̂_HF,f̂), transverse impulse); default-off **byte-identical** (git-stash pre/post FVROW char-identical).
`-vclamp` clamp force–velocity, CPU deterministic, `-matbox 50` d2000, VARIANT A full-binding, 15k steps, paired CRN
seeds 0–3, v-grid {0,2,4,8,12,16,20} refined ≤1 µm/s around each zero (104 runs).
- **STEP-0 audit (`docs/HEADFRAME_SWING_CODE_AUDIT.md`):** SINGLE FACTOR (only the −sinθ swing reference differs;
  θ/stiffness/torque-form/F8/F9/F10/AXLOCK/release/binding/cycle byte-identical). **AXLOCK does NOT override the swing
  target** — F9 (head.uVec), AXLOCK/F10 (head.yVec), swing (lever) are 3 distinct torque channels; coupling is indirect
  (through the head pose, across steps) ⇒ H3 NOT foreordained. Both targets live-recomputed (not frozen).
- **RESULT — H2 (static penalty), NOT H1, NOT H3.** V₀,DIR=16.07 [15.8,17.1], V₀,HF=11.70 [11.4,12.5],
  **ΔV₀=−4.35 [−4.95,−3.88]** (bootstrap 5000, paired). But the three H1 velocity-dependence signatures ALL fail:
  off-axis ∠(p̂_HF,f̂) is **FLAT ~87°** across all v (86.8°@0→87.6°@20, NOT +≥5°); q_HF slope ≈0 (axialProd ~+0.04,
  chronically non-axial); **D(v) POSITIVE at every v** (+0.05…+0.13, 11/12 excl 0 — head-frame is *less* velocity-
  sensitive, opposite of H1). Static v=0 deficit −34% (f̄ 0.435 vs 0.655). q_DIR≡−1.000 exact (DIRSWING commands a
  perfectly axial ref at all v). Episodes 555–697/run (≥100), right-censored <0.6%.
- **Mechanism (static, flagged):** the canonical F9(90°)+AXLOCK locks do NOT settle the head into û_head=±ẑ ⇒
  ŷ_head×û_head is ≈⊥ f̂ (~87° off) at ALL velocities (same in BOTH modes). The recast's "locked ⇒ ŷ_head×û_head=f̂"
  ideal is not realized ⇒ the head-frame swing sweeps largely off-glide; retains ~65% of DIRSWING drive via cosθ·û_head.
- **VERDICT:** head-frame is a **worse** stroke (less efficient, velocity-independently), not a ceiling mechanism and
  not fidelity-increasing — the OPPOSITE of the Stage-2-deferred goal. Its lower V₀ is a pure static-offset artifact,
  no velocity feedback. **No follow-on licensed** (H1 rejected ⇒ no free-glide validation; H3 rejected ⇒ no AXLOCK-
  relax experiment). If ever revisited, fix the STATIC v=0 geometry first (why locked û_head≠±ẑ), not force–velocity.
  Report `docs/HEADFRAME_SWING_VELOCITY_TEST.md`; runs `RUN_LOGS/swing_*`, analysis `RUN_LOGS/2026-07-11_headframe_swing_analysis.txt`.
  **⇒ The principled fidelity path pointed to by the Stage-2 deferral does NOT reach the band; return to Stage-2 fitted
  calibration is now the remaining lever (explicit PI-chosen provenance tradeoff).**

### [Vmax→25°C calibration] Stage 2 — DEFERRED BY CHOICE (not incomplete): decline to hit the band by falsifying measured rates

**Decision:** We can reach the biological gliding band (V₀ → ~4–8 µm/s, target ~4.2) with the Stage-1-shortlisted knobs — but we are choosing NOT to, because every path does so by moving experimentally-MEASURED parameters off their measured values:
- **ADP-release ↓ ~3× (1000→300/s) → V₀≈8** — clean mechanically (touches no PINNED quantity) but 300/s is **sub-skeletal** (skeletal ~500–1000/s) ⇒ drifts the motor's identity toward smooth/NMII kinetics.
- **xCatch/αCatch ↓** (stronger movers) — overrides **Guo&Guilford-measured catch-bond constants**, reshaping the measured lifetime-vs-load curve.

**Why deferred rather than done:** Stage 1's real finding is that the current motor architecture, with all rates at their measured skeletal 25°C values, has an **intrinsic ceiling ABOVE the biological gliding band**. Forcing V₀ into the band by tuning the measured constants would *hide* that finding behind a fitted number. We bank the finding instead: **we know how to lower V₀ and are declining the version that falsifies measured kinetics.** Candidate sets (A: ADP-only, B: catch-shape-only, C: split) are specified and buildable if we ever want the fitted version, but not pursued now.

**The principled alternative — next experiment:** pursue the band by making the motor MORE physically faithful, not less. The accepted **head-frame-swing vs DIRSWING** experiment tests whether a less-idealized stroke (head-frame, not continuously re-aimed at the filament each step) loses axial productivity as the filament slides (H1). If H1 holds, V₀ falls **through more realistic geometry** — the opposite provenance sign from Stage-2 tuning (which buys speed by *degrading* fidelity; head-swing would buy it by *increasing* fidelity). "Relax the swing efficiency" and "make the stroke more biological" are the same change if head-frame is the more realistic stroke. **⇒ Run the head-swing experiment next; return to Stage 2 only if head-swing does NOT reach the band and a fitted calibration becomes necessary (and then as an explicit, PI-chosen provenance tradeoff, documented as such).**

**Open target parameter (unchanged, still to pin if/when calibration resumes):** ionic strength — ~4.2 µm/s is the ~50 mM number; physiological ~150 mM is lower.

**Status:** Stage 0 (audit) + Stage 1 (sensitivity) done/committed. Stage 2 deferred-by-choice. Next: head-frame-swing experiment (its own accepted proposal).

# 2026-07-11 — Vmax calibration STAGE 1 (clamp V₀ sensitivity screen): V₀ is RELEASE-kinetics-limited, NOT stroke-limited
One-at-a-time clamp-V₀ sensitivity screen over the eligible (non-PINNED) knobs (per the STEP-0 audit), to rank which
move the ceiling. `-vclamp` f̄_available, CPU, `-matbox 50`, d1000 (V₀ density-indep, faster), adaptive grid
{0,4,8,12,16,20}, seed 0 (+seed-1 confirm). Added measurement-only default-off byte-identical override flags
`-adprate/-pirate/-atpdetrate/-koff/-acatch/-aslip/-xslip` (+ reused `-neckangle/-myospring/-xcatch`); baseline
byte-identical (additive gated branches only). Report `docs/VMAX_SENSITIVITY_25C.md`; raw
`RUN_LOGS/2026-07-11_vmax_sens_seed{0,1}.txt`. `BoA-v1ref` untouched.
**2-seed pooled log-sensitivities S=Δln V₀/Δln p (baseline V₀ 12.4/15.2 d1000, seed scatter significant):** xCatch
**0.69** ≫ αCatch **0.41** [robust top] » mid-cluster ADP-release 0.28 ≈ Pi-release 0.25 ≈ **neck-angle/stroke 0.20**
≈ myoSpring 0.17 ≈ ATP-detach 0.16 [seed-scattered, not cleanly ordered] » nulls αSlip 0.02 ≈ xSlip −0.02 ≈ **kOff
0.00**. **HEADLINES (survive 2 seeds):** (1) **catch-slip SHAPE (xCatch, αCatch) DOMINATES V₀** (robust #1/#2) ⇒ the
ceiling is **release-kinetics-limited**; **stroke size (neck-angle) is only mid-cluster (0.20), NOT the dominant
lever** — refutes naïve V≈d/τ_on "stroke is the lever". (2) **kOff has ZERO V₀ effect (0.00 both seeds)** — the clean
amplitude null (scales catch+slip ⇒ moves detach rate not the zero). (3) the **myoSpring CONTROL is NOT null (0.17
both)** — stiffness couples mildly into the zero (3-body geom + load-dependent release, audit H5). **Cleanest lever to
lower V₀ into ~4–8: slow ADP release ~3× (1000→300/s ⇒ V₀≈8 both seeds, stroke PINNED-untouched)** — maps to d/τ_on,
touches no PINNED quantity, though drifts sub-skeletal toward NMII; xCatch/αCatch move V₀ more but are
Guo&Guilford-measured catch-bond constants (provenance-expensive). **Neck-angle demoted: mid-cluster AND stroke-bound**
(5–8 nm ⇒ neck ~43–70°). **VERDICT: release dynamics dominate V₀, not stroke ⇒ Stage 2 builds candidate sets on the
release kinetics (slower ADP clock ± re-shaped catch), NOT stroke. Caveat: screen-precision; mid-cluster order needs
Stage-2 bootstrap.**

# 2026-07-11 — Vmax→25 °C calibration STEP 0 (READ-ONLY provenance audit): rates are a multi-temperature SKELETAL stitch, NOT single-T ⇒ temperature is NOT the lever (H1 near-dead)
Read-only gating audit before any temperature calibration — two frozen provenance tables. NO code/runs/`-tempC`.
Reports: `docs/MOTOR_PARAMETER_PROVENANCE_25C.md` (Table 2), `docs/GLIDING_TARGET_25C.md` (Table 1). `BoA-v1ref`
reference-only.
**TABLE 2 (model rates):** the live gliding motor (SPHEREHEAD+AXLOCK+DIRSWING+XB_IMPLICIT2+LYMN_TAYLOR default) is
**skeletal throughout**, at a MIX of ≥4 inherited temperatures: kT EXPLICIT **25 °C** (`Env.java:25`, PINNED); the
nucleotide cycle = **Howard 2001 Table 14-2** "shaded path" (rabbit fast skeletal) which is itself a **compilation
STITCH** — ATP-side (atpOn 2e4, hydrolysis 100) from Lymn & Taylor 1971 at **20 °C** + ADP release (onADP 1e3, the
τ_on/velocity-limiter) from Siemankowski & White 1985 at **~15 °C**; catch-slip (kOff 100, α 0.92/0.08, xCatch 2.5nm,
xSlip 0.4nm) = **Guo & Guilford 2006 = RAT skeletal HMM, "room temperature" (no numeric °C)**. ⚠️ Corrections: Env's
"Stam 2015" catch-slip cite = Stam 2015 *Biophys J* (NOT PNAS), a **simulation** (consumer, not the experimental
source = Guo&Guilford); the `NMII_BIOLOGY.md` NMII intent was **NEVER parameterized** into the gliding rates (code is
skeletal). Unitary force ~5 pN (Finer'94, PINNED) + working stroke ~5–8 nm (PINNED) = validation metrics, never
knobs. **H1 KEY:** the velocity-limiting ADP release (1e3/s) is **ALREADY ~25 °C-equivalent** (Siemankowski 15 °C
≥500/s × Q₁₀~2 → ~1000/s); round textbook values not a precise single-T set; and **NO per-transition Q₁₀ is cleanly
available** (only emergent velocity Q₁₀≈2.38 [JAP 2005, fast skel 10–25 °C] + overall ATPase Ea≈66 kJ/mol) ⇒ a
rigorous per-transition warm-up can't even be built without primary pulls (Nyitrai 2006 ADP-release T-dep paywalled),
and the one step that sets velocity needs no warm-up.
**TABLE 1 (target):** condition-matched 25 °C skeletal gliding Vmax = **≈4.2 µm/s** (Rossi 2012, fast rat skel HMM,
25 °C, 2 mM ATP, ~50 mM ionic — the one exact anchor; Kron&Spudich 3–4, Anson ~4 bracket it); spread **3–5 µm/s**.
Dominant hidden variable = IONIC STRENGTH (clean numbers at ~50 mM; V falls toward physiological 150 mM per Homsher
1992 ⇒ <4 there). The provisional "1.5–4" band's LOW end unsupported for skeletal 25 °C/low-salt; ~4 is the anchor.
The model's directed glide already sits in 3–5 µm/s (BIO_BOUNDCOUNT/FORCE_BALANCE) ⇒ little "missing Vmax."
**GATE VERDICT: rates are a mixed-temperature SKELETAL stitch, not one T ⇒ "apply one coherent 25 °C shift" is the
WRONG frame; temperature is near-certainly NOT the lever (H1 dead on arrival — ADP release already ~25 °C, no
per-transition Q₁₀, target already met). DO NOT run a temperature-scaling calibration; if a velocity change is
needed the lever is the mechanochemical operating point (stroke/duty/force-balance), not °C.** Sensitivity screen /
candidate sets / free-glide confirmation are moot under this verdict (were deferred pending this gate).

# 2026-07-11 — FORCE_BALANCE_CLOSURE: the clamp f̄(v) predicts free gliding to a factor ~1.4 (rigid clamp OVER-predicts ~40% on the arbiter) ⇒ model coherent, calibration is the frame (operative ceiling ~11–12); V₀≈16 density-independent; B-impulse crosses at V₀
Gated the "just calibrate V₀" leap by CLOSING the force balance N·f̄(v*)=F_drag(v*) against observed free-glide
speeds, + fixing the P_bound>1 denominator, + locating the Variant-B impulse zero, + a bootstrapped V₀ CI.
Measurement/analysis only; additive/default-off byte-identical (`-vdrag` + denominator fix + impulse SEM; default
path unchanged; `BoA-v1ref` untouched).
**PART 1 — balance CLOSES.** `-vdrag` (bare-filament drag, no motors): ζ_eff=0.401 pN/(µm/s), measured≡analytic
1e6·Σγ_par (overdamped v=F/γ exact, dt cancels; aeta=0.1 Pa·s ⇒ drag NOT anomalously low). Solving
avgBound(ρ)·f̄_bound(v*)=ζ_eff·v* with the clamp per-BOUND force curve: v*_pred≈5.2(d2000)/8.2(d4000).
**Arbiter-consistent (CPU clamp vs CPU free) d2000: observed velFitX 3.65±0.60 (3 seeds 3.49/3.01/4.45) ⇒
pred/obs ≈ 1.4 (range 1.2–1.7) — the rigid clamp OVER-predicts by ~40%.** (Vs GPU-free 4.40 the ratio is only
1.18, but that MIXES IN the separate ~20% CPU↔GPU gliding basin difference — the clean same-runner comparison is
~1.4; d4000 uses GPU-free 6.70 ⇒ ratio 1.22 is a LOWER bound, CPU would be ~1.4–1.5.) Case = "predicted >
observed": the clamp reproduces MAGNITUDE + DENSITY-SCALING (same ~1.4 ballpark both densities), model broadly
self-consistent, BUT the rigid-clamp idealization overstates the free-glide drive by ~1.4× (flexing/rotating/
wandering free filament ~40% less efficient than the rigid clamp) ⇒ **operative free-glide ceiling ~V₀/1.4 ≈
11–12, NOT the clamp's 16.** NOT a double-count/N-mismatch/order-of-mag miss. Observed grid (GPU): d1000
2.24/2.68, d2000 4.40/4.62, d4000 6.70/9.33, d8000 9.19/18.4; CPU d2000 velFitX 3.65±0.60 (arbiter, ~20% below
GPU = the basin diff).
**PART 2 — B-impulse crosses at V₀.** Primary = net impulse per COMPLETE episode ⟨I_ep⟩=∫f_g dt (not conditional
force). v=12→20: +0.163,+0.156,+0.056,+0.026,+0.022 pN·ms ⇒ crosses zero ~16–18, COINCIDENT with V₀≈16 ⇒ the
ceiling is intrinsic to ONE attachment, NOT recruitment-masked (attachment-path masking REFUTED at the impulse
level; individual seeds already negative by v=16).
**PART 3 — denominator fixed.** N_available=N_reach∪N_bound (bound⊆available) ⇒ occupancy renamed
`bound_to_available`=0.83≤1 (was the impossible 1.01); does not move the force zero.
**PART 4 — V₀ bootstrapped.** 4 seeds v=13/14/15: **V₀=15.95[15.0,20.3](d2000)/16.08[15.1,18.4](d4000)** —
density-INDEPENDENT ≈16 (refines the single-seed 14; seed0 was low). Crossing **slopes MATCH −0.034/−0.037** ⇒
the earlier ~3× single-seed slope discrepancy was SAMPLING noise, no hidden density effect.
**VERDICT: the clamp f̄(v) predicts free gliding to a factor ~1.4 (same order + density-scaling) ⇒ model broadly
self-consistent, calibration is the right frame; BUT the rigid clamp OVER-predicts by ~40% (flexure/rotation the
clamp omits) ⇒ operative ceiling ~11–12 (≈1.4× biological Vmax ~8), not the clamp's 16. The ~40% rigid-vs-free
geometric gap is the residual to chase, not a missing collective effect or a new state.** Integrity note: my first
pass reported "~20%" using GPU-free; the arbiter-consistent (CPU/CPU) gap is ~40% — the ~20% conflated the CPU↔GPU
basin difference with the geometry gap. Report `docs/FORCE_BALANCE_CLOSURE.md`; raw
`RUN_LOGS/2026-07-11_freeglide_obs.txt`, `_fvB_impulse.txt`, `_fvA_V0fine.txt`. New: `GlidingHarness` `-vdrag`
(runDragCal) + N_available denominator fix + per-episode impulse SEM (all default-off byte-identical).

# 2026-07-10 — FORCE_VELOCITY_TEST: velocity-clamp reveals the intrinsic ceiling EXISTS at V₀≈14 µm/s (density-independent) ⇒ outcome 2 (calibration), NOT a missing weak state
"Measure before build." Velocity-CLAMP the gliding filament (`-vclamp <v>`, `GlidingHarness.runForceVelocity`,
CPU) — hold it rigid+straight, thermal off, advance only its COM at −v·dt (a kinematic velocity SOURCE that does
NOT respond to motor force). Because the clamped filament ignores its forceSum, the carpet motors couple only to
the prescribed trajectory ⇒ mutually INDEPENDENT ⇒ the whole carpet = a bank of replicated single-motor episodes
(GPT efficient design). Measured `f̄_available(v)` (mean glide force per AVAILABLE motor, unbound=0), sweep
v∈[−12,+12] (extended to +18), d2000+d4000. **Additive/flag-gated, default-off byte-identical** (new fields +
dispatch branch + one method; no shared kernel, no default line touched; default d2000 grid velFitX 4.07/avgB 4.56
reproduces baseline; `BoA-v1ref` untouched).
**PART 1 (Variant A, full binder):** f̄_available is a clean monotone force–velocity curve — +3.0 pN (v=−12) →
+0.10 (v=+12) → **crosses ZERO at V₀≈14 µm/s** (d2000 14.3 / d4000 14.8 — **density-INDEPENDENT to ~3%**) → negative
(resistive) beyond. So **the intrinsic force–velocity ceiling EXISTS** — it just sits ~1.8× the biological Vmax
(~8) and JUST ABOVE the ±12 window (why free-gliding v*<V₀ climbed with N toward the fixed V₀ and never looked
saturated). P_bound stays high (~0.95–1.0) at all v ⇒ decline is per-head FORCE (⟨I_attach⟩ 3.82→0.05 pN·ms,
lifetime 1.32→0.52 ms), not engagement; J_attach rises (760→1874) refilling the pool.
**PART 2 (x_bind):** the axial mismatch at attach `x_bind = s_head−s_site` is a **delta at ~0 (sd≈0) INDEPENDENT
of v** (bindArc≡head projection ⇒ 0 by construction; the ±0.12 nm mean = the one-step read slip v·dt). The
strain-erasing binder + committed no-pre-stroke-off-ramp cycle (cycleLymnTaylor: onPi=1e4/s fixed, only the
POST-stroke ADP→NONE is load-gated) are REAL — but they only set V₀ HIGH, they do NOT abolish the ceiling.
**PART 3 (Variant B, `-fvepisode`, recruitment removed):** one attachment episode/motor, no rebinding — f̄_bound
STAYS POSITIVE to +12 (pooled +0.42±0.17 @+12, +0.72 @+6; K-robust @300/700/1500), even HIGHER than A (fresh
isolated heads vs A's co-bound tug-of-war crowd) ⇒ **the ceiling is INTRINSIC, NOT recruitment-masked.**
**VERDICT — outcome 2: architecture SOUND (real density-independent ceiling at V₀≈14), V₀ mis-calibrated ~1.8×
high ⇒ CALIBRATION (stroke size / rates / stiffness), NOT a new state. jba's "no ceiling ⇒ build a single weak /
pre-stroke-strain-gate state" is REFUTED — the ceiling exists and B does not uncover a masked one. DO NOT build.**
(Method notes: compact clamp bed x±3/y±0.1 µm — thin-y faithful for per-available since only the ~50 nm capture
band binds; single-seed B was noise near 0, powered pool is +0.42. All on the deterministic CPU runner = the
basin arbiter; the +14/+15 sign change is resolved, not float noise.) Report `docs/FORCE_VELOCITY_TEST.md`; raw
`RUN_LOGS/2026-07-10_fvtest.txt` (A ±12), `_fvA_highv.txt` (locates V₀), `_fvB_clean.txt` (B pooled + K-robust).
New: `GlidingHarness` `-vclamp`/`-fvepisode` + `runForceVelocity`; `scripts/run_fvtest.sh`, `scripts/run_fvB_clean.sh`.

# 2026-07-10 — BIO_BOUNDCOUNT_TEST: at the BIOLOGICAL bound-head count (⟨N_b⟩≈1.5) the model GLIDES directionally + density-independent — it was OVER-BOUND (outcome a)
Reframed the ceiling question around a real biological number: motility assays run at ⟨N_b⟩≈2 (frequent full
detachment, duty ~0.02–0.05, velocity FLAT across 1500–2500 µm⁻²); the canonical model is OVER-BOUND ~10× there
(baseline avgBound ~4.75 @ d2000). Test: tune `-glidekon` so ⟨N_b⟩ lands at the biological ~1.5, confine the
filament to the lawn with `-matbox 50` (so a momentarily-detached filament stays in reach — the chamber is
LOAD-BEARING here, it makes "stall" vs "drift-out-of-reach" separable), and read DIRECTED motion (netX/velFitX),
NOT instSteady (Brownian-inflated at low duty). **No code changed** (reuses `-glidekon`/`-matbox`/`-grid`, all
default-off byte-identical; `BoA-v1ref` untouched). **STEP 1** (single-seed 15k) — avgBound∈[1,2] reachable at every
density; operating kOn ∝ 1/density to hold ⟨N_b⟩≈1.5: d1500→7e5, d2000→5e5(1.46), d2500→4e5(1.46). **STEP 2**
(3-seed 30k at the operating points) — **VERDICT: OUTCOME (a), OVER-BOUND.** At ⟨N_b⟩≈1.3–1.6, net-directed
**netX = −1.66 / −1.90 / −1.92 µm/s** (d1500/d2000/d2500, all 9 seeds directed −x, none collapses toward 0) and
**velFitX = 1.28 / 1.64 / 1.32** — **density-FLAT** (the ~2× density climb the crossover sweep saw at *fixed* kOn is
GONE once the head count is held fixed = saturation). netX/instSteady≈0.29 ⇒ ~29% directed / ~71% Brownian jitter,
the biological lightly-bound picture; continuity P(≥1)=1−e^−1.5≈0.78 (~22% fully detached), duty order 0.02–0.05.
The filament GLIDES at the biological head count — **kOn (operating point) is the fix for a density-independent
glide; NO steric co-occupancy cap / displacement clutch is required to reach it.** Outcome (b) "can't-glide-sparse /
per-attachment-advance defect" REFUTED (sparse binding → continuous directed transport). Caveat: *absolute* speed
still rises with head count (velFitX 1.6 @⟨N_b⟩1.5 vs 4.6 @over-bound 4.75) ⇒ the model doesn't saturate in
AMPLITUDE — Vmax calibration is a separate, non-blocking matter; the saturation this test establishes is
density-independence at FIXED head count. CPU arbiter (d2000/kOn5e5/seed0, 15k) confirms it's not a GPU float
artifact: CPU velFitX 2.453 / netX −2.185 / avgB 1.487 ≡ GPU 2.447 / −2.187 / 1.461 (<2%, no basin split — the
chamber closed the out-of-plane fragility). Report:
`docs/BIO_BOUNDCOUNT_TEST.md`; raw `RUN_LOGS/2026-07-10_bio_boundcount_step{1,2}.txt`.

# 2026-07-10 — GLIDEKON_CROSSOVER: restoring a finite binding rate does NOT saturate the velocity–density curve — it only SCALES (ceiling is STRUCTURAL)
Turned the one lever never turned (`BINDING_RATE_SURVEY`: canonical bind is DETERMINISTIC ⇒ effective kOn=∞ ⇒
permanent supply-limitation). Re-routed the canonical gliding bind to a finite-kOn binder and tested the timescale
crossover. **STEP 1** — new `-glidekon <k>` (`GlidingHarness`, CPU + GPU): routes the canonical `else` bind branch
from `bindNearest` to **`BindingDetectionSystem.bindRateGated`** = `bindRate` VERBATIM (pBind=1−exp(−kOn·Δl·dt),
kOn=kinParams[14], "BRAT" draw) + the baseline's `-nobind`/ADP·Pi guards so high-kOn reproduces the deterministic
set; formulation A (headPrev≡head, exact at dt=1e-5 ⇒ mot.head passed twice; V2OneX proves same-buffer-twice lowers).
Default-off ⇒ byte-identical (only an `else if` added). `bindRate`+V2OneXHarness byte-untouched. **Faithfulness** (d4000
10k GPU): `-glidekon 1e8` avgBsteady 10.61≈baseline 10.49, dwell 0.628ms, velFitX 6.07 within single-seed spread ✓.
**STEP 2** kOn* ≈ (1/τ_on)/Δl ≈ 1667/0.012µm ≈ 1.4e5; ladder {1.5e6,1.5e5,1.5e4}+baseline (estimate ~5× low but the
100×-span bracketed the crossover). **STEP 3** (2 density × 4 kOn, GPU 15k, `-matbox 50`): the decisive ratio
velFitX(d8000)/velFitX(d2000) — baseline(det) **1.85**, kOn 1.5e6 **2.08**, 1.5e5 **2.16**, 1.5e4 **1.10**. **NO
CROSSOVER:** every ENGAGED kOn climbs ~2× (no flatten); the 1.10 is COLLAPSE (avgB 0.1–0.26 unbound, velFitX ~0.7 —
both-near-zero trivial flatten, not the engaged ~d/τ_on plateau). velFitX+avgB fall TOGETHER as kOn drops (shrinking-pool
fingerprint, identical to coltol); dwell flat ~0.6ms (kOn touches capture not release); occupancy-½ (~1.5e6) is on the
ladder and still climbs 2.08×. The refill clock IS turnable (avgB 4.75→0.11, 5.6× starvation) but turning it collapses
the pool, never saturates velocity. **⇒ timescale hypothesis REFUTED on the clean rate-side test; the ceiling is
STRUCTURAL — bound-head POPULATION (steric co-occupancy / displacement clutch), matching DETACHMENT_CEILING_CODEREAD +
AZIMUTHAL_FALLOFF.** GPU-trust: 5.6× avgB suppression across both densities is kinetic starvation no basin-flip fakes;
CPU arbiter task-scoped to "if crossover appears" (it didn't). NEXT: build the steric co-occupancy cap / displacement
clutch — test whether IT installs the density-independent ceiling no kinetic/geometric/rate lever could. New:
`bindRateGated`, `-glidekon`, `scripts/run_glidekon_crossover.sh`. Report `docs/GLIDEKON_CROSSOVER.md`; raw
`RUN_LOGS/2026-07-10_glidekon_crossover.txt`. `BoA-v1ref` untouched; production byte-unchanged.

# 2026-07-10 — BINDING_RATE_SURVEY: the canonical gliding bind is DETERMINISTIC (effective kOn = ∞) — no refill clock to turn
READ-ONLY code survey settling why every eligibility-gate sweep (coltol / azimuthal / recruit-shed) only SCALED and
none crossed into release-limited saturation. **Verdict: on the canonical `-gpu -full -grid` path a head binds
DETERMINISTICALLY the step it becomes eligible — effective per-encounter kOn is INFINITE.** Canonical binder =
`BindingDetectionSystem.bindNearest` (dispatched at `GlidingHarness.java:745`, the `else` after CANONICAL/AZ_FALLOFF/
AZ_GATE all default-false); accept line `BindingDetectionSystem.java:394` `if (bestSeg>=0){ boundSeg.set(m,bestSeg);
bindArc.set(m,bestArc);}` — nearest reachable segment, **no RNG, no `u<kOn·dt`**. The historical finite-kOn binder
`bindRate` (`:818`, `pBind=1−exp(−kOn·Δl·dt)`, reads `kinParams[14]=kOn`, default 0) EXISTS and is wired but is
ORPHANED — only `V2OneXHarness -ratesearch`; `bindCanonicalTwoPoint` (`:586`) carries a kOn gate too but only under
`-canonical` (off). `bindKinetics` binding is also deterministic (only its RELEASE draws). Refractory
`kinParams[10]=MYO_REBIND_TIME=1e-5 s` = ceil(/dt) ≈ **1 step (0.01–0.1 ms) ≪ τ_on ~0.6 ms** ⇒ negligible. The ONLY
real refill clock is the **ADP·Pi recovery gate ~10 ms** (`nucParams[2]=100/s`; welded on for Lymn–Taylor via
`GlidingHarness.java:310`→`kinParams[20]=1`, enforced `BindingDetectionSystem.java:374`) — but it gates RE-binding of
SPENT heads (out-of-reach in the −x glide wake, `DENSE_DUTY_GAP`), NOT the deterministic capture of the fresh primed
pool the sweeps ride. ⇒ **no tunable per-site refill clock exists on the canonical path**; eligibility gates can only
change pool SIZE, never per-encounter RATE — the timescale/regime hypothesis was never testable with them.
**Localization to restore a finite swept kOn (scope only):** re-route the canonical `else` branch to `bindRate` behind
a new `-glidekon <k>` (kOn>0; passes `mot.headPrev`; default off ⇒ byte-identical) — the historical hook, already
validated — or a smaller single-site wang-hash gate at accept `:394` (salt-pattern reused from `bindNearestFalloff`).
Report: `docs/BINDING_RATE_SURVEY.md`. READ-ONLY; no edits/runs; `BoA-v1ref` untouched.

# 2026-07-10 — COLTOL_REGIME_SWEEP: shrinking the capture radius does NOT cross into release-limited saturation
Tested jba's timescale/regime intuition — does shrinking coltol (the geometric REFILL lever) slow refill until
refill-time ≳ τ_on, flipping the dense bed from supply-limited (site-occupancy ~0.85) to release-limited, where
velFitX saturates at ≈ d/τ_on (density-independent)? **PART 0** — built `-matbox <nm>`, a MAT-SIZED reach-preserving
chamber (new flag, wraps `ContainmentSystem` over the filament; z half-width 50 nm LOOSE, y-walls at the mat extent
±bYhalf, x free; default-off byte-identical) to ISOLATE the shrinking-coltol out-of-plane disengagement confound
(`GLIDING_OUTOFPLANE...`) WITHOUT pinning the plane. Isolation gate PASS: `-matbox 50` vs unconfined ENGAGED
(coltol8 d2000 -full, 3 seeds) match — avgBound Δ−1.6%, meanReach Δ−0.4%, occupancy Δ−1.4%, velFitX within seed
scatter (seed1 identical 4.239=4.239); it isolates, does not intervene. **PART 1** (coltol {8,6,4,3,2} × d {2000,
4000,8000}, chamber ON, GPU single-seed 30k): **NO crossover.** The regime indicator occupancy `avgBound/meanReach`
goes the OPPOSITE way — it **RISES** with shrinking coltol (0.83→2.70, *past 1.0*), density-flat, never toward the
~0.06 duty; because coltol shrinks the instantaneous geometric window `meanReach` (24→3 @d8000) faster than the
persistent bound set `avgBound` — a bound head is dragged out of the 2 nm window but stays bound for its ~0.6 ms
dwell ⇒ avgBound > meanReach ⇒ occupancy > 1 (window-thinning, exactly `DENSE_DUTY_GAP`'s "not a real duty"). velFitX
and avgBound DROP TOGETHER (shrinking-pool fingerprint, not the ceiling's flat-vel/climbing-avgB), and the
velFitX-density curve **keeps climbing at EVERY coltol** (≈doubles d2000→d4000; even c2 climbs 2.11→4.29→6.65) ⇒ no
density-independence, no saturation. Filament stays CONTINUOUSLY ENGAGED (avgBound ≥2.4, inst 7–9 µm/s, `fullMat=YES`
throughout) ⇒ outcome #3 (coltol just scales the pool), NOT over-restriction. **The mat-box made d8000 coverage-CLEAN
(`fullMat=YES`, velFitX 13.5) — the recruit-shed sweep had d8000 VIOLATED at -full; the chamber delivered its purpose.**
**Mechanistic core: coltol is a pool-SIZE lever, not a refill-CLOCK lever** — it sets how many heads can reach an
opening site, not how fast the site refills; dwell/detach are FLAT (~0.6 ms / ~1600/s) at every coltol ⇒ a reachable
site still refills faster than it releases even in a 2 nm window (occupancy ≥0.83, rising >1) ⇒ the system NEVER
leaves supply-limited. Per-bound efficiency RISES as coltol shrinks (fewer co-bound heads → less tug-of-war; the
mirror of `RECRUIT_SHED`) but the pool shrinks faster ⇒ net velFitX falls. **CPU basin-arbiter @c2 d2000 30k** (extreme
point; coltol is a scalar so all arms share hot-kernel structure, low flip hazard, but the geometric extreme gets a
check): avgBound 2.403 vs GPU 2.405 (0.08%, SAME basin), velFitX 2.282 vs 2.106 (+8%, within SEM), occupancy 3.08 vs
2.70 (>1 reproduced), `fullMat=YES` ⇒ real, not a GPU artifact. **VERDICT: coltol alone does NOT reach the crossover —
it just scales the pool; occupancy rises past 1 rather than falling; velocity stays density-climbing, never saturates
at d/τ_on. A per-site BINDING-RATE cut would be needed, and even that only scales (`AZIMUTHAL_FALLOFF`/`RECRUIT_SHED`).
The missing ceiling is STRUCTURAL — the bound-head POPULATION (steric co-occupancy / displacement clutch), not the
capture geometry.** No default change (diagnostic). Report `docs/COLTOL_REGIME_SWEEP.md`; new `-matbox`,
`scripts/run_coltol_regime_{part0,sweep,arbiter}.sh`; `BoA-v1ref` untouched.

# 2026-07-10 — RECRUIT_SHED_BALANCE: slowing the shed of back-strained brake heads does NOT create a velocity ceiling
Tested jba's reconciling hypothesis — does the ensemble stay net-forward (no d/τ_on ceiling, velFitX ∝ N) only
because spent back-strained brake heads are SHED as fast as they form? New flag `-brakehold <s>` scales αCatch
(`kinParams[1]`), the SIGNED catch-slip term `αCatch·e^(−F·xCatch/kT)` that EXPLODES for a post-stroke back-strained
head (F<0) ⇒ sheds resisting heads; s<1 slows that shed (brakes persist). Default 1.0 = skeletal Guo–Guilford anchor,
guarded `!= 1.0` ⇒ **byte-identical canonical (verified: no-flag ≡ -brakehold 1.0 bit-identical GRID_ROW).** PART A
(s ∈ {1.0,0.3,0.1,0.03} × d ∈ {2000,4000,8000}, coltol=8, GPU single-seed 30k): the lever WORKS mechanically —
dwell 0.63→5.7 ms, detach 1592→175/s, avgBound 5→50 (brakes retained) — **and the retained brakes BITE** (per-bound
efficiency collapses 0.74→0.087 @d2000, 0.585→0.121 @d4000 ⇒ resistance genuinely AGGREGATES). **But velFitX does
NOT cap:** flat ~4 @d2000 (a coincidental efficiency-collapse≈recruitment cancellation), **rising +56% @coverage-clean
d4000** (6.23→9.70; recruitment 7.5× OUTRUNS the 4.8× efficiency collapse). Slowing shed **STEEPENS** the
velFitX-vs-density curve (d2000→d4000 slope +61%→+122%), the opposite of a ceiling, and climbs PAST the d/τ_on≈6–8
anchor, not toward it. Even 33×-below-skeletal (s=0.03) installs no cap ⇒ no capping slip value at any multiple.
**d8000 slow-shed EXCLUDED** (`fullMat=VIOLATED`, filament ~2 µm off-bed in y; the 22–27 µm/s "explosion" is
edge-corruption — first sweep grep dropped COV_ROW, caught in the d4000/d8000 coverage re-run). PART B control
(`-azfalloff 16`, recruitment reduction): scales velFitX+avgBound down ~density-independently, both still climb,
kinetics unchanged ⇒ doesn't cap either (reproduces AZIMUTHAL_FALLOFF_INCREMENT3 in-batch). **CPU basin-arbiter @the
decisive d4000 s=0.03** (steepest slip, coverage-clean, avgB≈80): velFitX 9.063 vs GPU 9.703 (~7%), avgB 78.5 vs 80.0
(~2%), fullMat=YES, stable on the deterministic runner ⇒ **same HIGH basin, the rise is real, not a GPU artifact.**
**VERDICT: the missing ceiling is NOT a shed-side rate-balance.** Resistance aggregates (per-bound collapse) but
co-bound recruitment is UNBOUNDED, so retention adds heads faster than each loses efficiency ⇒ net never caps. The
controlling lever is the bound-head POPULATION (steric co-occupancy / a force→displacement clutch), not the shed
rate — confirming DETACHMENT_CEILING_CODEREAD (force-summation, no displacement clutch) + the falloff control. Both
the recruit knob and the shed knob fail ⇒ the ceiling is STRUCTURAL. No default change (diagnostic). z-unconfined.
Report `docs/RECRUIT_SHED_BALANCE.md`; new `-brakehold`, `scripts/run_recruit_shed_sweep.sh`, `run_recruit_shed_cov.sh`;
`BoA-v1ref` untouched.

# 2026-07-09 — STROKE_DRAG_PROBE: the cross-bridge attachment is MATERIAL-LATCHED, not a conveyor (C1/C2/C3 refuted)
Closed the one gap DETACHMENT_CEILING_CODEREAD left open: is the F8 filament-side foot a frozen MATERIAL label
transformed by the segment's current pose (Lagrangian ⇒ strain accrues, head resists past the stroke), or
RE-DERIVED to nearest/perp-foot each step (Eulerian ⇒ conveyor belt, strokes forever)? **PART A** (`EomStabilityHarness
-dragprobe`, single bound head, motor frozen, Brownian OFF, deterministic): advancing the filament +x through/past
the ~7 nm stroke, the real-code F_x is a clean linear cross-bridge spring — **+10 pN @Δ=−10nm → 0 @Δ=0 → −24 pN
@Δ=+24nm, slope EXACTLY −k_F8 (−1.0 pN/nm)** — and the attachment world position ap_x tracks the filament 1:1
(pinned to a receding material point). A synthetic CONVEYOR control (bindArc re-derived to the frozen tip's perp-foot
each Δ) holds F_x≈0 for all Δ with ap_x under the fixed tip — the C1 signature, and NOT what the code does. **PART B**
(read-only): `bindArc` is written ONLY at the free→bound transition — every binder guards `boundSeg != FREE_BINDABLE
⇒ continue` (bindNearest:368, bindKinetics:325, +Azim/Falloff/CanonicalTwoPoint/Rate/NodeAware), and `bondForces`
:113-118 builds the site as `segCenter + (bindArc−½segLen)·segUVec` from the CURRENT pose — the transformed-material
(Lagrangian) branch; the Eulerian re-solve is absent. Stroke target (directedSwing:251-253) = a latched
nucleotide-state-FIXED orientation (translation-invariant), not sustained-force (C3) nor re-neutralizing (C2). ⇒ the
bound head RESISTS when dragged past its stroke; C1/C2/C3 all REFUTED, attachment + stroke are CORRECT. The V∝N /
missing d/τ_on ceiling is the orthogonal force-summation-without-displacement-clutch + high-duty fact (do NOT "fix"
the attachment). Additive `-dragprobe` mode, default byte-identical. Report: docs/STROKE_DRAG_PROBE.md.

# 2026-07-09 — Dense duty gap CLOSED: 0.85 is a thin-window ENRICHMENT artifact, per-head duty ~0.06 (recovery NOT bypassed)
Closed the unclosed reconciliation step in DUTY_RATIO_DIAGNOSIS (was the dense 0.06→0.85 gap enrichment or a
bypassed 10ms recovery?). **PART 1 (READ-ONLY, existing coltol=8 sweep log + code) — closes it, no run.** The crux
number: `meanReach ≈ 1.17×avgBound at EVERY density` (d1000 2.89/3.33, d4000 11.0/13.0, d8000 20.8/24.0) — a THIN,
bound-dominated reachable window, NEVER hundreds. Arithmetic closes exactly: τ_on 0.6ms / τ_off≥10ms ⇒ per-head
duty r≈0.057; the ~16.7× recovering (ATP) heads per filament (avgB×10/0.6 ≈184 @d4000) would push meanReach to
~194 IF reachable, but it's 13 ⇒ they're in the glide WAKE, out of reach, dropped from the denominator. duty_reported/r_perhead
= (engaged pool)/meanReach ≈ 17.7/1.18 ≈ 15 ⇒ 0.057×15 ≈ 0.85 ✓ (no residual). **Recovery is ENFORCED, not
bypassed:** bruteReachable is purely geometric/state-blind (BindingDetectionSystem:260-282, so meanReach DOES
count recovering heads — their absence is real), AND the ADP·Pi gate is welded on (GlidingHarness:310
LYMN_TAYLOR⇒ADPPI_BIND, kinParams[20]=1) + enforced in the dense binder bindNearestFalloff (BindingDetectionSystem:502/509,
`if adppiGate && state≠ADPPI continue`) ⇒ a just-released ATP head can't rebind for ~10ms ⇒ r≤0.057 hard bound.
**VERDICT: thin-window enrichment artifact; dense per-head duty ~0.06; motor low-duty; recovery enforced; PART 2
NOT needed.** Matches single-molecule `in-reach-while-free≈0`. ⇒ no-saturation is force-summation/recruitment
(DETACHMENT_CEILING_CODEREAD), not kinetics. Report: `docs/DENSE_DUTY_GAP.md`.

# 2026-07-09 — Azimuthal-binding Inc 3: GRADED orientational falloff — DOES NOT saturate at any steepness
Replaced Inc-2's hard antiparallel cutoff with a GRADED orientational affinity `a(s)=((−headU·n̂+1)/2)^n`,
MAX-combined over reachable sites (`a_best=b_best^n`, NOT sum — sum reintroduces the washout), applied as a
bind-rate multiplier via a NEW race-free wang-hash draw (salt "AZBD", drawn LAST; the gliding bind was
deterministic-nearest with no existing draw). Reuses the Inc-2 scan/interp/handedness (−166.5°/mon LEFT) verbatim;
gliding-only `bindNearestFalloff` (bindNearest's ~20 callers + Inc-2 `bindNearestAzim` untouched); `-azfalloff <n>`,
default OFF byte-identical; `BoA-v1ref` untouched. n=0 recovers baseline (aggregate — the draw decorrelates ⇒ not
bit-identical; d4000 10.93/6.72 ≈ 10.69/6.44 ✓). PTX-clean; localWork=64 already on the bind task.
**THE FINDING (single-seed 30k density-response, d1000→d8000):** graded falloff does NOT cap. avgB climbs
monotonically at n=16 (1.9→15.1) AND n=32 (1.5→13.1); the throttle is a roughly **density-INDEPENDENT scale-down**
(~0.7× avgB @n16, ~0.65× @n32, ~0.55× @n64) — a plateau never forms. MAX-combine DID fix the Inc-2 washout (ratio
now FLAT vs the hard gate's RISING 0.80→0.91) — real improvement — but flat-ratio still ⇒ avgB=baseline×const ⇒
climbs. n-response @d4000 monotone-diminishing (n=0→64: avgB 10.9→6.1), never a low cap. GPU≡CPU @d4000 n16 agree
(7.89/4.44 vs 7.44/3.92, no basin flip). **Mechanism:** MAX-combine finds the best azimuth in a multi-turn reach
window regardless of density ⇒ binding depends on head orientation (density-independent), NOT segment packing ⇒
orientation throttles per-head propensity, not co-occupancy. **VERDICT: orientation CLOSED as the saturation lever
at any sharpness; the lever is STERIC co-occupancy exclusion** (head footprint) — converges with the concurrent
`DETACHMENT_CEILING_CODEREAD` (force-summation ∝N, no displacement clutch; fix = clutch/steric cap, not kinetic/
orientational retune). Report: `docs/AZIMUTHAL_FALLOFF_INCREMENT3.md`; raw
`RUN_LOGS/2026-07-09_azimuthal_falloff_sweep.txt`; driver `scripts/run_azimuthal_falloff_sweep.sh`.

# 2026-07-09 — Duty-ratio diagnosis: the 0.85 is a MEASUREMENT ARTIFACT, not a τ_off rate bug
Settled whether the dense-sim duty~0.85 (vs skeletal ~0.05) is an intrinsic rate bug (τ_off too short) or a
denominator artifact. **PART A (read-only):** the STATS_STEADY "duty" = `avgBoundSteady/meanReach`
(GlidingHarness:2731) = "fraction of ENGAGEABLE (reachable) heads bound at any instant" — a conditional SPATIAL
occupancy of the reachable-head pool (meanReach = mean #heads with reachCount>0, :2564/:2610), NOT the temporal
r=τ_on/(τ_on+τ_off). The reachable set is bound-head-ENRICHED (a bound head is always reachable for its whole
dwell; free heads flit in/out) ⇒ the ratio structurally overstates occupancy. τ_off is PHYSICALLY TIMED, not
collapsed: the 1-step refractory (kinParams[10]=ceil(MYO_REBIND_TIME 1e-5/dt)=1 step=0.01ms) is negligible, but
the REAL gate is the off-fil ATP→ADP·Pi hydrolysis recovery offATP=100/s (~10ms, MotorStore:388) enforced by the
WELDED ADP·Pi bind-gate (kinParams[20]); onADP=1e3/s ⇒ τ_on~1ms. **PART B (single-motor CPU, `-single`, 40k, 256
heads, concurrent-safe — no GPU):** intrinsic single-head duty = **0.0050 (0.5%)**, t_on 0.91ms, τ_off ~180ms
(attach 5.5/s) — skeletal-class, 170× BELOW 0.85. **FORK VERDICT: MEASUREMENT ARTIFACT** — motor is low-duty; do
NOT slow rebinding (would stall the glide). Anchored τ_on~0.9ms ⇒ d/τ_on ~6-8µm/s to test dense velocity against;
no-saturation stays in force-summation/recruitment (DETACHMENT_CEILING_CODEREAD). Caveats: `-single` runs Config-1
(kinetics shared w/ sphere-head ⇒ duty transfers); `-fext` is INERT on the Lymn-Taylor path (feeds only legacy
catchSlipRelease kinParams[18], not cycleLymnTaylor) ⇒ T2 load-sensitivity read from code (:449-452), not measured.
Report: `docs/DUTY_RATIO_DIAGNOSIS.md`.

# 2026-07-09 — Detachment-ceiling code read (READ-ONLY): T1/T2/T3 all PRESENT; V=d/τ_on absent for an ORTHOGONAL reason
READ-ONLY diagnostic (no edits/runs; concurrent with the falloff sweep) of whether the canonical motor has the
kinetic detachment-limited speed ceiling. Traced the live default stack (`bondForces` F9-frozen-90° + `directedSwing`
+ `cycleLymnTaylor`; GlidingHarness:77-79/255/757/762/735). **All three targets check out:** T1 backward drag IS
representable (F8 = bidirectional Hookean anchored to the FIXED material `bindArc`, seg-side −F resists a dragged
filament; CrossBridgeSystem:114-204 — and the sweep's per-bound 0.95→0.46 collapse IS that drag, delivered); T2
detachment IS strain-DIRECTION-signed (Guo–Guilford catch-slip on signed forceDotFil, NucleotideCycleSystem:449-452;
the |F|>12pN `-forcecapdetach` is opt-in/non-canon); T3 powerstroke target is FIXED-orientation (cosθ·û_head−sinθ·f̂,
θ nucleotide-switched; re-neutralizes only in angle, invariant under translation ⇒ doesn't track the filament).
**Prompt's T1/T3-missing hypothesis REFUTED.** But V=d/τ_on still fails (velFitX∝N, no plateau) for reasons ORTHOGONAL
to T1/T2/T3: (1) overdamped force-SUMMATION with NO per-head displacement clutch — the stroke is a force, heads only
add force ⇒ N heads ⇒ ∝N glide, no cap; (2) the model runs HIGH-duty ~0.85 (density-flat dwell 0.6ms/detach 1600/s),
the wrong regime for the low-duty ceiling; (3) T2 working CORRECTLY sheds back-strained brakes ⇒ sustains the
forward bias ⇒ works AGAINST a plateau. Duty is high & has no code path to climb with density (velocity climbs via
avgBound recruitment, not duty). τ_on/duty ALREADY logged (stats[2m]/[2m+1] ⇒ STATS_STEADY_ROW); the deferred probe
= vary onADP/atpOn at fixed d4000, read velFitX-vs-dwell (predicted: insensitive ⇒ no ceiling). Fix = build the
force→displacement stroke-limit clutch / steric co-occupancy cap (the AZIMUTHAL_GATE §Verdict lever), NOT a τ_on
retune and NOT "fixing" T1/T3. Report: `docs/DETACHMENT_CEILING_CODEREAD.md`.

# 2026-07-09 — Azimuthal-binding Inc 2: orientational bind gate in gliding — UNDER-RESTRICTIVE at Δ=45°
Wired the springs-continuum roll spring (Inc 1/1b) into the gliding path + added the orientational binding gate
(a free head binds only where its uVec is antiparallel within Δ to a presented actin-site radial n̂(s), Option-2
scan of reachable sites; intra-segment helix interp φ=twistRate·(arc−½segLen), LEFT-handed −166.5°/mon).
Flag-gated `-azimbind`/`-azaccept`/`-rollonly`, **default OFF byte-identical** (default d1000 s0 velFitX 2.635 ≈
baseline 2.687). Gliding-only `bindNearestAzim` (bindNearest's ~20 callers untouched); two roll tasks
(dampRoll/rollForces) added to the gliding graph + CPU mirror. `BoA-v1ref` untouched.
**PART A (roll-into-gliding checkpoint) PASS:** roll-on/gate-off ≈ baseline — CLEAN at d4000 (6.60/10.67 vs
6.44/10.69); d1000 s0 GPU dip (0.884) is a sparse-density BASIN artifact, **CPU-arbiter decisive** (CPU rollonly
2.269 ≈ CPU baseline 1.796, no flip). Roll is glide-invariant (nothing canonical reads seg.yVec under AXLOCK;
isotropic perp-drag ⇒ roll-covariant). **PART C cost negligible** (+0.5%/+1.0% at d1000/d8000; GPU PTX clean).
**PART D — the finding:** at biologically-central Δ=45° the gate is a MODEST, density-WEAKENING throttle
(avgB ~0.80–0.91× baseline, velFitX ~0.68–0.84×, ratios RISING with density) — **avgBound NOT capped, velFitX
NOT saturated; both keep climbing** (avgB 0.19→18.5 over d100→d8000, 3-seed 60k). Δ-ladder (d4000, 10k): 90°≈
baseline, 45° −28%, 15° −51%, 5° hard-cap −83% ⇒ gate is real+tunable but caps only at implausibly narrow Δ.
**Mechanism:** Option-2 over a multi-turn axial window ⇒ accept collapses to "head uVec within Δ of the radial
plane," which loosens as density rises ⇒ throttles per-head propensity, NOT co-occupancy ⇒ can't flatten the
curve. **Verdict: the orientational constraint alone is insufficient to saturate; the physically-right next
lever is the deferred STERIC exclusion (head footprint, caps co-occupancy directly).** Sweep stopped after
d8000 s0 (trend unambiguous; jba concurred exact high-density figures don't change the verdict). Report:
`docs/AZIMUTHAL_GATE_INCREMENT2.md`; raw `RUN_LOGS/2026-07-09_azimuthal_gate_sweep.txt`; driver
`scripts/run_azimuthal_gate_sweep.sh`.

# 2026-07-09 — Azimuthal-binding Inc 1b: roll coupling converted to the SPRINGS-CONTINUUM form (dt-honest)
Converted Inc-1's fraction-per-step roll coupling (the one such law smuggled back after the canonical collapse)
to the canonical springs object — a FIXED stiffness `k_roll = f·γ_roll_red/refDt` via the `springify(f)=f·(dt/
refDt)` convention (GlidingHarness §PAIRS_SPRINGS): mode 2 uses `refDt` in the denominator instead of `dt` ⇒ dt
CANCELS ⇒ dt-independent stiffness. Now the DEFAULT roll form (`-fraction` for the old law). All in
`RollSpringSystem`/`RollSpringHarness` (new files) ⇒ canonical/production byte-identical (FDT re-PASS);
`BoA-v1ref` untouched. **Three checks GREEN:** (1) refDt-equivalence — springs ≡ fraction at 1e-5 BYTE-IDENTICAL
(std 2.54°, CPU≡GPU Δ1.76e-5° identical), all Inc-1 numbers stand; (2) stability — springs M=200000 (2.0 s) std
±2.57°, ratio 1.022, no NaN, ROUTE (A); (3) **dt-convergence (the payoff)** at dt {1e-5,5e-6,2.5e-6,1e-6}:
FRACTION std 2.40→1.68→1.17→0.74 (∝√dt, FREEZES as dt→0 — the artifact) vs SPRINGS 2.40→2.15→2.05→2.00
(dt-STABLE, converges to the equipartition ~2.0° — dt-honest like the canonical model). CPU≡GPU bit-identical on
the reformed spring. No fraction-per-step exception remains; the roll frame is dt-honest for Inc 2 (off-axis
bond). Report: `docs/ROLL_SPRING_PROTOTYPE.md` §SPRINGS-CONTINUUM CONVERSION.

# 2026-07-09 — Azimuthal-binding Inc 1: torsional-roll spring (physical twist) — ROUTE (A) VIABLE
Risk-first prototype of the inter-segment torsional-roll spring in ISOLATION (no binding/off-axis-bond/motors/
turnover), answering: is there a roll stiffness giving a COHERENT helical twist STABLE at production dt=1e-5?
**YES — outcome (A).** New files only (`RollSpringSystem`, `RollSpringHarness`, `scripts/run_rollspring.sh`) ⇒
canonical/production byte-identical by construction; `BoA-v1ref` untouched. Spring = the dt-robust
**fraction-per-step** family (α=f, stable f<2 — NOT raw Hooke, whose `dt_crit ∝ γ_roll/k` on the tiny roll drag
`bRGx=4πηR²L≈1.4e-24` rings by α≈0.7, blows up α>2). Rest twist = actin 13/6 `−166.5°/mon` (LEFT-handed, derived
fresh; v1 screw sign not lifted), ×32 mon wrapped = coarse **+72°/joint** (true handedness aliases to the
deferred intra-segment interpolation). Race-free owner±equal-opposite `torqueSum`→`bwx` (the ChainBending
two-block PTX pattern; a free-end inner-loop `continue` mis-lowers — fixed). Thermostat `-rolldamp` cools the
roll Brownian kick. **Results (64-seg, roll kicked on ALL segs = hard test):** long run **M=200000 (=2.0 s sim)
std ±2.57° about 72°, no NaN, ratio 1.022 STABLE**; fraction sweep coherent+stable f∈[0.1,1.0] (best ±2.3°@0.5),
raw-Hooke narrow/rings; thermostat is the coherence knob (std∝rolldamp: 0.1→±2.5°, 1.0→±24°); **no-spring
control f=0 → std 93° scrambled (outcome C) ⇒ the spring MAKES the coherence**; **CPU≡GPU bit-identical**
(1-step exact; perturb-relax max Δ 1.76e-5°). Op point: fraction f≈0.5, rolldamp≈0.1. ⇒ proceed to Inc 2
(off-axis bond). Bring-up bug caught: measurement pulled only `uVec` not `yVec` (stale GPU frame read trivially
"coherent"). Report: `docs/ROLL_SPRING_PROTOTYPE.md`.

# 2026-07-09 — Viscosity (aeta) sensitivity probe — glide is REGIME-DEPENDENT drag-sensitive
3×3 probe (aeta {0.05,0.10,0.20} Pa·s × 3 seeds) at d1000/coltol10/60k, GPU canonical default. velFitX (µm/s,
±SEM): 3.266±0.360 / 2.825±0.054 / 1.579±0.078. **Net glide is NOT a single power law in η — a knee at the
default η≈0.1:** WEAK below (η 0.05→0.10, p≈−0.2, reproduces the standing "drag-insensitive η⁻⁰·¹⁸, cycle/
tug-of-war-limited" verdict) but STRONG above (η 0.10→0.20, p≈−0.84, near drag-limited η⁻¹). avgBound
~viscosity-independent (p≈+0.13); inst ∝ η⁻⁰·⁵ (thermal-jitter-dominated ⇒ use velFitX not inst). REFINES (not
overturns) the drag-insensitive memory. Caveats: aeta=0.05 seed0 low-engagement outlier inflates that point's
SEM; 3 seeds / 3 points / 0.6 s window; `-aeta` is a diagnostic non-faithful lever (rescales FDT amplitude too).
Report: `docs/VISCOSITY_SENSITIVITY_FINDINGS.md`; raw `RUN_LOGS/2026-07-09_aeta_sensitivity.txt`; driver
`scripts/run_aeta_sensitivity.sh`.

# 2026-07-09 — Wider density sweep @ coltol=8 nm — the AZIMUTHALLY-UNAWARE PRE-REFINEMENT BASELINE
Swept motor density {100,250,500,1000,2000,4000,6000,8000} µm⁻² at **coltol=8 nm** (tighter capture ⇒ a NEW,
lower-engagement curve, not an extension of the coltol=10 first stab), 3 seeds, M=60000 (0.6 s), canonical
DEFAULT model on GPU (bare `run_gliding.sh -gpu -full -grid -coltol 8 -density D -seed s 60000`; new driver
`scripts/run_canonical_density_sweep_coltol8.sh`). The CONTROL measured before jba adds specific helical/azimuthal
binding sites — "the model's own ceiling," not biology validation. **All 24 GPU runs clean — no NaN/blow-up at
any density.** velFitX (µm/s, ±SEM) rises MONOTONICALLY, **no plateau/no turnover through d8000:**
0.13→0.32→1.01→2.69→4.39→6.44→7.95→**9.38** (SEM 0.05/0.08/0.12/0.05/0.11/0.13/0.20/0.21) — a DECELERATING
climb (+143/213/166/63/47/23/18%) toward a Vmax that lies ABOVE ~9.4 (unreached at d8000). avgBsteady climbs
~linearly (0.14→20.2, tracking meanReach 0.2→24.6, ~82–88% of reachable bound). **HEADLINE (new vs the
d2000-capped first stab): the saturation is a per-head EFFICIENCY collapse, not motor slowdown/instability** —
per-bound flat ~0.95 through d1000 then COLLAPSES 0.81→0.60→0.50→0.46 above d2000 (the co-bound tug-of-war),
while avgBound keeps rising. Kinetics DENSITY-INDEPENDENT (dwell ~0.60 ms, duty ~0.85, detach ~1600/s flat) ⇒
collective mechanics, not a rate change. inst NOT density-flat at high d (6.4→7.5 through d2000, then 8.6/9.8/11.5).
**Collective-load STABLE on -xbimplicit2 alone — -segimplicit NOT needed/not fired** (avgBound≈21 @ d8000, no
blow-up). **Coverage: fullMat=YES d100–d6000 + 2/3 d8000 seeds; d8000 seed1 fullMat=VIOLATED (runMinMargin
−0.204 µm — leading edge ran off the bed at ~9.4 µm/s over 0.6 s) ⇒ d8000 is a MEASUREMENT-GEOMETRY limit (bed
length/window), NOT physics.** CPU d4000 basin-arbiter (20k, 54:51): velFitX 6.469 vs GPU 6.439 (**0.5%**),
avgBound ~7% lower (shorter earlier steady window, not a basin flip) ⇒ **same HIGH basin, dense curve
trustworthy.** VRAM a non-issue (~800 MiB @ d8000, 214k motors). Per-seed GPU wall: 1.9/2.3/3.0/4.5/7.4/13.2/
18.9/24.8 min (d100→d8000); full sweep ~3.8 h. No BAIL. Report: `docs/DENSITY_SWEEP_coltol8.md`; raw
`RUN_LOGS/2026-07-09_canonical_density_sweep_coltol8.txt`; driver `scripts/run_canonical_density_sweep_coltol8.sh`.

# 2026-07-09 — First canonical velocity–density sweep (FIRST STAB — short window)
Swept motor density {100,250,500,1000,2000} µm⁻² at coltol=10 nm, 3 seeds, M=60000 (0.6 s), canonical DEFAULT
model on GPU (bare `run_gliding.sh -gpu -full -grid -coltol 10 -density D -seed s 60000` — springs+Lymn-Taylor+
ADP·Pi-bind+xbimplicit2 all default-on; verified bare≡explicit-GATE2 byte-identical). STEP 1: the flagged
`run_densesweep.sh` was a PRE-COLLAPSE GHOST (drives `DenseGlidingHarness -scale`, no density/coltol/GRID_ROW) —
NOT reused; wrote a clean driver `scripts/run_canonical_density_sweep.sh`. **RESULT — sensible, biologically-
plausible curve.** velFitX (µm/s) rises monotonically & saturates above d1000: 0.14→0.47→1.10→**2.83**→3.82
(±SEM 0.03/0.06/0.19/0.05/0.36); d1000 reproduces the capstone baseline exactly (2.825±0.054, at Vmax of the
skeletal band ~2.9). avgBound tracks it (0.17→0.57→1.44→3.32→5.34; deficit channel). **per-bound ~flat
(0.72–0.87)** ⇒ the rise is ENGAGEMENT-driven, not motor-speed; **instantaneous speed ~density-independent
(6.4→7.4, +15% over 20×)** — the classic gliding-assay signature (near v1's 8.33). Curve is SIGMOIDAL/threshold-
like (slow foot <d500 where avgBound<1), NOT hyperbolic — MM over-predicts the low end 2–3× (rough Vmax~5.9/
KM~1090/half-max~d1090, Vmax not reached at d2000). CPU d1000-arbiter: velFitX 2.867 vs GPU 2.895 (0.97%), avgB
3.286 vs 3.332 (1.4%) — SAME HIGH basin, curve trustworthy. Flags: d500/d2000 wide seed scatter (short-window
velFitX noise); first stab (0.6 s/3-seed) ⇒ longer+more-seeded confirm (+d4000) warranted. No BAIL. Report:
`DENSITY_SWEEP.md`; raw `RUN_LOGS/2026-07-08_canonical_density_sweep.txt`; driver
`scripts/run_canonical_density_sweep.sh`.

# 2026-07-08 — CAPSTONE: canonical model established; the dt-convergence arc resolved

This entry is the current state of the project. It supersedes the dt-convergence / thermostat / bistability /
canonical-collapse arc (now archived in JOURNAL_ARCHIVE.md) — read this, not the blow-by-blow, unless you need a specific result.
