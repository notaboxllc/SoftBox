# Does the myosin II tail interact with actin? Literature, and what our tail-less model may miss (2026-12-02)

**Question (jba).** Is there evidence that the myosin tail (S2 or LMM) has an affinity for actin filaments? If so, what
might the missing feature do in our model? Our motor is HMM-like: a head and lever on a 40 nm explicit S2, and no LMM.

## Bottom line

1. **Yes, for the whole-myosin tail, in a gliding assay.** Guo & Guilford 2004 showed directly that the tail (LMM)
   slows actin filaments in the motility assay. HMM glides about 2× faster than whole myosin, and adding LMM back to
   HMM restores the slow speed. The interaction is weak, ionic, ATP-independent drag, not motor binding.
2. **No reported direct binding of S2 to actin.** S2 is a flexible linker that binds the thick-filament backbone ionically.
3. **A second ATP-independent contact sits in the head:** the N-terminal extension of the A1 essential light chain
   tethers to actin's acidic C-terminus and slows sliding. Fast skeletal myosin and its HMM both carry it. Our model
   has neither contact.
4. **The most consequential implication:** the experiments we compare against differ in motor preparation, not only in
   ATP. Beausang 2008 (left-handed) used whole myosin, with its tail. Nishizaka 1993 (right-handed, high ATP) and
   Sase 1997 (handedness undetermined) used HMM, without it. "Tail present or absent" competes with the proposed ATP
   crossover as an explanation of the sign difference. **No HMM twirl handedness at low ATP appears to exist.**

## Evidence

### Tail drag in the motility assay (direct)

Guo B, Guilford WH (2004). *Cell Motil Cytoskeleton* 59:264–272. PMID 15505809. Rat skeletal myosin, 30 °C.
- HMM propels actin faster than native myosin, a long-standing observation.
- Chymotryptic HMM mixed with LMM at 0–5 LMM per HMM: velocity falls as the LMM fraction rises, and equals native
  myosin at **3 LMM per HMM**.
- Surface HMM was constant (NH₄⁺-ATPase), so LMM does not simply displace motors. The velocity against
  available-head curves suggest the HMM duty ratio is unchanged.
- HMM made with gentler digestion was equally fast, so proteolytic nicking of the motor is ruled out.
- **The HMM to HMM+LMM velocity gap shrinks with ionic strength**, so the authors propose ionic bonds between the
  tail and actin as the source of the drag.
- Same laboratory as the rigor catch-slip paper (Guo & Guilford 2006, PNAS) behind our rigor-rupture pathway.

Related: blocking agents that suppress nonspecific surface binding change motility differently for HMM and for native
myosin (polymer blocking-agent comparison, below). Extrinsic actin binders such as cardiac MyBP-C and PEVK-titin also
slow gliding through weak binding, so weak passive contacts acting as drag are an established class of effect.

### S2: flexible, no actin binding reported

- S2 stays coiled under the strain of two-headed rigor binding (PNAS 2002, resonance energy transfer between the heads).
- In smooth-muscle myosin filaments moving on actin, S2 is held to the thick-filament backbone by weak ionic bonds and
  can be pulled away from it when the heads bind (Gollapudi et al. 2021, *JGP*).
- No study we found reports S2 binding actin.

### LMM in solution

- Classical solution work describes LMM as having no ATPase and no actin-combining activity (Szent-Györgyi era, see
  "Studies on the structure of myosin" below). Its insolubility at low ionic strength is self-assembly, mapped to a
  region near the C-terminus of the rod.
- Guo & Guilford's surface experiment is consistent with a weak interaction that solution binding assays would miss.

### ELC A1 N-terminal extension (head-located tether)

- The extreme N-terminus of A1-type essential light chains binds actin's acidic C-terminus. It is separated from the
  head by a rigid proline-rich arm (Timson 2003 review).
- It slows filament sliding, attributed to salt bridges with actin; it may also act as a tether (Sweeney 1995).
- MLC1sa, with a longer and more positively charged N-terminus, lowers actin gliding velocity because of slower
  dissociation from actin (JGP 2022).
