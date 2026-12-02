# Sign audit follow-up: structure and model mapping of the swing tilt ψ (2026-12-02)

This responds to items 1 and 2 of the independent review (`docs/twirl/SIGN_AUDIT_INDEPENDENT_REVIEW_2026-12-02.md`)
of the brief `docs/twirl/SIGN_AUDIT_BRIEF_2026-12-02.md`.

## Bottom line

- **Structure (item 1).** The 8R9V → 8RBF lever swing is RIGHT-handed relative to actin for every marker. Actin
  itself has a left-handed genetic helix and right-handed strands. Two independent polarity markers agree on which end
  is barbed. The script is now in the repo and reproducible.
- **Model (item 2).** In the model's own code, raising ψ moves the lever tip in the right-handed sense relative to the
  bound site, as in the structure. It also makes the filament roll more right-handed. This holds at every binding site
  tested. **No sign error was found in the ψ mapping: the model's right-handed twirl follows from a right-handed swing
  tilt.**
- **Unexpected finding:** for a single motor, the roll from one stroke is dominated by a large term that does not
  depend on ψ and is set by where the site sits around the filament. At three of four sites it has the opposite sign
  to the lever tip's tangential swing. A rule of the form "a right-handed swing gives a right-handed twirl" is
  therefore not true stroke by stroke. It holds for the ψ-dependent part, which is what survives averaging over a lawn
  (ψ0 lawns twirl about zero).

## 1. Structure: `scripts/structure_swing_handedness.py`

Input: PDB 8R9V (primed, ADP·Pi) and 8RBF (post-stroke, ADP), Klebl et al. 2025, Cα only, numpy only. Download the
two `.cif.gz` files from RCSB and pass their directory. The script's docstring states every convention.

| quantity | result |
|---|---|
| actin, consecutive subunits (B→C, C→D) | twist −166.7°, rise 28.0 Å: **left-handed** genetic helix |
| actin, same strand (B→D) | twist +26.5°, rise 56.0 Å: **right-handed** long-pitch strand |
| polarity marker (a): subdomain 2 → subdomain 3 | +35.1 Å along u, so u = pointed → barbed |
| polarity marker (b): lever tip axial displacement | +44.7 Å along u (toward the barbed end, as it must be) |
| 8RBF superposed on 8R9V | 1117 actin Cα, rmsd 0.61 Å |

Lever swing relative to actin. Handedness = sign(dz · dφ), where dφ is the azimuth change about u (right-hand rule):

| marker | dz (Å) | dφ (°) | handedness | ψ_struct, tangent at marker | ψ_struct, tangent at binding site |
|---|---|---|---|---|---|
| lever tip, residues 760–767 | +44.7 | +0.75 | RIGHT | +1.6° | +6.0° |
| lever helix, 748–759 | +24.3 | +0.64 | RIGHT | +2.2° | +8.4° |
| converter region, 690–760 | +24.8 | +2.23 | RIGHT | +7.9° | +10.2° |

The size of ψ_struct depends on where the tangent is taken, because the lever tip moves about 1.2 nm inward
radially. The sign does not depend on it. Klebl's "4° right-handed" is within the range.

## 2. Model: single-motor stroke fixture

`SiteFrameStrokeAudit.fixtureOnScene` (`-stroke-fixture`) was extended to print, for each binding azimuth:
- the lever tip's displacement during the stroke (S2 pivot node M, relative to the bound site point) along u and along
  u × n_site;
- the filament roll during the stroke (`rollIncrementTransported`, + = right-hand about barbed);
- the motor's chirality sign sg.

Setup: canon v5 scene, lawn 02, one motor pre-attached, filament free, Brownian motion off (declared deviation
`brownian`), 4000 steps relaxing in ADP·Pi, then 4000 in ADP. The lawn is cut to 0.6 × 0.4 µm (96 motors), because
the CPU runner solves every motor and the full lawn was impractical. Only the fixture motor can bind. ψ ∈ {−4°, 0, +4°}
(declared `swing_tilt_deg`). Outputs: `RUN_LOGS/motor_audit/campaigns_2026-12/SIGN_AUDIT/fixture_tiny_psi{-4,0,4}_lawn02/`.

