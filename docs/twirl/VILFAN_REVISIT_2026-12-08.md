# Vilfan comparison revisited (2026-12-08)

**Why:** the July Vilfan work (Vilfan 2009, Biophys J 97:1130) was done on a model that has since changed
greatly (rate capture, polarity/dock, S2 swivel + one surface + hinge, z-slab, rupture off, k_ATP 5, psi tilt
instead of eps skew, energy roll joint, and from v7 the every-subunit lattice). jba asked whether the
bound-count conclusions still hold. **They do not, as stated.** This note records the corrections, places
canon v6 on Vilfan's axes, and fixes the tests needed before the current model is compared with Vilfan's.

Analysis only; no run launched, no model change. Data: `RUN_LOGS/vilfan_revisit_2026-12-08/v6_psi4_10uM_axes.txt`
(script `scripts/vilfan_axes_from_episodes.py`), from the CANON_V6_PAIR psi4 10 uM lawns 02/03/04.

## 1. What the July work established, and what still stands

| study | result | status |
|---|---|---|
| hard-gate target zone (`twirling/vilfan_target_zone/TARGET_ZONE_BUILD_AND_VALIDATION.md`) | no zone passage on native 13/6 | an artifact of the rule, not of actin (superseded by the graded study) |
| graded competing-site law (`VILFAN_GRADED_BINDING_VALIDATION.md`) | native 13/6 gives 96 % deep zones, one per 13 subunits | **stands** |
| " | before/after attachment bias right sign, ~2 sigma | unresolved; k_D/k_A was ~18 (July chemistry) and runs were ~1/5 of a pitch |
| Vilfan's reduced model, roll noise (branch `feature/vilfan-low-occupancy-brownian`) | mechanism survives roll Brownian at high occupancy | **stands** (property of his model) |
| " occupancy ladder (commit 04ecfe2, T3) | depletion bias starts at N_b 13.8-29, operational 29, full at 78, **on a 5.5 um filament with 20 motors/um** | the thresholds **stand** as properties of his model |
| " decision T3 | real assays (N_b 2-8) sit below the threshold, so Vilfan is not the general explanation | **withdrawn** (sec. 2, error 2) |
| low-ATP density screen D1 (`twirling/LOW_ATP_DENSITY_OCCUPANCY.md`) | our low-ATP gliding runs below the Vilfan bracket | **withdrawn** (sec. 2, error 1) |
| same, sec. 8 | our chiral torque is per-head, so we can fault Vilfan for needing a crowd | true only for the **retired eps-skew** converter; untested for psi tilt |

## 2. The two comparison errors

1. **Length (D1).** D1 compared raw N_b on a 2.11 um rod with thresholds from a 5.5 um filament. The
   intensive quantity is bound heads per um (or duty). Per um, Vilfan's N_25 edge / operational / full regime
   = 2.5 / 5.3 / 14.3. July SoftBox low-ATP: d400 14.4/um (full regime), d100 4.7/um (crossover),
   d50 2.5/um (at the edge). Only d50 was marginally "below".
2. **ATP condition (T3).** The "biological" occupancy 2-8 per 5.5 um was built from saturating-ATP duty
   (0.02-0.05) and saturating-ATP SoftBox runs. Twirling is a low-ATP observation; at low ATP the rigor wait
   lengthens and duty rises. That is Vilfan's own premise, so T3 compared his threshold with the wrong
   condition.

## 3. Canon v6 on Vilfan's axes (psi4, 10 uM, d400, 3 lawns; episodes from the last ~1.3 s of each run)

| axis | Vilfan (his Table I / our reduced harness) | canon v6 | reading |
|---|---|---|---|
| bound heads per um | operational 5.3, full 14.3 | **12.6 / 13.3 / 13.6** (~70-75 per 5.5 um) | at his full-strength regime |
| motors in reach per um | 20 | ~85-100 (351-408 distinct binders on ~4 um) | ~4-5x his line density |
| duty | operational 0.26, full 0.71 | 0.14-0.16 (all binders; lower bound), **0.24** (rebinders) | at his operational point |
| k_D (detachment) | 5 /uM/s x 10 uM = 50 /s | 45-46 /s (mean episode 22 ms, ATP-only release; rupture off) | **matched** (v5 adopted the same constant) |
| k_A (effective, per motor) | 50 /s unstrained site; K_total 26.6 /s at alpha 4 (graded harness) | **14.4-15.0 /s** (mean per-motor rebind gap 67-69 ms) | ~2x slower |
| k_D/k_A | ~1.9 at 10 uM; his bias peaks near 0.1 (lower ATP) | **3.1** | close to his own 10 uM point (July: ~18) |
| angular selectivity alpha | 4-8 (measured lower estimate 3.7) | **alpha_eff ~0.4-0.5** from bound-time azimuth 48-51 / 36 / 14-15 % lower/side/upper | **~10x weaker** |
| bound state | — | rigor 86 %, ADP 12 % of bound time (episode mean) | rigor-dominated, as Beausang assumes |

Notes. alpha_eff is fitted to time-weighted bound-head azimuth (3 x 120-degree classes, wrapped normal);
attachment-weighted azimuth is not recorded. The canon dock stiffness itself is Vilfan-scale
(k_ori 22.4 pN nm/rad^2 = 5.4 kT/rad^2), but it acts in series with the pliant hinge and the S2 swivel, so the
filament-azimuth selectivity the head actually expresses is ~10x softer. Duty over all binders counts motors
that only drifted into reach late, so it is a lower bound. The bound/um and duty metrics place us at different
points (full vs operational) because we have ~4-5x more motors per um under the filament; either way canon v6
is **at or above** Vilfan's operational occupancy, not below it.

