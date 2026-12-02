# Independent twirl handedness review

**Date:** 2026-12-02  
**Scope:** Independent review of the sign conventions and interpretation in the 2026-12-02 twirl audit. Code and project notes were reviewed at commit [`1bf2f00`](https://github.com/notaboxllc/SoftBox/tree/1bf2f00).  
**Bottom line:** No clear sign reversal was found in the actin helix convention or in the twirl readout. The low-ATP `ψ=+4°` model result is right-handed, opposite to Beausang's dominant myosin-II result. The least-verified link is the mapping from the Klebl structural swing to the model's `ψ); the numerical structure-superposition procedure was not preserved. The torque-to-roll chain also deserves a direct sign test before describing the entire causal chain as verified.

## Findings

### 1. Actin helix and site-frame signs

The model sets the genetic-helix rotation to `-166.5°` per subunit and uses a positive axial rise along the pointed-to-barbed direction. Its material-map routine begins at a pointed terminal segment and accumulates arc length toward the barbed end. The binding kernels construct the local azimuthal frame with `z = u × y`, so increasing site phase is right-hand rotation about the barbed-directed axis `u`.

Together, those conventions describe the standard left-handed short-pitch/genetic helix and right-handed long-pitch strands. The `every4` site spacing advances by `-666° ≡ +54°` per selected site, consistent with sampling one long-pitch strand. I found no sign inconsistency in this chain in the reviewed code.

Relevant implementation: [`ExplicitCompleteMatHarness.java`](https://github.com/notaboxllc/SoftBox/blob/1bf2f00/softbox/ExplicitCompleteMatHarness.java), [`RateBindSystem.java`](https://github.com/notaboxllc/SoftBox/blob/1bf2f00/softbox/RateBindSystem.java), [`TwoBodyBeamAnalyticGpu.java`](https://github.com/notaboxllc/SoftBox/blob/1bf2f00/softbox/TwoBodyBeamAnalyticGpu.java). The standard actin twist convention is also described by [Chou & Pollard (2019)](https://www.pnas.org/doi/10.1073/pnas.1814305116) and the [Beausang paper](https://pmc.ncbi.nlm.nih.gov/articles/PMC2599829/).

### 2. Positive `ψ` in the model

`HeadChainSystem.siteCouple` constructs the target long axis from the site normal and filament direction, forms a target frame using a cross product, applies the per-motor sign `sg`, then rotates the target transverse axis with right-hand Rodrigues rotation by `ψ`. The `sg` factor aligns the intended stroke axis for both motor-base orientations, so the lawn should not cancel into equal positive- and negative-`ψ` subpopulations.

For the underside binding geometry, positive `ψ` gives a tangential component in the `u × n` direction. That is geometrically consistent with the model's stated “right-handed swing” **if** its target stroke axis corresponds to the structural lever-swing direction. This conditional is important: a lever-tip displacement is not itself the force or displacement of actin. The final mapping must account for the action-reaction relation and the exact head-frame definition, rather than matching handedness labels alone.

Relevant implementation: [`HeadChainSystem.java`](https://github.com/notaboxllc/SoftBox/blob/1bf2f00/softbox/HeadChainSystem.java).

### 3. Low-ATP result and independent handedness calculation

The archived summaries report, pooled across three lawns, `ψ=+4°: −1.82 ± 0.39 turns/µm`, `ψ=0: −0.18 ± 0.47 turns/µm`, and paired `ψ4−ψ0: −1.63 ± 0.61 turns/µm`. Under the project's convention, negative is right-handed. The runs are at 10 µM ATP and glide pointed-first.

I independently recalculated the frames-only readout from the complete archived probe-track TSVs, using the script's stated geometric definition (probe rotation about the barbed axis combined with centroid motion along that axis). This reproduced:

| Archived track | Frames-only result | Handedness |
|---|---:|---|
| low-ATP `ψ=+4°`, lawn 02 | −2.10 turns/µm | Right |
| low-ATP `ψ=+4°`, lawn 04 | −2.18 turns/µm | Right |
| low-ATP `ψ=0`, lawn 02 | −0.64 turns/µm | Right; control is reported as null within run noise |
| Sep. 2026 `ε=−1.25°`, d800 | +3.00 turns/µm | Left |

This check does not use the harness's roll-accumulation function. It supports the sign of the reported output, though it does not validate what physical sign the model ought to produce from the structural swing. Data and method: [audit data bundle](https://github.com/notaboxllc/SoftBox/tree/1bf2f00/data/twirl_audit_2026-12-02), [frames-only script](https://github.com/notaboxllc/SoftBox/blob/1bf2f00/scripts/twirl_handedness_frames.py).

### 4. Comparison with Beausang and Klebl

Beausang et al. report predominantly left-handed twirling for whole skeletal myosin II. Their paper defines decreasing probe angle as left-handed and reports mean pitch near `−0.47 µm` (94 left-handed and 3 oppositely handed filaments among the accepted twirlers). In the project's turns-per-distance convention this corresponds to approximately `+2.1 turns/µm`, left-handed. Thus the sign difference with the model is real; it is not explained by simply reversing Beausang's pitch convention. See [Beausang et al. (2008)](https://pmc.ncbi.nlm.nih.gov/articles/PMC2599829/).

Klebl et al. report a small, 4° right-handed azimuthal component of the myosin-5a lever swing. This supports the sign assigned to that *structural observation*, but it does not by itself establish that the model's `ψ` is the same signed quantity. Klebl studied myosin-5a, whereas the Beausang comparison is skeletal myosin II. The review brief also says its 8R9V→8RBF fitting calculation lived in a scratchpad and was not retained, preventing independent reproduction of the reported `+4.5–6.4°` mapping. See [Klebl et al. (2025)](https://www.nature.com/articles/s41586-025-08876-5).

A useful independent point: Beausang's own docked skeletal-myosin-II structural analysis describes Lys843's path as having a slight right-handed tilt (~20°), yet concludes that this does not explain their left-handed twirl. They discuss other possible mechanisms, including rigor-head drag and target-zone/step effects. The “right-handed stroke, left-handed twirl” combination is therefore already present in the experimental paper's interpretation; it is not intrinsically evidence of a sign mistake in this model.

### 5. Readout and torque chain

The harness roll readout takes the signed angle from transported previous material `y` to current `y` about `u`. With pointed-first translation (`v ≈ −u`), positive roll has `ω·v < 0` and is left-handed; negative roll is right-handed. The frames-only result independently supports this classification.

The reviewed torque code also looks algebraically consistent at inspection: force application uses `r × F`, and dock reaction torques are written with the opposite sign to the head torque. However, the LOWATP10_PAIR outputs predate the new torque-by-nucleotide diagnostic, and no controlled constant-axial-torque run was part of this review. The output sign is verified more strongly than the causal chain from motor torque through filament integration to roll.

### 6. Limits of the magnitude comparison

The signs are comparable, but “same magnitude” is only a rough comparison. Beausang's pitch statistic is calculated for the subset of accepted filaments that twirled; the model's turns/µm is a run-level accumulated roll divided by glide distance. The model also represents single-headed surface motors and omits two-headed myosin, while the experiment used whole myosin II. The current run reports ATP-driven detachments and no rigor detachments. These differences do not alter the sign audit, but they limit a direct mechanistic or statistical match.

Nishizaka et al.'s high-ATP result is not a sign calibration for this low-ATP free-gliding assay: their right-handed inference comes from a constrained supercoiling assay. It is compatible with a distinct high-ATP torque regime, but does not resolve the low-ATP sign difference. See [Nishizaka et al. (1993)](https://www.nature.com/articles/361269a0).

## Specific follow-up actions for Claude

Prioritize these in order. Preserve scripts, inputs, outputs, and sign conventions in the repository so another reviewer can reproduce each result.

1. **Make the Klebl structural sign calculation reproducible.** Add a script/notebook and short README that downloads or reads PDB 8R9V and 8RBF, maps the same actin and myosin chains/residues, documents excluded/missing residues, fits the actin cores, and fixes `u` as pointed-to-barbed. Define the binding-site outward normal `n`; report `Δr·u`, `Δr·(u×n)`, and `atan2(Δr·(u×n), Δr·u)` for the same identifiable lever-tip marker. Repeat with reasonable alternative actin fits and marker choices. Include a diagram or coordinate table that makes the right-hand convention unambiguous.

2. **Map the structural displacement into model `ψ` explicitly.** Starting from the exact target-frame definitions in `HeadChainSystem.siteCouple`, derive the change in the model stroke axis for `ψ=+δ) and `ψ=−δ), for both `sg=+1` and `sg=−1`. Compare the *lever's structural displacement* with the model's stroke-axis displacement, and then separately derive the force/torque sign on actin by action-reaction. Add a small reproducible calculation or focused control that reports these vectors and signs. Do not infer equivalence solely because both quantities are called right-handed.

3. **Close the torque-to-roll sign loop.** Apply a known positive axial torque `+τu` to a free filament with motor/binding physics disabled and verify positive roll using both the harness and frames-only readouts. Then use a one-motor controlled geometry to log head torque, equal-and-opposite segment torque, integrated angular increment, and final measured roll. Record the expected signs before running it.

4. **Run discriminating mirror controls under the canonical harness.** Compare native lattice/`ψ=+4°`, lattice-only mirror, `ψ)-only sign flip, and fully mirrored lattice+`ψ) conditions. State the predicted sign transformation for each before running. Keep the existing canon gate and manifest checks in the procedure; store configs and probe tracks.

5. **Make the experiment/model comparison like-for-like.** Report conditional twirl rate and fraction of simulated trajectories classified as twirling, alongside the run-level average. Use the same sign and pitch convention as Beausang, and avoid treating reciprocal mean pitch as identical to mean turns/µm. Clearly label the differences between whole myosin II in the assay and the model's single-headed surface motors.

6. **Check whether the model can express the proposed low-ATP reversal mechanism.** Audit attached nucleotide-state dwell times and axial roll torque by state, not just detachment cause. Determine whether the current model has a population of long-lived rigor-like bound heads capable of producing Beausang's proposed backward/lateral drag. If not, document that limitation; do not describe the current `ψ=+4°` runs as a test of rigor drag. Consider two-headed attachment and rigor drag as separately declared model changes, not silent changes to the canon.

7. **Add a brief sign-convention page to the model docs.** Define pointed/barbed, `u`, `n`, `u×n`, positive roll, positive pitch/turns-per-distance, and the sign of Beausang's `α` in one place. Link the structural analysis and controls from that page.

## References

- Beausang JF, Schroeder HW, Nelson PC, Goldman YE (2008). “Twirling of actin by myosins II and V observed via polarized TIRF in a modified gliding assay.” *Biophysical Journal* 95:5820–5831. [Article](https://pmc.ncbi.nlm.nih.gov/articles/PMC2599829/).
- Klebl DP et al. (2025). “Swinging lever mechanism of myosin directly shown by time-resolved cryo-EM.” *Nature* 642:519–526. [Article](https://www.nature.com/articles/s41586-025-08876-5). PDB: [8R9V](https://www.rcsb.org/structure/8R9V), [8RBF](https://www.rcsb.org/structure/8RBF).
- Nishizaka T, Yagi T, Tanaka Y, Ishiwata S (1993). “Right-handed rotation of an actin filament in an in vitro motile system.” *Nature* 361:269–271. [Article](https://www.nature.com/articles/361269a0).
- Chou SZ, Pollard TD (2019). “Mechanism of actin polymerization revealed by cryo-EM structures of actin filaments with three different bound nucleotides.” *PNAS* 116:4265–4274. [Article](https://www.pnas.org/doi/10.1073/pnas.1814305116).