- It raises the actin affinity of myosin intermediates and changes the ATPase pathway (PMC10777021).
- It limits actin's torsional dynamics, especially at saturating ATP (Nagy et al. 2013, PMC3628823). This is directly
  relevant to twirl.
- Fast skeletal myosin carries a mix of A1 and A2. HMM keeps the light chains, so both Beausang's and Nishizaka's
  preparations had them.

### Other myosin classes (context only)

- Class I myosins have an ATP-insensitive actin-binding site in the tail (TH2, glycine/proline-rich) that can crosslink
  filaments (Dictyostelium myoC; Acanthamoeba myosin IC).
- The myosin VI tail binds cargo; losing cargo binding increases its actin binding.
- Not myosin II.

## Speculation: what the missing tail and tether may do in our model

Untested. Ranked by how much each bears on the twirl sign.

1. **A comparison confound.** Our model is HMM-like. It twirls right-handed at both 2 mM and 10 µM, which matches the
   only HMM handedness measurement (Nishizaka, right-handed). Beausang's left-handed twirl comes from whole myosin, where
   tails lie on polylysine and drag on the filament's underside. Before adding a mechanism to reproduce Beausang, ask
   whether we are modelling his preparation. A low-ATP HMM twirl measurement would separate "ATP crossover" from
   "tail present or absent"; we have not found one.
2. **Friction can redistribute large per-stroke rolls (achiral tail, chiral consequence).**
   - The single-motor fixture (`SIGN_AUDIT_FOLLOWUP_2026-12-02.md`) found per-stroke rolls of up to 16° that do not
     depend on ψ, with a sign set by the binding azimuth. They cancel over a lawn only because nothing biases them.
   - Friction at the underside couples sideways slip to roll, as when a log rolls on the ground. It would change how
     each motor's tangential push divides between sideways slip and roll, differently for side sites and bottom sites.
   - With the azimuthal occupancy we measure (about 50 % lower, 35 % side, 15 % upper), that could stop the
     cancellation, and might even change the sign of the net roll produced by a right-handed tilt.
   - This can be tested in the model without adding any chirality.
3. **Speed.** Tail drag would slow gliding. At 10 µM we are detachment-limited (0.21 µm/s, already in Beausang's
   range), so the effect should be modest there and larger at saturating ATP, where Guo saw about 2×.
4. **Fewer filaments twirling.** Friction at the underside resists roll relative to translation. Combined with
   lawn-to-lawn variation in tail density, that might give Beausang's finding that only about 20 % of filaments twirl.
   Every one of ours twirls.
5. **Chirality in the tail itself (very speculative).** LMM is a left-handed coiled coil lying against actin's
   right-handed long-pitch strands. If the weak tail binding had an orientation preference, the tail could add a small
   chiral term. No evidence either way.
6. **The ELC tether.** A second contact on the head, at a specific helical site on actin, could change how the lever
   swing becomes filament roll, much as the dock does. Nagy 2013 shows it changes actin's torsional dynamics. It is
   present in HMM as well, so it does not explain the HMM/whole-myosin difference, but our model lacks it entirely.

## If pursued (each a model change for jba to decide)

- **Cheapest probe first:** a fixture with no motors. Apply a known sideways force at a bottom site, with and without
  friction at the underside, and measure how the response divides between sideways slip and roll. If friction does not
  change it, speculation 2 is out.
- **Minimal model:** a passive, weak, rapidly exchanging, ATP-independent friction between the filament's underside and
  the surface. A per-segment drag term near the floor, so cheap.
- **Explicit model:** transient LMM–actin bonds from tails adsorbed at the coverslip.
- **Parameters and the tuning risk:** Guo & Guilford give a velocity ratio (about 2×) and its salt dependence. Fitting
  the friction to that one number is single-assay tuning. The 3:1 LMM/HMM ratio and the ionic-strength dependence give
  some independent constraint. The output to judge is emergent: twirl fraction, sign and magnitude, without fitting.