**Bottom line.** On occupancy, detachment rate and k_D/k_A, canon v6 at 10 uM sits where Vilfan's mechanism
operates. The one axis on which it differs strongly is angular selectivity (alpha_eff ~0.4 vs >= 3.7), which
is what should suppress his before/after bias in our runs. "Vilfan needs an unrealistic crowd" can therefore
not be used to separate his model from ours.

## 4. Tests needed before comparing the current model with Vilfan's

Ordered by priority. The guiding rule is to make the CANON_V7 campaign able to answer the Vilfan question so
it does not need redoing.

1. **Attachment telemetry in v7 (before CANON_V7 starts; output-only).** Add per-attachment columns to
   `episodes.tsv`: bound site id, site azimuth relative to the lawn normal at attachment, filament roll phase,
   motor-base azimuth, and the site's offset from the nearest target-zone centre. This gives, from the
   production runs themselves: attachment-weighted alpha_eff, Vilfan's before/after bias A_TZ, and the
   per-site k_A. Must leave `canon_gate.sh` bit-identical. Without it the v7 campaign cannot speak to Vilfan.
2. **Repeat sec. 3 on the v7 ψ4 10 µM baseline (free).** The native lattice changes N_b (smoke: 14.4 vs 6.3 bound
   at 40k steps), k_A and possibly alpha_eff. Also check the ±5-site search's omitted hazard mass (the graded
   study needed ±6 for 1.8e-5 %; ±3 lost 3.8 %).
3. **Feed Vilfan's reduced model our measured parameters (CPU, hours).** Run the branch harness with
   k_A ~15 /s, k_D ~45 /s, alpha 0.4-0.5, ~90 motors/um, 4.2 um filament, and with alpha 4 as a reference.
   It predicts how much Vilfan twirl our runs could contain. If that is below our ~1.5 turns/um paired
   resolution, the Vilfan channel cannot account for a measured twirl, with no GPU cost. Run after the v6
   GPU jobs finish (the GPU runs use 16 CPU S2 workers).
4. **ψ0 v7 arm (already queued).** With no stroke chirality, any residual twirl comes from the lattice
   (Vilfan zones and/or Beausang rigor drag). Its size sets whether test 5 is needed.
5. **Lattice-mirror arm (conditional GPU).** Vilfan's and Beausang's handedness comes from the actin helix;
   psi tilt comes from the motor. Mirroring the lattice (`mirror -1`) at ψ0, and at ψ4 if budget allows,
   separates them: a lattice-borne twirl reverses, a stroke-borne one does not. Run only if ψ0 shows a
   resolved twirl or a lattice share must be attributed.
6. **Per-head occupancy test for psi tilt (deferred).** The per-head torque result was for the eps skew. The v6
   torque bookkeeping shows a ~2 % net of opposing rigor and ADP terms, which may well depend on occupancy. Repeat
   only if a claim about "our mechanism does not need a crowd" is wanted.

**Not needed:** redoing the July ladder, hard-gate or graded studies. Their findings about Vilfan's model
stand; only the comparison to SoftBox's occupancy is withdrawn.

**Open biology question (a decision for jba, not a test):** is the real angular selectivity of HMM/S1
attachment closer to Vilfan's alpha >= 3.7 or to our effective ~0.4? Our dock stiffness is Vilfan-scale; the
softness comes from the hinge/S2 compliance in series. Vilfan's estimate and the Steffen 2001 S1-on-bead
data (`target-zone-steffen-is-s1`) both lack S2.

## 5. Literature on angular selectivity (search 2026-12-08)

- **Vilfan's alpha 3.7 is from Steffen, Smith, Simmons & Sleep 2001 (PNAS 98:14949).** Single-headed rabbit S1 on
  a 1.5 um pedestal bead, a 6 um filament moved past it in a dual trap (not a gliding assay, no S2). Fits gave
  alpha 3.05-3.7; their Discussion quotes alpha 3.4, half-width ~31 deg (~3 monomers). This alpha is the series
  compliance of actin + myosin + bead; their myosin share is a crude scaling estimate, not a measurement.
  Vilfan calls 3.7 a lower estimate and uses 4-8 as a model choice; his pitch agreement with Beausang is
  consistency at those values, not a test of small alpha.
- **Steffen et al. on S2:** a head attached through S2 "is likely to adopt a wider range of orientations". No
  number.
- **No measurement found** of the azimuthal zone for HMM or whole myosin on a surface, nor of S2 or S1-S2
  torsional stiffness (S2 stretch and bending are characterised: Adamovic, Mijailovich & Karplus 2008).
  Indirect only: Molloy et al. 1995 (S1 period ~40 nm; HMM acts via one head), Sase et al. 1997 (gliding
  filaments rotate ~1 turn/um, heads skip protomers). Myosin V (Lewis et al. 2012, J Gen Physiol 139:101):
  ~+-30 deg off-axis landings are common, but that is a head-head constraint in a processive dimer.
- **Reading.** The narrow zone (alpha ~3.4) is measured for S1 on a rigid pedestal only. For HMM in a gliding
  assay the literature points qualitatively broader and is otherwise silent. Our alpha_eff ~0.4-0.5 is ~7-9x
  softer than the one measurement; it is a modelling consequence of hinge + S2 swivel compliance and must be
  labelled as such, not as a measured value. Vilfan's agreement with Beausang rests on alpha 4-8, so a broad
  zone that erases the zone-entry asymmetry is a model difference to state, not something settled.
