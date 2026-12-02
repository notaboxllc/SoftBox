# Twirl handedness: briefing for an independent sign audit (2026-12-02)

**For:** a reviewer (human or AI) with no prior context on this project.
**Asked by:** jba (project lead).
**What we want:** an independent check of every place in the model where a sign or a handedness convention enters,
from the actin helix through to how we classify a twirl as left- or right-handed. Re-derive each link from the
code and the literature, and do not take our earlier checks on trust.

## 1. Why this audit

Our gliding-assay model now makes actin filaments twirl **right-handed**, at about **1.8 turns per µm** glided.
The one quantitative experiment (Beausang et al. 2008) reports **left-handed** twirl at about **2.1 turns/µm**
(pitch −0.47 µm) for the same kind of motor. A near-equal magnitude with the opposite sign looks like a sign error
somewhere. Earlier versions of the model twirled left-handed. As §4 explains, that was because a sign had been
chosen to give that result, not because the model predicted it.

We have checked the end of the chain twice, at the roll read-out (§6). Neither check reaches the beginning: the sign of
the actin helix, the frame used for the binding sites, the polarity of the stroke, or the mapping of the structural
swing tilt into the model. jba wants the whole chain re-checked.

## 2. The model in one page

- **Assay:** a single actin filament, 24 rigid segments of about 0.18 µm (4.2 µm total), with a flexible joint chain
  and roll coupling. It glides over a lawn of surface-anchored single-headed myosin motors (400 heads/µm²), each on an
  explicit S2 beam (40 nm). Viscosity 0.01 Pa·s, overdamped Langevin dynamics, dt = 1.25e-7 s. GPU device-resident.
  Harness: `softbox/SiteNormalLongGlideHarness.java`, launched by `scripts/canon_glide.sh`.
- **The model is locked by a manifest:** `softbox/ModelCanon.java` (canon v5), with rules in `docs/MODEL_CANON.md`.
  Any deviation must be declared (`-deviate <id>`). A golden-trajectory gate (`scripts/canon_gate.sh`) checks the
  code bit-for-bit.
- **Binding sites:** discrete sites on a helical lattice at the actin surface (radius 3.5 nm). Each has an outward
  normal n set by the helical twist. In canon v5 only every 4th monomer is a site (`every4`), with a partner on the
  second strand. Capture is rate-based (Duke-style), weighted by F8 strain plus head-orientation energy.
- **Motor:** a head docks to the site in a fixed stereospecific pose. The lever swings at the ADP·Pi → ADP
  transition (the power stroke). Each motor's base orientation is random (`RANDBASE`). A polarity gate admits only
  heads whose stroke axis points within 90° of the barbed direction.
- **The only chiral input in canon v5 is the swing-plane tilt ψ = +4°.** It rotates the docked head's target frame
  about its long axis, so the lever swing gains a component tangential to the filament surface. The old stroke skew ε
  is set to 0. Twirl handedness is therefore an output of the model, with its sign taken from structure (§5).
- **Rigor heads are present and long-lived.** At 10 µM ATP, about 93 % of bound head-time is spent in the
  no-nucleotide (rigor) state, waiting for ATP (ψ+4 lawn 02: NONE / ADP·Pi / ADP = 1232 / 6 / 82 million head-steps).
  The summary line "detach cause ATP/rigor/other" counts how heads LEAVE; "rigor" there means mechanical rupture,
  which is switched off. It does not mean there are no rigor heads.
- **Not in the model:** two-headed myosin, rigor rupture (off), and motor–actin sterics. The capture zone is broad,
  about 85° wide (see `docs/twirling/LATTICE_AUDIT_2026-11-05.md`).

## 3. Latest results (LOWATP10_PAIR, finished 2026-11-14)