## References

1. Guo B, Guilford WH (2004). The tail of myosin reduces actin filament velocity in the in vitro motility assay. *Cell
   Motil Cytoskeleton* 59:264–272. PMID 15505809. https://pubmed.ncbi.nlm.nih.gov/15505809/
2. Guo B, Guilford WH (2006). Mechanics of actomyosin bonds in different nucleotide states are tuned to muscle
   contraction. *PNAS* 103:9844–9849.
3. Sweeney HL (1995). Function of the N terminus of the myosin essential light chain of vertebrate striated muscle.
   *Biophys J* 68(4 Suppl):112S–119S. PMID 7787052. https://pubmed.ncbi.nlm.nih.gov/7787052/
4. Timson DJ (2003). Fine tuning the myosin motor: the role of the essential light chain in striated muscle myosin.
   *Biochimie* 85:639–645. https://www.sciencedirect.com/science/article/abs/pii/S0300908403001317
5. Myosin essential light chain 1sa decelerates actin and thin filament gliding on β-myosin molecules (2022). *J Gen
   Physiol* 154(10):e202213149.
   https://rupress.org/jgp/article/154/10/e202213149/213440/Myosin-essential-light-chain-1sa-decelerates-actin
6. Effect of the N-terminal extension in myosin essential light chain A1 on the mechanism of actomyosin ATP hydrolysis.
   PMC10777021. https://www.ncbi.nlm.nih.gov/pmc/articles/PMC10777021/
7. Nagy NT, et al. (2013). Structural dynamics of actin during active interaction with myosin depends on the isoform of
   the essential light chain. PMC3628823. https://pmc.ncbi.nlm.nih.gov/articles/PMC3628823
8. Holding two heads together: stability of the myosin II rod measured by resonance energy transfer between the heads
   (2002). *PNAS* 99. https://www.pnas.org/doi/10.1073/pnas.082024299
9. Gollapudi SK, et al. (2021). Evidence for S2 flexibility by direct visualization of quantum dot-labeled myosin heads
   and rods within smooth muscle myosin filaments moving on actin in vitro. *J Gen Physiol* 153(3):e202012751.
   https://rupress.org/jgp/article/153/3/e202012751/211680/Evidence-for-S2-flexibility-by-direct
10. Interaction of two heads of myosin with F-actin: binding of H-meromyosin with F-actin in the absence of nucleotide.
    PMID 2738037. https://pubmed.ncbi.nlm.nih.gov/2738037/
11. Studies on the structure of myosin (LMM: no ATPase, no actin combining). *J Mol Biol*.
    https://www.sciencedirect.com/science/article/abs/pii/S0022283662800072
12. The actin binding site in the tail domain of Dictyostelium myosin IC resides within the glycine- and proline-rich
    sequence (TH2). PMID 8143877. https://pubmed.ncbi.nlm.nih.gov/8143877
13. Long-tailed unconventional class I myosins in health and disease. PMC7177449.
    https://pmc.ncbi.nlm.nih.gov/articles/PMC7177449/
14. A comparison of polymer blocking agents in the in vitro motility assay.
    https://www.researchgate.net/publication/247279637_A_Comparison_of_Polymer_Blocking_Agents_in_the_in_vitro_Motility_Assay
15. Beausang JF, et al. (2008). *Biophys J* 95:5820 (whole myosin II, left-handed); Nishizaka T, et al. (1993). *Nature*
    361:269 (HMM, right-handed torque at high ATP); Sase I, et al. (1997). *PNAS* 94:5646 (HMM, handedness not
    determined). Full entries in `docs/twirl/SIGN_AUDIT_BRIEF_2026-12-02.md`.

Notes on sourcing: ref 1 abstract read in full (Europe PMC). The other entries come from search summaries and abstracts,
not full texts. Author lists for 5, 6, 8 and 11 were not checked, and the journal details for 3, 4 and 7 should be
verified before citing.