| site azimuth (0 = bottom) | tip tangential (nm), ψ −4 / 0 / +4 | filament roll per stroke (°), ψ −4 / 0 / +4 | Δ(+4 − −4): tangential, roll |
|---|---|---|---|
| −108° | +6.21 / +6.44 / +6.69 | +18.56 / +16.15 / +14.64 | +0.48 nm, −3.93° |
| −18° | +1.71 / +2.79 / +3.52 | +11.88 / +3.45 / −0.18 | +1.81 nm, −12.06° |
| +18° | +5.07 / +5.45 / +5.78 | +15.00 / +11.08 / +8.28 | +0.71 nm, −6.73° |
| +108° | −6.97 / −6.55 / −6.19 | −15.73 / −16.10 / −17.77 | +0.78 nm, −2.04° |

The filament moves toward the pointed end in every case (axial −3.4 to −7.1 nm per stroke). So a negative roll change
is a right-handed contribution.

- **The ψ-dependent part has the right sign everywhere.**
  - +8° of ψ moves the tip +0.5 to +1.8 nm along u × n against about 7 nm axially. That is a right-handed increment of
    about 2–7° per 4°, similar in sign and size to the structure.
  - The roll change is negative (right-handed) at all four sites.
  - This links the structure's right-handed swing to the right-handed lawn twirl (−1.82 ± 0.39 turns/µm at 10 µM)
    with the same sign at both ends.
- **The ψ-independent part is large and depends on the site.**
  - At ψ = 0 the tip still moves ±6.5 nm tangentially at side sites, and the filament rolls up to 16° per stroke.
  - The roll has the same sign as the tip's tangential motion. That is the opposite of what a rigid screw would do.
  - A candidate explanation, not tested: the S2 pulls the displaced lever tip toward the surface, so its radial force
    acts off-axis and makes a torque about the filament axis.
  - This term changes sign across the circumference. It should average out over a lawn, as ψ0 lawns do (−0.18 ± 0.47
    turns/µm), but it is the dominant per-stroke roll.
- **sg is always +1 on a normal lawn.** sg = bhat · (e × eup) is the triple product of each motor's own frame. Random
  base orientation and the S2 swivel rotate that frame; they never reflect it. Three different fixture motors all
  read +1. Only a mirrored lawn gives −1, so the lawn cannot split into opposite-ψ halves.

Caveats:
- one motor, one lawn, four azimuths, Brownian motion off;
- a cut-down lawn (the other motors cannot bind, but they are still integrated);
- a deterministic single stroke, not an ensemble. It shows the sign of the ψ mapping; it does not predict the lawn
  twirl's size.

## Reproduce

```
# structure (CPU, seconds)
mkdir pdb && cd pdb && curl -O https://files.rcsb.org/download/8R9V.cif.gz && curl -O https://files.rcsb.org/download/8RBF.cif.gz && cd ..
python3 scripts/structure_swing_handedness.py pdb
# model fixture (CPU, about 13 min per psi; launched through the monitored GPU launcher, but stepping is on the CPU)
./scripts/run_gpu_monitored.sh ./scripts/run_site_normal_glide_gpu.sh -run -deviate brownian,swing_tilt_deg -swing-tilt 4 \
    -stroke-fixture -fix-free-only -fix-azim 4 -fix-relax 4000 -seed 20260902 -noise-seed 11 -density 400 -filsegs 24 \
    -matx 0.6 -maty 0.4 -filx 1.0 -atp-uM 10 -out <dir>
grep "SIGN AUDIT" <dir>/run.log
```

## Still open from the review

- Item 3: a free-filament constant-torque control. Its partial counterpart, the summed motor torque against the
  measured roll, is in the LOWATP10_TORQUE runs (due about 19:30 on 2026-12-02).
- Item 4: full and partial mirror controls.
- Item 5: a like-for-like comparison with Beausang (fraction of filaments twirling, twirlers-only pitch).
- Item 7: a page defining the sign conventions.
- The ψ-independent per-stroke roll (above) needs explaining. It is the largest single-stroke term, and its mechanism
  (radial S2 pull on an off-axis lever tip?) is a hypothesis.