Conditions: 10 µM ATP (Beausang's range), so v ≈ 0.2 µm/s and every detachment is ATP-limited. Six 3 s runs: ψ = +4°
(canonical) against ψ = 0 (tilt removed), on the same three independent motor lawns (seeds 20260902/03/04). All runs
were clean: no invalid steps, no restarts. Standard errors come from 0.25 s blocks of each run, after burning the first 5 ms.

| turns/µm | lawn 02 | lawn 03 | lawn 04 | pooled |
|---|---|---|---|---|
| ψ +4 | −2.08 ± 0.54 | −1.11 ± 0.72 | −2.26 ± 0.73 | **−1.82 ± 0.39** |
| ψ 0 | −0.65 ± 0.79 | +0.32 ± 0.84 | −0.23 ± 0.79 | **−0.18 ± 0.47** |
| paired ψ4 − ψ0 | −1.44 | −1.43 | −2.03 | **−1.63 ± 0.61** |
| Beausang 2008 (myosin II) | | | | **+2.1** (left-handed) |

**Our convention: negative = right-handed** (derivation in §6). The ψ = +4° run at saturating ATP (2 mM, canon v4) is
also right-handed: −1.67, −1.07, −0.89 turns/µm. Data: `RUN_LOGS/motor_audit/campaigns_2026-11/LOWATP10_PAIR/<arm>_lawn0N/`
(`summary.txt`, `trajectory_summary.csv` columns `t_s`, `fwd_um`, `rollTurns`, `episodes.tsv`, frames in `simviewer/longrun/`).

**Running now:** `campaigns_2026-11/LOWATP10_TORQUE`, the lawn-02 pair resumed from 3.0 s to 3.5 s with a new
diagnostic. It splits the motors' axial roll torque by nucleotide state, to test Beausang's rigor-drag hypothesis.

## 4. History of the sign: how earlier models twirled left

| period | chiral input | sign of that input | twirl |
|---|---|---|---|
| Sep–Oct 2026 | stroke skew ε = −1.25° (F8 anchor shifted tangentially) | **chosen** left-handed; the cryo-EM estimate was **+1.25°** at 1.2σ | left-handed (+2 to +8 turns/µm) |
| 2026-11-03 (canon v3) | ψ = −4° | phenomenological, chosen to match Beausang | left-handed |
| 2026-11-03 control | ψ = −10° | deliberate positive control | left-handed, +3.1 turns/µm |
| canon v4/v5 (now) | ψ = +4° | **from structure** (Klebl 2025, our superposition of 8R9V → 8RBF) | **right-handed** |

So both structural chiral inputs, taken at face value (ε = +1.25°, ψ = +4°), point right-handed. Every left-handed
twirl we ever produced came from an input whose sign had been flipped by choice. This is consistent, but it is the
pattern a single upstream sign error would also produce. That is the reason for this audit.

## 5. External anchors for the sign

What the literature says, with the convention each source uses:

- **Actin helix.** The genetic (1-start) helix is LEFT-handed, twist about −166.6° per subunit, rise 2.74–2.76 nm.
  The two long-pitch strands are RIGHT-handed, crossover about 36 nm (Galkin 2010; Fujii 2010; Chou & Pollard 2019;
  von der Ecken 2016). **Trap:** PDB/EMDB depositions are unreliable on the twist sign; 3J8A and 5JLH carry positive
  166.4°/166.9°, and Li 2025 found about 14 % of helical EMDB entries in error. Take the sign from physics, not from
  a deposition. Our basis doc: `docs/twirl/ACTIN_SITE_LATTICE_LITERATURE_BASIS.md` §1.
- **Twirl, myosin II (gliding, low ATP).** Beausang 2008: whole rabbit skeletal myosin II on poly-L-lysine,
  5–20 µM MgATP, mostly 10 µM, 0.1–0.5 µm/s. 94 of 97 twirling filaments were LEFT-handed, pitch −0.47 ± 0.2 µm.
  Only about 20 % of filaments twirled. Their handedness comes from the direction of change of the probe angle α
  combined with the direction of motion: "α increases (right-handed pitch) or decreases (left-handed pitch)". They
  checked the polarizer geometry and the sign of the camera x-y axes "by physically moving the stage". They describe
  the result as "opposite to the intrinsic right-handed long pitch of actin", which uses the same helix naming as above.
- **Twirl, myosin V and VI.** Myosin V is LEFT-handed, pitch 1.7 µm (Beausang 2008). Myosin VI is RIGHT-handed
  (Beausang's own earlier work). Their note: handedness is invariant to the direction of motion ("a nut twirling on a
  machine screw"). Truncating myosin V's lever from 6IQ to 4IQ flips about 38 % of filaments to right-handed
  (Lewis 2012).
- **An independent assay agrees in sign:** myosin V carries a bead duplex along a suspended actin filament in a
  LEFT-handed spiral (Ali et al. 2002). The same assay with myosin VI gives a RIGHT-handed path (ref. 17 in Beausang 2008).
- **High ATP: right-handed torque.** Nishizaka et al. 1993: HMM at 1–2 mM MgATP, with the front of the filament
  fixed. The filament supercoils, which implies a RIGHT-handed torque component of the sliding force. Tanaka et al.
  1992 is the earlier supercoiling paper. Sase et al. 1997: HMM, single-fluorophore axial rotation at about 1 turn/µm,
  handedness not determined. Both Beausang and Vilfan 2009 propose an ATP-dependent crossover: right-handed at high
  ATP, left-handed at low ATP.
- **Power-stroke structure: right-handed swing.**
  - Klebl et al. 2025, time-resolved cryo-EM of actomyosin-5a (PDB 8R9V primed ADP·Pi, 8RBF post-stroke ADP): the
    lever swings about 93°, "displaced azimuthally by only 4° right-handed".
  - Beausang 2008, on docked myosin II models: Lys843 moves with a "slight (~20º) right-handed tilt". They conclude
    the twirl "is not explained by the path of the power stroke".
  - Our superposition of 8R9V → 8RBF: lever tip +53 Å axial and +5.9 Å along u × n, which gives ψ = +4.5 to 6.4°
    right-handed. The script was not kept (it lived in a session scratchpad). The result is recorded in JOURNAL.md
    2026-11-03 and `docs/MODEL_CANON.md`.
- **Theory.** Vilfan 2009: twirl from the actin helix plus elastic binding weight. Preferential binding before the
  target-zone centre gives left-handed twirl, strongest below about 100 nm/s, with a possible crossover if the stroke
  has the opposite helicity.
- **Measurement systematics noted in the basis doc §9.2:** rhodamine-phalloidin actin changes its twist under
  illumination (Sanchez, Kulic & Dogic 2010), and torsional rigidity depends on the bound cation (Yasuda 1996).

## 6. Conventions as implemented, and what has been verified

**Lab frame and polarity.**
- Barbed end = segment end2. `uVec` points pointed → barbed. Every frame writes
  `polarity: {barbedEnd: end2, barbedDir: [1,0,0], glideAxis: "pointed-leading = -x"}`.
- The forward direction is `fwd = −bhat` (`SiteNormalLongGlideHarness.java:1212`). A filament gliding barbed-first
  stops the run with `POLARITY_REVERSAL` (`:1661`).

**Roll read-out.**
- `ChiralSiteHarness.rollIncrementTransported` (`ChiralSiteHarness.java:2075`) moves the previous material yVec into
  the plane perpendicular to the current u, then takes the signed angle about u (right-hand rule about the barbed
  direction).
- Accumulated as the mean over segments (`SiteNormalLongGlideHarness.java:1463`).
- Turns/µm = roll / |fwd| (`:1708`). The sign therefore comes from the roll alone; that is valid only because the
  glide is checked to be pointed-first.

**Classification.**
- Handedness of the helix a surface label traces = sign(ω · v).
- Positive roll is ω along +u (barbed). Motion is along −u (pointed-first). So ω · v < 0, which is **left-handed**.
- So positive turns/µm = left-handed, negative = right-handed.

**Verified, two independent ways (2026-11-03 and 2026-12-02).** Script: `scripts/twirl_handedness_frames.py`.
- It uses only the viewer frames: the probe label's radial vector n (written by the harness, `:2542`) and the
  segment end coordinates. It recomputes u, the label's rotation about u, and the motion along u. It uses none of the
  harness's roll code.

| run | frames result | harness |
|---|---|---|
| LOWATP10 ψ+4 lawn 02 | −2.10 turns/µm, RIGHT-handed | −2.03 |
| LOWATP10 ψ+4 lawn 04 | −2.18, RIGHT-handed | −2.24 |
| LOWATP10 ψ0 lawn 02 | −0.64, RIGHT-handed | −0.27 (ψ0 is null within noise) |
| Sep 2026 `campaigns_2026-09/TWIRL_LONG_STRUCTURAL/d800_epsM1p25_fdt_maty6` (ε −1.25) | +3.00, LEFT-handed | +2.98 |

The read-out therefore matches the geometry and has not changed between eras. **What this does NOT verify:** whether
the model's actin and motor have the right chirality in the first place. A mirrored actin helix, or a mirrored
mapping of ψ, would pass this check and still give the wrong answer. That is §7.

## 7. The sign chain to audit, link by link

For each link: what to check, where it lives, and what we believe. Mark each one confirmed, wrong, or unclear.

**L1. Actin genetic-helix twist sign.**
- `ExplicitCompleteMatHarness.java:133` `TWIST_PER_MON_DEG = -166.5`.
- `:982` `twist = TWIST_PER_MON_DEG·π/180 / actinMonoRadius` (rad/µm; `actinMonoRadius` = 2.7 nm is the rise).
- `:1091` two-strand partner phase `MIRROR_SIGN · (−166.5°)`.
- Site phase in rate capture: `RateBindSystem.java:117–118` (`ph = k·stepPhase` when the phase is global, else
  `twistRate·(la − half)`).
- Belief: negative twist per monomer, advancing along +u, with the azimuth measured right-hand about +u, gives a
  LEFT-handed genetic helix and right-handed long-pitch strands. `every4` gives −666° ≡ +54° per site, on the
  right-handed strand without aliasing (the CPU audit `ChiAwareCaptureAudit -nsite` printed +54.000°).
- Check that the azimuth really is right-hand about +u (L2) and that arc length really increases along +u (L3). If
  either is reversed, our actin is the mirror enantiomer.

**L2. Site normal frame.**
- n = cos φ · y + sin φ · z with z = u × y. Every kernel we found builds z the same way:
  - `RateBindSystem.java:104`, `HeadChainSystem.java:263`, `SiteNormalBindSystem.java:179, 275`;
  - `BindingDetectionSystem.java:455, 533, 621`, `ChiralSiteSystem.java:227, 827, 1044, 1082`, `CrossBridgeSystem.java:1646, 1718`.
- So φ increases right-hand about u. Check that y is the material vector the integrator rotates with the roll, and
  that no kernel on the canon path uses y × u instead.

**L3. Arc direction and global phase.**
- Within a segment, `la` runs along +u (`aOff = la − half`; site position = centre + aOff·u + R·n).
- The global index `k0 = (cum + footC + half)/rise` uses `segCumArc`. Check that `segCumArc` increases in the +u
  direction, i.e. segment order runs pointed → barbed. If segments were ordered barbed → pointed, the global phase
  would run backward relative to the in-segment phase.
- Also check which phase mode canon v5 uses (`sbP[25]`, `phaseGlobal`).

**L4. Filament polarity versus motor stroke direction.**
- The dock target sets the stroke axis barbed-ward: `sT = u` (javadoc above `HeadChainSystem.siteCouple`, about line
  247). So the head pushes the filament pointed-end first, which is correct for myosin II.
- Per-motor sign `sg = bhat · (e × eup)` (`HeadChainSystem.java:330–332`, stored in `hc[27]`) flips the converter axis
  `cT` for motors with the opposite base orientation (`RANDBASE`).
- Polarity gate: `-polarity-gate-deg 90` (`SiteNormalLongGlideHarness.java:189`).
- Check that the glide is pointed-first for the right reason, not by a double sign flip.

**L5. How ψ is applied.**
- `HeadChainSystem.siteCouple` (`HeadChainSystem.java:270–276`): kT = sg·normalize(aT × u), then kT is rotated about
  aT by ψ with `rotC` (Rodrigues, right-hand: `:135–141`).
- Claimed (JOURNAL 2026-11-03): ψ < 0 gives s · (u × n) < 0, a left-handed swing, and ψ = −10° was measured to
  twirl left-handed.
- Check:
  - re-derive the sign of the swing's tangential component for both values of sg;
  - confirm that motors with sg = −1 tilt their swing the same way about u × n (if they tilted the opposite way, half
    the lawn would cancel);
  - confirm that a right-handed swing pushes the filament into a right-handed twirl. Our argument is that the
    handedness of a screw does not depend on which body moves; the bond sits at the bottom of the filament, so the
    reaction acts on the filament's surface.

**L6. Mapping ψ from structure (the most likely place for an error, in our view).**
- 8R9V → 8RBF superposed on actin. Lever tip: +53 Å along u, +5.9 Å along u × n, where n is the outward normal at the
  bound site. The product of the axial and tangential components is positive, so the swing is right-handed.
- This is independent of the polarity chosen for u: flipping u flips both components.
- Things to check:
  - Recompute this from the PDB files, with the actin screw axis fitted from the subunits.
  - Is n outward?
  - Is the tangential direction u × n (right-hand about u) and not n × u?
  - Does "+4° right-handed" in Klebl's text mean the same thing?
  - Then check that model ψ = +4° gives the same sign of tangential displacement for the lever tip relative to the
    filament as the structure. This is the step most likely to hide a sign error, because the model frame (aT, cT,
    sT) and the structural frame were matched by hand.

**L7. ε, retired (= 0 in canon v5).**
- `bindAzim` stores the site azimuth plus `mirror·epsBind` (`RateBindSystem.java:135`, `HeadChainSystem.java:266`).
- With ε = 0 this cannot contribute. It matters only for interpreting the earlier left-handed runs.

**L8. Torque transfer to the filament.**
- Each bond writes the force on the segment (bondData 6..8) and the torque about the segment centre (9..11) as r × F
  (`CrossBridgeSystem.java:141, 300, 787–800`).
- Dock-couple reactions are subtracted at `TwoBodyBeamAnalyticGpu.java:545–549`, `HeadChainSystem.java:281–283` and
  `SiteNormalBindSystem.java:217–219`.
- Check:
  - that the reaction sign is equal and opposite to the torque on the head;
  - that r runs from the segment centre to the point where the force is applied;
  - that the segment gather adds these to the segment's torque with a + sign.
- The new diagnostic projects (9..11) · u (summary line `ROLL TORQUE BY STATE`). In the running torque campaign, its
  total should match the measured roll in sign.

**L9. Integrator roll sign.**
- Check that a positive torque · u produces positive `rollIncrementTransported`. In the integrator,
  `u += y·bwz·dt − z·bwy·dt` and `y += −u·bwz·dt + z·bwx·dt` (quoted in the javadoc at `ChiralSiteHarness.java:2075`).
- A quick test: apply a constant axial torque to a free filament and read the roll. This would close the loop
  L8 → L9 → L10 without relying on the motor.

**L10. Read-out and classification.** Covered in §6 and verified. Re-check the ω · v argument independently.

**L11. Comparison with experiment.**
- Beausang's "left-handed" is the label path traced while the filament moves; ours is the same definition (ω · v).
- Check: is Beausang's pitch sign convention (−0.47 µm = left-handed) consistent with our use of +2.1 turns/µm as
  left-handed? Does any of their geometry depend on viewing from below (inverted TIRF)? They say they checked the
  camera axis signs. Nishizaka 1993's "right-handed rotation" uses a different assay (supercoiling); confirm that the
  torque sign they infer means the same physical rotation as a right-handed twirl in a free gliding assay.

**L12. Mirror controls available.**
- `-mirror-site-chirality` (`MIRROR_SIGN = −1`, mirrors the site tangential sense: `ExplicitCompleteMatHarness.java:200`)
  and `-swing-tilt <deg>`.
- A July 2026 mirror control in an older harness reversed the twirl sign (CLAUDE.md, "MIRROR CONTROL DONE").
- A fully mirrored model (actin twist negated, ψ negated) should give exactly the opposite twirl. A partial mirror
  separates the lattice's contribution from the tilt's.

## 8. Questions for the reviewer

1. Is our actin the correct enantiomer (L1–L3)?
2. Does ψ = +4° in our code produce the same handed swing as the 8R9V → 8RBF structures, and as Klebl's
   "4° right-handed" (L5, L6)?
3. Is a right-handed lever swing expected to produce a right-handed twirl in a gliding assay, given that the motor
   binds the filament's underside? Or does that geometry reverse it?
4. Does the torque chain (bond → segment → integrator → read-out) keep its sign (L8–L10)?
5. Is our reading of Beausang's and Nishizaka's handedness the same physical sense as ours (L11)?
6. If every link checks out: which mechanisms in the literature could give a left-handed twirl from a right-handed
   stroke, and which of them could this model express? Candidates so far:
   - Beausang's drag from rigor heads (being tested now);
   - Vilfan's narrow target zone (ours is broad, about 85°);
   - two-headed myosin;
   - step size relative to the helix (Lewis 2012).

## 9. How to reproduce

**Data on GitHub:** `RUN_LOGS/` is not in git. The outputs for every run cited here, plus probe tracks extracted from
the frames, are in `data/twirl_audit_2026-12-02/` (see its README). The paths under `RUN_LOGS/` in this brief refer to
the originals on our machine.

```
python3 scripts/twirl_handedness_frames.py --tsv data/twirl_audit_2026-12-02/*/probe_track.tsv
```

```
# per-run numbers
grep -E "TWIRL|full-run LS|FILAMENT HEIGHT" RUN_LOGS/motor_audit/campaigns_2026-11/LOWATP10_PAIR/*/summary.txt
# independent handedness from frames (needs probe frames)
python3 scripts/twirl_handedness_frames.py RUN_LOGS/motor_audit/campaigns_2026-11/LOWATP10_PAIR/psi4_lawn02
# a canonical run (GPU, monitored); assay conditions only, never model flags
scripts/canon_glide.sh 02 <out_dir> -atp-uM 10 -density 400 -steps 24000000
# code gate after any softbox/ edit
scripts/canon_gate.sh
```

Background documents: `JOURNAL.md` (newest first; 2026-12-02, 2026-11-03), `docs/MODEL_CANON.md`,
`docs/twirl/ACTIN_SITE_LATTICE_LITERATURE_BASIS.md` (actin geometry, 50 references),
`docs/twirling/LATTICE_AUDIT_2026-11-05.md`, `docs/twirl/HMM_BINDING_AZIMUTH_LITERATURE_2026-11-05.md`,
`docs/twirling/HANDOFF_2026-11-04.md` §7 (twirl literature with notes).

## 10. References

1. Beausang JF, Schroeder HW, Nelson PC, Goldman YE (2008). Twirling of actin by myosins II and V observed via
   polarized TIRF in a modified gliding assay. *Biophys J* 95:5820–5831. arXiv:0810.3925.
2. Klebl DP, et al. (2025). Swinging lever mechanism of myosin directly shown by time-resolved cryo-EM. *Nature*
   642:519–526. doi:10.1038/s41586-025-08876-5. PMID 40205053. PDB 8R9V, 8RBF.
3. Nishizaka T, Yagi T, Tanaka Y, Ishiwata S (1993). Right-handed rotation of an actin filament in an in vitro motile
   system. *Nature* 361:269–271. doi:10.1038/361269a0.
4. Tanaka Y, Ishijima A, Ishiwata S (1992). Super helix formation of actin filaments in an in vitro motile system.
   *Biochim Biophys Acta* 1159:94–98.
5. Sase I, Miyata H, Ishiwata S, Kinosita K Jr (1997). Axial rotation of sliding actin filaments revealed by
   single-fluorophore imaging. *PNAS* 94:5646–5650.
6. Vilfan A (2009). Twirling motion of actin filaments in gliding assays with nonprocessive myosin motors.
   *Biophys J* 97:1130–1137. arXiv:0906.0784.
7. Lewis JH, Beausang JF, Sweeney HL, Goldman YE (2012). The azimuthal path of myosin V and its dependence on lever-arm
   length. *J Gen Physiol* 139:101–120. PMID 22291144.
8. Ali MY, Uemura S, Adachi K, Itoh H, Kinosita K Jr, Ishiwata S (2002). Myosin V is a left-handed spiral motor on
   the right-handed actin helix. *Nat Struct Biol* 9:464–467.
9. Steffen W, Smith D, Simmons R, Sleep J (2001). Mapping the actin filament with myosin. *PNAS* 98:14949–14954.
10. Galkin VE, Orlova A, Schröder GF, Egelman EH (2010). Structural polymorphism in F-actin. *Nat Struct Mol Biol*
    17:1318–1323.
11. Fujii T, Iwane AH, Yanagida T, Namba K (2010). Direct visualization of secondary structures of F-actin by
    electron cryomicroscopy. *Nature* 467:724–728.
12. Chou SZ, Pollard TD (2019). Mechanism of actin polymerization revealed by cryo-EM structures of actin filaments
    with three different bound nucleotides. *PNAS* 116:4265–4274. PDB 6DJM/6DJN/6DJO.
13. von der Ecken J, Heissler SM, Pathan-Chhatbar S, Manstein DJ, Raunser S (2016). Cryo-EM structure of a human
    cytoplasmic actomyosin complex at near-atomic resolution. *Nature* 534:724–728. PDB 5JLH.
14. Li D, Pérez MM, Zhang X, Li J, Jiang W (2025). Validation of helical symmetry parameters in EMDB. *bioRxiv*
    2025.05.18.654508.
15. Sanchez T, Kulic IM, Dogic Z (2010). Circularly-polarized light and the twist of actin. *Phys Rev Lett*
    104:098103.
16. Yasuda R, Miyata H, Kinosita K Jr (1996). Direct measurement of the torsional rigidity of single actin filaments.
    *J Mol Biol* 263:227–236.
17. Capitanio M, et al. (2012). Ultrafast force-clamp spectroscopy of single molecules reveals load dependence of
    myosin working stroke. *Nat Methods* 9:1013–1019 (k_ATP for canon v5).

Titles for 7, 15 and 16 are from memory and should be checked; the citation details (journal, volume, pages) match
our basis doc. Full annotated list: `docs/twirl/ACTIN_SITE_LATTICE_LITERATURE_BASIS.md` §References.
