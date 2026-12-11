package softbox;

import uk.ac.manchester.tornado.api.TaskGraph;
import uk.ac.manchester.tornado.api.GridScheduler;
import uk.ac.manchester.tornado.api.WorkerGrid;
import uk.ac.manchester.tornado.api.WorkerGrid1D;
import uk.ac.manchester.tornado.api.enums.DataTransferMode;
import uk.ac.manchester.tornado.api.TornadoExecutionPlan;
import uk.ac.manchester.tornado.api.TornadoProfilerResult;
import uk.ac.manchester.tornado.api.TornadoExecutionResult;
import uk.ac.manchester.tornado.api.enums.ProfilerMode;
import uk.ac.manchester.tornado.api.types.arrays.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * LONG, HIGH-DENSITY, FULL-MAT SITE-NORMAL GLIDING ASSAY — "does the revised site-normal motor still glide?"
 *
 * <p>A deliberately crude, deliberately LONG compatibility test, not a velocity campaign. Nothing is tuned:
 * every molecular parameter, gate, rest pose, rate and chemistry setting is the frozen current motor. The only
 * things this harness chooses are SCENE (a 7 × 1 µm lawn at 3000 heads/µm²) and DURATION (up to 10^6 steps,
 * 2.5 s of simulated time), and the only machinery it adds is bookkeeping.
 *
 * <h3>Execution path</h3>
 * <b>CPU sequential runner.</b> {@code ExplicitCompleteMatHarness.buildGlidingGraph} REFUSES the site-normal
 * path by design (the four kernels {@code matBeamGeomTilt} / {@code matS2SolveStepTilt} / {@code headAxisStep} /
 * {@code siteCoupleStep} have no validated device lowering), so there is no GPU option and none is faked. The
 * old non-chi / non-site-normal GPU motor is NEVER substituted.
 *
 * <h3>Culling — why it is load-bearing here, and what it does NOT change</h3>
 * The step is completely dominated by {@code matS2SolveStepTilt} (measured 279 µs per motor-step, &gt;99.9 % of
 * the step at every density), and the explicit-S2 path historically solved ALL N motors every step. At N =
 * 21 000 that is 5.9 s/step and the assay is impossible. This harness therefore runs the validated production
 * <b>per-segment UNION cull</b> ({@link MatSoaSlice#matCull}: active iff BOUND or the motor site lies within
 * {@code queryR} of the clamped closest point of ANY live segment — never a filament-midpoint window) and
 * advances only the active motors' beams. A culled motor is by construction unbound and out of binding range;
 * it simply does not thermally fluctuate while it waits. The gates below check the two things that could make
 * that wrong: (i) no motor the brute (all-active) gate would accept is ever culled, and (ii) an all-active
 * control reproduces the culled run's aggregate behaviour.
 *
 * <p>The same mechanism supplies parallelism: kept motors are tagged round-robin with a worker id and the SAME
 * kernel is called once per worker. Every motor is solved exactly once with identical arithmetic; gate W below
 * requires the multi-worker step to be BIT-IDENTICAL to the single-worker step.
 *
 * <pre>
 *   java --enable-preview -cp "$TDIR/tornado-api-4.0.1-dev.jar:." softbox.SiteNormalLongGlideHarness -gates
 *   java ... softbox.SiteNormalLongGlideHarness -run [-steps N] [-seed S] [-workers T] [-density D] [-matx X]
 *   java ... softbox.SiteNormalLongGlideHarness -report
 * </pre>
 */
public class SiteNormalLongGlideHarness {

    // ------------------------------------------------------------------ PHASE 4: the pinned assay parameters
    static double       DT      = ExplicitCompleteMatHarness.DT;   // 2.5e-6 s (-dt)
    static double       RELEASE_TAU_US = -1.0;  // -release-tau-us: catch-slip reads an EMA of the bond force (0 = instantaneous); unset = 30 us under -rate-bind, else 0
    static double       ETA     = Constants.aeta;                  // 0.1 Pa·s, the canonical solvent (-eta)
    static final double MAT_X   = 7.0, MAT_Y = 1.0;                // µm
    static final double DENSITY = 3000.0;                          // HEADS per µm² (this motor is single-headed)
    // -filsegs <n>: mechanical segments in the filament. 1 => the RIGID SINGLE-ROD branch (same total contour,
    // drag from the full length): no joints, no chain forces, no roll spring => the only torque on the filament
    // is from the motors. That makes it the clean TOUCHSTONE for filament rotation.
    static int          FIL_SEGS = 12;                             // ~2.106 µm flexible chain
    // PAIRS chain coefficients (2026-10-30). Neither flag = the FilamentStore defaults 0.5/0.1/0.265 (byte-identical).
    // -pairs <fracMove> <fracR> <fracMoveTorq> sets them; -pairs-table [file] looks them up by (monomers, dt/eta).
    static double[]     PAIRS_CLI = null;
    static String       PAIRS_TABLE = null;
    static String       PAIRS_DESC = "default fracMove 0.5 fracR 0.1 fracMoveTorq 0.265 (v1 deflection defaults, not tuned for this dt/eta)";
    static final int    MAX_STEPS = 1_000_000;                     // 2.5 s simulated
    static double TARGET_UM = 2.000;                               // success / reversal threshold (-target)
    // -stop-offlawn <um>: end the run (stop_reason OFF_LAWN) once the filament's lateral margin to the lawn
    // y-edge falls below -<um>, i.e. part of it has left the lawn and binding decays for want of motors, not
    // motor physics. Checked on the CKPT_EVERY trajectory row. NaN = off (default; historical behaviour).
    static double OFFLAWN_STOP_UM = Double.NaN;
    // -kprofile <n>: DIAGNOSTIC. After 200 warm steps, run <n> steps with the TornadoVM profiler (SILENT) and print
    // the per-task device kernel time, total device-kernel time, bytes copied and wall per step. Default 0 = off.
    static int KPROF = 0;
    static final int    CKPT_EVERY = 10_000;                       // progress.json + trajectory row
    static final int    STATE_EVERY = 25_000;                      // resumable binary checkpoint
    static final int    VIZ_STRIDE_DEFAULT = 250;                  // decimated long movie
    static final int    HIRES_HALF = 350;                          // Phase 15 window half-width (steps)
    // PHASE 9 health thresholds. A myosin cross-bridge runs at a few pN and the model's own faithful release
    // cap is 12 pN, so 200 pN sustained is unambiguously numerical, not biological. The chamber is nanometres
    // deep, so a centroid 0.5 µm off the lawn plane is a divergence, not a fluctuation.
    static final double FORCE_ABSURD_PN = 200.0;
    static final int    FORCE_STRIKES   = 20;
    static final double Z_ESCAPE_UM     = 0.5;

    static String OUT = "RUN_LOGS/motor_audit/site_normal_long_glide";
    static int    SEED = 20260813;
    static int    STEPS = MAX_STEPS;
    static int    WORKERS = 16;
    static double DENS = DENSITY, MX = MAT_X, MY = MAT_Y;
    static int    VIZ_STRIDE = VIZ_STRIDE_DEFAULT;
    static boolean VIZ = true;
    static String  VIZ_DIR = null;   // -3js <dir>: explicit viewer output dir (default <OUT>/simviewer/longrun)
    static boolean RESUME = false;
    static boolean GATE_A = false;
    // -randbase: per-motor RANDOM BASE AZIMUTH (ExplicitCompleteMatHarness.RAND_BASE_AZ). SCENE control, not
    // physics — it rotates each motor's whole base geometry rigidly about its OWN pivot around eup, so the
    // lawn stops sharing one lab-fixed base triad. The S2 beam already supplies a wide ANNEALED orientational
    // cone (Lp = EI/kT = 174 nm over a 40 nm free S2 ⇒ theta_rms = 39 deg, re-randomized every tau_S2 = 415 us,
    // i.e. ~1500x between captures), but the neck axis n1 and the binding-plane normal econv are built from the
    // STORED base triad (neckFrame / eBindOf) and no amount of beam flexing rotates them. This flag is the only
    // lever on that channel. Default OFF ⇒ the historical path is byte-identical.
    //
    // CANONICAL DEFAULT ON since 2026-10-04 (jba): with it off, every motor shares ONE lab-fixed base frame
    // (bhat=+x along the filament, econv=+y) -- a perfectly polarized, filament-aligned lawn, which no
    // nitrocellulose/silane HMM lawn is. The orientation seed now follows the LAWN seed (-seed), so each lawn gets
    // its own independent orientations, unless -randbase-seed is given. -no-randbase restores the historical
    // shared frame (gated byte-identical). ChiralSiteHarness campaign modes are NOT changed (their cfg() calls pass
    // a per-arm randBase, and single-motor geometry gates rely on the fixed frame).
    static boolean RANDBASE = true;
    static boolean RANDBASE_SEED_SET = false;
    // FILAMENT z SUPPORT: the validated hard slab (MatSoaSlice.matZSlab, flat interior, walls lawn..lawn+80 nm; CPU==GPU;
    // docs/attachment/FILAMENT_Z_SLAB_AND_ACCESSIBILITY_RERUN.md) is DEFAULT since 2026-10-04 in this harness: the
    // filament height emerges from the motors. -z-slab off restores the legacy harmonic well (Fz=-kz*z, RMS 1.4 nm).
    static boolean Z_SLAB_CLI = true;
    // Walls act at the rod ENDS with a levelling torque (MatSoaSlice.matZSlabEnds), DEFAULT since 2026-10-06: the
    // centre-only matZSlab let the 2.1 um rigid rod tilt through both walls. -z-slab-centre restores it.
    static boolean Z_SLAB_ENDS_CLI = true;
    // S2 departure (2026-10-07, jba): ONE surface for S2 and filament + a FREE hinge at the S2 base + per-motor
    // hemisphere initial lift -- DEFAULT here. -s2-floor-legacy (S2 floor 50 nm below), -s2-hinge <x> (base stiffness as
    // a fraction of kb; 1 = the old clamp), -s2-lift-init off. All three legacy settings reproduce the old binary.
    static boolean S2_ONE_SURFACE_CLI = true;
    // 0.1 x kb (jba 2026-10-07, "reasonably soft"): ~45 deg RMS departure about the tail direction. UNMEASURED --
    // literature brackets it between a semiflexible rod without a hinge (Hvidt 1982) and sharp bends of varying
    // degree at the 44/76 nm sites (Walker 1985). A sensitivity scan (0, 0.01, 0.1, 1) is deferred until gliding and
    // twirl are re-established on the new geometry.
    static double  S2_HINGE_CLI = 0.1;
    static boolean S2_LIFT_INIT_CLI = true;
    // Ceiling, nm above the floor (= lawn plane). 70 nm since 2026-10-06 (jba); it has no physical counterpart this
    // close (a real flow cell is ~100 um tall) -- a numerical bound only. -z-slab-hi-nm overrides.
    static double  Z_SLAB_HI_CLI = 70.0;
    // CANONICAL DEFAULT since 2026-08-17: the DETACHED head rests collinear with the neck
    // (ExplicitCompleteMatHarness.STRAIGHT_REST). -straightrest is retained as an accepted no-op so existing
    // command lines keep working; -nativerest reproduces the superseded (phi_pre, psiActin, chi=0) pose.
    static boolean STRAIGHTREST = true;
    // -gpu: run the trajectory on the DEVICE-RESIDENT site-normal graph (the newly wired chi-dynamic stack).
    // There is NO cull on the device path — the whole mat is solved every step, in parallel, which is the point.
    // EXPERIMENTAL: the whole-step CPU/GPU gate must be consulted before any result from this path is quoted.
    static boolean GPU_MODE = false;
    // -nohires: disable the per-step milestone pre-trigger ring. The ring builds a full frameJson EVERY step
    // (measured ~half the device step cost); a run that will not reach the 1.00/2.00 um milestones gains ~2x.
    // The decimated -3js movie and the milestone bookkeeping itself are UNAFFECTED.
    static boolean NO_HIRES = false;
    /** -cullprobe <stride>: CULL REACH DIAGNOSTIC (2026-10-08, measurement only). Meant for a NO-cull run (drop
     *  -devicecull): every <stride> steps it asks, for motors whose SITE is beyond queryR (the motors the cull
     *  would freeze), whether their live head point xF8 came within capture reach of the filament, and whether any
     *  NEW bind since the last sample came from such a motor. Both counts must be 0 for the cull to be safe on
     *  the current (soft-hinge) S2 geometry. Writes cullprobe.tsv. No physics change. */
    static int CULL_PROBE = 0;
    /** -episodes <stride>: ATTACHMENT-EPISODE FORCE DIAGNOSTIC (2026-10-08, measurement only). Every <stride> steps it
     *  reads each bound head's axial force ON THE FILAMENT (seg-side reaction, bondData 6..8, projected on the glide
     *  direction: + = the head PUSHING the filament forward, - = DRAGGING; slot-12 forceDotFil logged alongside) and accumulates it per attachment by
     *  nucleotide state. At detachment one row goes to episodes.tsv with the time-averaged forces, the state dwell
     *  fractions, and the head's orientation at binding: cos(stroke axis, filament barbed direction) and
     *  cos(S2 chord E->P, barbed direction). Detachment-limited gliding predicts a ~zero mean force per episode at
     *  steady speed; episodes that are net-negative are the drag that stalls the filament. */
    static int EPISODES = 0;
    // 2026-12-10 SPIKE LOG (output only): one spikes.tsv row per step whose largest bond force exceeds SPIKE_PN, plus the
    // following step for the same motor, with the S2 / bond / site / wall state needed to tell a taut-S2 overshoot from a
    // site jump or a wall kick. -spike-log-pn <pN> (0 = off), capped at SPIKE_MAX_ROWS rows per run segment.
    static double SPIKE_PN = 200; static int SPIKE_MAX_ROWS = 5000;
    /** -dump-motors <id,id,...>: build the scene exactly as -run would (all CLI flags), print each listed motor's
     *  as-built geometry (base point E, pivot P, stroke axis, S2 direction, cull site) and exit. No stepping, no GPU. */
    static String DUMP_MOTORS = null;
    static double ROLL_CTL_PNNM = Double.NaN; static int ROLL_CTL_STRIDE = 1, ROLL_CTL_STEPS = 400000, ROLL_CTL_RELAX = 40000;
    static boolean STROKE_FIX = false, FIX_SEARCH = false; static int FIX_RELAX = 8000, FIX_AZIM = 7, FIX_JS_STRIDE = 160; static String FIX_JS = null;
    /** -s2-len <nm>: every motor's free S2 length (nm) at fixed beam M, via ExplicitCompleteMatHarness.applyS2Lawn
     *  (EA/EI fixed, l0 = L/M). 0 = canonical 40 nm builder path (untouched). Sensitivity control (2026-10-09). */
    static double S2_LEN_NM_CLI = 0.0;
    /** -s2dir-gate-deg <deg>: DIAGNOSTIC, default OFF. Refuse a bind unless the S2 points within <deg> of the actin
     *  barbed direction (90 = no S2 pointing toward the pointed end). Tests whether tether direction alone makes the
     *  low-ATP jam; NOT proposed as biology (Tanaka 1998: antiparallel heads still bind and step, at ~half). */
    static double S2DIR_GATE_CLI = -1.0;
    static double EP_WIN = 100e-6; static double[] epTPi, epIW, epGeo; static double[] epExtB, epExt2, epExt3; static int[] epNE2, epNE3;
    static double[] epT0, epSumF, epSumF0, epSumF2, epSumF3, epSumF12, epCosStroke, epCosS2;
    static double[] epJ0, epJ2, epJ3, epJW;   // axial roll-torque sums by phase (N.m per sample), 2026-12-02
    static int[] epN, epN0, epN2, epN3; static boolean[] epOn;
    // ATTACHMENT TELEMETRY (2026-12-08, output only): per episode, at the first episode sample after binding -- bound
    // site id, site-normal azimuth and motor-base azimuth about the filament axis (deg, 0 = facing the lawn, + = right-hand
    // about barbed u), their wrapped mismatch (Vilfan's theta, measured from the motor), the site's axial offset from the
    // base along barbed u (nm, Vilfan's xi with harness sign), and the whole-filament accumulated roll (rad).
    static int[] epSite; static double[] epTel; static double EP_ROLL_NOW = 0;
    // TETHER CURVE: for bound RIGOR heads, mean push vs s = (P - E).(-u): the pivot's offset from the motor base along the
    // GLIDE direction (nm). s > 0: the S2 points along the glide (anchor geometry); s < 0: against it (muscle geometry).
    static final int TC_BINS = 24; static final double TC_LO = -60.0, TC_W = 5.0;
    static double[] tcSumF = new double[TC_BINS], tcSumF3 = new double[TC_BINS]; static long[] tcN = new long[TC_BINS], tcN3 = new long[TC_BINS];
    /** -cull-queryr <nm> (default 110): the cull reach. -legacy-cull-queryr keeps the builder's 80 nm (30 + L + 10,
     *  derived for the CLAMPED S2). 2026-10-08 -cullprobe on the soft-hinge geometry found binds from sites up to
     *  77.7 nm and far heads inside capture reach, so 80 nm had no margin. */
    static double CULL_QUERYR_CLI = 110.0;
    /** -polarity-gate-deg <deg> (default 90): stereospecific capture -- a head binds only if its stroke axis is within
     *  <deg> of the actin barbed direction (90 = no backward strokes). -no-polarity-gate = legacy (polarity-blind). */
    static boolean POLARITY_CLI = true;
    static double  POLARITY_TOL_CLI = 90.0;
    static boolean POLARITY_TOL_SET = false;   // -swivel-dock defaults the stroke-axis capture tolerance to the long-axis 25 deg
    /** S2 swivel (default ON, 2026-10-08, jba option a): S2 + lever + head turn together about the vertical at the soft
     *  base joint (azimuth free, elevation still 0.1 x kb); the stroke frame follows the S2. -no-swivel = legacy (stroke
     *  direction fixed per motor by its initial azimuth). -swivel-queryr <nm>: cull radius about the base point E. */
    static boolean SWIVEL_CLI = true;
    static double  SWIVEL_QUERYR_CLI = 110.0;   // all swivel runs to 2026-10-09 ran at 110 nm about E (banner said 100)
    static boolean[] cpWasBound;
    static long cpNewBinds, cpNewBeyond, cpFarSamples, cpFarReach, cpFar10;
    static double cpMaxNewSite = 0, cpMinFarHead = 1e9;
    // -filx <um>: translate the whole filament along +x after the scene is built, so it starts near the
    // DOWNSTREAM-most edge and has the full mat to glide across. The assay glides -x (pointed-leading), so a
    // POSITIVE offset puts the filament at the right edge and maximises runway. SCENE placement only: the mat,
    // the motors and every physical parameter are untouched, and centroid0/fwd are captured from the moved
    // scene, so all displacement bookkeeping stays self-consistent.
    static double FIL_X0 = 0.0;
    /** Head render radius = the DRAG radius, so the picture matches the dynamics (see frameJson). */
    static final double HEAD_DRAW_R = TwoBodyConverterMotor.RHEAD_UM;
    /** -norollbrownian: kill ONLY the Brownian torque about the body-fixed axial direction (chanMask[2]). */
    static boolean ROLL_BROWN = true;
    static boolean ROLL_ENERGY_CLI = false;
    /** -nofilbrownian: kill ALL four filament Brownian channels. */
    static boolean FIL_BROWN_ALL = true;
    /** -mirror: run on a MIRRORED actin lattice (helical twist handedness reversed). The chirality control:
     *  a genuinely chiral twirl must REVERSE sign; an achiral artifact will not. Passed as cfg()'s mirror arg. */
    static double MIRROR = +1.0;
    /** -stroke-skew <deg>: askew STROKE offset in the local site tangent plane (cfg arg 5, EPS_STROKE_DEG).
     *  Gives the stroke a circumferential component of Ractin*eps -- the candidate twirl mechanism, and unlike
     *  lattice chirality it needs NO site-register tracking: every stroke contributes the same sign.
     *  NOTE it enters as bindAzim += MIRROR_SIGN*epsStroke, so it is mirror-COUPLED; do not treat +/-eps and
     *  +/-chirality as independent axes. Reverse eps at FIXED chirality: the eps-odd difference cancels the
     *  achiral rotational diffusion that dominates the eps=0 null. */
    static double STROKE_SKEW_DEG = 0.0;
    /** -conv-skew <deg>: MOTOR-side converter stroke-plane rotation (CONV_SKEW_DEG), the OTHER chirality
     *  channel. Structurally different from STROKE_SKEW_DEG: it rotates the plane in which the converter
     *  swing happens, so the stroke DISPLACEMENT acquires a circumferential component, while the actin site
     *  is untouched (bindArc/bindAzim never written). Run with the LINEAR progress ramp to match the
     *  2026-07-27 eta-map arm, which is this campaign's historical comparator. Reaches the kernel via
     *  ChiralSiteHarness.EPS_CONV_ARM, which cfg() reads into ExplicitCompleteMatHarness.CONV_SKEW_DEG. */
    static double CONV_SKEW_DEG = 0.0;
    /** -registry-switch <deg>: ATLAS MECHANISM A4 — the bound registry's REST ORIENTATION switches by this
     *  angle at the ADP·Pi→ADP transition, delivering a DIRECT AXIAL COUPLE to the filament instead of a
     *  tangential force at the moment arm (which is what -stroke-skew does). Requires -registry-k > 0.
     *  Mirror-coupled like the stroke skew; reverse it at FIXED chirality for the eps-odd estimator. */
    static double REG_SWITCH_DEG = 0.0;
    /** -registry-k <N·m/rad>: bound orientational registry stiffness. 0 (default) ⇒ registry exactly inert.
     *  Fixture-precedent values: soft 2.00e-21, stiff 4.12e-19 (DISCRETE_ACTIN_SITE §12-17). */
    static double REG_K_NM = 0.0;
    /** -s2-catch <factor>: SPECULATIVE binding-triggered catch-stiffening of the S2 BENDING stiffness.
     *  Bound motors get g4kb x factor; free motors keep the canonical value, so DIFFUSIVE SEARCH IS
     *  UNTOUCHED -- which is the whole point (Exp 4E: recruitment and transmission share one compliance;
     *  no PASSIVE tail does both; "what would work (not built): a state-dependent catch-STIFFENING tail").
     *  NOT PHYSICALLY JUSTIFIED. No measurement of a state-dependent S2 stiffness is known to us; this
     *  ASSUMES an unknown biochemical effect at binding. It is a "what would the motor need" probe of the
     *  series-compliance explanation for the converter-skew null, not a proposed model change. 1.0 = inert. */
    static double S2_CATCH = 1.0;
    /** -s2-loadcatch <factor> / -s2-loadf0 <pN>: LOAD-gated S2 bending stiffening. kb ramps kb0 -> kb0*factor
     *  as the cross-bridge load |F8| goes 0 -> F0. PHYSICALLY MOTIVATED, unlike -s2-catch: Scholz 2005
     *  (Biophys J 88:360) MEASURED a 10x extension/compression stiffness asymmetry in a myosin tether,
     *  localised OUTSIDE the head. A free searching head is unloaded and stays soft; a bound head bearing
     *  tension stiffens; a bound but lightly loaded head ALSO stays soft -- which -s2-catch did not do, and is
     *  the likely reason x20 binding-gating REVERSED gliding. Factor 10 = the measured value. 1.0 = inert. */
    static double S2_LOADCATCH = 1.0;
    static double S2_LOADF0_PN = 2.0;
    /** -twopoint: EXPLORATORY two-point surface cross-bridge to protomers n and n-2. Chirality from the
     *  lattice geometry, NOT from an imposed skew -- so this is the one mechanism that can be run at eps=0. */
    static boolean TWO_POINT = false;
    static double TWO_POINT_FOOT_NM = 2.82;
    static boolean KEEP_F9_CLI = false;
    static int PAIR_CLI = 2;   // monomer separation of site B from site A; 0 = SAME site
    static double ANC_W_CLI = 0.25;   // ancillary spring weight; 0 = single spring at the OFFSET anchor
    static double SOFT_CONV = 1.0, SOFT_S2A = 1.0, SOFT_S2B = 1.0, SOFT_KBIND = 1.0;
    static boolean CONV_DIAG_CLI = false;
    static boolean HEADAXIS_CLI  = false;   // -headaxis-diag: histogram xHeadHat.eup, bound vs unbound
    static boolean FLIP_HELIX_CLI = false;   // -flip-helix: mirror the ACTIN LATTICE handedness
    // SIGN verified empirically 2026-09-10: converter axial = -7.0*sin(tilt) nm, + = BARBED, so a
    // NEGATIVE tilt is the biological (converter barbed-side) pose. Earlier comment had it backwards.
    static double  HEAD_TILT_CLI  = 0.0;     // -headtilt <deg>: NEGATIVE = converter barbed-proximal
    static boolean TILT_GATE_CLI  = false;   // -tiltgate: admit on the TILTED target (removes the free pre-stroke swing)
    static double  CONV_AZ_CLI    = 0.0;     // -convaz <deg>: converter azimuth ON the head (head stays put)
    static boolean CONV_AZ_COMP_CLI = true;  // -convaz-nocomp: drop the stroke-amplitude compensation
    static double  STROKE_SWING_CLI = Double.NaN;  // -stroke-swing <deg>: 60=canonical, 0=OFF, -60=REVERSED
    static double  STROKE_PHASE_CLI = Double.NaN;  // -stroke-phase <deg>: rotate the stroke window (re-aim)
    static double  STROKE_WINDOW_PRE_CLI = Double.NaN, STROKE_WINDOW_POST_CLI = Double.NaN;   // -stroke-window pre,post (deg)
    // -kbind-bound-only: wire matKbindGate so the head-orientation stiffness params[7] is BOUND-STATE GATED
    // (bound -> kBind, detached -> the much weaker kDet). WITHOUT this the gate never runs and params[7] keeps
    // whatever it was filled with for EVERY motor, bound or free -- so -soft-kbind silently stiffens the
    // DETACHED head too and suppresses capture. Default false = the historical behaviour.
    static boolean KBIND_BOUND_ONLY_CLI = false;
    // -rollspring: inter-segment torsional-roll constraint (RollSpringSystem). Without it segment roll is a
    // free DOF and the filament accumulates unbounded internal twist instead of rotating as a body.
    static boolean ROLL_SPRING_CLI = false;
    static double  ROLL_STIFF_CLI  = 0.5;
    static double  ROLL_REST_CLI   = Double.NaN;   // -rollrest <deg>; NaN = derive from segment length
    static double  F8_TAN_CLI      = 0.0;          // -f8tan <nm>: head-side conformational tangential shift
    // ---- FLUORESCENT PROBES (-probes N): sparse single-fluorophore labels, the experimental twirl readout.
    // Each probe is a MATERIAL point on the actin surface (fixed arc + fixed phase in the segment material
    // frame), so it ORBITS the filament axis as the filament rolls -- exactly what Sase 1997 / Beausang 2008
    // observe. Rhodamine-phalloidin is the label used throughout that literature (see
    // docs/twirl/ACTIN_SITE_LATTICE_LITERATURE_BASIS.md s9.2), hence the orange-red default in the viewer.
    // Viewer-only: probes are written to the -3js JSON and affect NO physics.
    static int    PROBES = 0;              // number of labels along the contour (0 = off)
    static double PROBE_PHASE_DEG = 0.0;   // material phase of the label line, degrees
    // Radial offset of the label from the filament centreline. DEFAULT = the actin radius (3.5 nm), which is
    // where a real fluorophore sits -- but a 3.5 nm orbit is only a few pixels on a 2 um filament. The real
    // experiments do not SEE an orbit either; they infer rotation from dipole polarisation. So for a movie the
    // offset may be EXAGGERATED for legibility; the factor is written into every frame as `probeExag` so the
    // visualisation is never silently misleading. -probe-radius <um>; <=0 means 'use the actin radius'.
    static double PROBE_RADIUS_UM = -1.0;


    public static void main(String[] args) throws Exception {
        args = ModelCanon.preprocess(args);   // canon preset + -canon/-deviate (ModelCanon, docs/MODEL_CANON.md)
        boolean gates = false, run = false, report = false;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "-gates" -> gates = true;
                // 2026-12-04 roll-spring control: free filament, NO motors stepped, a known axial torque
                case "-roll-ctl" -> ROLL_CTL_PNNM = Double.parseDouble(args[++i]);        // total torque, pN.nm
                case "-roll-ctl-stride" -> ROLL_CTL_STRIDE = Integer.parseInt(args[++i]);  // torque on segments s % stride == 0
                case "-roll-ctl-steps" -> ROLL_CTL_STEPS = Integer.parseInt(args[++i]);
                case "-roll-ctl-relax" -> ROLL_CTL_RELAX = Integer.parseInt(args[++i]);
                case "-stroke-fixture" -> STROKE_FIX = true;   // 2026-10-24: Brownian-off pre-attached stroke on THIS scene (CPU)
                case "-fix-relax" -> FIX_RELAX = Integer.parseInt(args[++i]);
                case "-fix-azim" -> FIX_AZIM = Integer.parseInt(args[++i]);
                case "-fix-free-only" -> SiteFrameStrokeAudit.FIX_FREE_ONLY = true;
                case "-fix-place" -> { String[] w = args[++i].split(","); SiteFrameStrokeAudit.PLACE_BETA = new double[w.length];
                    for (int k = 0; k < w.length; k++) SiteFrameStrokeAudit.PLACE_BETA[k] = Double.parseDouble(w[k]); }
                case "-fix-axial-only" -> SiteFrameStrokeAudit.AXIAL_ONLY = true;
                case "-f8-tip-fix" -> ExplicitCompleteMatHarness.F8_TIP_FIX = true;
                case "-fix-freeze-chem" -> SiteFrameStrokeAudit.FREEZE_CHEM = true;
                case "-fix-prerelax" -> SiteFrameStrokeAudit.PLACE_PRERELAX = Integer.parseInt(args[++i]);
                case "-fix-search" -> FIX_SEARCH = true;   // 2026-10-25: natural search, capture, stroke, release (one motor)
                case "-fix-search-max" -> SiteFrameStrokeAudit.SEARCH_MAX = Integer.parseInt(args[++i]);
                case "-fix-bound-stride" -> SiteFrameStrokeAudit.SEARCH_BOUND_STRIDE = Integer.parseInt(args[++i]);
                case "-fix-motor-rank" -> SiteFrameStrokeAudit.MOTOR_RANK = Integer.parseInt(args[++i]);
                case "-fix-search-post" -> SiteFrameStrokeAudit.SEARCH_POST = Integer.parseInt(args[++i]);
                case "-fix-3js" -> FIX_JS = args[++i];
                case "-fix-3js-stride" -> FIX_JS_STRIDE = Integer.parseInt(args[++i]);
                case "-run" -> run = true;
                case "-chain-equiv" -> CHAIN_EQUIV = Integer.parseInt(args[++i]);   // CPU vs GPU, head chain, same scene
                case "-report" -> report = true;
                case "-out" -> OUT = args[++i];
                case "-seed" -> SEED = Integer.parseInt(args[++i]);
                case "-steps" -> STEPS = Integer.parseInt(args[++i]);
                case "-workers" -> WORKERS = Integer.parseInt(args[++i]);
                case "-density" -> DENS = Double.parseDouble(args[++i]);
                case "-matx" -> MX = Double.parseDouble(args[++i]);
                case "-maty" -> MY = Double.parseDouble(args[++i]);
                case "-viz-stride" -> VIZ_STRIDE = Integer.parseInt(args[++i]);
                case "-noviz" -> VIZ = false;
                case "-3js" -> { VIZ = true; VIZ_DIR = args[++i]; }
                case "-eta" -> ETA = Double.parseDouble(args[++i]);
                // Assay [ATP] (µM). Reuses ChiralSiteHarness.applyAtp, which build() already calls: scales ONLY
                // nucParams[1] (atpOn, NONE->ATP) by [ATP]/2000 µM. Absent (<0, default) => exact no-op.
                // docs/twirling/LOW_ATP_GLIDING_TWIRLING_FINDINGS.md s2 for the anchor and its caveats.
                case "-atp-uM", "-atp-um" -> ChiralSiteHarness.ATP_UM = Double.parseDouble(args[++i]);
                // 2026-10-04 realism fixes, each default-ON with an exact opt-out (see ChiralSiteHarness / EXCM):
                case "-atp-k" -> ChiralSiteHarness.ATP_K_PER_UM_S = Double.parseDouble(args[++i]);
                case "-atp-legacy-linear" -> ChiralSiteHarness.ATP_LEGACY_LINEAR = true;
                case "-legacy-rod-brot" -> ChiralSiteHarness.ROD_FDT = false;
                case "-legacy-cullsites" -> ExplicitCompleteMatHarness.RANDBASE_CULL_FIX = false;
                case "-z-slab" -> Z_SLAB_CLI = args[++i].equals("on");
                case "-z-slab-centre", "-z-slab-center" -> Z_SLAB_ENDS_CLI = false;
                case "-s2-floor-legacy" -> S2_ONE_SURFACE_CLI = false;
                case "-s2-hinge" -> S2_HINGE_CLI = Double.parseDouble(args[++i]);
                case "-s2-lift-init" -> S2_LIFT_INIT_CLI = args[++i].equals("on");
                case "-z-slab-hi-nm" -> Z_SLAB_HI_CLI = Double.parseDouble(args[++i]);
                case "-z-slab-lo-nm" -> ExplicitCompleteMatHarness.Z_SLAB_LO_NM = Double.parseDouble(args[++i]);   // lower wall, nm above the lawn (height-clamp scan, 2026-10-28)
                case "-dt" -> DT = Double.parseDouble(args[++i]);
                case "-resume" -> RESUME = true;
                case "-gate-a" -> { GATE_A = true; }
                case "-randbase" -> RANDBASE = true;
                case "-no-randbase" -> RANDBASE = false;
                case "-straightrest" -> STRAIGHTREST = true;   // now the default; kept so old invocations still parse
                case "-nativerest" -> STRAIGHTREST = false;    // the superseded pre-2026-08-17 rest pose
                case "-bothstrands" -> ExplicitCompleteMatHarness.TWO_STRAND_SITES = true;  // now default; kept so old invocations parse
                case "-onestrand" -> ExplicitCompleteMatHarness.TWO_STRAND_SITES = false;   // superseded single-strand lattice
                // -site-lattice every4|native (prototype 2026-12-07, jba). native = a binding site on EVERY actin subunit
                // (rise 2.75 nm, -166.5 deg/subunit: both long-pitch strands, decorated-actin 1:1). Canon is every4.
                case "-site-lattice" -> { String lat = args[++i];
                    if (!lat.equals("every4") && !lat.equals("native"))
                        throw new IllegalArgumentException("-site-lattice: only every4 (canon) or native are supported here, got " + lat);
                    ChiralSiteHarness.PATH_B_SITE_MODE = ChiralSiteHarness.latticeCode(lat); }
                case "-gpu" -> GPU_MODE = true;
                case "-devicecull" -> ExplicitCompleteMatHarness.DEVICE_CULL = true;
                case "-nohires" -> NO_HIRES = true;
                case "-cullprobe" -> CULL_PROBE = Integer.parseInt(args[++i]);
                case "-episodes" -> EPISODES = Integer.parseInt(args[++i]);
                case "-spike-log-pn" -> SPIKE_PN = Double.parseDouble(args[++i]);
                case "-spike-max-rows" -> SPIKE_MAX_ROWS = Integer.parseInt(args[++i]);
                case "-ep-win-us" -> EP_WIN = Double.parseDouble(args[++i]) * 1e-6;
                case "-dump-motors" -> DUMP_MOTORS = args[++i];
                case "-s2dir-gate-deg" -> S2DIR_GATE_CLI = Double.parseDouble(args[++i]);
                case "-s2-len" -> S2_LEN_NM_CLI = Double.parseDouble(args[++i]);   // uniform free S2 length (nm), via the S2-lawn path
                case "-cull-queryr" -> CULL_QUERYR_CLI = Double.parseDouble(args[++i]);
                case "-legacy-cull-queryr" -> CULL_QUERYR_CLI = 0.0;
                case "-polarity-gate-deg" -> { POLARITY_CLI = true; POLARITY_TOL_CLI = Double.parseDouble(args[++i]); POLARITY_TOL_SET = true; }
                case "-no-polarity-gate" -> POLARITY_CLI = false;
                // Opt-outs for canonical on-switches (canon v3 presets them; a run that uses one must also -deviate the row)
                case "-no-head-chain" -> HeadChainSystem.ON = false;
                case "-no-rate-bind" -> RateBindSystem.ON = false;
                case "-no-swivel-dock" -> ExplicitCompleteMatHarness.SWIVEL_DOCK = false;
                case "-no-head-floor" -> ExplicitCompleteMatHarness.HEAD_FLOOR = false;
                case "-no-f8-tip-fix" -> ExplicitCompleteMatHarness.F8_TIP_FIX = false;
                case "-no-rollspring" -> ROLL_SPRING_CLI = false;
                case "-no-pairs" -> PAIRS_CLI = null;
                case "-head-chain" -> HeadChainSystem.ON = true;   // 2026-10-25: converter axis fixed in the head (CPU only)
                case "-pliant-kappa" -> HeadChainSystem.KAPPA_PN_NM = Double.parseDouble(args[++i]);
                case "-rate-bind" -> { RateBindSystem.ON = true; RateBindSystem.K0 = Double.parseDouble(args[++i]); }   // 2026-10-26: single-stage Duke-style rate capture, k0 per site (1/s)
                case "-rate-kori" -> RateBindSystem.KORI_PN_NM = Double.parseDouble(args[++i]);   // capture orientation stiffness (pN.nm/rad^2); default = dock in series with the pliant hinge
                case "-rate-window" -> RateBindSystem.WINDOW_NM = Double.parseDouble(args[++i]);   // computational F8-site window (nm)
                case "-release-diag" -> ReleaseDiag.ON = true;   // 2026-10-26: shadow catch-slip rate, instantaneous vs averaged bond force (diagnostic)
                case "-release-tau-us" -> RELEASE_TAU_US = Double.parseDouble(args[++i]);   // 2026-10-26: catch-slip reads an EMA of the bond force over this window (us); 0 = instantaneous (frozen canon)
                case "-bind-ledger" -> BindLedger.ON = true;   // 2026-10-26: binding-artefact ledger (forces, roll impulse by phase)
                case "-weak-ebind" -> WeakBindSystem.E_BIND_KT = Double.parseDouble(args[++i]);   // weak bond breaks when 1/2 k_w r^2 > this (kT)
                case "-weak-bind" -> WeakBindSystem.ON = true;   // 2026-10-25: two-stage weak -> strong capture (both runners since 2026-10-26)
                case "-weak-k" -> WeakBindSystem.K_W_PN_NM = Double.parseDouble(args[++i]);
                case "-weak-koff" -> WeakBindSystem.K_OFF0 = Double.parseDouble(args[++i]);
                case "-weak-rbreak" -> WeakBindSystem.R_BREAK_NM = Double.parseDouble(args[++i]);
                case "-weak-debug" -> { i++; System.out.println("  -weak-debug: retired with the device port (2026-10-26); ignored"); }
                case "-weak-kws" -> WeakBindSystem.K_WS = Double.parseDouble(args[++i]);
                case "-weak-alpha" -> WeakBindSystem.ALPHA = Double.parseDouble(args[++i]);
                case "-weak-f8" -> WeakBindSystem.LOOP2 = false;   // legacy F8-to-site weak tether (A/B vs the loop-2 tether)
                case "-weak-weight" -> WeakBindSystem.WEIGHT = Integer.parseInt(args[++i]);   // 0 none, 1 facing, 2 facing+theta+mu
                case "-weak-l2-sign" -> WeakBindSystem.L2_SIGN = Double.parseDouble(args[++i]);
                case "-capture-lit" -> ExplicitCompleteMatHarness.CAPTURE_LIT = true;   // 2026-10-25: Steffen-alpha orientation charge, no capture polarity gate
                case "-capture-alpha" -> ExplicitCompleteMatHarness.CAPTURE_ALPHA = Double.parseDouble(args[++i]);
                case "-no-swivel" -> SWIVEL_CLI = false;
                case "-swivel" -> SWIVEL_CLI = true;
                case "-swivel-queryr" -> SWIVEL_QUERYR_CLI = Double.parseDouble(args[++i]);
                case "-swivel-restore" -> ExplicitCompleteMatHarness.SWIVEL_RESTORE = true;
                case "-swivel-floppy" -> ExplicitCompleteMatHarness.SWIVEL_FLOPPY = true;
                case "-swivel-dock" -> ExplicitCompleteMatHarness.SWIVEL_DOCK = true;
                case "-height-burn-s" -> HEIGHT_BURN_S = Double.parseDouble(args[++i]);   // filament-height summary burn-in (2026-10-29)
                case "-height-band" -> { String[] hb = args[++i].split(","); HEIGHT_BAND_LO_NM = Double.parseDouble(hb[0]); HEIGHT_BAND_HI_NM = Double.parseDouble(hb[1]); }
                case "-lawn-hist" -> LAWN_HIST = Integer.parseInt(args[++i]);      // lawn head-height recorder stride (2026-10-28)
                case "-lawn-hist-burn" -> LAWN_HIST_BURN = Integer.parseInt(args[++i]);
                case "-fil-z0-nm" -> FIL_Z0_NM = Double.parseDouble(args[++i]);   // initial filament lift (nm)
                case "-motor-steric" -> ExplicitCompleteMatHarness.MOTOR_STERIC = true;   // motor-actin excluded volume (2026-10-18)
                case "-head-floor" -> ExplicitCompleteMatHarness.HEAD_FLOOR = true;       // glass floor on head + lever end
                case "-filx" -> FIL_X0 = Double.parseDouble(args[++i]);
                case "-filsegs" -> FIL_SEGS = Integer.parseInt(args[++i]);
                case "-pairs" -> PAIRS_CLI = new double[]{ Double.parseDouble(args[++i]), Double.parseDouble(args[++i]), Double.parseDouble(args[++i]) };
                case "-pairs-table" -> PAIRS_TABLE = (i + 1 < args.length && !args[i + 1].startsWith("-")) ? args[++i] : PairsTable.DEFAULT_FILE;
                case "-rigid-len-segs" -> TwoBodyConverterMotor.G4_NSEG_RIGID = Integer.parseInt(args[++i]);   // rigid rod contour = n x 0.1755 um
                // FILAMENT BROWNIAN ABLATION (noncanonical, default-off, diagnostic). Reaches the existing,
                // fixture-verified BrownianForceSystem.brownChannelMask through ExplicitCompleteMatHarness's
                // BR_FIL_* policy - no new physics, no new RNG, no kernel edit. -norollbrownian kills ONLY the
                // Brownian torque about the body-fixed axial direction (chanMask[2]), leaving translation and
                // tumble canonical, so accumulated roll becomes pure motor-generated signal. NOT FDT-consistent
                // for the roll DOF BY CONSTRUCTION: that is the point of the ablation, and it is why this must
                // never be a production path. Drift is unbiased to linear order (gamma_roll*dtheta/dt = tau_motor
                // + xi; removing xi leaves tau_motor/gamma_roll) PROVIDED tau_motor does not depend on the roll
                // fluctuations - which is NOT guaranteed here, since roll sets which helical sites face the bed.
                // ALWAYS report avgBound against the roll-on control before reading the drift.
                case "-norollbrownian" -> ROLL_BROWN = false;
                case "-nofilbrownian" -> FIL_BROWN_ALL = false;
                case "-mirror" -> MIRROR = -1.0;
                case "-stroke-skew" -> STROKE_SKEW_DEG = Double.parseDouble(args[++i]);
                case "-conv-skew" -> CONV_SKEW_DEG = Double.parseDouble(args[++i]);
                case "-registry-switch" -> REG_SWITCH_DEG = Double.parseDouble(args[++i]);
                case "-registry-k" -> REG_K_NM = Double.parseDouble(args[++i]);
                case "-s2-catch" -> S2_CATCH = Double.parseDouble(args[++i]);
                case "-s2-loadcatch" -> S2_LOADCATCH = Double.parseDouble(args[++i]);
                case "-s2-loadf0" -> S2_LOADF0_PN = Double.parseDouble(args[++i]);
                case "-twopoint" -> TWO_POINT = true;
                case "-twopoint-foot" -> TWO_POINT_FOOT_NM = Double.parseDouble(args[++i]);
                case "-twopoint-keepf9" -> KEEP_F9_CLI = true;
                case "-twopoint-nocouple" -> ExplicitCompleteMatHarness.TWO_POINT_DROP_COUPLE = true;
                case "-twopoint-alignfeet" -> ExplicitCompleteMatHarness.TWO_POINT_ALIGN_FEET = true;
                case "-twopoint-straddle" -> ExplicitCompleteMatHarness.TWO_POINT_STRADDLE = true;
                case "-triad" -> ExplicitCompleteMatHarness.TRIAD_ON = true;
                case "-headtilt" -> HEAD_TILT_CLI = Double.parseDouble(args[++i]);
                case "-tiltgate" -> TILT_GATE_CLI = true;   // capture gate + energy charge evaluated at the TILTED target
                case "-convaz" -> CONV_AZ_CLI = Double.parseDouble(args[++i]);
                case "-stroke-swing" -> STROKE_SWING_CLI = Double.parseDouble(args[++i]);   // 60=canonical, 0=off, -60=reversed
                case "-stroke-phase" -> STROKE_PHASE_CLI = Double.parseDouble(args[++i]);   // RE-AIM: rotate the stroke window, swing fixed
                case "-stroke-window" -> { String[] w = args[++i].split(",");
                    STROKE_WINDOW_PRE_CLI = Double.parseDouble(w[0]); STROKE_WINDOW_POST_CLI = Double.parseDouble(w[1]); }
                case "-dtheta" -> throw new IllegalArgumentException(
                        "-dtheta is REMOVED: it wrote TwoBodyConverterMotor.DTHETA_MOTOR, which the mat path "
                      + "never reads, so it was silently INERT. Use -stroke-swing <deg> (60=canonical, 0=off, -60=reversed).");
                case "-convaz-nocomp" -> CONV_AZ_COMP_CLI = false;
                case "-flip-helix" -> FLIP_HELIX_CLI = true;
                case "-triad-rho" -> ExplicitCompleteMatHarness.TRIAD_RHO_NM = Double.parseDouble(args[++i]);
                case "-swing-tilt" -> ExplicitCompleteMatHarness.SWING_TILT_DEG = Double.parseDouble(args[++i]);   // head-chain swing-plane tilt (deg)
                // -triad-conform is now the DEFAULT (canonical 2026-09-19); kept as an explicit no-op so
                // existing scripts and logs that name it keep working. -triad-flat is the regression opt-out.
                case "-triad-conform" -> ExplicitCompleteMatHarness.TRIAD_CONFORM = true;
                case "-triad-flat" -> ExplicitCompleteMatHarness.TRIAD_CONFORM = false;
                case "-triad-zerostrain" -> { triadZeroStrainGate(); return; }
                case "-triad-tiltscan" -> { triadTiltScan(); return; }
                case "-triad-labpatch" -> ExplicitCompleteMatHarness.TRIAD_LAB_PATCH = true;   // legacy lab-fixed patch basis (regression control)
                case "-twopoint-ancw" -> ANC_W_CLI = Double.parseDouble(args[++i]);
                case "-twopoint-pair" -> PAIR_CLI = Integer.parseInt(args[++i]);
                case "-soft-conv" -> SOFT_CONV = Double.parseDouble(args[++i]);
                case "-soft-s2a"  -> SOFT_S2A  = Double.parseDouble(args[++i]);
                case "-soft-s2b"  -> SOFT_S2B  = Double.parseDouble(args[++i]);
                case "-soft-kbind" -> SOFT_KBIND = Double.parseDouble(args[++i]);
                case "-headaxis-diag" -> { HEADAXIS_CLI = true; ExplicitCompleteMatHarness.HEADAXIS_DIAG = true; }
                case "-convdiag" -> CONV_DIAG_CLI = true;
                case "-kbind-bound-only" -> KBIND_BOUND_ONLY_CLI = true;
                case "-rollspring" -> ROLL_SPRING_CLI = true;
                case "-rollspring-energy" -> ROLL_ENERGY_CLI = true;   // 2026-12-04 energy-based joint (canon v6 default via the preset)
                case "-rollspring-legacy" -> ROLL_ENERGY_CLI = false;  // pre-v6 projection joint (declare -deviate roll_spring)
                case "-rollstiff" -> ROLL_STIFF_CLI = Double.parseDouble(args[++i]);
                case "-rollrest" -> ROLL_REST_CLI = Double.parseDouble(args[++i]);
                case "-f8tan" -> F8_TAN_CLI = Double.parseDouble(args[++i]);
                case "-tgt-daz"   -> ExplicitCompleteMatHarness.TGT_DAZ_DEG  = Double.parseDouble(args[++i]);
                case "-tgt-darc"  -> ExplicitCompleteMatHarness.TGT_DARC_NM  = Double.parseDouble(args[++i]);
                case "-tgt-rscale"-> ExplicitCompleteMatHarness.TGT_RSCALE   = Double.parseDouble(args[++i]);
                case "-probes" -> PROBES = Integer.parseInt(args[++i]);
                case "-probe-phase" -> PROBE_PHASE_DEG = Double.parseDouble(args[++i]);
                case "-probe-radius" -> PROBE_RADIUS_UM = Double.parseDouble(args[++i]);
                // Viewer density controls (movie legibility; NO physics effect -- they only change which
                // motors the -3js frame writer emits). -viz-showr raises the full-articulation radius,
                // -viz-postsub 1 emits EVERY motor as an anchor post so the lawn is actually visible.
                case "-viz-showr" -> SHOW_R = Double.parseDouble(args[++i]);
                case "-viz-lawn" -> VIZ_LAWN = true;
                case "-viz-postsub" -> POST_SUB = Math.max(1, Integer.parseInt(args[++i]));
                case "-kprofile" -> KPROF = Integer.parseInt(args[++i]);
                case "-leanreadback" -> ExplicitCompleteMatHarness.GLIDE_LEAN = true;
                case "-chunkocc" -> ExplicitCompleteMatHarness.CHUNK_OCC = true;
                case "-resident" -> ExplicitCompleteMatHarness.GLIDE_RESIDENT = true;
                case "-stop-offlawn" -> OFFLAWN_STOP_UM = Double.parseDouble(args[++i]);
                case "-target" -> TARGET_UM = Double.parseDouble(args[++i]);   // skip the per-step pre-trigger ring (~2x on viz runs)
                // Rigor mechanical rupture: canonical default ON since 2026-10-01 (ChiralSiteHarness.RUPTURE,
                // applied in build()). Before that this lineage never got canon v2's mode 1 (the parse lives in
                // ExplicitCompleteMatHarness.runProductionCell) and ran with NO force-dependent rigor escape.
                // -no-rupture reproduces those runs byte-identically.
                case "-rupture" -> ChiralSiteHarness.RUPTURE = true;
                case "-no-rupture" -> ChiralSiteHarness.RUPTURE = false;
                case "-randbase-seed" -> { ExplicitCompleteMatHarness.RAND_BASE_SEED = Integer.parseInt(args[++i]); RANDBASE_SEED_SET = true; }
                // SAME lawn, DIFFERENT noise stream — the control for whether matched-lawn pairing works.
                case "-noise-seed" -> ExplicitCompleteMatHarness.NOISE_SEED = Integer.parseInt(args[++i]);
                // A silently-swallowed unknown flag has now cost two campaign relaunches (a stale build
                // missing -mirror/-target, and -norollbrownian clobbered by cfg()). Anything that LOOKS like
                // a flag but matched no case is almost always a typo or a stale binary: say so loudly.
                default -> { if (args[i].startsWith("-"))
                                 System.err.printf(Locale.US, "  WARNING: unrecognised flag '%s' IGNORED "
                                     + "(typo, or this binary predates the flag - rebuild?)%n", args[i]); }
            }
        }
        if (PAIRS_CLI != null && PAIRS_TABLE != null) throw new IllegalArgumentException("-pairs and -pairs-table are exclusive");
        if (PAIRS_CLI != null) {
            FilamentStore.OV_FRACMOVE = PAIRS_CLI[0]; FilamentStore.OV_FRACR = PAIRS_CLI[1]; FilamentStore.OV_FMT = PAIRS_CLI[2];
            PAIRS_DESC = String.format(Locale.US, "-pairs fracMove %.6g fracR %.6g fracMoveTorq %.6g", PAIRS_CLI[0], PAIRS_CLI[1], PAIRS_CLI[2]);
        } else if (PAIRS_TABLE != null) {
            PAIRS_DESC = "-pairs-table " + PAIRS_TABLE + ": " + PairsTable.install(PAIRS_TABLE, TwoBodyConverterMotor.G4_MONO, ETA, DT);
        }
        if (ChiralSiteHarness.PATH_B_SITE_MODE == 1) {
            // native already contains both strands (consecutive subunits alternate strands), so the +1-subunit
            // two-strand partner would DUPLICATE the next site under a different id: switch it off. The bounded
            // site search (half-width in sites) must still span the capture window at the 4x finer rise:
            // (12 nm capture + rise/2) / 2.75 nm < 5. every4 keeps 3 (covers +/-32 nm), so canon is unchanged.
            ExplicitCompleteMatHarness.TWO_STRAND_SITES = false;
            ExplicitCompleteMatHarness.SITE_SEARCH_HALF = 5;
        }
        if (!gates && !run && !report) { gates = true; run = true; }
        if (RANDBASE && !RANDBASE_SEED_SET) ExplicitCompleteMatHarness.RAND_BASE_SEED = SEED;   // for the banner; scene() re-keys
        banner();
        Files.createDirectories(Path.of(OUT));
        if (DUMP_MOTORS != null) { dumpMotors(); return; }
        if (!Double.isNaN(ROLL_CTL_PNNM)) { rollSpringControl(); return; }
        if (STROKE_FIX) {   // deterministic: every Brownian channel OFF (filament channels here, motor via packExMat(G, 0))
            FIL_BROWN_ALL = false; ROLL_BROWN = false;
            SiteFrameStrokeAudit.FIX_DT = DT;
            if (FIX_SEARCH) {
                System.out.println("=== SEARCH-AND-STROKE on the gliding scene (CPU, one motor, natural capture + chemistry) ===");
                SiteFrameStrokeAudit.searchOnScene(() -> scene(SEED, DENS, MX, MY), SEED, -1.0, OUT, FIX_JS, FIX_JS_STRIDE);
                return;
            }
            System.out.println("=== STROKE FIXTURE on the gliding scene (CPU, Brownian OFF, one motor pre-attached) ===");
            SiteFrameStrokeAudit.fixtureOnScene(() -> scene(SEED, DENS, MX, MY), SEED, FIX_RELAX, FIX_AZIM,
                    -1.0,   // read the scene's own polarity tolerance after it is built
                    OUT, FIX_JS, FIX_JS_STRIDE);
            System.out.println("  BROWNIAN POLICY (as run): " + ExplicitCompleteMatHarness.brownianPolicyString());
            return;
        }
        if (CHAIN_EQUIV > 0) { chainEquiv(CHAIN_EQUIV); return; }
        if (gates) { if (!runGates()) { System.out.println("\n*** GATES FAILED — the long run is NOT started. ***"); return; } }
        if (run) runLong();
        if (report && !run) reportOnly();
    }

    /**
     * ZERO-STRAIN GATE (-triad-zerostrain). Pure geometry, no scene and no runner: place ONE head at the exact
     * canonical bound pose (tip ON the site point, head axis along -n_site, patch self-seeded from uSite) and
     * call the REAL CrossBridgeSystem.bondForcesSurfaceTriad with conform OFF, then ON. myoSpring is set to 3 so
     * k3 = 1 and the reported force IS the vector sum of the three spring extensions, in length units -- a bond
     * whose rest state is attainable must read exactly zero there.
     */
    static void triadZeroStrainGate() {
        double Ractin  = ExplicitCompleteMatHarness.R_ACTIN_NM * 1e-3;
        double rho     = ExplicitCompleteMatHarness.TRIAD_RHO_NM * 1e-3;
        double headLen = 7.0e-3, segLen = 0.100;

        System.out.printf(Locale.US, "%nTRIAD ZERO-STRAIN GATE   Ractin=%.2f nm  rho=%.2f nm  (vertex arcs %+.1f / %+.1f / %+.1f deg)%n",
                Ractin * 1e3, rho * 1e3, Math.toDegrees(rho / Ractin),
                Math.toDegrees(-0.5 * rho / Ractin), Math.toDegrees(-0.5 * rho / Ractin));
        System.out.println("  Head placed EXACTLY on-site. A zero-rest 3-spring bond must read 0 here.\n");
        System.out.printf(Locale.US, "  %-10s %14s %14s %14s%n", "conform", "|sum ext| nm", "roll torque", "verdict");

        for (int mode = 0; mode < 2; mode++) {
            FloatArray motorCoord = new FloatArray(9), motorUVec = new FloatArray(9), motorYVec = new FloatArray(9);
            FloatArray filCoord = new FloatArray(3), filUVec = new FloatArray(3), filYVec = new FloatArray(3);
            FloatArray filSegLength = new FloatArray(1), bindArc = new FloatArray(1), bindAzim = new FloatArray(1);
            IntArray boundSeg = new IntArray(1);
            FloatArray bondData = new FloatArray(CrossBridgeSystem.STRIDE);
            FloatArray xbParams = new FloatArray(8), headPatch = new FloatArray(3);

            // filament: centre at the origin, axis +x, yVec +y  =>  zVec = u x y = +z
            filUVec.set(0, 1f); filYVec.set(1, 1f);
            filSegLength.set(0, (float) segLen);
            bindArc.set(0, (float) (0.5 * segLen));   // arc0 = bindArc - halfLen = 0 (segment centre)
            bindAzim.set(0, 0f);                      // az0 = 0 => outward normal = +y, azimuthal tangent = +z
            boundSeg.set(0, 0);

            // head: tip ON the site point (0, Ractin, 0); axis = -n_site = -y
            motorUVec.set(2, 0f); motorUVec.set(5, -1f); motorUVec.set(8, 0f);
            motorCoord.set(2, 0f); motorCoord.set(5, (float) (Ractin + 0.5 * headLen)); motorCoord.set(8, 0f);

            xbParams.set(0, 3f);                      // myoSpring: k3 = 1 => force == summed extension
            xbParams.set(4, (float) headLen);
            xbParams.set(6, (float) Ractin);
            FloatArray triP = FloatArray.fromElements((float) rho, 1f, 0f, (float) mode);

            CrossBridgeSystem.bondForcesSurfaceTriad(motorCoord, motorUVec, motorYVec,
                    filCoord, filUVec, filYVec, filSegLength, boundSeg, bindArc, bindAzim,
                    bondData, xbParams, triP, headPatch);

            double fx = bondData.get(0), fy = bondData.get(1), fz = bondData.get(2);
            double ext = Math.sqrt(fx * fx + fy * fy + fz * fz) * 1e3;      // nm
            double roll = bondData.get(9);                                   // segment torque . filament axis (+x)
            System.out.printf(Locale.US, "  %-10s %14.4f %14.3e %14s%n", mode == 0 ? "OFF" : "ON",
                    ext, roll, ext < 1e-6 ? "STRAIN-FREE" : "FRUSTRATED");
        }
        System.out.printf(Locale.US, "%n  RESOLVED DEFAULT for this build: conform=%s  (canonical since 2026-09-19;%n"
                + "  -triad-flat restores the OFF row, which is the geometry every run before that date used).%n",
                ExplicitCompleteMatHarness.TRIAD_CONFORM ? "ON" : "OFF");
    }

    /**
     * TILT SCAN (-triad-tiltscan). The zero-strain gate only probes the IDEAL pose. A ratchet needs the
     * frustration torque to survive AVERAGING over the poses a bound head actually explores, so sweep the head
     * axis away from -n_site and read the roll torque (segment torque . filament axis) at each tilt, conform
     * OFF vs ON. Two planes: AXIAL (head axis tilts toward the filament axis -- the channel HEADAXIS_DIAG
     * measured) and AZIMUTHAL (tilts around the cylinder). The tip is held ON the site point throughout, and
     * the patch self-seeds RELAXED at each pose, so what is measured is the geometric frustration alone.
     * The symmetric mean over +-b is the rectification-relevant number: an ODD torque averages to zero and
     * cannot ratchet; a non-zero mean can.
     */
    static void triadTiltScan() {
        double Ractin  = ExplicitCompleteMatHarness.R_ACTIN_NM * 1e-3;
        double rho     = ExplicitCompleteMatHarness.TRIAD_RHO_NM * 1e-3;
        double headLen = 7.0e-3, segLen = 0.100;
        double[] tilts = {-40,-30,-20,-10,-5,0,5,10,20,30,40};

        System.out.printf(Locale.US, "%nTRIAD TILT SCAN   Ractin=%.2f nm  rho=%.2f nm   (tip held ON the site point)%n",
                Ractin * 1e3, rho * 1e3);
        System.out.println("  roll torque = segment torque . filament axis, in the k3=1 convention (contrast only, not physical units)\n");

        for (int plane = 0; plane < 2; plane++) {
            System.out.printf(Locale.US, "  --- %s tilt%n", plane == 0 ? "AXIAL (toward the filament axis)" : "AZIMUTHAL (around the cylinder)");
            System.out.printf(Locale.US, "  %8s %16s %16s %13s %13s%n", "tilt deg", "roll tau OFF", "roll tau ON", "axial F OFF", "axial F ON");
            double sumOff = 0, sumOn = 0; int n = 0;
            for (double bdeg : tilts) {
                double b = Math.toRadians(bdeg);
                double[] r = new double[4];
                for (int mode = 0; mode < 2; mode++) {
                    FloatArray motorCoord = new FloatArray(9), motorUVec = new FloatArray(9), motorYVec = new FloatArray(9);
                    FloatArray filCoord = new FloatArray(3), filUVec = new FloatArray(3), filYVec = new FloatArray(3);
                    FloatArray filSegLength = new FloatArray(1), bindArc = new FloatArray(1), bindAzim = new FloatArray(1);
                    IntArray boundSeg = new IntArray(1);
                    FloatArray bondData = new FloatArray(CrossBridgeSystem.STRIDE);
                    FloatArray xbParams = new FloatArray(8), headPatch = new FloatArray(3);

                    filUVec.set(0, 1f); filYVec.set(1, 1f);            // axis +x, yVec +y => zVec +z
                    filSegLength.set(0, (float) segLen);
                    bindArc.set(0, (float) (0.5 * segLen)); bindAzim.set(0, 0f);
                    boundSeg.set(0, 0);
                    // site point (0, Ractin, 0); outward normal +y; azimuthal tangent +z
                    double hux, huy, huz;
                    if (plane == 0) { hux = Math.sin(b); huy = -Math.cos(b); huz = 0; }
                    else            { hux = 0;           huy = -Math.cos(b); huz = Math.sin(b); }
                    double px = 0, py = Ractin, pz = 0;
                    motorUVec.set(2, (float) hux); motorUVec.set(5, (float) huy); motorUVec.set(8, (float) huz);
                    motorCoord.set(2, (float) (px - 0.5 * headLen * hux));
                    motorCoord.set(5, (float) (py - 0.5 * headLen * huy));
                    motorCoord.set(8, (float) (pz - 0.5 * headLen * huz));

                    xbParams.set(0, 3f); xbParams.set(4, (float) headLen); xbParams.set(6, (float) Ractin);
                    FloatArray triP = FloatArray.fromElements((float) rho, 1f, 0f, (float) mode);
                    CrossBridgeSystem.bondForcesSurfaceTriad(motorCoord, motorUVec, motorYVec,
                            filCoord, filUVec, filYVec, filSegLength, boundSeg, bindArc, bindAzim,
                            bondData, xbParams, triP, headPatch);
                    double fx = bondData.get(0), fy = bondData.get(1), fz = bondData.get(2);
                    r[mode] = bondData.get(9);                                       // roll torque (about +x)
                    r[2 + mode] = fx * 1e3;   // AXIAL force component (filament axis = +x): the GLIDE channel
                }
                System.out.printf(Locale.US, "  %8.0f %16.4e %16.4e %13.5f %13.5f%n", bdeg, r[0], r[1], r[2], r[3]);
                sumOff += r[0]; sumOn += r[1]; n++;
            }
            System.out.printf(Locale.US, "  %8s %16.4e %16.4e%n%n", "MEAN", sumOff / n, sumOn / n);
        }
        System.out.println("  A symmetric tilt distribution gives MEAN = 0 for an odd torque. A non-zero MEAN is the");
        System.out.println("  rectifiable component: a bias that survives averaging over the poses a bound head explores.");
    }

    /** The site lattice as run: canon "every4+partner(two-strand)"; prototype "native(every-subunit)". */
    static String latticeDesc() {
        if (ChiralSiteHarness.PATH_B_SITE_MODE == 1) return "native(every-subunit)";
        return ExplicitCompleteMatHarness.TWO_STRAND_SITES ? "every4+partner(two-strand)" : "every4";
    }

    static void banner() {
        System.out.println();
        // 2026-09-18: this banner used to assert "EXECUTION = CPU ... no GPU work is launched"
        // UNCONDITIONALLY, which was false whenever -gpu was passed: runLong() force-sets
        // SITE_NORMAL_DEVICE_OK and builds the device graph. A whole roll campaign was read as CPU
        // output on the strength of this text. It now reports the path that will ACTUALLY be taken.
        System.out.println("################################################################################");
        if (GPU_MODE) {
            System.out.println("#  EXECUTION = GPU DEVICE-RESIDENT SITE-NORMAL GRAPH  ***EXPERIMENTAL***        #");
            System.out.println("#  runLong() force-sets SITE_NORMAL_DEVICE_OK, so buildGlidingGraph does NOT    #");
            System.out.println("#  refuse. The whole-step CPU/GPU equivalence gate for the bound branch is NOT  #");
            System.out.println("#  green. Quote DIFFERENCES between arms on this same path, never absolute      #");
            System.out.println("#  levels. Drop -gpu for the validated CPU sequential runner.                   #");
        } else {
            System.out.println("#  EXECUTION = CPU SITE-NORMAL SEQUENTIAL RUNNER (the validated path)           #");
            System.out.println("#  buildGlidingGraph REFUSES siteNormalOn() unless -gpu force-enables it.       #");
        }
        System.out.println("################################################################################");
        System.out.printf(Locale.US, "  LONG HIGH-DENSITY SITE-NORMAL GLIDING ASSAY%n");
        System.out.printf(Locale.US, "  mat %.1f x %.1f um | density %.0f heads/um^2 | dt %.3e s | eta %.4g Pa.s%n",
                MX, MY, DENS, DT, ETA);
        System.out.printf(Locale.US, "  filament %d segments (contour on the SCENE line), Brownian ON; motor Brownian ON%n", FIL_SEGS);
        System.out.printf(Locale.US, "  PAIRS chain: %s%n", PAIRS_DESC);
        System.out.printf(Locale.US, "  SITE_NORMAL_BIND ON, g6 RETIRED, g2 RETIRED, %s helical sites%n", latticeDesc());
        System.out.printf(Locale.US, "  RAND_BASE_AZ %s%s, no phenomenological twirl torque, no steric%n",
                RANDBASE ? "ON" : "OFF", RANDBASE ? " (seed " + ExplicitCompleteMatHarness.RAND_BASE_SEED + ")" : "");
        System.out.printf(Locale.US, "  [ATP]           = %s -> atpOn %.4g /s%n",
                ChiralSiteHarness.atpLabel(), ChiralSiteHarness.atpOnFor(ChiralSiteHarness.ATP_UM));
        if (ExplicitCompleteMatHarness.SWIVEL_DOCK && !POLARITY_TOL_SET) { POLARITY_CLI = true; POLARITY_TOL_CLI = ExplicitCompleteMatHarness.SITE_NORMAL_TOL_DEG; }
        System.out.println("  ROD ROT BROWN   = " + (ChiralSiteHarness.ROD_FDT ? "FDT (scale 1.0)" : "LEGACY BRotCoeff " + Constants.BRotCoeff + " (-legacy-rod-brot)")
                + " | Z SUPPORT = " + (Z_SLAB_CLI ? String.format(Locale.US, "hard slab, floor = lawn plane, ceiling +%.0f nm (floor wall +" + ExplicitCompleteMatHarness.Z_SLAB_LO_NM + " nm), %s", Z_SLAB_HI_CLI,
                        Z_SLAB_ENDS_CLI ? "contact at rod ENDS (+torque)" : "LEGACY centre-only (-z-slab-centre)") : "LEGACY harmonic well (-z-slab off)")
                + " | CULL SITES = " + (ExplicitCompleteMatHarness.RANDBASE_CULL_FIX ? "rotated with motor" : "LEGACY stale")
                + " | S2 SWIVEL = " + (SWIVEL_CLI ? String.format(Locale.US, "ON (azimuth free at base joint; cull %.0f nm about base)", SWIVEL_QUERYR_CLI) : "OFF (legacy)") + (ExplicitCompleteMatHarness.SWIVEL_RESTORE ? " + RESTORE (head returns to rest vs S2 on release)" : "") + (ExplicitCompleteMatHarness.SWIVEL_FLOPPY ? " + FLOPPY (unbound head azimuth diffuses at FDT)" : "") + (ExplicitCompleteMatHarness.SWIVEL_DOCK ? " + DOCK (head azimuth free vs S2; bound head docked to actin axis, k=k_bind)" : "")
                + (ExplicitCompleteMatHarness.MOTOR_STERIC ? " | MOTOR-ACTIN STERICS ON (head/lever/S2 vs actin)" : "")
                + (ExplicitCompleteMatHarness.HEAD_FLOOR ? " | HEAD+LEVER FLOOR ON" : "")
                + (S2DIR_GATE_CLI >= 0 ? String.format(Locale.US, " | S2-DIR GATE (DIAGNOSTIC) = within %.0f deg of barbed", S2DIR_GATE_CLI) : "")
                + " | POLARITY GATE = " + (RateBindSystem.ON && ExplicitCompleteMatHarness.SWIVEL_DOCK ? "NOT USED (rate capture charges the dock energy instead)"
                    : POLARITY_CLI ? String.format(Locale.US, "stroke within %.0f deg of barbed", POLARITY_TOL_CLI) : "OFF (legacy, polarity-blind)")
                + " | CULL REACH = " + (CULL_QUERYR_CLI > 0 ? String.format(Locale.US, "%.0f nm", CULL_QUERYR_CLI) : "LEGACY builder (30 + L + 10 nm)"));
        System.out.println(String.format(Locale.US, "  S2 DEPARTURE    = floor %s | base joint %s | initial pose %s",
                S2_ONE_SURFACE_CLI ? "= coverslip (one surface)" : "LEGACY 50 nm below (-s2-floor-legacy)",
                S2_HINGE_CLI == 0.0 ? "FREE hinge" : (S2_HINGE_CLI == 1.0 ? "CLAMPED (legacy, kb)" : String.format(Locale.US, "%.3g x kb", S2_HINGE_CLI)),
                S2_LIFT_INIT_CLI ? "per-motor hemisphere lift" : "flat (legacy)"));
        System.out.println("  RIGOR RUPTURE   = " + (ChiralSiteHarness.RUPTURE
                ? "ON (canonical mode 1, Guo-Guilford rigor-only)" : "OFF (-no-rupture: pre-2026-10-01 behaviour)"));
        System.out.printf(Locale.US, "  STROKE SKEW eps = %+.3f deg (EPS_STROKE_DEG, mirror-coupled) | MIRROR = %+.1f%n",
                STROKE_SKEW_DEG, MIRROR);
        System.out.printf(Locale.US, "  CONVERTER SKEW  = %+.3f deg (CONV_SKEW_DEG, ramp %s)%n",
                CONV_SKEW_DEG, CONV_SKEW_DEG != 0.0 ? "LINEAR" : "off");
        System.out.printf(Locale.US, "  REGISTRY (A4)   = switch %+.3f deg, kOmega %.3e N.m/rad -> %s%n",
                REG_SWITCH_DEG, REG_K_NM, (REG_SWITCH_DEG != 0.0 && REG_K_NM > 0) ? "ACTIVE" : "inert");
        System.out.printf(Locale.US, "  S2 CATCH        = x%.2f on BOUND motors (bending) -> %s  [SPECULATIVE]%n",
                S2_CATCH, S2_CATCH != 1.0 ? "ACTIVE" : "inert");
        System.out.printf(Locale.US, "  S2 LOAD-CATCH   = x%.2f ramped over |F8| 0..%.2f pN -> %s  [Scholz 2005]%n",
                S2_LOADCATCH, S2_LOADF0_PN, S2_LOADCATCH != 1.0 ? "ACTIVE" : "inert");
        System.out.printf(Locale.US, "  TWO-POINT BOND  = %s (n and n-2, foot half %.2f nm)  [EXPLORATORY]%n",
                TWO_POINT ? "ACTIVE" : "inert", TWO_POINT_FOOT_NM);
        System.out.printf(Locale.US, "  DETACHED REST = %s%n", STRAIGHTREST
                ? "STRAIGHT STICK (restC = (1,0,0), head collinear with the neck)"
                : "native (phi_pre, psiActin, chi=0)");
        System.out.printf(Locale.US, "  max %d steps = %.3f s simulated ; STOP at |forward| >= %.3f um%n",
                STEPS, STEPS * DT, TARGET_UM);
        System.out.println("  OCC RESOLVERS = " + (ExplicitCompleteMatHarness.CHUNK_OCC
                ? "BLOCK-SKIPPING (-chunkocc, " + ChiralSiteSystem.OCC_CHUNK + "-motor blocks; decision-identical)"
                : "FULL SERIAL SCAN (historical)"));
        System.out.println("  VIEWER LAWN   = " + (VIZ_LAWN ? "FULL (-viz-lawn: every motor written, far-field as state anchor)"
                : "near-filament motors + every " + POST_SUB + "th anchor post"));
        System.out.println("  READBACK      = " + (ExplicitCompleteMatHarness.GLIDE_LEAN
                ? "LEAN (-leanreadback: per-step only what the loop reads; frame/checkpoint state pulled on demand)"
                : "FULL every step (historical)"));
        System.out.println("  DEVICE STATE  = " + (ExplicitCompleteMatHarness.GLIDE_RESIDENT
                ? "RESIDENT (-resident: motor/filament state uploaded once, copied back each step)"
                : "RE-UPLOADED EVERY STEP (historical validation-mode transfers)"));
        System.out.println(Double.isNaN(OFFLAWN_STOP_UM) ? "  OFF-LAWN STOP = off"
                : String.format(Locale.US, "  OFF-LAWN STOP = yMargin < -%.3f um", OFFLAWN_STOP_UM));
        System.out.println();
    }

    // ============================================================================ head-chain CPU/GPU equivalence
    static int CHAIN_EQUIV = 0;
    /**
     * -chain-equiv <steps> (2026-10-26, the head-chain GPU port): the SAME scene built twice, stepped on the CPU runner
     * (no cull, every motor solved) and on the device graph (no device cull, validation-mode transfers), compared every
     * step. Decisions (boundSeg, nucleotide) must agree; the continuous state is reported as max |difference|.
     */
    static DoubleArray cpD(DoubleArray a) { DoubleArray b = new DoubleArray(a.getSize()); for (int i = 0; i < a.getSize(); i++) b.set(i, a.get(i)); return b; }
    static FloatArray cpF(FloatArray a) { FloatArray b = new FloatArray(a.getSize()); for (int i = 0; i < a.getSize(); i++) b.set(i, a.get(i)); return b; }
    static IntArray cpI(IntArray a) { IntArray b = new IntArray(a.getSize()); for (int i = 0; i < a.getSize(); i++) b.set(i, a.get(i)); return b; }
    /** worst |a-b| and its index over [0, len). */
    static double[] worst(DoubleArray a, DoubleArray b, int len) { double w = 0; int at = -1;
        for (int i = 0; i < len; i++) { double d = Math.abs(a.get(i) - b.get(i)); if (!(d <= w)) { w = d; at = i; } } return new double[]{ w, at }; }
    /** Isolated one-task device graphs for HeadChainSystem.geom / sync / solve on the REAL scene state, vs the same call on the CPU. */
    static void chainKernelProbe(ExplicitCompleteMatHarness.ExMat e, TwoBodyConverterMotor.Glide2D G) {
        int N = e.N, M = e.M;
        ExplicitCompleteMatHarness.stepGlidingCPU(e, 0, SEED, null);   // populates hc, bondData, restC
        { double es = 0, ec2 = 0, el = 0, ea = 0, eas = 0;
          for (int i = -200000; i <= 200000; i++) { double x = i * 1.3e-4; es = Math.max(es, Math.abs(HeadChainSystem.dsin(x) - Math.sin(x))); ec2 = Math.max(ec2, Math.abs(HeadChainSystem.dcos(x) - Math.cos(x))); }
          for (int i = 1; i <= 400000; i++) { double x = Math.pow(10, -8 + 16.0 * i / 400000); el = Math.max(el, Math.abs(HeadChainSystem.dlog(x) - Math.log(x)) / Math.max(1, Math.abs(Math.log(x)))); }
          for (int i = -100000; i <= 100000; i++) { double x = i * 1e-5; ea = Math.max(ea, Math.abs(HeadChainSystem.dacosH(x) - Math.acos(x))); eas = Math.max(eas, Math.abs(HeadChainSystem.asinH(x) - Math.asin(x))); }
          System.out.printf(Locale.US, "  DMATH accuracy vs java.lang.Math: sin %.2e  cos %.2e  log(rel) %.2e  acos %.2e  asin %.2e%n", es, ec2, el, ea, eas); }
        int pn = ((N + 63) / 64) * 64;
        for (int mask : new int[]{ -1 }) {
        // ---- solve
        DoubleArray nA = cpD(e.nodes), fA = cpD(e.frame), qA = cpD(e.q), pA = cpD(e.params), sA = new DoubleArray(e.hsys.getSize()), oA = cpD(e.outGeom), hA = cpD(e.hc), rA = cpD(e.restC);
        DoubleArray nB = cpD(e.nodes), fB = cpD(e.frame), qB = cpD(e.q), pB = cpD(e.params), sB = new DoubleArray(e.hsys.getSize()), oB = cpD(e.outGeom), hB = cpD(e.hc), rB = cpD(e.restC);
        sA.init(0.0); sB.init(0.0);
        if (rA.getSize() >= 46 * N) for (int m = 0; m < N; m++) { rA.set(45*N+m, 0.0); rB.set(45*N+m, 0.0); }   // normal (mode-0) solve for every motor
        FloatArray bd = cpF(G.bondData), dA = new FloatArray(N), mA = new FloatArray(N), dB = new FloatArray(N), mB = new FloatArray(N);
        IntArray bs = cpI(G.mot.boundSeg), mc = cpI(e.matc), ct = cpI(e.exCounts);
        DoubleArray hp = cpD(e.hp);
        if ("nobrown".equals(System.getenv("CHAIN_PROBE"))) mc.set(2, 0);
        System.out.println("  PROBE matc = " + java.util.Arrays.toString(mc.toHeapArray()) + "  counts = " + java.util.Arrays.toString(ct.toHeapArray()));
        HeadChainSystem.solve(nA, fA, qA, bd, bs, pA, sA, oA, dA, mA, mc, ct, hA, hp, rA);
        TaskGraph tg = new TaskGraph("hcp" + mask)
            .transferToDevice(DataTransferMode.EVERY_EXECUTION, nB, fB, qB, bd, bs, pB, sB, oB, dB, mB, mc, ct, hB, hp, rB)
            .task("solve", HeadChainSystem::solve, nB, fB, qB, bd, bs, pB, sB, oB, dB, mB, mc, ct, hB, hp, rB)
            .transferToHost(DataTransferMode.EVERY_EXECUTION, nB, qB, oB, hB, rB, dB, mB, sB);
        WorkerGrid wg = new WorkerGrid1D(pn); wg.setLocalWork(64, 1, 1);
        new TornadoExecutionPlan(tg.snapshot()).withGridScheduler(new GridScheduler("hcp" + mask + ".solve", wg)).execute();
        double[] wn = worst(nA, nB, nA.getSize()), wh = worst(hA, hB, 9 * N), wq = worst(qA, qB, qA.getSize()), wo = worst(oA, oB, 9 * N);
        int bad = 0; for (int m = 0; m < N; m++) { double d = 0; for (int r = 0; r < 9; r++) d = Math.max(d, Math.abs(hA.get(r*N+m) - hB.get(r*N+m))); if (d > 1e-9) bad++; }
        System.out.printf(Locale.US, "  PROBE solve mask " + mask + ": max|dnodes| %.3g (idx %d)  max|dhc| %.3g (motor %d row %d)  max|dq| %.3g  max|doutGeom| %.3g ; motors with |dhc|>1e-9: %d / %d%n",
                wn[0], (int) wn[1], wh[0], (int) wh[1] % N, (int) wh[1] / N, wq[0], wo[0], bad, N);
        { int nn = 3 * M + 5, SS = HeadChainSystem.sysStride(M); StringBuilder sb = new StringBuilder("    scratch slots differing (max |d| / max |cpu|):");
          for (int k = 0; k < 117; k++) { double d = 0, ref = 0; for (int m = 0; m < N; m++) { int ix = m * SS + nn * (nn + 1) + k; d = Math.max(d, Math.abs(sA.get(ix) - sB.get(ix))); ref = Math.max(ref, Math.abs(sA.get(ix))); }
              if (d > 1e-9 * Math.max(ref, 1e-30)) sb.append(String.format(Locale.US, " %d:%.2g/%.2g", k, d, ref)); }
          System.out.println(sb); }
        if (wh[1] >= 0) { int m = (int) wh[1] % N;
            System.out.printf(Locale.US, "    motor %d boundSeg %d restC8 %.0f restC45 %.0f : CPU hc a=(%.5f %.5f %.5f) L=(%.5f %.5f %.5f) | GPU a=(%.5f %.5f %.5f) L=(%.5f %.5f %.5f) | before a=(%.5f %.5f %.5f)%n",
                m, bs.get(m), e.restC.get(8*N+m), e.restC.getSize() >= 46*N ? e.restC.get(45*N+m) : -9,
                hA.get(m), hA.get(N+m), hA.get(2*N+m), hA.get(6*N+m), hA.get(7*N+m), hA.get(8*N+m),
                hB.get(m), hB.get(N+m), hB.get(2*N+m), hB.get(6*N+m), hB.get(7*N+m), hB.get(8*N+m),
                e.hc.get(m), e.hc.get(N+m), e.hc.get(2*N+m)); }
        }
        IntArray ct = cpI(e.exCounts);
        // ---- geom + sync
        DoubleArray oC = cpD(e.outGeom), oD = cpD(e.outGeom), fC = cpD(e.frame), fD = cpD(e.frame), pC = cpD(e.params), pD = cpD(e.params);
        DoubleArray qC = cpD(e.q), qD = cpD(e.q), cC = cpD(e.chiHead), cD = cpD(e.chiHead), hC = cpD(e.hc), hD = cpD(e.hc), nC = cpD(e.nodes);
        HeadChainSystem.geom(nC, pC, hC, ct, oC); HeadChainSystem.sync(hC, fC, pC, qC, cC, ct);
        TaskGraph tg2 = new TaskGraph("hcg")
            .transferToDevice(DataTransferMode.EVERY_EXECUTION, nC, pD, hD, ct, oD, fD, qD, cD)
            .task("geom", HeadChainSystem::geom, nC, pD, hD, ct, oD)
            .task("sync", HeadChainSystem::sync, hD, fD, pD, qD, cD, ct)
            .transferToHost(DataTransferMode.EVERY_EXECUTION, oD, fD, qD, cD, hD, pD);
        GridScheduler gs2 = new GridScheduler(); WorkerGrid w2 = new WorkerGrid1D(pn); w2.setLocalWork(64, 1, 1);
        gs2.addWorkerGrid("hcg.geom", w2); gs2.addWorkerGrid("hcg.sync", w2);
        new TornadoExecutionPlan(tg2.snapshot()).withGridScheduler(gs2).execute();
        for (Object[] pr : new Object[][]{ {"frame", fC, fD}, {"q", qC, qD} }) {
            DoubleArray X = (DoubleArray) pr[1], Y = (DoubleArray) pr[2]; int rows = X.getSize() / N; StringBuilder sb = new StringBuilder("    rows " + pr[0] + ":");
            for (int r = 0; r < rows; r++) { double d = 0; int cnt = 0, at = -1; for (int m = 0; m < N; m++) { double v = Math.abs(X.get(r*N+m) - Y.get(r*N+m)); if (v > 1e-9) { cnt++; if (v > d) { d = v; at = m; } } }
                if (cnt > 0) sb.append(String.format(Locale.US, " [r%d n=%d max %.3g @m%d cpu %.4g gpu %.4g]", r, cnt, d, at, X.get(r*N+at), Y.get(r*N+at))); }
            System.out.println(sb); }
        System.out.printf(Locale.US, "  PROBE geom+sync: max|doutGeom| %.3g  max|dframe| %.3g  max|dq| %.3g  max|dchi| %.3g  max|dparams| %.3g  max|dhc| %.3g%n",
                worst(oC, oD, 9*N)[0], worst(fC, fD, fC.getSize())[0], worst(qC, qD, qC.getSize())[0], worst(cC, cD, cC.getSize())[0], worst(pC, pD, pC.getSize())[0], worst(hC, hD, hC.getSize())[0]);
    }
    static void chainEquiv(int steps) throws IOException {
        if (!HeadChainSystem.ON) throw new IllegalStateException("-chain-equiv needs -head-chain");
        ExplicitCompleteMatHarness.DEVICE_CULL = true;   // production cull on both runners (matCull on the previous step's pose)
        var Gc = scene(SEED, DENS, MX, MY); var ec = ExplicitCompleteMatHarness.packExMat(Gc, 1);
        var Gd = scene(SEED, DENS, MX, MY); var ed = ExplicitCompleteMatHarness.packExMat(Gd, 1);
        if (System.getenv("CHAIN_PROBE") != null && !System.getenv("CHAIN_PROBE").isEmpty()) { chainKernelProbe(ec, Gc); return; }
        int N = ec.N, nSeg = ec.nSeg;
        var cpc = new ExplicitCompleteMatHarness.MatCullPlan(ec, 1);
        // CONTROL (-chain-equiv with CHAIN_CPUCTL=<eps>): the "device" arm is a SECOND CPU runner whose head frame starts
        // perturbed by eps, measuring the scene's intrinsic divergence rate (the yardstick for the CPU/GPU growth).
        String ctl = System.getenv("CHAIN_CPUCTL");
        boolean cpuCtl = ctl != null && !ctl.isEmpty();
        ExplicitCompleteMatHarness.MatCullPlan cpd = null;
        TornadoExecutionPlan plan = null;
        if (cpuCtl) {
            ExplicitCompleteMatHarness.DEVICE_CULL = false;
            cpd = new ExplicitCompleteMatHarness.MatCullPlan(ed, 1);
            ExplicitCompleteMatHarness.headChainInit(ed);
            double eps = Double.parseDouble(ctl);
            for (int k = 0; k < 9 * N; k++) ed.hc.set(k, ed.hc.get(k) + eps);
            System.out.printf(Locale.US, "  CONTROL: second arm = CPU runner, head frame perturbed by %.1e%n", eps);
        } else {
            ExplicitCompleteMatHarness.SITE_NORMAL_DEVICE_OK = true;
            plan = ExplicitCompleteMatHarness.buildGlidingGraph(ed, false);
        }
        StringBuilder log = new StringBuilder(String.format(Locale.US,
                "# Head-chain CPU/GPU equivalence\n\nscene seed %d, %d motors, density %.0f, %.1f x %.1f um, dt %.3g s, eta %.3g, %d steps\n\n"
              + "| step | boundSeg mism | nuc mism | bound now (CPU) | bound-steps (CPU) | max|d hc| | max|d nodes| um | max|d fil| um |\n|---:|---:|---:|---:|---:|---:|---:|---:|\n",
                SEED, N, DENS, MX, MY, DT, ETA, steps));
        System.out.printf(Locale.US, "  CHAIN EQUIV: %d motors, %d segments, %d steps%n", N, nSeg, steps);
        long boundSteps = 0, weakSteps = 0; int firstDec = -1, firstWeak = -1; double wHc = 0, wNode = 0, wFil = 0;
        long w0 = System.currentTimeMillis();
        for (int t = 0; t < steps; t++) {
            ExplicitCompleteMatHarness.stepGlidingCPU(ec, t, SEED, cpc);
            int rs = ExplicitCompleteMatHarness.rngSeed(SEED);
            ed.matc.set(0, t); ed.matc.set(1, rs);
            Gd.mot.setCounts(t, rs, nSeg); Gd.fil.counts.set(1, t); Gd.fil.counts.set(2, rs);
            if (cpuCtl) ExplicitCompleteMatHarness.stepGlidingCPU(ed, t, SEED, cpd);
            else { plan.execute(); plan.clearProfiles(); }
            int bm = 0, nm = 0, bNow = 0;
            for (int m = 0; m < N; m++) {
                if (Gc.mot.boundSeg.get(m) != Gd.mot.boundSeg.get(m)) bm++;
                if (Gc.mot.nucleotideState.get(m) != Gd.mot.nucleotideState.get(m)) nm++;
                if (Gc.mot.boundSeg.get(m) >= 0) bNow++;
            }
            boundSteps += bNow;
            int wm = 0, wNow = 0;   // weak state (two-stage capture): weakSeg per motor
            if (WeakBindSystem.ON) for (int m = 0; m < N; m++) { if (ec.wkI.get(m) != ed.wkI.get(m)) wm++; if (ec.wkI.get(m) >= 0) wNow++; }
            weakSteps += wNow; if (wm > 0 && firstWeak < 0) firstWeak = t;
            double dh = 0; for (int k = 0; k < 9 * N; k++) dh = Math.max(dh, Math.abs(ec.hc.get(k) - ed.hc.get(k)));
            double dn = maxAbsDiff(ec.nodes, ed.nodes), df = maxAbsDiff(Gc.fil.coord, Gd.fil.coord);
            wHc = Math.max(wHc, dh); wNode = Math.max(wNode, dn); wFil = Math.max(wFil, df);
            if (t < 3) for (Object[] pr : new Object[][]{ {"hc", ec.hc, ed.hc}, {"nodes", ec.nodes, ed.nodes}, {"q", ec.q, ed.q}, {"outGeom", ec.outGeom, ed.outGeom}, {"restC", ec.restC, ed.restC}, {"frame", ec.frame, ed.frame} }) {
                DoubleArray X = (DoubleArray) pr[1], Y = (DoubleArray) pr[2]; int rows = X.getSize() / N; StringBuilder sb = new StringBuilder("    t=" + t + " rows " + pr[0] + ":");
                for (int r = 0; r < rows; r++) { double d = 0; int cnt = 0, at = -1; for (int m = 0; m < N; m++) { double v = Math.abs(X.get(r*N+m) - Y.get(r*N+m)); if (v > 1e-9) { cnt++; if (v > d) { d = v; at = m; } } }
                    if (cnt > 0) sb.append(String.format(Locale.US, " [r%d n=%d max %.3g @m%d cpu %.4g gpu %.4g]", r, cnt, d, at, X.get(r*N+at), Y.get(r*N+at))); }
                System.out.println(sb); }
            boolean dec = bm > 0 || nm > 0 || wm > 0;
            if (dec && firstDec < 0) firstDec = t;
            if (t % 200 == 0 || t == steps - 1 || (dec && firstDec == t)) {
                String row = String.format(Locale.US, "| %d | %d | %d | %d | %d | %.3g | %.3g | %.3g |%n", t, bm, nm, bNow, boundSteps, dh, dn, df);
                log.append(row);
                System.out.printf(Locale.US, "  t=%6d  boundSeg mism %d  nuc mism %d  bound %d (bound-steps %d)  max|dhc| %.3g  max|dnodes| %.3g  max|dfil| %.3g  (%.0f s)%n",
                        t, bm, nm, bNow, boundSteps, dh, dn, df, (System.currentTimeMillis() - w0) / 1e3);
                if (WeakBindSystem.ON) {
                    String wr = String.format(Locale.US, "    weak: weakSeg mism %d  weak now %d (weak-steps %d)  CPU %s%n                     GPU %s%n", wm, wNow, weakSteps, WeakBindSystem.stats(ec), WeakBindSystem.stats(ed));
                    System.out.print(wr); log.append(wr);
                }
                Files.writeString(Path.of(OUT, "chain_equiv.md"), log.toString());
            }
        }
        if (WeakBindSystem.ON) log.append(String.format(Locale.US, "%nfirst weakSeg mismatch: %s ; CPU weak motor-steps %d%n", firstWeak < 0 ? "none" : ("t=" + firstWeak), weakSteps));
        if (ReleaseDiag.ON) {   // shadow release diagnostic: CPU vs device accumulators
            double dr = 0, sc = 0; for (int k = 0; k < ec.rdA.getSize(); k++) { dr = Math.max(dr, Math.abs(ec.rdA.get(k) - ed.rdA.get(k))); sc = Math.max(sc, Math.abs(ec.rdA.get(k))); }
            String rr = String.format(Locale.US, "%nRELEASE DIAG CPU vs GPU: max|d rdA| %.3g (max|rdA| %.3g)%nCPU %sGPU %s", dr, sc, ReleaseDiag.report(ec), ReleaseDiag.report(ed));
            System.out.print(rr); log.append(rr);
        }
        log.append(String.format(Locale.US, "%nfirst decision mismatch: %s ; worst max|d hc| %.3g, max|d nodes| %.3g um, max|d fil| %.3g um ; CPU bound motor-steps %d%n",
                firstDec < 0 ? "none" : ("t=" + firstDec), wHc, wNode, wFil, boundSteps));
        Files.writeString(Path.of(OUT, "chain_equiv.md"), log.toString());
        System.out.println(log.substring(log.lastIndexOf("first decision")));
        cpc.shutdown(); if (cpd != null) cpd.shutdown();
    }

    // ============================================================================ the scene, built ONE way
    /**
     * ROLL-SPRING CONTROL (2026-12-04, -roll-ctl T): a free filament with NO motor stepped. Only the filament systems of
     * stepGlidingCPU run, in its order (zero, chain, roll spring, z-slab, Brownian, integrate, orthogonalize, derive),
     * plus a KNOWN axial torque T (pN.nm, total) split over the segments with s % stride == 0, each along its own u.
     * Rigid-body expectation: mean roll rate = T / sum(gamma_roll). Reports, in turns (+ = right-hand about barbed), the
     * mean transported segment roll split by source (external / chain / roll spring / walls / Brownian, each as
     * mean(torque.u / gamma_x) * dt) so a roll-spring leak shows directly. First ROLL_CTL_RELAX steps: torque off, not scored.
     */
    static void rollSpringControl() {
        var G = scene(SEED, DENS, MX, MY);
        var e = ExplicitCompleteMatHarness.packExMat(G, 1);
        FilamentStore f = G.fil; int n = G.nSeg; double dt = G.dt;
        int seed = ExplicitCompleteMatHarness.rngSeed(SEED);
        double Ttot = ROLL_CTL_PNNM * 1e-21;
        int nT = 0; if (ROLL_CTL_STRIDE > 0) for (int s = 0; s < n; s++) if (s % ROLL_CTL_STRIDE == 0) nT++;
        double gSum = 0; for (int s = 0; s < n; s++) gSum += f.bRotGam.get(s);
        double gMin = 1e9, gMax = 0; for (int s = 0; s < n; s++) { gMin = Math.min(gMin, f.bRotGam.get(s)); gMax = Math.max(gMax, f.bRotGam.get(s)); }
        System.out.printf(Locale.US, "=== ROLL-SPRING CONTROL (CPU, no motors): T=%.3f pN.nm on %d of %d segments, roll spring %s, rigid=%b, dt=%.3g s ===%n",
                ROLL_CTL_PNNM, nT, n, ExplicitCompleteMatHarness.rollSpringOn() ? "ON" : "OFF", G.rigid, dt);
        System.out.printf(Locale.US, "  gamma_roll per segment %.4e..%.4e, sum %.4e N.m.s  -> rigid-body rate %.3f rad/s%n", gMin, gMax, gSum, Ttot / gSum);
        double[][] prevY = new double[n][3];
        double[] src = new double[6];   // ext chain spring walls brown | measured
        double sumBend = 0; long nBend = 0; double[] segRoll = new double[n];
        double[] traj = new double[ROLL_CTL_STEPS / 1000 + 2]; int nt = 0;
        for (int t = 0; t < ROLL_CTL_RELAX + ROLL_CTL_STEPS; t++) {
            boolean score = t >= ROLL_CTL_RELAX;
            if (t == ROLL_CTL_RELAX) for (int s = 0; s < n; s++) ChiralSiteHarness.seedPrevY(f, s, prevY[s]);
            f.counts.set(1, t); f.counts.set(2, seed);
            ChainBendingForceSystem.zeroAccumulators(f.forceSum, f.torqueSum, f.counts);
            double a0 = 0;
            if (score && ROLL_CTL_STRIDE < 0) {   // DIPOLE: +T on segment 0, -T on segment |stride| (zero net torque)
                for (int k = 0; k < 3; k++) {
                    f.torqueSum.set(k * n, (float) (f.torqueSum.get(k * n) + Ttot * f.uVec.get(k * n)));
                    int s2 = -ROLL_CTL_STRIDE; f.torqueSum.set(k * n + s2, (float) (f.torqueSum.get(k * n + s2) - Ttot * f.uVec.get(k * n + s2))); }
            } else if (score) for (int s = 0; s < n; s += ROLL_CTL_STRIDE) {
                double Ts = Ttot / nT;
                for (int k = 0; k < 3; k++) f.torqueSum.set(k * n + s, (float) (f.torqueSum.get(k * n + s) + Ts * f.uVec.get(k * n + s)));
            }
            double a1 = axialMean(f); 
            if (!G.rigid) ChainBendingForceSystem.chainForces(f.coord, f.uVec, f.segLength, f.end2NbrSlot, f.end2NbrSide, f.end1NbrSlot, f.end1NbrSide, f.bTransGam, f.bRotGam, f.forceSum, f.torqueSum, f.chainParams, f.counts);
            double a2 = axialMean(f);
            if (!G.rigid && ExplicitCompleteMatHarness.rollSpringOn()) RollSpringSystem.rollForces(f.uVec, f.yVec, f.end2NbrSlot, f.end1NbrSlot, f.bRotGam, f.torqueSum, ExplicitCompleteMatHarness.rollP, f.counts);
            double a3 = axialMean(f);
            if (ExplicitCompleteMatHarness.zSlabOn()) { if (ExplicitCompleteMatHarness.Z_SLAB_ENDS) MatSoaSlice.matZSlabEnds(f.coord, f.uVec, f.segLength, f.bTransGam, f.bRotGam, f.forceSum, f.torqueSum, e.zsP, e.exCounts);
                         else MatSoaSlice.matZSlab(f.coord, f.uVec, f.segLength, f.bTransGam, f.forceSum, e.zsP, e.exCounts); }
            else MatSoaSlice.matZConfine(f.coord, f.forceSum, e.zP, e.exCounts);
            double a4 = axialMean(f);
            BrownianForceSystem.brownianForce(f.randForce, f.randTorque, f.bTransGam, f.bRotGam, f.brownTransScale, f.brownRotScale, f.params, f.counts);
            double br = 0; for (int s = 0; s < n; s++) br += f.randTorque.get(s) / f.bRotGam.get(s); br /= n;
            RigidRodLangevinIntegrationSystem.integrate(f.coord, f.uVec, f.yVec, f.forceSum, f.torqueSum, f.randForce, f.randTorque, f.bTransGam, f.bRotGam, f.params, f.counts);
            DerivedGeometrySystem.orthogonalizeY(f.uVec, f.yVec, f.counts);
            DerivedGeometrySystem.derive(f.coord, f.uVec, f.yVec, f.zVec, f.end1, f.end2, f.segLength, f.counts);
            if (!score) continue;
            src[0] += (a1 - a0) * dt; src[1] += (a2 - a1) * dt; src[2] += (a3 - a2) * dt; src[3] += (a4 - a3) * dt; src[4] += br * dt;
            double m = 0; for (int s = 0; s < n; s++) { double r = ChiralSiteHarness.rollIncrementTransported(f, s, prevY[s]); segRoll[s] += r; m += r; } src[5] += m / n;
            for (int s = 0; s + 1 < n; s++) {   // neighbour bend angle, slot order (diagnostic)
                double c = 0; for (int k = 0; k < 3; k++) c += f.uVec.get(k * n + s) * f.uVec.get(k * n + s + 1);
                sumBend += Math.acos(Math.max(-1, Math.min(1, c))); nBend++; }
            int ts = t - ROLL_CTL_RELAX; if (ts % 1000 == 0 && nt < traj.length) traj[nt++] = src[5];
        }
        double tw = 2 * Math.PI, sum = src[0] + src[1] + src[2] + src[3] + src[4];
        double expect = Ttot / gSum * ROLL_CTL_STEPS * dt;
        System.out.printf(Locale.US, "  ROLL-CTL (%d steps = %.4f s; turns, + = right-hand about barbed):%n", ROLL_CTL_STEPS, ROLL_CTL_STEPS * dt);
        System.out.printf(Locale.US, "    external %+.4f  chain %+.4f  rollSpring %+.4f  walls %+.4f  Brownian %+.4f  | sum %+.4f  vs measured %+.4f%n",
                src[0] / tw, src[1] / tw, src[2] / tw, src[3] / tw, src[4] / tw, sum / tw, src[5] / tw);
        System.out.printf(Locale.US, "    rigid-body expectation %+.4f turns; measured/expected %.3f; (measured - Brownian)/expected %.3f; mean neighbour bend %.4f rad%n",
                expect / tw, src[5] / expect, (src[5] - src[4]) / expect, nBend > 0 ? sumBend / nBend : 0.0);
        double mr = 0; for (int s = 0; s < n; s++) mr += segRoll[s] / n; double sd = 0, span = 0;
        for (int s = 0; s < n; s++) sd += (segRoll[s] - mr) * (segRoll[s] - mr) / n;
        span = segRoll[n - 1] - segRoll[0];
        System.out.printf(Locale.US, "    per-segment roll spread: sd %.4f turns, last - first segment %+.4f turns (coupling check)%n", Math.sqrt(sd) / tw, span / tw);
        StringBuilder sb = new StringBuilder("    trajectory (turns every 1000 steps):");
        for (int i = 0; i < nt; i += Math.max(1, nt / 20)) sb.append(String.format(Locale.US, " %.3f", traj[i] / tw));
        System.out.println(sb);
    }
    static double axialMean(FilamentStore f) {
        int n = f.n; double a = 0;
        for (int s = 0; s < n; s++) a += (f.torqueSum.get(s) * f.uVec.get(s) + f.torqueSum.get(n + s) * f.uVec.get(n + s) + f.torqueSum.get(2 * n + s) * f.uVec.get(2 * n + s)) / f.bRotGam.get(s);
        return a / n;
    }

    static TwoBodyConverterMotor.Glide2D scene(int seed, double density, double mx, double my) {
        TwoBodyConverterMotor.G4_MX = mx; TwoBodyConverterMotor.G4_MY = my;
        ChiralSiteHarness.SITE_NORMAL = true;
        ChiralSiteHarness.HEAD_TILT = true;
        ExplicitCompleteMatHarness.SITE_AWARE = true;
        ChiralSiteHarness.ETA = ETA;
        ChiralSiteHarness.DTR = DT;
        ChiralSiteHarness.DENSITY = density;
        ChiralSiteHarness.FIL_SEGS = FIL_SEGS;
        ChiralSiteHarness.FIL_BROWN = true;
        // cfg(): every4 sparse helical lattice (PATH_B_SITE_MODE = 3), head roll ON, no registry spring,
        // NO binding skew, NO stroke skew, NO randomized base azimuth, mirror = +1 (native), head Brownian ON.
        // BEFORE cfg(): cfg() reads EPS_CONV_ARM into CONV_SKEW_DEG and CONV_RAMP into CONV_SKEW_RAMP.
        // Default RAMP_OFF is preserved when no converter skew is requested, so -conv-skew 0 is an exact no-op.
        ChiralSiteHarness.EPS_CONV_ARM = CONV_SKEW_DEG;
        if (CONV_SKEW_DEG != 0.0) ChiralSiteHarness.CONV_RAMP = ChiralSiteSystem.RAMP_LINEAR;
        if (RANDBASE && !RANDBASE_SEED_SET) ExplicitCompleteMatHarness.RAND_BASE_SEED = seed;   // orientations follow the lawn
        ChiralSiteHarness.cfg(ChiralSiteHarness.PATH_B_SITE_MODE, true, 0.0, 0.0, STROKE_SKEW_DEG, RANDBASE, MIRROR, true);
        // AFTER cfg(): cfg -> resetChiral() clears REG_K / REG_SWITCH_DEG too, so assert them here.
        ExplicitCompleteMatHarness.REG_K = REG_K_NM;
        ExplicitCompleteMatHarness.REG_SWITCH_DEG = REG_SWITCH_DEG;
        ExplicitCompleteMatHarness.S2_CATCH_FACTOR = S2_CATCH;
        ExplicitCompleteMatHarness.S2_LOAD_FACTOR = S2_LOADCATCH;
        ExplicitCompleteMatHarness.S2_LOAD_F0_PN = S2_LOADF0_PN;
        ExplicitCompleteMatHarness.TWO_POINT_BOND = TWO_POINT;
        ExplicitCompleteMatHarness.TWO_POINT_FOOT_NM = TWO_POINT_FOOT_NM;
        ExplicitCompleteMatHarness.TWO_POINT_KEEP_F9 = KEEP_F9_CLI;
        ExplicitCompleteMatHarness.TWO_POINT_ANC_W = ANC_W_CLI;
        ExplicitCompleteMatHarness.TWO_POINT_PAIR = PAIR_CLI;
        ExplicitCompleteMatHarness.SOFT_CONV = SOFT_CONV;   // AFTER cfg(): resetChiral() would clobber these
        ExplicitCompleteMatHarness.SOFT_S2A  = SOFT_S2A;
        ExplicitCompleteMatHarness.SOFT_S2B  = SOFT_S2B;
        ExplicitCompleteMatHarness.SOFT_KBIND = SOFT_KBIND;
        ExplicitCompleteMatHarness.CONV_DIAG = CONV_DIAG_CLI;
        ExplicitCompleteMatHarness.KBIND_BOUND_ONLY = KBIND_BOUND_ONLY_CLI;   // AFTER cfg(): resetChiral() clears it
        ExplicitCompleteMatHarness.ROLL_SPRING = ROLL_SPRING_CLI;
        ExplicitCompleteMatHarness.ROLL_STIFF  = ROLL_STIFF_CLI;
        ExplicitCompleteMatHarness.ROLL_ENERGY = ROLL_ENERGY_CLI;
        ExplicitCompleteMatHarness.ROLL_REST_DEG = ROLL_REST_CLI;
        ExplicitCompleteMatHarness.F8_TAN_NM = F8_TAN_CLI;   // AFTER cfg()
        if (ExplicitCompleteMatHarness.SWING_TILT_DEG != 0.0 && !HeadChainSystem.ON)
            throw new IllegalArgumentException("-swing-tilt needs -head-chain (it rotates the head-chain dock target; without it it would be silently inert)");
        ExplicitCompleteMatHarness.HEAD_TILT_DEG = HEAD_TILT_CLI;   // AFTER cfg()
        ExplicitCompleteMatHarness.TILT_GATE = TILT_GATE_CLI;       // AFTER cfg(): resetChiral would clobber it
        ExplicitCompleteMatHarness.CONV_AZ_DEG   = CONV_AZ_CLI;     // AFTER cfg(): resetGeomScales clobbers
        ExplicitCompleteMatHarness.CONV_AZ_COMP  = CONV_AZ_COMP_CLI;
        ExplicitCompleteMatHarness.STROKE_SWING_DEG = STROKE_SWING_CLI;   // AFTER cfg()
        ExplicitCompleteMatHarness.STROKE_PHASE_DEG = STROKE_PHASE_CLI;   // AFTER cfg()
        ExplicitCompleteMatHarness.STROKE_WINDOW_PRE_DEG = STROKE_WINDOW_PRE_CLI;    // AFTER cfg()
        ExplicitCompleteMatHarness.STROKE_WINDOW_POST_DEG = STROKE_WINDOW_POST_CLI;
        if (FLIP_HELIX_CLI) {   // AFTER cfg(): mirror the lattice, the only valid control at eps=0
            ExplicitCompleteMatHarness.TWIST_PER_MON_DEG = -ExplicitCompleteMatHarness.TWIST_PER_MON_DEG;
            System.out.printf(java.util.Locale.US, "  HELIX FLIPPED   = twistPerMon %+.1f deg (MIRRORED LATTICE)%n",
                    ExplicitCompleteMatHarness.TWIST_PER_MON_DEG);
        }
        // AFTER cfg(): cfg -> resetChiral() clears STRAIGHT_REST, so it must be asserted here, not before.
        ExplicitCompleteMatHarness.STRAIGHT_REST = STRAIGHTREST;
        ExplicitCompleteMatHarness.Z_SLAB = Z_SLAB_CLI;            // AFTER cfg(), BEFORE build()/packExMat
        ExplicitCompleteMatHarness.Z_SLAB_ENDS = Z_SLAB_ENDS_CLI;
        ExplicitCompleteMatHarness.Z_SLAB_HI_NM = Z_SLAB_HI_CLI;
        ExplicitCompleteMatHarness.S2_ONE_SURFACE = S2_ONE_SURFACE_CLI;
        ExplicitCompleteMatHarness.S2_HINGE_PM = (int) Math.round(1000.0 * S2_HINGE_CLI);
        ExplicitCompleteMatHarness.S2_LIFT_INIT = S2_LIFT_INIT_CLI;
        ExplicitCompleteMatHarness.CULL_QUERYR_NM = CULL_QUERYR_CLI;
        ExplicitCompleteMatHarness.POLARITY_GATE = POLARITY_CLI;
        ExplicitCompleteMatHarness.POLARITY_TOL_DEG = POLARITY_TOL_CLI;
        ExplicitCompleteMatHarness.S2_SWIVEL = SWIVEL_CLI;
        ExplicitCompleteMatHarness.S2DIR_GATE = S2DIR_GATE_CLI >= 0; if (S2DIR_GATE_CLI >= 0) ExplicitCompleteMatHarness.S2DIR_TOL_DEG = S2DIR_GATE_CLI;
        if (S2_LEN_NM_CLI > 0) ExplicitCompleteMatHarness.S2_LAWN_NM = new double[]{ S2_LEN_NM_CLI };
        ExplicitCompleteMatHarness.SWIVEL_QUERYR_NM = SWIVEL_QUERYR_CLI;
        // SAME TRAP for the Brownian channels: cfg() ends with setBrownianPolicy(FIL_BROWN x4, ...), which
        // overwrites anything the CLI set during arg parsing. Re-assert AFTER cfg() and BEFORE build() (build ->
        // packExMat is what freezes e.brChan). Defaults (both true) reproduce cfg()'s own call exactly, so this
        // line is byte-identical on the canonical path.
        ExplicitCompleteMatHarness.setBrownianPolicy(FIL_BROWN_ALL, FIL_BROWN_ALL,
                FIL_BROWN_ALL && ROLL_BROWN, FIL_BROWN_ALL, true, true);
        System.out.printf(Locale.US, "  BROWNIAN POLICY: %s%n", ExplicitCompleteMatHarness.brownianPolicyString());
        System.out.printf(Locale.US, "  RNG KEYING: lawn seed %d ; per-step RNG seed %d%s%n",
                SEED, ExplicitCompleteMatHarness.rngSeed(SEED),
                ExplicitCompleteMatHarness.rngSeed(SEED) != SEED ? "  (-noise-seed: SAME LAWN, DIFFERENT NOISE)" : "");
        var Gs = ChiralSiteHarness.build(seed);
        if (RELEASE_TAU_US < 0) RELEASE_TAU_US = RateBindSystem.ON ? 30.0 : 0.0;   // 2026-10-27 (jba): averaged release is the rate-capture default
        if (RELEASE_TAU_US > 0) {   // noncanonical: the catch-slip release reads an EMA of the axial bond force (MotorStore.setReleaseForceAvg)
            Gs.mot.setReleaseForceAvg(RELEASE_TAU_US * 1e-6, DT);
            System.out.printf(Locale.US, "  RELEASE FORCE   = EMA over %.1f us (alpha %.4g) fed to the catch-slip ADP release [NONCANONICAL]%n", RELEASE_TAU_US, Gs.mot.kinParams.get(17));
        }
        ModelCanon.verify();   // every manifest row resolved by now; stops on an undeclared deviation
        // Rigor rupture: the kernel gates on the DATA field rigorParams[0] (NucleotideCycleSystem:519), not on the
        // static RIGOR_ON, so the params must be installed. ChiralSiteHarness.build() -> applyRupture() now does
        // that (canonical default ON); before 2026-10-01 nothing in this lineage did, so rupture was inert.
        if (FIL_X0 != 0.0) {
            var ff = Gs.fil; int ns = Gs.nSeg;
            for (int s2 = 0; s2 < ns; s2++) ff.coord.set(ff.planeX(s2), (float) (ff.coord.get(ff.planeX(s2)) + FIL_X0));
            // end1/end2 are DERIVED from coord+uVec+segLength; refresh them so the pre-loop geometry reads
            // (contour, e2e, lawn-margin) see the moved filament rather than the stale as-built ends.
            DerivedGeometrySystem.derive(ff.coord, ff.uVec, ff.yVec, ff.zVec, ff.end1, ff.end2, ff.segLength, ff.counts);
        }
        return Gs;
    }

    // ================================================================================================ GATES
    static boolean runGates() {
        System.out.println("================================================================================");
        System.out.println("=== PHASE 0/3 GATES — execution path, cull completeness, worker bit-identity");
        System.out.println("================================================================================");
        StringBuilder log = new StringBuilder();
        boolean ok = true;

        // ---- GATE P0: the device path must REFUSE, not silently fall back --------------------------------
        var Gp = scene(SEED, 400.0, 3.0, 1.0);
        var ep = ExplicitCompleteMatHarness.packExMat(Gp, 1);
        boolean refused = false; String refMsg = "";
        try { ExplicitCompleteMatHarness.buildGlidingGraph(ep, true); }
        catch (IllegalStateException ex) { refused = true; refMsg = ex.getMessage(); }
        catch (Throwable ex) { refMsg = "unexpected: " + ex; }
        System.out.printf(Locale.US, "  P0 device path refuses site-normal          : %s%n", refused ? "PASS" : "FAIL");
        System.out.printf(Locale.US, "      \"%s\"%n", refMsg);
        log.append("## GATE P0 — execution path\n\nbuildGlidingGraph(siteNormalOn) threw: ")
           .append(refused ? "YES" : "NO").append(" — \"").append(refMsg).append("\"\n")
           .append("Verdict: **").append(refused ? "PASS" : "FAIL").append("** — the run executes on the CPU sequential runner.\n\n");
        ok &= refused;

        // ---- GATE C: cull completeness on the REAL production scene --------------------------------------
        // Requirement: no motor whose candidate the BRUTE (all-active) site gate ACCEPTS may be culled.
        System.out.println("  C  cull completeness (brute vs union cull, production scene) ...");
        var G = scene(SEED, DENS, MX, MY);
        var e = ExplicitCompleteMatHarness.packExMat(G, 1);
        var cp = new ExplicitCompleteMatHarness.MatCullPlan(e, WORKERS);
        IntArray bruteActive = new IntArray(e.N); bruteActive.init(1);
        IntArray bruteCand = new IntArray(2 * e.N);
        DoubleArray bruteArc = new DoubleArray(2 * e.N), bruteAzim = new DoubleArray(e.N);
        long omitted = 0, accepted = 0; double worstKeptNm = 0, closestOmittedNm = 1e9;
        double minCulledHeadNm = 1e9; long culledSamples = 0;   // the well-powered geometric margin (see below)
        int cSteps = 3000, cSample = 25;
        long cw0 = System.currentTimeMillis();
        for (int t = 0; t < cSteps; t++) {
            ExplicitCompleteMatHarness.stepGlidingCPU(e, t, SEED, cp);
            if (t > 0 && t % 500 == 0) {
                double ms = (System.currentTimeMillis() - cw0) / (double) t;
                System.out.printf(Locale.US, "      ... step %d/%d  %.1f ms/step  active=%d  minCulledHeadDist=%.2f nm%n",
                        t, cSteps, ms, cp.lastActive, minCulledHeadNm);
            }
            if (t % cSample != 0) continue;
            // (b) THE WELL-POWERED TEST. The literal requirement below counts only fully accepted candidates,
            // which are rare. The geometric necessary condition is far better powered: gate g0 needs the live
            // head point xF8 within 3 nm of a real site, so if NO culled motor's xF8 ever comes near the
            // filament at all, no culled motor can possibly have been a candidate. Every culled motor is
            // measured, every sampled step.
            for (int m = 0; m < e.N; m++) {
                if (e.active.get(m) == 1) continue;
                culledSamples++;
                double fx = e.outGeom.get(6*e.N+m), fy = e.outGeom.get(7*e.N+m), fz = e.outGeom.get(8*e.N+m);
                minCulledHeadNm = Math.min(minCulledHeadNm, pointToFilNm(G, fx, fy, fz));
            }
            // brute: same gate, every motor active, on the SAME live state
            ChiralSiteSystem.siteGateA(bruteActive, e.noBind, G.mot.boundSeg, G.mot.nucleotideState, e.outGeom,
                    G.fil.coord, G.fil.uVec, G.fil.yVec, G.fil.segLength, e.segCumArc, e.sbP,
                    bruteCand, bruteArc, bruteAzim, e.exCounts);
            for (int m = 0; m < e.N; m++) {
                if (bruteCand.get(m) < 0) continue;
                accepted++;
                double dNm = siteToFilNm(G, m);
                if (e.active.get(m) != 1) { omitted++; closestOmittedNm = Math.min(closestOmittedNm, dNm); }
                else worstKeptNm = Math.max(worstKeptNm, dNm);
            }
        }
        double g0Nm = e.sbP.get(0);   // the g0 acceptance radius, in nm, exactly as siteGateA reads it
        boolean cOk = omitted == 0 && minCulledHeadNm > g0Nm;
        System.out.printf(Locale.US, "  C  brute-accepted candidates %d over %d sampled steps ; OMITTED by cull = %d  ⇒ %s%n",
                accepted, cSteps / cSample, omitted, cOk ? "PASS" : "FAIL");
        System.out.printf(Locale.US, "      geometric margin: over %d culled motor-samples the CLOSEST live head (xF8) came %.2f nm"
                + " from the filament ; the g0 acceptance radius is %.2f nm ⇒ margin x%.1f%n",
                culledSamples, minCulledHeadNm, g0Nm, minCulledHeadNm / Math.max(1e-9, g0Nm));
        System.out.printf(Locale.US, "      queryR = %.1f nm ; worst KEPT accepted-candidate site distance = %.2f nm (headroom %.2f nm)%n",
                G.queryR * 1e3, worstKeptNm, G.queryR * 1e3 - worstKeptNm);
        System.out.printf(Locale.US, "      mean active set = %.1f / %d motors (%.2f %%)%n",
                cp.meanActive(), e.N, 100.0 * cp.meanActive() / e.N);
        log.append("## GATE C — cull completeness (the Phase-3 hard requirement)\n\n")
           .append(String.format(Locale.US,
                   "Protocol: the production scene (%d motors, %.0f/µm², %.1f×%.1f µm) stepped %d steps with the cull ON;\n"
                 + "every %d steps the SAME `ChiralSiteSystem.siteGateA` is re-evaluated with ALL motors active (brute) on the\n"
                 + "identical live state, and every motor whose candidate the brute gate ACCEPTS is checked against the cull.\n\n"
                 + "- brute-accepted candidates: **%d**\n- accepted-but-CULLED: **%d**\n- queryR = **%.1f nm**"
                 + " (= G4_QUERYR 30 nm + free S2 length 40 nm + 10 nm margin, the value `buildS2Mat` itself sets)\n"
                 + "- worst site→filament distance among KEPT accepted candidates: **%.2f nm** (headroom to queryR: %.2f nm)\n"
                 + "- mean active set: **%.1f / %d** motors (%.2f %%)\n\n**%s**\n\n",
                   e.N, DENS, MX, MY, cSteps, cSample, accepted, omitted, G.queryR * 1e3,
                   worstKeptNm, G.queryR * 1e3 - worstKeptNm, cp.meanActive(), e.N, 100.0 * cp.meanActive() / e.N,
                   cOk ? "PASS — zero brute-accepted candidates are omitted by culling." : "FAIL"));
        log.append(String.format(Locale.US,
                "**Geometric margin (the well-powered form of the same requirement).** Gate `g0` cannot fire unless the LIVE\n"
              + "head point `xF8` is within %.2f nm of a real site. Over **%d culled motor-samples** the closest any culled\n"
              + "motor's `xF8` came to the filament was **%.2f nm** — a factor **%.1f** clear of the acceptance radius. So no\n"
              + "culled motor could have been a candidate, independently of how many candidates happened to be accepted.\n\n",
                g0Nm, culledSamples, minCulledHeadNm, minCulledHeadNm / Math.max(1e-9, g0Nm)));
        if (omitted > 0)
            log.append(String.format(Locale.US, "Closest omitted candidate sat %.2f nm from the filament — queryR must be enlarged past that.\n\n", closestOmittedNm));
        cp.shutdown();
        ok &= cOk;

        // ---- GATE W: worker striping must be BIT-IDENTICAL to the single-worker culled step ---------------
        System.out.println("  W  worker striping bit-identity ...");
        var G1 = scene(SEED + 7, 1000.0, 3.0, 1.0); var e1 = ExplicitCompleteMatHarness.packExMat(G1, 1);
        var G8 = scene(SEED + 7, 1000.0, 3.0, 1.0); var e8 = ExplicitCompleteMatHarness.packExMat(G8, 1);
        var cp1 = new ExplicitCompleteMatHarness.MatCullPlan(e1, 1);
        var cp8 = new ExplicitCompleteMatHarness.MatCullPlan(e8, 8);
        int wSteps = 1500;
        for (int t = 0; t < wSteps; t++) {
            ExplicitCompleteMatHarness.stepGlidingCPU(e1, t, SEED + 7, cp1);
            ExplicitCompleteMatHarness.stepGlidingCPU(e8, t, SEED + 7, cp8);
        }
        double dq = maxAbsDiff(e1.q, e8.q), dn = maxAbsDiff(e1.nodes, e8.nodes), dc = maxAbsDiff(e1.chiHead, e8.chiHead);
        double df = maxAbsDiff(G1.fil.coord, G8.fil.coord);
        int dbs = 0; for (int m = 0; m < e1.N; m++) if (G1.mot.boundSeg.get(m) != G8.mot.boundSeg.get(m)) dbs++;
        boolean wOk = dq == 0 && dn == 0 && dc == 0 && df == 0 && dbs == 0;
        System.out.printf(Locale.US, "  W  1 worker vs 8 workers over %d steps: max|dq|=%.3g max|dnodes|=%.3g max|dchi|=%.3g max|dfil|=%.3g boundSeg mismatches=%d ⇒ %s%n",
                wSteps, dq, dn, dc, df, dbs, wOk ? "PASS (bit-identical)" : "FAIL");
        log.append(String.format(Locale.US,
                "## GATE W — worker striping is arithmetic-neutral\n\n"
              + "%d steps of the SAME culled scene, 1 worker vs %d workers: max|Δq| = %.3g, max|Δnodes| = %.3g,\n"
              + "max|Δchi| = %.3g, max|Δfilament coord| = %.3g, boundSeg mismatches = %d.\n\n**%s**\n\n",
                wSteps, 8, dq, dn, dc, df, dbs, wOk ? "PASS — BIT-IDENTICAL." : "FAIL"));
        cp1.shutdown(); cp8.shutdown();
        ok &= wOk;

        // ---- GATE A: culled vs ALL-ACTIVE control (affordable at low density; -gate-a, it costs ~25 min) --
        if (!GATE_A) { write("gates.md", "# Site-normal long gliding assay — pre-run gates\n\n" + log);
                       System.out.printf(Locale.US, "%n  GATES: %s  (gate A skipped — run with -gate-a)%n", ok ? "PASS" : "FAIL");
                       return ok; }
        System.out.println("  A  culled vs all-active (no-cull) control at 400/µm² on a 3×1 lawn ...");
        int aSteps = 6000;
        double[] rc = arm(SEED + 11, 400.0, 3.0, 1.0, aSteps, true, 4);
        double[] ra = arm(SEED + 11, 400.0, 3.0, 1.0, aSteps, false, 1);
        System.out.printf(Locale.US, "  A  culled : avgBound %.4f  captures %.0f  bound-steps %.0f  netFwd %.5f um%n", rc[0], rc[1], rc[2], rc[3]);
        System.out.printf(Locale.US, "  A  no-cull: avgBound %.4f  captures %.0f  bound-steps %.0f  netFwd %.5f um%n", ra[0], ra[1], ra[2], ra[3]);
        log.append(String.format(Locale.US,
                "## GATE A — culled vs ALL-ACTIVE control\n\n"
              + "The cull freezes a far motor's beam/angles while it waits. This control runs the SAME seed/scene\n"
              + "(400 heads/µm², 3×1 µm, %d steps) with the cull ON and with every motor solved every step.\n\n"
              + "| arm | avgBound | captures | bound-steps | net forward (µm) |\n|---|---:|---:|---:|---:|\n"
              + "| culled | %.4f | %.0f | %.0f | %.5f |\n| all-active | %.4f | %.0f | %.0f | %.5f |\n\n"
              + "These are CHAOTIC many-body trajectories: they are NOT expected to be bit-identical, and this is an\n"
              + "order-of-magnitude / regime check, not a bit gate. It is reported, not gated.\n\n",
                aSteps, rc[0], rc[1], rc[2], rc[3], ra[0], ra[1], ra[2], ra[3]));

        write("gates.md", "# Site-normal long gliding assay — pre-run gates\n\n" + log);
        System.out.printf(Locale.US, "%n  GATES: %s%n", ok ? "PASS" : "FAIL");
        return ok;
    }

    /** {avgBound, captures, boundSteps, netForwardUm} for a short arm. */
    static double[] arm(int seed, double dens, double mx, double my, int steps, boolean cull, int workers) {
        var G = scene(seed, dens, mx, my);
        var e = ExplicitCompleteMatHarness.packExMat(G, 1);
        var cp = cull ? new ExplicitCompleteMatHarness.MatCullPlan(e, workers) : null;
        double[] c0 = centroid(G);
        long boundSteps = 0, captures = 0;
        int[] prev = new int[e.N];
        for (int m = 0; m < e.N; m++) prev[m] = G.mot.boundSeg.get(m);
        for (int t = 0; t < steps; t++) {
            ExplicitCompleteMatHarness.stepGlidingCPU(e, t, seed, cp);
            for (int m = 0; m < e.N; m++) {
                int bs = G.mot.boundSeg.get(m);
                if (bs >= 0) boundSteps++;
                if (bs >= 0 && prev[m] < 0) captures++;
                prev[m] = bs;
            }
        }
        double[] c1 = centroid(G);
        if (cp != null) cp.shutdown();
        return new double[]{ (double) boundSteps / steps, captures, boundSteps,
                -( (c1[0]-c0[0])*G.bhat[0] + (c1[1]-c0[1])*G.bhat[1] + (c1[2]-c0[2])*G.bhat[2] ) };
    }

    // ============================================================================================ THE RUN
    static double FIL_Z0_NM = 0.0;   // -fil-z0-nm: initial-condition lift of the filament (2026-10-18)
    static void runLong() throws IOException {
        long wall0 = System.currentTimeMillis();
        var G = scene(SEED, DENS, MX, MY);
        if (FIL_Z0_NM != 0.0) {   // INITIAL CONDITION only: start the filament higher (it lands on the lawn from solution)
            var f0 = G.fil; int n0 = G.nSeg; float dz0 = (float) (FIL_Z0_NM * 1e-3);
            for (int q = 0; q < n0; q++) {
                f0.coord.set(2*n0+q, f0.coord.get(2*n0+q) + dz0);
                f0.end1.set(2*n0+q, f0.end1.get(2*n0+q) + dz0); f0.end2.set(2*n0+q, f0.end2.get(2*n0+q) + dz0);
            }
            System.out.printf(Locale.US, "  INITIAL FILAMENT LIFT = %+.1f nm (t = 0 only; height is free afterwards)%n", FIL_Z0_NM);
        }
        var e = ExplicitCompleteMatHarness.packExMat(G, 1);
        final double[] swAz0 = swivelAzimuths(e);   // initial stroke-axis azimuths (for the end-of-run swivel summary)
        int N = e.N, nSeg = e.nSeg;
        var cp = new ExplicitCompleteMatHarness.MatCullPlan(e, WORKERS);

        // -------- PHASE 5: the expected pointed-leading direction, established from the BUILT scene --------
        // barbed = end2 = +uVec (audited convention); a free filament glides POINTED-first, so the expected
        // translation direction is -u_fil(0). dxForward is the signed projection onto THAT fixed axis.
        double[] fwd = { -G.bhat[0], -G.bhat[1], -G.bhat[2] };
        double[] c0 = centroid(G);
        double[] pol0 = polarity(G);                       // initial end1->end2 unit vector (barbed direction)
        System.out.printf(Locale.US, "  SCENE: N=%d motors, nSeg=%d, beam M=%d, queryR=%.1f nm, contour=%.4f um%n",
                N, nSeg, e.M, G.queryR * 1e3, contour(G));
        System.out.printf(Locale.US, "  mat x in [%.3f, %.3f], y in [%.3f, %.3f] um ; filament centroid0 = (%.4f, %.4f, %.4f)%n",
                G.matXlo, G.matXhi, G.matYlo, G.matYhi, c0[0], c0[1], c0[2]);
        System.out.printf(Locale.US, "  polarity: barbed(end2) = (%.3f,%.3f,%.3f) ; EXPECTED FORWARD (pointed-leading) = (%.3f,%.3f,%.3f)%n",
                pol0[0], pol0[1], pol0[2], fwd[0], fwd[1], fwd[2]);
        System.out.printf(Locale.US, "  lawn margin at +/-%.3f um of translation: %.3f um%n",
                TARGET_UM, 0.5 * MX - 0.5 * contour(G) - TARGET_UM);
        TornadoExecutionPlan gpuPlan = null;
        if (GPU_MODE) {
            ExplicitCompleteMatHarness.SITE_NORMAL_DEVICE_OK = true;   // experimental opt-in; see the gate
            gpuPlan = ExplicitCompleteMatHarness.buildGlidingGraph(e, false);
            System.out.printf(Locale.US,
                    "  RUNNER: **GPU DEVICE-RESIDENT** site-normal graph (chi-dynamic head wired), %d motors, cull "
                  + (ExplicitCompleteMatHarness.DEVICE_CULL ? "ON (device matCull + matCullTag)" : "OFF (whole mat every step)") + ".%n"
                  + "          EXPERIMENTAL PATH — the bound-branch CPU/GPU gate is not green; treat trajectories "
                  + "as a device smoke/visualisation, not a measurement.%n%n", N);
        } else
        System.out.printf(Locale.US, "  RUNNER: CPU sequential runner, %d S2 workers, cull ON (mean active ~%.0f motors)%n%n",
                WORKERS, DENS * (2 * G.queryR * contour(G) + Math.PI * G.queryR * G.queryR));

        Files.createDirectories(Path.of(OUT));
        String vizDir = VIZ_DIR != null ? VIZ_DIR : OUT + "/simviewer/longrun";
        if (VIZ) Files.createDirectories(Path.of(vizDir));
        writeRunConfig(G, e, c0, fwd, pol0);
        writeCoverage("coverage_t0.tsv", G, e);

        StringBuilder csv = new StringBuilder(
                "step\tt_s\twall_s\tfwd_um\tdisp_um\tcx\tcy\tcz\tvfit_um_s\tvwin_um_s\tavgBound\tnbNow\tmaxNb\t"
              + "f0\tf1\tf2p\tf5p\tcaptures\tdetach\tstrokes\tdetachAtp\tfaxMean_pN\tfaxPos_pN\tfaxNeg_pN\t"
              + "azLo\tazSide\tazUp\tdistinctSites\tangDeg\tzmin\tzmax\tcontour_um\te2e_um\tbendDeg\tactive\tinvalid\tsolverFail\trollRad\trollTurns\tyMargin_um"
              + "\tz_now_nm\tz_end1_nm\tz_end2_nm\ttilt_deg\tfloor_clearance_nm\tz_mean_nm\tz_sd_nm\tfloor_contact_frac\tceiling_contact_frac\n");
        Files.writeString(Path.of(OUT, "trajectory_summary.csv"), csv.toString());

        // -------- accumulators ------------------------------------------------------------------------
        long boundStepsAcc = 0, captures = 0, detach = 0, strokes = 0, detachAtp = 0, detachRigor = 0, detachOther = 0;
        long[] nbHist = new long[3];            // 0 bound / 1 bound / >=2 bound
        long nb5 = 0; int maxNb = 0;
        long[] nucOcc = new long[4];
        long[] azOcc = new long[3];             // lower / side / upper
        double faxAcc = 0, faxPos = 0, faxNeg = 0; long faxN = 0, nPos = 0, nNeg = 0;
        // STATE-RESOLVED axial force (read-only diagnostic, 2026-09-12). Separates a BINDING-GEOMETRY strain
        // from STROKE AIMING as the source of an alpha-dependent velocity gain: strain stored when the head
        // binds is already pushing in the PRE-stroke state (nuc = ADP.Pi, index 2), whereas the stroke can only
        // act AFTER the ADP.Pi->ADP transition (index 3). Indexed by nucleotideState.
        double[] faxByNuc = new double[4]; long[] nByNuc = new long[4];
        // ROLL TORQUE BY STATE (2026-12-02, read-only diagnostic): per-step SUM over bound heads of the bond's axial couple
        // on its segment, (bondData 9..11) . u_seg, i.e. torque about the filament axis (+ = right-hand about the barbed
        // direction). With the pointed-first glide, + roll is LEFT-handed. Divided by the total roll drag it predicts
        // the roll each state drives (Brownian and wall torques excluded), checked against the measured roll.
        double[] tqByNuc = new double[4];
        // HEAD-AXIS DIAGNOSTIC: d = xHeadHat . eup, binned over [-1,1]. d>0 = head axis points AWAY from the
        // mat (binds the NEAR/lower face); d<0 = points toward the mat (binds the FAR/upper face), because
        // the bound head sits 3.5 nm outward along the site normal with xHeadHat ~ -n_site.
        final int HB = 20; long[] haxBound = new long[HB], haxFree = new long[HB];
        double haxSumB = 0, haxSumF = 0; long haxNB = 0, haxNF = 0; final int HAX_STRIDE = 100;
        // FORCE-BALANCE AUDIT (2026-09-13). Two channels the census already had the ingredients for:
        //  (1) netAcc: the TIME-AVERAGE of the per-step SUM of cross-bridge axial force on the filament. In a
        //      steady glide this must equal gamma_par * v -- the test that the alpha-effect is a real force
        //      balance and not a bookkeeping artefact. NOTE this is NOT faxMean*avgBound: the per-sample mean
        //      weights long-lived drag states and is not the time-mean of the instantaneous sum.
        //  (2) fmagByNuc: |F| per state, so the axial FRACTION (axial/|F|) separates the two "why" hypotheses --
        //      a BETTER-AIMED stroke (same |F|, larger axial share) vs MORE STRAIN (larger |F|).
        double netAcc = 0; long netSteps = 0;
        double[] fmagByNuc = new double[4];
        double phiAcc = 0, phiSq = 0, psiAcc = 0, psiSq = 0; long convN = 0;
        double footAcc = 0, footSq = 0; long footN = 0, footAligned = 0;   // -convdiag: bound-state converter angles
        long residSteps = 0, residN = 0;
        double pathLen = 0, curvFwd = 0;        // centroid path length ; cumulative LIVE-axis forward displacement
        double sT = 0, sT2 = 0, sX = 0, sTX = 0; long sN = 0;   // full-run LS on (t, fwd)
        int invalid = 0, solverFail = 0;
        double zmin = 1e9, zmax = -1e9, maxFaxPn = 0, worstForcePn = 0;
        // FILAMENT HEIGHT TRACKING (2026-10-07). zmin/zmax above are RUNNING EXTREMES since t=0 (kept for continuity);
        // these give the CURRENT height at each row plus per-interval statistics accumulated every step:
        // centre z mean/SD, and the fraction of steps whose lowest (highest) SURFACE point is within 0.5 nm of the
        // slab floor (ceiling). Appended columns only -- every existing column is unchanged.
        double hzSum = 0, hzSum2 = 0; long hzN = 0, hzFloor = 0, hzCeil = 0;
        // Whole-run filament height (axis above lawn), 1 nm bins, after HEIGHT_BURN_S (2026-10-29, jba: report height in
        // every gliding analysis; a stall can be height alone). Read-only.
        long[] hRun = new long[1000]; long hRunN = 0, hRunFloor = 0, hRunCeil = 0; double hRunSum = 0, hRunSum2 = 0;
        // ---- TWIRL: body-fixed axial roll of the filament ------------------------------------------------
        // angleDeg() is atan2 on the POLARITY vector = yaw in the xy-plane; it says nothing about rotation
        // about the filament's OWN axis. Twirl needs the material frame, so accumulate the per-step
        // rotation-minimizing-frame roll increment (ChiralSiteHarness.rollIncrementTransported: transports the
        // previous yVec onto the plane perp to the CURRENT u and takes the signed angle about u, so a pure
        // tumble contributes zero to first order and what remains is the body-fixed spin tau.u dt / gamma_roll).
        // Averaged over segments = the filament's net twist. Reported as turns and as turns per um of travel,
        // the metric the viscosity/mirror twirling work uses.
        double rollAcc = 0; double[][] prevY = new double[nSeg][3];
        double lastYMargin = Double.POSITIVE_INFINITY;
        for (int s2 = 0; s2 < nSeg; s2++) ChiralSiteHarness.seedPrevY(G.fil, s2, prevY[s2]);
        // force-excursion telemetry
        long fx12 = 0, fx50 = 0, fx200 = 0, fxEpisodes = 0; boolean inExcursion = false;
        double fxPeak = 0; int fxPeakStep = -1, fxPeakMotor = -1, fxPeakNb = -1, fxPeakAge = -1, fxPeakNuc = -1, fxPeakSeg = -1;
        float fxPeakArc = Float.NaN;
        int forceStrikes = 0;
        int[] prevBs = new int[N], age = new int[N], prevNu = new int[N];
        // spike log: this step's and the previous step's bond force / segment / site / arc for bound motors
        double[] spkF = new double[N], spkFp = new double[N]; int[] spkSeg = new int[N], spkSegP = new int[N], spkSite = new int[N], spkSiteP = new int[N];
        float[] spkArc = new float[N], spkArcP = new float[N];
        java.util.Arrays.fill(spkSeg, -1); java.util.Arrays.fill(spkSegP, -1); java.util.Arrays.fill(spkSite, -1); java.util.Arrays.fill(spkSiteP, -1);
        int spikeRows = 0, spikeFollow = -1;
        for (int m = 0; m < N; m++) { prevBs[m] = G.mot.boundSeg.get(m); prevNu[m] = G.mot.nucleotideState.get(m); age[m] = -1; }
        // CENSUS BLOCK-SKIP (-chunkocc): every census quantity comes from motors bound NOW or bound LAST step. The
        // device's per-block "any bound" bits (siteStats tail, computed after the last bind and before any unbind,
        // copied back each step) are a superset of NOW; prevBlk carries LAST. Blocks are visited in ascending motor
        // order, so every floating-point sum accumulates in the same order: byte-identical rows. A motor bound in
        // neither step needs no update (its prevBs/age are already -1; its prevNu is only read after a bound step).
        final int CCH = ChiralSiteSystem.OCC_CHUNK, nCBlk = (N + CCH - 1) / CCH;
        final boolean censusSkip = ExplicitCompleteMatHarness.chunkOccWired() && ExplicitCompleteMatHarness.chiralOn()
                && e.siteStats.getSize() == 4 + nCBlk && !HEADAXIS_CLI;
        boolean[] visitBlk = new boolean[nCBlk], prevBlk = new boolean[nCBlk];
        for (int m = 0; m < N; m++) if (prevBs[m] >= 0) prevBlk[m / CCH] = true;
        System.out.println("  CENSUS        = " + (censusSkip ? "BLOCK-SKIP (bound-now | bound-last blocks only)" : "FULL SCAN"));
        double[] cPrev = c0.clone();
        ArrayDeque<double[]> win = new ArrayDeque<>();     // rolling (t, fwd) for the windowed velocity
        List<double[]> milestones = new ArrayList<>();
        double[] MS = { 0.25, 0.50, 1.00, 1.50, 2.00 }; boolean[] msHit = new boolean[MS.length];
        StringBuilder msLog = new StringBuilder("milestone_um\tstep\tt_s\tfwd_um\tvwin_um_s\tnbNow\tavgBound\tfaxSum_pN\tangDeg\tboundSites\n");

        // Phase 15 rolling hi-res buffer (near-field-only frames, cheap)
        ArrayDeque<String> ring = new ArrayDeque<>();
        int hiResPending = 0; String hiResDir = null; int hiResIdx = 0; int hiResDone = 0;

        int t0 = 0;
        if (RESUME) { t0 = readState(G, e); System.out.printf(Locale.US, "  RESUMED at step %d%n", t0);
            // 2026-12-03 fix: prevY was seeded above from the freshly BUILT pose, so the first resumed step counted the
            // angle between the built and checkpoint frames as roll (a spurious jump of up to +-0.5 turn per resume).
            for (int s2 = 0; s2 < nSeg; s2++) ChiralSiteHarness.seedPrevY(G.fil, s2, prevY[s2]); }

        String stop = "MAX_STEPS";
        int vizFrames = 0;
        double fwd_um = 0;
        int t = t0;
        for (; t < STEPS; t++) {
            if (GPU_MODE) {
                // RNG KEYING, NOT THE LAWN. -noise-seed routes through rngSeed() so the per-step Brownian +
                // chemistry stream can be changed while build(SEED) keeps the SAME motor lawn. This loop is a
                // DUPLICATE of the one in ExplicitCompleteMatHarness; patching only that one left -noise-seed
                // silently inert (caught by two arms coming back byte-identical -- the -dtheta failure mode).
                int rs = ExplicitCompleteMatHarness.rngSeed(SEED);
                e.matc.set(0, t); e.matc.set(1, rs);
                G.mot.setCounts(t, rs, nSeg); G.fil.counts.set(1, t); G.fil.counts.set(2, rs);
                if (KPROF > 0 && t >= t0 + 200 && t < t0 + 200 + KPROF) LAST_RES = kprofStep(gpuPlan, t - t0 - 200);
                else LAST_RES = gpuPlan.execute();
                LAST_T = t;
                if ((t & 1023) == 0) drainPlanResults(gpuPlan);
                // TornadoExecutionPlan.execute() UNCONDITIONALLY builds a trace String
                // (getTraceExecutionPlan -> GridScheduler.toString) and appends the result to its internal
                // planResults List, which is never drained. Over millions of executes that exhausts the heap:
                // the 2026-08-22 campaign died with OutOfMemoryError in GridScheduler.toString at ~3.5M steps.
                // withoutProfiler() does NOT help (the string is built regardless of profiler mode); only
                // clearProfiles() empties the list. Every other GPU harness here already does this.
                gpuPlan.clearProfiles();
            } else
            ExplicitCompleteMatHarness.stepGlidingCPU(e, t, SEED, cp);

            double[] c = centroid(G);
            fwd_um = (c[0]-c0[0])*fwd[0] + (c[1]-c0[1])*fwd[1] + (c[2]-c0[2])*fwd[2];
            double dx = c[0]-cPrev[0], dy = c[1]-cPrev[1], dz = c[2]-cPrev[2];
            pathLen += Math.sqrt(dx*dx + dy*dy + dz*dz);
            double[] pl = polarity(G);
            curvFwd += -(dx*pl[0] + dy*pl[1] + dz*pl[2]);      // instantaneous forward along the LIVE polarity
            cPrev = c;

            // ---- per-step motor census -------------------------------------------------------------
            int nb = 0; double faxSum = 0, faxP = 0, faxN2 = 0, maxFstep = 0; int maxFm = -1;
            java.util.HashSet<Integer> sites = new java.util.HashSet<>();
            if (censusSkip) {
                for (int b = 0; b < nCBlk; b++) { visitBlk[b] = prevBlk[b] || (e.siteStats.get(4 + b) & 2) != 0; prevBlk[b] = false; }
            }
            for (int m = 0; m < N; m++) {
                if (censusSkip && !visitBlk[m / CCH]) { m = (m / CCH) * CCH + CCH - 1; continue; }
                int bs = G.mot.boundSeg.get(m), nu = G.mot.nucleotideState.get(m);
                if (censusSkip && bs >= 0) prevBlk[m / CCH] = true;
                if (bs >= 0 && prevBs[m] < 0) captures++;
                if (bs < 0 && prevBs[m] >= 0) {
                    detach++;
                    spkSeg[m] = -1; spkSite[m] = -1; spkF[m] = 0;
                    if (age[m] >= 0) { residSteps += age[m]; residN++; }
                    if (nu == MotorStore.NUC_ATP) detachAtp++;
                    else if (nu == MotorStore.NUC_NONE) detachRigor++; else detachOther++;
                }
                if (bs >= 0 && prevBs[m] == bs && prevNu[m] == MotorStore.NUC_ADPPI && nu == MotorStore.NUC_ADP) strokes++;
                age[m] = bs < 0 ? -1 : (prevBs[m] == bs ? age[m] + 1 : 0);
                if (HEADAXIS_CLI && (t % HAX_STRIDE) == 0) {
                    double ax = e.outGeom.get(9*N+m), ay = e.outGeom.get(10*N+m), az = e.outGeom.get(11*N+m);
                    double al = Math.sqrt(ax*ax + ay*ay + az*az);
                    if (al > 0.5) {   // filters culled/uninitialised slots, whose outGeom is stale or zero
                        double dd = (ax*G.eup[0] + ay*G.eup[1] + az*G.eup[2]) / al;
                        int bin = (int) ((dd + 1.0) * 0.5 * HB); if (bin < 0) bin = 0; if (bin >= HB) bin = HB-1;
                        if (bs >= 0) { haxBound[bin]++; haxSumB += dd; haxNB++; }
                        else         { haxFree[bin]++;  haxSumF += dd; haxNF++; }
                    }
                }
                prevBs[m] = bs; prevNu[m] = nu;
                if (bs < 0) continue;
                nb++;
                if (nu >= 0 && nu < 4) nucOcc[nu]++;
                if (ExplicitCompleteMatHarness.CONV_DIAG) {
                    int nMot = e.exCounts.get(0);
                    double ph = e.q.get(m), ps = e.q.get(nMot + m);
                    phiAcc += ph; phiSq += ph*ph; psiAcc += ps; psiSq += ps*ps; convN++;

                    // FOOT-AXIS AUDIT: is the line joining the two two-point feet (head yVec) aligned with the
                    // actin site chord pA-pB it is supposed to span? If motYVec is an arbitrary lab-derived
                    // perpendicular rather than a material head axis, this angle is broadly distributed.
                    int nB3 = G.mot.body.coord.getSize() / 3;
                    int hh = 3 * m + 2;
                    double fyx = G.mot.body.yVec.get(hh), fyy = G.mot.body.yVec.get(nB3 + hh), fyz = G.mot.body.yVec.get(2 * nB3 + hh);
                    double sux2 = G.fil.uVec.get(bs), suy2 = G.fil.uVec.get(nSeg + bs), suz2 = G.fil.uVec.get(2 * nSeg + bs);
                    double syx2 = G.fil.yVec.get(bs), syy2 = G.fil.yVec.get(nSeg + bs), syz2 = G.fil.yVec.get(2 * nSeg + bs);
                    double szx2 = suy2*syz2 - suz2*syy2, szy2 = suz2*syx2 - sux2*syz2, szz2 = sux2*syy2 - suy2*syx2;
                    double szl2 = Math.sqrt(szx2*szx2 + szy2*szy2 + szz2*szz2);
                    if (szl2 > 1e-30) { szx2/=szl2; szy2/=szl2; szz2/=szl2; }
                    double tpm2 = ExplicitCompleteMatHarness.TWO_POINT_PAIR * (ExplicitCompleteMatHarness.TWIST_PER_MON_DEG * Math.PI / 180.0);
                    double azA2 = G.mot.bindAzim.get(m), azB2 = azA2 - tpm2;
                    double dAx = ExplicitCompleteMatHarness.TWO_POINT_PAIR * Constants.actinMonoRadius * sux2
                               + Constants.radius * ((Math.cos(azA2)-Math.cos(azB2))*syx2 + (Math.sin(azA2)-Math.sin(azB2))*szx2);
                    double dAy = ExplicitCompleteMatHarness.TWO_POINT_PAIR * Constants.actinMonoRadius * suy2
                               + Constants.radius * ((Math.cos(azA2)-Math.cos(azB2))*syy2 + (Math.sin(azA2)-Math.sin(azB2))*szy2);
                    double dAz = ExplicitCompleteMatHarness.TWO_POINT_PAIR * Constants.actinMonoRadius * suz2
                               + Constants.radius * ((Math.cos(azA2)-Math.cos(azB2))*syz2 + (Math.sin(azA2)-Math.sin(azB2))*szz2);
                    double dl = Math.sqrt(dAx*dAx + dAy*dAy + dAz*dAz);
                    if (dl > 1e-30) {
                        double cosang = Math.abs((fyx*dAx + fyy*dAy + fyz*dAz) / dl);
                        if (cosang > 1) cosang = 1;
                        double ang = Math.acos(cosang) * 180.0 / Math.PI;   // 0 = foot axis spans the chord
                        footAcc += ang; footSq += ang*ang; footN++;
                        if (ang < 20.0) footAligned++;
                    }
                }
                sites.add(e.bindSite.get(m));
                int d = m * 13;
                double fax = G.bondData.get(d+6)*G.fil.uVec.get(bs)
                           + G.bondData.get(d+7)*G.fil.uVec.get(nSeg+bs)
                           + G.bondData.get(d+8)*G.fil.uVec.get(2*nSeg+bs);
                faxSum += fax; faxAcc += fax; faxN++;
                int nuState = G.mot.nucleotideState.get(m);
                if (nuState >= 0 && nuState < 4) { faxByNuc[nuState] += fax; nByNuc[nuState]++; }
                if (nuState >= 0 && nuState < 4)
                    fmagByNuc[nuState] += Math.sqrt(sq(G.bondData.get(d+6)) + sq(G.bondData.get(d+7)) + sq(G.bondData.get(d+8)));
                if (nuState >= 0 && nuState < 4)
                    tqByNuc[nuState] += G.bondData.get(d+9)*G.fil.uVec.get(bs) + G.bondData.get(d+10)*G.fil.uVec.get(nSeg+bs)
                                      + G.bondData.get(d+11)*G.fil.uVec.get(2*nSeg+bs);
                if (fax > 0) { faxPos += fax; nPos++; faxP += fax; } else if (fax < 0) { faxNeg += fax; nNeg++; faxN2 += fax; }
                maxFaxPn = Math.max(maxFaxPn, Math.abs(fax) * 1e12);
                double fmag = Math.sqrt(sq(G.bondData.get(d+6)) + sq(G.bondData.get(d+7)) + sq(G.bondData.get(d+8))) * 1e12;
                if (fmag > maxFstep) { maxFstep = fmag; maxFm = m; }
                spkFp[m] = spkF[m]; spkSegP[m] = spkSeg[m]; spkSiteP[m] = spkSite[m]; spkArcP[m] = spkArc[m];
                spkF[m] = fmag; spkSeg[m] = bs; spkSite[m] = e.bindSite.get(m); spkArc[m] = G.mot.bindArc.get(m);
                azOcc[azClass(G, m, bs, nSeg)]++;
            }
            boundStepsAcc += nb; maxNb = Math.max(maxNb, nb);
            netAcc += faxSum; netSteps++;      // per-step SUM => time-average is the true net motor force
            nbHist[Math.min(nb, 2)]++; if (nb >= 5) nb5++;

            double rollStep = 0;
            for (int s = 0; s < nSeg; s++) rollStep += ChiralSiteHarness.rollIncrementTransported(G.fil, s, prevY[s]);
            rollAcc += rollStep / nSeg;
            for (int s = 0; s < nSeg; s++) { double z = G.fil.coord.get(2*nSeg+s); zmin = Math.min(zmin, z); zmax = Math.max(zmax, z); }
            {   double[] hz = filHeight(G);                      // [centre z, lowest surface, highest surface, ...] (um)
                hzSum += hz[0]; hzSum2 += hz[0] * hz[0]; hzN++;
                if (ExplicitCompleteMatHarness.zSlabOn() && !Double.isNaN(ExplicitCompleteMatHarness.Z_LAWN_UM)) {
                    double zLo = ExplicitCompleteMatHarness.Z_LAWN_UM + ExplicitCompleteMatHarness.Z_SLAB_LO_NM * 1e-3;
                    double zHi = ExplicitCompleteMatHarness.Z_LAWN_UM + ExplicitCompleteMatHarness.Z_SLAB_HI_NM * 1e-3;
                    if (hz[1] - zLo <= 5e-4) hzFloor++;
                    if (zHi - hz[2] <= 5e-4) hzCeil++;
                    if (t*DT >= HEIGHT_BURN_S) { if (hz[1] - zLo <= 5e-4) hRunFloor++; if (zHi - hz[2] <= 5e-4) hRunCeil++; }
                }
                if (t*DT >= HEIGHT_BURN_S && !Double.isNaN(ExplicitCompleteMatHarness.Z_LAWN_UM)) {
                    double hn = 1000 * (hz[0] - ExplicitCompleteMatHarness.Z_LAWN_UM);
                    hRun[Math.max(0, Math.min(hRun.length - 1, (int) Math.floor(hn)))]++; hRunN++; hRunSum += hn; hRunSum2 += hn*hn;
                } }

            // ---- PHASE 9 health: finiteness is NOT enough ---------------------------------------------
            // The η = 0.01 / dt = 2.5e-6 failure (§ report) stayed finite the whole way while a single bond
            // grew from 6 pN to 134 pN by period-2 explicit overshoot and threw the filament 16 µm out of a
            // chamber that is nanometres deep. Both of those are watched directly.
            // ---- FORCE-EXCURSION TELEMETRY (H1 numerical overshoot vs H2 rare physical high-strain) --------
            // The pre-existing `worstForcePn` only updates ABOVE FORCE_ABSURD_PN and `forceStrikes` resets on
            // any step below it, so a transient excursion leaves no trace of when, how often, or which motor.
            // This records the distribution and the argmax so the two hypotheses can be separated.
            if (maxFstep > 12.0)  fx12++;
            if (maxFstep > 50.0)  fx50++;
            if (maxFstep > 200.0) { fx200++; if (!inExcursion) { fxEpisodes++; inExcursion = true; } }
            else inExcursion = false;
            if (maxFstep > fxPeak) {
                fxPeak = maxFstep; fxPeakStep = t; fxPeakMotor = maxFm; fxPeakNb = nb;
                fxPeakAge = (maxFm >= 0) ? age[maxFm] : -1;
                fxPeakNuc = (maxFm >= 0) ? G.mot.nucleotideState.get(maxFm) : -1;
                fxPeakSeg = (maxFm >= 0) ? G.mot.boundSeg.get(maxFm) : -1;
                fxPeakArc = (maxFm >= 0) ? G.mot.bindArc.get(maxFm) : Float.NaN;
            }
            if (SPIKE_PN > 0 && spikeRows < SPIKE_MAX_ROWS) {
                if (maxFstep > SPIKE_PN) {
                    spikeRow(G, e, t, maxFm, "spike", age[maxFm], nb, spkF, spkFp, spkSeg, spkSegP, spkSite, spkSiteP, spkArc, spkArcP);
                    spikeRows++; spikeFollow = maxFm;
                } else if (spikeFollow >= 0) {
                    spikeRow(G, e, t, spikeFollow, "after", age[spikeFollow], nb, spkF, spkFp, spkSeg, spkSegP, spkSite, spkSiteP, spkArc, spkArcP);
                    spikeRows++; spikeFollow = -1;
                }
            }
            if (maxFstep > FORCE_ABSURD_PN) { forceStrikes++; if (maxFstep > worstForcePn) worstForcePn = maxFstep; }
            else forceStrikes = 0;
            if (forceStrikes >= FORCE_STRIKES) {
                stop = "CATASTROPHIC_FORCE";
                System.out.printf(Locale.US, "%n  *** STOP: |bond force| > %.0f pN on %d consecutive steps (peak %.1f pN) at step %d ***%n",
                        FORCE_ABSURD_PN, forceStrikes, worstForcePn, t);
                break;
            }
            if (Math.abs(c[2]) > Z_ESCAPE_UM || zmax - zmin > 2 * Z_ESCAPE_UM) {
                stop = "Z_ESCAPE";
                System.out.printf(Locale.US, "%n  *** STOP: filament left the lawn plane (cz=%.4f um, z span %.4f um) at step %d ***%n",
                        c[2], zmax - zmin, t);
                break;
            }
            if (t > t0 + 1000 && (c[0] < G.matXlo - 0.2 || c[0] > G.matXhi + 0.2
                                || c[1] < G.matYlo - 0.6 || c[1] > G.matYhi + 0.6)) {
                stop = "LEFT_LAWN";
                System.out.printf(Locale.US, "%n  *** STOP: filament centroid left the lawn footprint (%.4f, %.4f) at step %d ***%n",
                        c[0], c[1], t);
                break;
            }
            if ((t & 255) == 0) {
                boolean fin = true;
                for (int i = 0; i < 3*nSeg; i++) if (!Float.isFinite(G.fil.coord.get(i))) fin = false;
                for (int i = 0; i < 6; i++) if (!Double.isFinite(e.redOut.get(i))) { fin = false; solverFail++; }
                if (!fin) { invalid++; if (invalid > 3) { stop = "NUMERICAL_FAILURE"; break; } }
            }

            // ---- LS accumulators + rolling window ----------------------------------------------------
            if (t % 20 == 0) {
                double ts = t * DT;
                sT += ts; sT2 += ts*ts; sX += fwd_um; sTX += ts*fwd_um; sN++;
                win.addLast(new double[]{ ts, fwd_um });
                while (!win.isEmpty() && ts - win.peekFirst()[0] > 0.050) win.pollFirst();   // 50 ms window
            }

            // ---- milestones --------------------------------------------------------------------------
            for (int k = 0; k < MS.length; k++) if (!msHit[k] && fwd_um >= MS[k]) {
                msHit[k] = true;
                double vw = slope(win);
                msLog.append(String.format(Locale.US, "%.2f\t%d\t%.6f\t%.5f\t%.4f\t%d\t%.4f\t%.4f\t%.3f\t%d%n",
                        MS[k], t, t*DT, fwd_um, vw, nb, (double) boundStepsAcc/(t-t0+1), faxSum*1e12, angleDeg(G), sites.size()));
                milestones.add(new double[]{ MS[k], t, t*DT, fwd_um, vw, nb });
                writeMilestoneSnapshot(G, e, MS[k], t, fwd_um, nb, faxSum);
                write("milestones.tsv", msLog.toString());      // durable: written AT the milestone, not at the end
                System.out.printf(Locale.US, "  *** MILESTONE +%.2f um at step %d (t=%.4f s), v_win=%.3f um/s, bound=%d ***%n",
                        MS[k], t, t*DT, vw, nb);
                if (VIZ && (MS[k] == 1.00 || MS[k] == 2.00) && hiResPending == 0) {
                    hiResDir = OUT + String.format(Locale.US, "/simviewer/hires_%.0fum", MS[k]*100);
                    try { Files.createDirectories(Path.of(hiResDir)); } catch (IOException ignored) { }
                    hiResIdx = 0;
                    for (String s : ring) { writeFrame(hiResDir, hiResIdx++, s); }
                    hiResPending = HIRES_HALF; hiResDone = 0;
                }
            }

            // ---- viewer ------------------------------------------------------------------------------
            if (VIZ) {
                boolean hires = hiResPending > 0;
                if (hires) {
                    writeFrame(hiResDir, hiResIdx++, frameJson(G, e, t*DT, true));
                    hiResPending--; hiResDone++;
                    if (hiResPending == 0) System.out.printf(Locale.US, "      hi-res window written: %d frames -> %s%n", hiResIdx, hiResDir);
                }
                // Rolling 1-frame-per-step pre-trigger buffer, so a milestone can dump the HIRES_HALF steps
                // BEFORE it fired. It calls frameJson EVERY step, which measured at ~half the total step cost
                // on the device path (40 vs 87 steps/s). A run that will not reach the 1.00/2.00 um milestones
                // pays that for nothing — hence -nohires.
                if (!hires && !NO_HIRES) {
                    ring.addLast(frameJson(G, e, t*DT, true));
                    while (ring.size() > HIRES_HALF) ring.pollFirst();
                }
                if (t % VIZ_STRIDE == 0) { writeFrame(vizDir, (int) (t / VIZ_STRIDE), frameJson(G, e, t*DT, false)); vizFrames++; }   // index from t: a -resume continues the numbering
            }
            if (CULL_PROBE > 0 && t % CULL_PROBE == 0) cullProbe(G, e, t);
            if (LAWN_HIST > 0 && t % LAWN_HIST == 0) lawnHist(G, e, t, true);
            if (EPISODES > 0 && t % EPISODES == 0) { EP_ROLL_NOW = rollAcc; episodes(G, e, t); }

            // ---- checkpoint --------------------------------------------------------------------------
            if ((t % CKPT_EVERY == 0 || (t - t0 < 20_000 && t % 2_000 == 0)) && t > t0) {
                if (ExplicitCompleteMatHarness.CONV_DIAG && convN > 0) {
            double mp = phiAcc/convN, mq = psiAcc/convN;
            double sp = Math.sqrt(Math.max(0, phiSq/convN - mp*mp)), sq2 = Math.sqrt(Math.max(0, psiSq/convN - mq*mq));
            double R2D = 180.0/Math.PI;
            System.out.printf(Locale.US,
                "[CONVDIAG] boundSamples=%d  phi=%.2f+/-%.2f deg  psi=%.2f+/-%.2f deg  theta=psi-phi=%.2f deg%n",
                convN, mp*R2D, sp*R2D, mq*R2D, sq2*R2D, (mq-mp)*R2D);
            if (footN > 0) {
                double mf = footAcc/footN, sf = Math.sqrt(Math.max(0, footSq/footN - mf*mf));
                System.out.printf(Locale.US, "[FOOTAXIS] n=%d  angle(footAxis, siteChord) = %.2f +/- %.2f deg   within20deg = %.1f%%   (0=spans chord, 90=perpendicular, ~57=random)%n",
                    footN, mf, sf, 100.0*footAligned/footN);
            }
        }
        double wall = (System.currentTimeMillis() - wall0) / 1000.0;
                double vfit = lsSlope(sN, sT, sT2, sX, sTX), vwin = slope(win);
                double avgB = (double) boundStepsAcc / (t - t0 + 1);
                lastYMargin = yMargin(G, c);
                String row = String.format(Locale.US,
                        "%d\t%.6f\t%.1f\t%.5f\t%.5f\t%.5f\t%.5f\t%.5f\t%.4f\t%.4f\t%.4f\t%d\t%d\t"
                      + "%.4f\t%.4f\t%.4f\t%.4f\t%d\t%d\t%d\t%d\t%.4f\t%.4f\t%.4f\t"
                      + "%d\t%d\t%d\t%d\t%.2f\t%.5f\t%.5f\t%.5f\t%.5f\t%.2f\t%d\t%d\t%d\t%.6f\t%.6f\t%.5f%n",
                        t, t*DT, wall, fwd_um, dist(c, c0), c[0], c[1], c[2], vfit, vwin, avgB, nb, maxNb,
                        (double) nbHist[0]/(t-t0+1), (double) nbHist[1]/(t-t0+1), (double) nbHist[2]/(t-t0+1), (double) nb5/(t-t0+1),
                        captures, detach, strokes, detachAtp,
                        faxN > 0 ? faxAcc/faxN*1e12 : 0, faxPos*1e12/Math.max(1,t-t0+1), faxNeg*1e12/Math.max(1,t-t0+1),
                        azOcc[0], azOcc[1], azOcc[2], sites.size(), angleDeg(G), zmin, zmax, contour(G), e2e(G), bendDeg(G),
                        cp.lastActive, invalid, solverFail, rollAcc, rollAcc/(2*Math.PI), lastYMargin);
                {   double[] hz = filHeight(G);
                    double floorClr = Double.NaN;
                    if (ExplicitCompleteMatHarness.zSlabOn() && !Double.isNaN(ExplicitCompleteMatHarness.Z_LAWN_UM))
                        floorClr = hz[1] - (ExplicitCompleteMatHarness.Z_LAWN_UM + ExplicitCompleteMatHarness.Z_SLAB_LO_NM * 1e-3);
                    double mz = hzN > 0 ? hzSum / hzN : Double.NaN;
                    double sz = hzN > 1 ? Math.sqrt(Math.max(0, hzSum2 / hzN - mz * mz)) : Double.NaN;
                    row = row.substring(0, row.length() - System.lineSeparator().length())
                        + String.format(Locale.US, "\t%.3f\t%.3f\t%.3f\t%.4f\t%.3f\t%.3f\t%.3f\t%.4f\t%.4f%n",
                            1000 * hz[0], 1000 * hz[3], 1000 * hz[4], hz[5], 1000 * floorClr, 1000 * mz, 1000 * sz,
                            hzN > 0 ? (double) hzFloor / hzN : Double.NaN, hzN > 0 ? (double) hzCeil / hzN : Double.NaN);
                    hzSum = 0; hzSum2 = 0; hzN = 0; hzFloor = 0; hzCeil = 0; }
                Files.writeString(Path.of(OUT, "trajectory_summary.csv"), row,
                        java.nio.file.StandardOpenOption.APPEND);
                writeProgress(t, t0, wall, fwd_um, dist(c, c0), vfit, vwin, avgB, nb, maxNb, captures, detach,
                        strokes, detachAtp, faxN > 0 ? faxAcc/faxN*1e12 : 0, zmin, zmax, invalid, solverFail, cp, stop, "RUNNING");
                System.out.printf(Locale.US,
                        "  step %7d  t=%.4f s  wall=%.0f s  forward=%+.4f um  |d|=%.4f  v_fit=%+.3f  v_win=%+.3f um/s  "
                      + "avgBound=%.3f (now %d, max %d)  cap=%d  det=%d  strokes=%d  active=%d  inv=%d/solv=%d  "
                      + "%.0f ms/step  ang=%.1f deg roll=%+.4f turns e2e=%.3f bend=%.1f z=[%.4f,%.4f]%n",
                        t, t*DT, wall, fwd_um, dist(c, c0), vfit, vwin, avgB, nb, maxNb, captures, detach, strokes,
                        cp.lastActive, invalid, solverFail, 1000.0*wall/(t-t0), angleDeg(G), rollAcc/(2*Math.PI), e2e(G), bendDeg(G), zmin, zmax);
                if (WeakBindSystem.ON) {   // weak-state telemetry (needs the demand pull on the lean device path)
                    pullDemand();
                    long ws = WeakBindSystem.sumRow(e, 9), ne = WeakBindSystem.sumRow(e, 4);
                    System.out.printf(Locale.US, "    weak: now %d  mean %.3f  entries %d  ->strong %d  breaks rate/range/nuc %d/%d/%d  mean dwell %.1f steps%n",
                            WeakBindSystem.weakCount(e), (double) ws / Math.max(1, t - t0), ne, WeakBindSystem.sumRow(e, 8),
                            WeakBindSystem.sumRow(e, 5), WeakBindSystem.sumRow(e, 6), WeakBindSystem.sumRow(e, 7), ne > 0 ? (double) ws / ne : Double.NaN);
                }
                if (ExplicitCompleteMatHarness.stericRowsOn()) {   // motor-actin steric telemetry (last solve's reactions)
                    pullDemand();
                    int Nm = e.N; double sfz = 0, sfx = 0, eS = 0; int nc = 0;
                    for (int m = 0; m < Nm; m++) {
                        double fz = e.restC.get(32*Nm+m) + e.restC.get(38*Nm+m), fx = e.restC.get(30*Nm+m) + e.restC.get(36*Nm+m);
                        sfz += fz; sfx += fx; eS += e.restC.get(42*Nm+m); if (fz != 0.0 || fx != 0.0) nc++;
                    }
                    double fzc = 0; for (int q = 0; q < G.nSeg; q++) fzc += G.fil.coord.get(2*G.nSeg+q); fzc /= G.nSeg;
                    System.out.printf(Locale.US, "    steric: motors in contact %d  sum Fz on filament %+.3f pN  Fx %+.3f pN  E %.2f kT  | filament axis z %.1f nm above lawn%n",
                            nc, sfz*1e12, sfx*1e12, eS/4.11e-21, (fzc - ExplicitCompleteMatHarness.Z_LAWN_UM)*1e3);
                }
                if (ExplicitCompleteMatHarness.rollSpringOn() && G.nSeg > 1) {   // joint twist vs the helical rest (2026-10-30)
                    FilamentStore f = G.fil; int ns = G.nSeg; double rest = ExplicitCompleteMatHarness.rollRestRad(f.segLength.get(0));
                    double e2 = 0, emax = 0, esum = 0;
                    for (int q = 0; q + 1 < ns; q++) {
                        double phi = RollSpringSystem.rollAngle(f.uVec.get(q), f.uVec.get(ns+q), f.uVec.get(2*ns+q),
                                f.yVec.get(q), f.yVec.get(ns+q), f.yVec.get(2*ns+q), f.yVec.get(q+1), f.yVec.get(ns+q+1), f.yVec.get(2*ns+q+1));
                        double er = phi - rest; if (er > Math.PI) er -= 2*Math.PI; else if (er <= -Math.PI) er += 2*Math.PI;
                        e2 += er*er; emax = Math.max(emax, Math.abs(er)); esum += er;
                    }
                    System.out.printf(Locale.US, "    twist: joint twist vs rest rms %.2f deg  max %.2f deg  end-to-end excess %+.2f deg%n",
                            Math.toDegrees(Math.sqrt(e2/(ns-1))), Math.toDegrees(emax), Math.toDegrees(esum));
                }
            }
            if (t % STATE_EVERY == 0 && t > t0) writeState(G, e, t);

            // ---- PHASE 5 stop rule -------------------------------------------------------------------
            if (fwd_um >= TARGET_UM) { stop = "TARGET_REACHED"; break; }
            if (fwd_um <= -TARGET_UM) { stop = "POLARITY_REVERSAL"; break; }
            if (!Double.isNaN(OFFLAWN_STOP_UM) && lastYMargin < -OFFLAWN_STOP_UM) { stop = "OFF_LAWN"; break; }
        }

        double wall = (System.currentTimeMillis() - wall0) / 1000.0;
        int nSteps = t - t0 + 1;
        double vfit = lsSlope(sN, sT, sT2, sX, sTX);
        double[] c = centroid(G);
        writeState(G, e, t);
        Files.writeString(Path.of(OUT, "milestones.tsv"), msLog.toString());

        // -------- PHASE 16: mat coverage / per-segment candidate counts --------------------------------
        writeCoverage("coverage_final.tsv", G, e);

        writeProgress(t, t0, wall, fwd_um, dist(c, c0), vfit, slope(win), (double) boundStepsAcc/nSteps,
                0, maxNb, captures, detach, strokes, detachAtp, faxN > 0 ? faxAcc/faxN*1e12 : 0,
                zmin, zmax, invalid, solverFail, cp, stop, "FINISHED");

        // -------- summary ------------------------------------------------------------------------------
        String cls = classify(stop, fwd_um, vfit, (double) boundStepsAcc/nSteps, nbHist, nSteps, invalid, solverFail);
        StringBuilder sum = new StringBuilder();
        sum.append(String.format(Locale.US,
                "STOP=%s  steps=%d  t=%.4f s  wall=%.0f s%n"
              + "net forward = %+.5f um   |centroid displacement| = %.5f um   path length = %.4f um%n"
              + "live-axis cumulative forward = %+.5f um%n"
              + "full-run LS velocity = %+.4f um/s%n"
              + "avgBound = %.4f  max simultaneous = %d   captures = %d  detachments = %d  strokes = %d%n"
              + "P(0 bound)=%.4f P(1)=%.4f P(>=2)=%.4f P(>=5)=%.4f%n"
              + "mean axial force per bound head = %+.4f pN  (pos %d / neg %d samples)%n"
              + "azimuth occupancy lower/side/upper = %d / %d / %d%n"
              + "nucleotide occupancy (bound) NONE/ATP/ADPPi/ADP = %d / %d / %d / %d%n"
              + "mean residence = %.1f steps (%.2f us)   detach cause ATP/rigor/other = %d / %d / %d%n"
              + "z range = [%.5f, %.5f] um   contour = %.5f um   end-to-end = %.5f um   mean bend = %.2f deg%n"
              + "TWIRL: net roll = %+.4f rad (%+.4f turns)  Omega = %+.4f rad/s  turns/um = %+.4f%n"
              + "force excursions: steps >12pN = %d, >50pN = %d, >200pN = %d in %d episodes (of %d steps)%n"
              + "  peak %.1f pN at step %d, motor %d, seg %d, arc %.4f um, boundCount %d, bondAge %d steps, nuc %d%n"
              + "invalid = %d  solverFail = %d  max |axial force| = %.2f pN  peak |bond force| = %.2f pN%n"
              + "CLASS = %s%n",
                stop, nSteps, t*DT, wall, fwd_um, dist(c, c0), pathLen, curvFwd, vfit,
                (double) boundStepsAcc/nSteps, maxNb, captures, detach, strokes,
                (double) nbHist[0]/nSteps, (double) nbHist[1]/nSteps, (double) nbHist[2]/nSteps, (double) nb5/nSteps,
                faxN > 0 ? faxAcc/faxN*1e12 : 0, nPos, nNeg, azOcc[0], azOcc[1], azOcc[2],
                nucOcc[0], nucOcc[1], nucOcc[2], nucOcc[3],
                residN > 0 ? (double) residSteps/residN : 0, residN > 0 ? (double) residSteps/residN*DT*1e6 : 0,
                detachAtp, detachRigor, detachOther,
                zmin, zmax, contour(G), e2e(G), bendDeg(G),
                rollAcc, rollAcc/(2*Math.PI), rollAcc/Math.max(1e-12, nSteps*DT),
                (rollAcc/(2*Math.PI))/(Math.abs(fwd_um) > 1e-9 ? Math.abs(fwd_um) : Double.NaN),
                fx12, fx50, fx200, fxEpisodes, nSteps,
                fxPeak, fxPeakStep, fxPeakMotor, fxPeakSeg, fxPeakArc, fxPeakNb, fxPeakAge, fxPeakNuc,
                invalid, solverFail, maxFaxPn, worstForcePn, cls));
        sum.append(heightSummary(hRun, hRunN, hRunSum, hRunSum2, hRunFloor, hRunCeil, cls));
        writeHeightHist(hRun, hRunN);
        System.out.printf(Locale.US,
            "  axial force by nucleotide state (bound): PRE-stroke ADP.Pi %+.4f pN (n=%d) | POST-stroke ADP %+.4f pN (n=%d)"
          + " | NONE %+.4f pN (n=%d)%n"
          + "    => a binding-geometry strain shows up PRE-stroke; stroke aiming can only show up POST-stroke.%n",
            nByNuc[2] > 0 ? faxByNuc[2]/nByNuc[2]*1e12 : 0.0, nByNuc[2],
            nByNuc[3] > 0 ? faxByNuc[3]/nByNuc[3]*1e12 : 0.0, nByNuc[3],
            nByNuc[0] > 0 ? faxByNuc[0]/nByNuc[0]*1e12 : 0.0, nByNuc[0]);
        if (HEADAXIS_CLI && (haxNB + haxNF) > 0) {
            System.out.printf(Locale.US,
                "  HEAD-AXIS DIAGNOSTIC  d = xHeadHat.eup   (d<0 => axis points TOWARD the mat => binds the FAR/upper face)%n"
              + "    BOUND   mean d = %+.4f  (n=%d)%n    UNBOUND mean d = %+.4f  (n=%d)%n",
                haxNB > 0 ? haxSumB/haxNB : 0.0, haxNB, haxNF > 0 ? haxSumF/haxNF : 0.0, haxNF);
            StringBuilder hb = new StringBuilder("    bin(d):");
            for (int k = 0; k < HB; k++) hb.append(String.format(Locale.US, " %+.2f", -1.0 + (k + 0.5) * 2.0 / HB));
            System.out.println(hb);
            StringBuilder b1 = new StringBuilder("    bound %:"), b2 = new StringBuilder("    free  %:");
            for (int k = 0; k < HB; k++) {
                b1.append(String.format(Locale.US, " %5.1f", haxNB > 0 ? 100.0*haxBound[k]/haxNB : 0.0));
                b2.append(String.format(Locale.US, " %5.1f", haxNF > 0 ? 100.0*haxFree[k]/haxNF : 0.0));
            }
            System.out.println(b1); System.out.println(b2);
            System.out.println("    => if BOUND is skewed but UNBOUND is not, the capture GATE selects the axis;");
            System.out.println("       if UNBOUND is already skewed, the resting S2/lever conformation supplies it.");
        }
        {   // ---- FORCE BALANCE: time-mean net motor force vs gamma_par * v ----
            double netPn = netSteps > 0 ? netAcc/netSteps*1e12 : 0.0;          // + = toward BARBED = backward
            double Lf = contour(G)*1e-6, rf = 3.5e-9;
            double gammaPar = 2*Math.PI*ETA*Lf/Math.log(Lf/(2*rf));
            double vPredict = -netPn*1e-12/gammaPar*1e6;                       // um/s, forward positive
            System.out.printf(Locale.US,
                "  FORCE BALANCE: time-mean NET cross-bridge axial force = %+.4f pN (+ = backward)%n"
              + "    gamma_par = %.3e N.s/m  =>  predicted v = %+.3f um/s   vs measured %+.3f um/s   ratio %.2f%n"
              + "    (steady state REQUIRES these to agree; a mismatch means the glide is not force-balanced%n"
              + "     over this window -- either not steady, or not yet resolved.)%n",
                netPn, gammaPar, vPredict, vfit, (vfit != 0 ? vPredict/vfit : Double.NaN));
            System.out.printf(Locale.US,
                "  FORCE DECOMPOSITION by state: |F| pN / axial pN / axial fraction%n"
              + "    PRE-stroke ADP.Pi  %7.4f %8.4f %8.3f%n"
              + "    POST-stroke ADP    %7.4f %8.4f %8.3f%n"
              + "    NONE               %7.4f %8.4f %8.3f%n"
              + "    (a BETTER-AIMED stroke raises the axial FRACTION at similar |F|; MORE STRAIN raises |F|.)%n",
                nByNuc[2]>0 ? fmagByNuc[2]/nByNuc[2]*1e12 : 0.0, nByNuc[2]>0 ? faxByNuc[2]/nByNuc[2]*1e12 : 0.0,
                nByNuc[2]>0 && fmagByNuc[2]>0 ? faxByNuc[2]/fmagByNuc[2] : 0.0,
                nByNuc[3]>0 ? fmagByNuc[3]/nByNuc[3]*1e12 : 0.0, nByNuc[3]>0 ? faxByNuc[3]/nByNuc[3]*1e12 : 0.0,
                nByNuc[3]>0 && fmagByNuc[3]>0 ? faxByNuc[3]/fmagByNuc[3] : 0.0,
                nByNuc[0]>0 ? fmagByNuc[0]/nByNuc[0]*1e12 : 0.0, nByNuc[0]>0 ? faxByNuc[0]/nByNuc[0]*1e12 : 0.0,
                nByNuc[0]>0 && fmagByNuc[0]>0 ? faxByNuc[0]/fmagByNuc[0] : 0.0);
        }
        {   // ---- ROLL TORQUE BY STATE: what each nucleotide state's bonds drive about the filament axis ----
            double gRoll = 0; for (int s = 0; s < nSeg; s++) gRoll += G.fil.bRotGam.get(s);   // axial roll drag, whole filament
            double tq0 = 0; for (int k = 0; k < 4; k++) tq0 += tqByNuc[k];
            double ns = Math.max(1, netSteps), tw = 2*Math.PI*gRoll;
            String rt = String.format(Locale.US,
                "ROLL TORQUE BY STATE (bond axial couple on the filament, about the barbed axis; + = LEFT-handed for this pointed-first glide):%n"
              + "  mean total torque ADP.Pi %+.4f / ADP %+.4f / NONE(rigor) %+.4f pN.nm  =>  drives %+.4f / %+.4f / %+.4f turns%n"
              + "  all heads %+.4f turns vs measured roll %+.4f turns (gamma_roll %.3e N.m.s; Brownian and wall torques not included)%n",
                tqByNuc[2]/ns*1e21, tqByNuc[3]/ns*1e21, tqByNuc[0]/ns*1e21,
                tqByNuc[2]*DT/tw, tqByNuc[3]*DT/tw, tqByNuc[0]*DT/tw, tq0*DT/tw, rollAcc/(2*Math.PI), gRoll);
            System.out.print("  " + rt.replace("\n  ", "\n    "));
            sum.append(rt);
            if (ExplicitCompleteMatHarness.ROLL_AUDIT) {   // CPU runner only: roll split by torque source (see ExplicitCompleteMatHarness.RA)
                double[] R = ExplicitCompleteMatHarness.RA; double k = DT / (2*Math.PI);
                String ra = String.format(Locale.US,
                    "ROLL AUDIT (CPU, %d steps; turns of mean-segment roll driven by each source, + = right-hand about barbed):%n"
                  + "  bonds %+.4f  steric %+.4f  chain %+.4f  rollSpring %+.4f  walls %+.4f  Brownian %+.4f  |  sum %+.4f  vs measured %+.4f%n"
                  + "  in-step transported roll %+.4f turns; second-order -theta_y*theta_z %+.4f turns; rms tilt per step %.4f rad%n",
                    ExplicitCompleteMatHarness.raSteps, R[0]*k, R[1]*k, R[2]*k, R[3]*k, R[4]*k, R[5]*k, R[6]*k, rollAcc/(2*Math.PI),
                    R[7]/(2*Math.PI), R[8]/(2*Math.PI), Math.sqrt(R[9]/Math.max(1, ExplicitCompleteMatHarness.raSteps)));
                System.out.print("  " + ra.replace("\n  ", "\n    "));
                sum.append(ra);
            }
        }
        if (EPISODES > 0) episodesFlush(STEPS * DT);
        if (SWIVEL_CLI) {
            pullDemand();
            double[] a1 = swivelAzimuths(e); int n = a1.length, mv = 0, fwd0 = 0, fwd1 = 0; double sumAbs = 0;
            for (int m = 0; m < n; m++) {
                double d = a1[m] - swAz0[m]; d = Math.atan2(Math.sin(d), Math.cos(d));
                if (Math.abs(d) < 1e-9) continue;   // never solved (culled throughout): frozen in its initial pose
                mv++; sumAbs += Math.abs(d);
                if (Math.cos(swAz0[m]) > 0) fwd0++;
                if (Math.cos(a1[m]) > 0) fwd1++;
            }
            String ss = String.format(Locale.US, "S2 SWIVEL (%d motors that were ever solved, of %d): stroke axis facing barbed (+x) at start %.1f %% / end %.1f %%; mean |change in azimuth| %.1f deg%n",
                mv, n, 100.0 * fwd0 / Math.max(1, mv), 100.0 * fwd1 / Math.max(1, mv), Math.toDegrees(sumAbs / Math.max(1, mv)));
            sum.append(ss); System.out.print(ss);
        }
        if (CULL_PROBE > 0) {
            String cs = String.format(Locale.US, "CULL PROBE (queryR %.1f nm, reach = R_actin + g0 = %.2f nm): new binds %d, from motors with site beyond queryR %d (max new-bind site distance %.2f nm); far-site unbound motor-samples %d, head within reach %d, head within 10 nm %d, closest far head %.2f nm  =>  %s%n",
                G.queryR*1e3, Constants.radius*1e3 + e.sbP.get(0), cpNewBinds, cpNewBeyond, cpMaxNewSite, cpFarSamples, cpFarReach, cpFar10, cpMinFarHead,
                (cpNewBeyond == 0 && cpFarReach == 0) ? "CULL SAFE" : "CULL MISSES REACHABLE MOTORS");
            sum.append(cs); System.out.print(cs);
        }
        if (WeakBindSystem.ON) {   // two-stage capture ledger (per-motor counters, summed)
            pullDemand();
            long ws = WeakBindSystem.sumRow(e, 9), ne = WeakBindSystem.sumRow(e, 4), ns = WeakBindSystem.sumRow(e, 8);
            String wl = String.format(Locale.US, "WEAK BINDING: %s%n  mean weakly held heads = %.4f  (weak motor-steps / steps)   mean weak dwell = %.1f steps (%.2f us)   P(weak -> strong) = %.4f%n",
                    WeakBindSystem.stats(e), (double) ws / nSteps, ne > 0 ? (double) ws / ne : Double.NaN, ne > 0 ? (double) ws / ne * DT * 1e6 : Double.NaN,
                    ne > 0 ? (double) ns / ne : Double.NaN);
            sum.append(wl); System.out.print(wl);
        }
        if (RateBindSystem.ON) { pullDemand(); String rl = "RATE CAPTURE: " + RateBindSystem.describe(e) + String.format(Locale.US, "%n  %s%n", RateBindSystem.stats(e)); sum.append(rl); System.out.print(rl); }
        if (ReleaseDiag.ON) { pullDemand(); String rd = ReleaseDiag.report(e); sum.append(rd); System.out.print(rd); }
        if (BindLedger.ON) { pullDemand(); String bl = BindLedger.report(e, nSteps * DT); sum.append(bl); System.out.print(bl); }
        Files.writeString(Path.of(OUT, "summary.txt"), sum.toString());
        System.out.println();
        System.out.println("================================================================================");
        System.out.print(sum);
        System.out.printf(Locale.US, "viewer frames: %d (stride %d) -> %s%n", vizFrames, VIZ_STRIDE, vizDir);
        System.out.println("================================================================================");
        cp.shutdown();
    }

    static String classify(String stop, double fwd, double vfit, double avgB, long[] nbHist, int n,
                           int invalid, int solverFail) {
        if (invalid > 3 || solverFail > 3) return "G — NUMERICAL FAILURE";
        if (stop.equals("CATASTROPHIC_FORCE") || stop.equals("Z_ESCAPE") || stop.equals("NUMERICAL_FAILURE"))
            return "G — NUMERICAL FAILURE (" + stop + ")";
        if (stop.equals("LEFT_LAWN")) return "G — the filament left the lawn footprint; the assay cannot be interpreted";
        if (stop.equals("TARGET_REACHED")) return "A — STRONG GLIDE (+2.000 um reached in the expected polarity)";
        if (stop.equals("POLARITY_REVERSAL")) return "D — REVERSED (-2.000 um reached)";
        double zeroFrac = (double) nbHist[0] / n;
        if (avgB < 0.2 && zeroFrac > 0.9) return "F — RECRUITMENT-LIMITED (avgBound << 1, zero-bound intervals dominate)";
        if (fwd > 0.25 && vfit > 0) return "B — WEAK GLIDE (positive drift, did not reach 2 um in the horizon)";
        if (Math.abs(fwd) < 0.25) return avgB > 1.0
                ? "E — NONMOTILE / STALLED (adequate attachment, no sustained translation)"
                : "C — UNRESOLVED (net displacement comparable to Brownian wandering)";
        return "C — UNRESOLVED";
    }

    // ===================================================================================== small helpers
    static double[] centroid(TwoBodyConverterMotor.Glide2D G) {
        int n = G.nSeg; double x = 0, y = 0, z = 0;
        for (int s = 0; s < n; s++) { x += G.fil.coordX(s); y += G.fil.coordY(s); z += G.fil.coordZ(s); }
        return new double[]{ x/n, y/n, z/n };
    }
    static double[] polarity(TwoBodyConverterMotor.Glide2D G) {
        int n = G.nSeg; var f = G.fil;
        double h0 = 0.5*f.segLength.get(0), h1 = 0.5*f.segLength.get(n-1);
        double x = (f.coordX(n-1)+h1*f.uVecX(n-1)) - (f.coordX(0)-h0*f.uVecX(0));
        double y = (f.coordY(n-1)+h1*f.uVecY(n-1)) - (f.coordY(0)-h0*f.uVecY(0));
        double z = (f.coordZ(n-1)+h1*f.uVecZ(n-1)) - (f.coordZ(0)-h0*f.uVecZ(0));
        double L = Math.sqrt(x*x+y*y+z*z); if (L < 1e-12) return new double[]{1,0,0};
        return new double[]{ x/L, y/L, z/L };
    }
    static double contour(TwoBodyConverterMotor.Glide2D G) {
        double c = 0; for (int s = 0; s < G.nSeg; s++) c += G.fil.segLength.get(s); return c; }
    static double e2e(TwoBodyConverterMotor.Glide2D G) {
        int n = G.nSeg; var f = G.fil; double h0 = 0.5*f.segLength.get(0), h1 = 0.5*f.segLength.get(n-1);
        double x = (f.coordX(n-1)+h1*f.uVecX(n-1)) - (f.coordX(0)-h0*f.uVecX(0));
        double y = (f.coordY(n-1)+h1*f.uVecY(n-1)) - (f.coordY(0)-h0*f.uVecY(0));
        double z = (f.coordZ(n-1)+h1*f.uVecZ(n-1)) - (f.coordZ(0)-h0*f.uVecZ(0));
        return Math.sqrt(x*x+y*y+z*z);
    }
    static double bendDeg(TwoBodyConverterMotor.Glide2D G) {
        var f = G.fil; int n = G.nSeg; if (n < 2) return 0; double b = 0;
        for (int s = 0; s < n-1; s++) {
            double d = f.uVecX(s)*f.uVecX(s+1) + f.uVecY(s)*f.uVecY(s+1) + f.uVecZ(s)*f.uVecZ(s+1);
            b += Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, d))));
        }
        return b/(n-1);
    }
    static double angleDeg(TwoBodyConverterMotor.Glide2D G) {
        double[] p = polarity(G); return Math.toDegrees(Math.atan2(p[1], p[0])); }
    /**
     * Drain TornadoExecutionPlan.planResults — the unbounded-growth defect behind the 2026-08-22
     * OutOfMemoryError (GridScheduler.toString, ~3.5M steps into a 12 GB heap).
     *
     * execute() unconditionally builds a trace String and appends a TornadoExecutionResult to a PRIVATE
     * List that NO public API drains: clearProfiles() only reaches TornadoExecutor and measurably left
     * ~2.3 KB/step of growth (verified, 705->937 MB over 100k steps), and withoutProfiler() does nothing
     * because the trace is built regardless of profiler mode. Reflection is the only lever from outside
     * the API. Failures are swallowed deliberately: this is a memory hygiene measure, and a TornadoVM
     * version that renames or fixes the field must not break the physics run.
     */
    private static java.lang.reflect.Field PLAN_RESULTS;
    private static boolean planResultsUnavailable = false;
    static void drainPlanResults(TornadoExecutionPlan plan) {
        if (planResultsUnavailable) return;
        try {
            if (PLAN_RESULTS == null) {
                PLAN_RESULTS = TornadoExecutionPlan.class.getDeclaredField("planResults");
                PLAN_RESULTS.setAccessible(true);
            }
            Object v = PLAN_RESULTS.get(plan);
            if (v instanceof java.util.List<?> l) l.clear(); else planResultsUnavailable = true;
        } catch (Throwable ex) {
            planResultsUnavailable = true;
            System.err.println("  NOTE: cannot drain planResults (" + ex + ") - long GPU runs may OOM.");
        }
    }
    /**
     * Signed clearance, in um, between the filament's most off-axis point and the motor lawn's y edge.
     *
     * NEGATIVE means part of the filament has wandered OFF the motor strip and is binding nothing, which
     * silently mimics a decaying glide. This bit us on 2026-08-22: -maty 0.5 was chosen because binding
     * reach is only ~0.183 um, but that assumed the filament stays at y=0. It does not -- it diffuses
     * laterally AND yaws, and a few degrees of yaw throws a 2.1 um filament's ends ~0.16 um off axis.
     * Capture rate collapsed 1.01 -> 0.41 /ms exactly when the ends crossed the edge. Size MAT_Y from the
     * MEASURED wander (sqrt(2*D_y*T) + yaw), never from binding reach.
     */
    static boolean yWarned = false;
    static final java.util.TreeMap<String, long[]> KPROF_NS = new java.util.TreeMap<>();
    static long kpDev = 0, kpIn = 0, kpOut = 0, kpWall = 0;
    static TornadoExecutionResult kprofStep(TornadoExecutionPlan plan, int k) {
        long w0 = System.nanoTime();
        TornadoExecutionResult res = plan.withProfiler(ProfilerMode.SILENT).execute();
        TornadoProfilerResult pr = res.getProfilerResult();
        kpWall += System.nanoTime() - w0;
        String jl = pr.getProfileLog();
        if (k == 0) try { Files.writeString(Path.of(OUT, "kprof_sample.json"), jl == null ? "null" : jl); } catch (IOException ex) { }
        java.util.regex.Matcher mt = java.util.regex.Pattern.compile("\"(glide\\.[A-Za-z0-9_]+)\"").matcher(jl == null ? "" : jl);
        // getProfileLog() ACCUMULATES every execute since the plan was built, so read only the LAST record.
        int last = jl == null ? -1 : jl.lastIndexOf("\"TOTAL_TASK_GRAPH_TIME\"");
        String rec = last < 0 ? "" : jl.substring(last);
        mt = java.util.regex.Pattern.compile("\"(glide\\.[A-Za-z0-9_]+)\"").matcher(rec);
        java.util.HashSet<String> seen = new java.util.HashSet<>();
        while (mt.find()) {
            String nm = mt.group(1).substring(6);
            if (!seen.add(nm)) continue;
            long ns = ExplicitCompleteMatHarness.parseTaskNs(rec, "glide.", nm);
            KPROF_NS.computeIfAbsent(nm, x -> new long[1])[0] += ns;
        }
        kpDev += pr.getDeviceKernelTime(); kpIn += pr.getTotalBytesCopyIn(); kpOut += pr.getTotalBytesCopyOut();
        if (k == KPROF - 1) {
            plan.withoutProfiler();
            System.out.printf(Locale.US, "%n=== KERNEL PROFILE over %d steps: wall %.3f ms/step | device-kernel %.3f ms/step | bytes in %d out %d /step ===%n",
                    KPROF, kpWall / 1e6 / KPROF, kpDev / 1e6 / KPROF, kpIn / KPROF, kpOut / KPROF);
            KPROF_NS.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]))
                    .forEach(en -> System.out.printf(Locale.US, "  KPROF %-12s %8.3f ms/step%n", en.getKey(), en.getValue()[0] / 1e6 / KPROF));
            System.out.println();
        }
        plan.clearProfiles();
        return res;
    }
    // -leanreadback: the last execute's result, and a lazy pull of the UNDER_DEMAND buffers. Every host consumer of
    // non-per-step state (frameJson, writeState, writeMilestoneSnapshot, writeCoverage) calls pullDemand() first.
    static TornadoExecutionResult LAST_RES = null;
    static int LAST_T = -1, PULLED_T = -2;
    static void pullDemand() {
        if (!ExplicitCompleteMatHarness.GLIDE_LEAN || LAST_RES == null || PULLED_T == LAST_T) return;
        LAST_RES.transferToHost(ExplicitCompleteMatHarness.LEAN_DEMAND);
        PULLED_T = LAST_T;
    }
    /** Filament height (um): [0] mean segment-centre z, [1] lowest SURFACE point, [2] highest surface point,
     *  [3] end1 axis z (first segment), [4] end2 axis z (last segment), [5] tilt of end1->end2 from the plane (deg). */
    static double HEIGHT_BURN_S = 0.005, HEIGHT_BAND_LO_NM = 12, HEIGHT_BAND_HI_NM = 32;
    static double hPct(long[] h, long n, double q) {
        long acc = 0; for (int i = 0; i < h.length; i++) { acc += h[i]; if (acc >= q * n) return i + 0.5; } return Double.NaN;
    }
    /** Filament height block for the run summary. The band is where THIS motor glided in the 2026-10-28 clamp scan
     *  (d800, lawn02); it is a reminder to check height, not a model constant (-height-band lo,hi to change). */
    static String heightSummary(long[] h, long n, double s1, double s2, long nFloor, long nCeil, String cls) {
        if (n == 0) return String.format(Locale.US, "FILAMENT HEIGHT: no samples after %.4f s%n", HEIGHT_BURN_S);
        double m = s1 / n, sd = Math.sqrt(Math.max(0, s2 / n - m*m)), p50 = hPct(h, n, 0.5);
        double inBand = 0; for (int i = 0; i < h.length; i++) if (i + 0.5 >= HEIGHT_BAND_LO_NM && i + 0.5 < HEIGHT_BAND_HI_NM) inBand += h[i];
        String out = String.format(Locale.US,
            "FILAMENT HEIGHT (axis above lawn, t >= %.4f s, %d samples): p10/p50/p90 = %.1f / %.1f / %.1f nm  mean %.1f sd %.1f"
          + "  | in %.0f-%.0f nm band %.1f%%  floor contact %.1f%%  ceiling contact %.1f%%%n",
            HEIGHT_BURN_S, n, hPct(h, n, 0.1), p50, hPct(h, n, 0.9), m, sd, HEIGHT_BAND_LO_NM, HEIGHT_BAND_HI_NM,
            100.0 * inBand / n, 100.0 * nFloor / n, 100.0 * nCeil / n);
        if (p50 < HEIGHT_BAND_LO_NM || p50 >= HEIGHT_BAND_HI_NM)
            out += String.format(Locale.US, "HEIGHT WARNING: median height %.1f nm is outside the %.0f-%.0f nm band where this motor glided"
                + " (clamp scan 2026-10-28: glided at axis 15-29 nm, stalled at 37-44)%s%n", p50, HEIGHT_BAND_LO_NM, HEIGHT_BAND_HI_NM,
                cls.startsWith("E") ? " -- this stall may be height alone; check before explaining it" : "");
        if (nCeil > 0.01 * n)
            out += String.format(Locale.US, "HEIGHT WARNING: filament on the ceiling %.1f%% of the time -- the wall, not the motors, may be setting height%n",
                100.0 * nCeil / n);
        return out;
    }
    static void writeHeightHist(long[] h, long n) throws IOException {
        StringBuilder b = new StringBuilder(String.format(Locale.US, "# filament axis height above lawn, t >= %.4f s, %d samples%n# height_nm\tcount%n", HEIGHT_BURN_S, n));
        int last = 0; for (int i = 0; i < h.length; i++) if (h[i] > 0) last = i;
        for (int i = 0; i <= last; i++) b.append(i).append('\t').append(h[i]).append('\n');
        Files.writeString(Path.of(OUT, "height_hist.tsv"), b.toString());
    }
    static double[] filHeight(TwoBodyConverterMotor.Glide2D G) {
        var f = G.fil; int n = G.nSeg; double zc = 0, lo = 1e9, hi = -1e9, R = Constants.radius;
        for (int s = 0; s < n; s++) {
            double z = f.coord.get(2*n+s), uz = f.uVec.get(2*n+s), h = 0.5 * f.segLength.get(s);
            double rr = R * Math.sqrt(Math.max(0, 1 - uz*uz));
            zc += z;
            for (int sg = -1; sg <= 1; sg += 2) { double ze = z + sg*h*uz; lo = Math.min(lo, ze - rr); hi = Math.max(hi, ze + rr); }
        }
        double h0 = 0.5 * f.segLength.get(0), hn = 0.5 * f.segLength.get(n-1);
        double[] e1 = { f.coord.get(0) - h0*f.uVec.get(0), f.coord.get(n) - h0*f.uVec.get(n), f.coord.get(2*n) - h0*f.uVec.get(2*n) };
        double[] e2 = { f.coord.get(n-1) + hn*f.uVec.get(n-1), f.coord.get(2*n-1) + hn*f.uVec.get(2*n-1), f.coord.get(3*n-1) + hn*f.uVec.get(3*n-1) };
        double dx = e2[0]-e1[0], dy = e2[1]-e1[1], dz = e2[2]-e1[2];
        double tilt = Math.toDegrees(Math.atan2(dz, Math.sqrt(dx*dx + dy*dy)));
        return new double[]{ zc / n, lo, hi, e1[2], e2[2], tilt };
    }
    static double yMargin(TwoBodyConverterMotor.Glide2D G, double[] c) {
        double yaw = Math.toRadians(angleDeg(G));
        double endOff = Math.abs(c[1]) + 0.5 * e2e(G) * Math.abs(Math.sin(yaw));
        double margin = 0.5 * MY - endOff;
        if (margin < 0 && !yWarned) {
            yWarned = true;
            System.err.printf(Locale.US, "  WARNING: filament has reached the lawn y-edge (margin %.3f um, "
                + "maty=%.2f). Binding will decay because motors are ABSENT, not because the motor is failing. "
                + "Widen -maty.%n", margin, MY);
        }
        return margin;
    }
    static double dist(double[] a, double[] b) {
        return Math.sqrt(sq(a[0]-b[0]) + sq(a[1]-b[1]) + sq(a[2]-b[2])); }
    static double sq(double v) { return v*v; }
    /** helical azimuth class of motor m's bound site: 0 = lower, 1 = side, 2 = upper (against +eup). */
    static int azClass(TwoBodyConverterMotor.Glide2D G, int m, int bs, int nSeg) {
        var f = G.fil; double a = G.mot.bindAzim.get(m), ca = Math.cos(a), sa = Math.sin(a);
        double ux = f.uVec.get(bs), uy = f.uVec.get(nSeg+bs), uz = f.uVec.get(2*nSeg+bs);
        double yx = f.yVec.get(bs), yy = f.yVec.get(nSeg+bs), yz = f.yVec.get(2*nSeg+bs);
        double zx = uy*yz-uz*yy, zy = uz*yx-ux*yz, zz = ux*yy-uy*yx;
        double nx = ca*yx + sa*zx, ny = ca*yy + sa*zy, nz = ca*yz + sa*zz;
        double d = nx*G.eup[0] + ny*G.eup[1] + nz*G.eup[2];
        return d > 0.5 ? 2 : (d < -0.5 ? 0 : 1);
    }
    /** shortest distance (nm) from an arbitrary point to the live filament axis (clamped to each segment). */
    static double pointToFilNm(TwoBodyConverterMotor.Glide2D G, double px, double py, double pz) {
        var f = G.fil; double best = 1e9;
        for (int s = 0; s < G.nSeg; s++) {
            double half = 0.5*f.segLength.get(s);
            double dx = px - f.coordX(s), dy = py - f.coordY(s), dz = pz - f.coordZ(s);
            double ux = f.uVecX(s), uy = f.uVecY(s), uz = f.uVecZ(s);
            double foot = dx*ux + dy*uy + dz*uz;
            foot = foot < -half ? -half : (foot > half ? half : foot);
            double qx = dx - foot*ux, qy = dy - foot*uy, qz = dz - foot*uz;
            best = Math.min(best, Math.sqrt(qx*qx + qy*qy + qz*qz));
        }
        return best * 1e3;
    }
    static void dumpMotors() {
        var G = scene(SEED, DENS, MX, MY);
        var e = ExplicitCompleteMatHarness.packExMat(G, 1);
        int N = e.N, M = e.M;
        System.out.println("motor\tEx_um\tEy_um\tEz_nm\tPx_um\tPy_um\tPz_nm\tbhat_x\tbhat_y\tS2dir_x\tS2dir_y\tS2_elev_deg\tsiteX_um\tsiteY_um");
        for (String tok : DUMP_MOTORS.split(",")) {
            int m = Integer.parseInt(tok.trim());
            double Ex = e.frame.get(9 * N + m), Ey = e.frame.get(10 * N + m), Ez = e.frame.get(11 * N + m);
            double Px = e.nodes.get((3 * M) * N + m), Py = e.nodes.get((3 * M + 1) * N + m), Pz = e.nodes.get((3 * M + 2) * N + m);
            double dx = Px - Ex, dy = Py - Ey, dz = Pz - Ez, dh = Math.sqrt(dx * dx + dy * dy);
            System.out.printf(Locale.US, "%d\t%.5f\t%.5f\t%.2f\t%.5f\t%.5f\t%.2f\t%.3f\t%.3f\t%.3f\t%.3f\t%.1f\t%.5f\t%.5f%n",
                m, Ex, Ey, Ez * 1e3, Px, Py, Pz * 1e3, e.frame.get(m), e.frame.get(N + m), dx / dh, dy / dh,
                Math.toDegrees(Math.atan2(dz, dh)), G.siteX[m], G.siteY[m]);
        }
    }
    static void episodes(TwoBodyConverterMotor.Glide2D G, ExplicitCompleteMatHarness.ExMat e, int t) throws IOException {
        int N = e.N, nSeg = e.nSeg, M = e.M;
        if (epOn == null) {
            epT0 = new double[N]; epSumF12 = new double[N]; epSumF = new double[N]; epSumF0 = new double[N]; epSumF2 = new double[N]; epSumF3 = new double[N];
            epCosStroke = new double[N]; epCosS2 = new double[N]; epExtB = new double[N]; epTPi = new double[N]; epIW = new double[N]; epGeo = new double[4 * N]; epExt2 = new double[N]; epExt3 = new double[N]; epNE2 = new int[N]; epNE3 = new int[N]; epN = new int[N]; epN0 = new int[N]; epN2 = new int[N]; epN3 = new int[N];
            epOn = new boolean[N];
            epJ0 = new double[N]; epJ2 = new double[N]; epJ3 = new double[N]; epJW = new double[N];
            epSite = new int[N]; epTel = new double[5 * N];
        }
        Path p = Path.of(OUT, "episodes.tsv");
        if (!Files.exists(p)) Files.writeString(p, "motor\tt_bind_s\tdur_s\tmeanF_pN\tmeanForceDotFil_pN\tmeanF_ADPPi_pN\tmeanF_ADP_pN\tmeanF_rigor_pN\tfrac_ADPPi\tfrac_ADP\tfrac_rigor\tcos_stroke\tcos_S2\tcensored\ts2_ext_bind\ts2_ext_ADPPi\ts2_ext_ADP\tI_ADPPi_pNus\tI_ADPearly_pNus\tI_ADPlate_pNus\tI_rigor_pNus\tbase_perp_h_nm\tbase_perp_z_nm\tbase_ax_nm\ts2_elev_deg\tJ_ADPPi_pNnmus\tJ_ADPearly_pNnmus\tJ_ADPlate_pNnmus\tJ_rigor_pNnmus\tsite_id\tsite_az_deg\tbase_az_deg\tmismatch_deg\txi_nm\troll_rad\n");
        StringBuilder out = new StringBuilder();
        boolean pulled = false;
        for (int m = 0; m < N; m++) {
            int bs = G.mot.boundSeg.get(m);
            if (bs >= 0) {
                if (!epOn[m]) {   // new episode: orientation at binding
                    if (!pulled) { pullDemand(); pulled = true; }
                    epOn[m] = true; epT0[m] = t * DT; epSumF[m] = epSumF0[m] = epSumF2[m] = epSumF3[m] = epSumF12[m] = 0; epN[m] = epN0[m] = epN2[m] = epN3[m] = 0;
                    epJ0[m] = epJ2[m] = epJ3[m] = epJW[m] = 0;
                    double ux = G.fil.uVec.get(bs), uy = G.fil.uVec.get(nSeg + bs), uz = G.fil.uVec.get(2 * nSeg + bs);
                    epCosStroke[m] = e.frame.get(m) * ux + e.frame.get(N + m) * uy + e.frame.get(2 * N + m) * uz;
                    double cx = e.nodes.get((3 * M) * N + m) - e.nodes.get(m), cy = e.nodes.get((3 * M + 1) * N + m) - e.nodes.get(N + m);
                    double cl = Math.sqrt(cx * cx + cy * cy), ul = Math.sqrt(ux * ux + uy * uy);
                    epCosS2[m] = (cl > 1e-12 && ul > 1e-12) ? (cx * ux + cy * uy) / (cl * ul) : 0.0;
                    epExtB[m] = s2Ext(e, m); epExt2[m] = epExt3[m] = 0; epNE2[m] = epNE3[m] = 0;
                    epTPi[m] = -1; epIW[m] = 0;
                    {   // 2026-10-27 geometry at binding: base E (node 0) relative to the bound segment axis; S2 chord elevation
                        double ex = e.nodes.get(m), ey = e.nodes.get(N + m), ez = e.nodes.get(2 * N + m);
                        double dx = ex - G.fil.coord.get(bs), dy = ey - G.fil.coord.get(nSeg + bs), dz = ez - G.fil.coord.get(2 * nSeg + bs);
                        double sa = dx * ux + dy * uy + dz * uz, px = dx - sa * ux, py = dy - sa * uy, pz = dz - sa * uz;
                        double Pz = e.nodes.get((3 * M + 2) * N + m);
                        double sP = (e.nodes.get((3 * M) * N + m) - ex) * ux + (e.nodes.get((3 * M + 1) * N + m) - ey) * uy + (Pz - ez) * uz;
                        epGeo[4 * m] = Math.sqrt(px * px + py * py) * 1e3; epGeo[4 * m + 1] = -pz * 1e3; epGeo[4 * m + 2] = sP * 1e3;
                        epGeo[4 * m + 3] = Math.toDegrees(Math.atan2(Pz - ez, cl));
                        attachTelemetry(G, e, m, bs, px, py, pz, ex, ey, ez);
                    }
                }
                // PUSH = the bond's force ON THE FILAMENT along the pointed (glide) direction, from the seg-side reaction
                // (bondData 6..8, the force the filament actually receives; the trajectory's fax columns use the same).
                // For the triad bond this equals slot 12 (forceDotFil, head-side F . u) exactly; logged separately as a check.
                double ux0 = G.fil.uVec.get(bs), uy0 = G.fil.uVec.get(nSeg + bs), uz0 = G.fil.uVec.get(2 * nSeg + bs);
                double F = -(G.bondData.get(13 * m + 6) * ux0 + G.bondData.get(13 * m + 7) * uy0 + G.bondData.get(13 * m + 8) * uz0) * 1e12;
                epSumF12[m] += G.bondData.get(13 * m + 12) * 1e12;
                int nuc = G.mot.nucleotideState.get(m);
                {   // axial roll torque of this bond on its segment (+ = right-hand about barbed = LEFT-handed twirl here)
                    double J = G.bondData.get(13 * m + 9) * ux0 + G.bondData.get(13 * m + 10) * uy0 + G.bondData.get(13 * m + 11) * uz0;
                    if (nuc == MotorStore.NUC_ADPPI) epJ2[m] += J;
                    else if (nuc == MotorStore.NUC_ADP) { epJ3[m] += J; if (epTPi[m] < 0 || t * DT - epTPi[m] < EP_WIN) epJW[m] += J; }
                    else epJ0[m] += J;
                }
                epSumF[m] += F; epN[m]++;
                if (nuc == MotorStore.NUC_NONE || nuc == MotorStore.NUC_ADP) {
                    if (!pulled) { pullDemand(); pulled = true; }
                    double sx = (e.nodes.get((3 * M) * N + m) - e.frame.get(9 * N + m)) * ux0 + (e.nodes.get((3 * M + 1) * N + m) - e.frame.get(10 * N + m)) * uy0
                              + (e.nodes.get((3 * M + 2) * N + m) - e.frame.get(11 * N + m)) * uz0;
                    int b = (int) Math.floor((-sx * 1e3 - TC_LO) / TC_W);
                    if (b >= 0 && b < TC_BINS) { if (nuc == MotorStore.NUC_NONE) { tcSumF[b] += F; tcN[b]++; } else { tcSumF3[b] += F; tcN3[b]++; } }
                }
                if (nuc == MotorStore.NUC_ADPPI || nuc == MotorStore.NUC_ADP) {   // S2 extension (3D chord / contour) while bound
                    if (!pulled) { pullDemand(); pulled = true; }
                    double x = s2Ext(e, m); if (nuc == MotorStore.NUC_ADPPI) { epExt2[m] += x; epNE2[m]++; } else { epExt3[m] += x; epNE3[m]++; }
                }
                if (nuc == MotorStore.NUC_ADPPI) { epSumF2[m] += F; epN2[m]++; }
                else if (nuc == MotorStore.NUC_ADP) { epSumF3[m] += F; epN3[m]++; if (epTPi[m] < 0) epTPi[m] = t * DT; if (t * DT - epTPi[m] < EP_WIN) epIW[m] += F; }
                else { epSumF0[m] += F; epN0[m]++; }
            } else if (epOn[m]) {
                epOn[m] = false;
                epRow(out, m, t * DT - epT0[m], 0);
            }
        }
        if (out.length() > 0) Files.writeString(p, out.toString(), java.nio.file.StandardOpenOption.APPEND);
        if ((t / EPISODES) % 250 == 0) tetherCurveWrite();
    }
    static void epRow(StringBuilder out, int m, double dur, int censored) {
        int n = Math.max(1, epN[m]);
        out.append(String.format(Locale.US, "%d\t%.6f\t%.6f\t%.4f\t%.4f\t%s\t%s\t%s\t%.4f\t%.4f\t%.4f\t%.4f\t%.4f\t%d\t%.4f\t%s\t%s%n",
                m, epT0[m], dur, epSumF[m] / n, epSumF12[m] / n,
                epN2[m] > 0 ? String.format(Locale.US, "%.4f", epSumF2[m] / epN2[m]) : "NA",
                epN3[m] > 0 ? String.format(Locale.US, "%.4f", epSumF3[m] / epN3[m]) : "NA",
                epN0[m] > 0 ? String.format(Locale.US, "%.4f", epSumF0[m] / epN0[m]) : "NA",
                (double) epN2[m] / n, (double) epN3[m] / n, (double) epN0[m] / n, epCosStroke[m], epCosS2[m], censored, epExtB[m],
                epNE2[m] > 0 ? String.format(Locale.US, "%.4f", epExt2[m] / epNE2[m]) : "NA", epNE3[m] > 0 ? String.format(Locale.US, "%.4f", epExt3[m] / epNE3[m]) : "NA"));
        double h = EPISODES * DT * 1e6;   // pN.us per sample
        out.setLength(out.length() - System.lineSeparator().length());
        out.append(String.format(Locale.US, "\t%.2f\t%.2f\t%.2f\t%.2f\t%.2f\t%.2f\t%.2f\t%.2f\t%.2f\t%.2f\t%.2f\t%.2f%n", epSumF2[m] * h, epIW[m] * h, (epSumF3[m] - epIW[m]) * h, epSumF0[m] * h,
                epGeo[4 * m], epGeo[4 * m + 1], epGeo[4 * m + 2], epGeo[4 * m + 3],
                epJ2[m] * h * 1e21, epJW[m] * h * 1e21, (epJ3[m] - epJW[m]) * h * 1e21, epJ0[m] * h * 1e21));
        out.setLength(out.length() - System.lineSeparator().length());
        out.append(String.format(Locale.US, "\t%d\t%.3f\t%.3f\t%.3f\t%.3f\t%.5f%n", epSite[m], epTel[5 * m], epTel[5 * m + 1],
                epTel[5 * m + 2], epTel[5 * m + 3], epTel[5 * m + 4]));
    }
    /** Attachment telemetry (output only; reads host arrays already used by azClass and the episode geometry block).
     *  (px,py,pz) = base E minus the segment centre with its axial part removed (um); (ex,ey,ez) = base E (um). */
    static void attachTelemetry(TwoBodyConverterMotor.Glide2D G, ExplicitCompleteMatHarness.ExMat e, int m, int bs,
                                double px, double py, double pz, double ex, double ey, double ez) {
        var f = G.fil; int nSeg = G.nSeg;
        double ux = f.uVec.get(bs), uy = f.uVec.get(nSeg+bs), uz = f.uVec.get(2*nSeg+bs);
        double yx = f.yVec.get(bs), yy = f.yVec.get(nSeg+bs), yz = f.yVec.get(2*nSeg+bs);
        double zx = uy*yz-uz*yy, zy = uz*yx-ux*yz, zz = ux*yy-uy*yx;
        double a = G.mot.bindAzim.get(m), ca = Math.cos(a), sa = Math.sin(a);
        double nx = ca*yx + sa*zx, ny = ca*yy + sa*zy, nz = ca*yz + sa*zz;          // site outward normal
        double dux = -G.eup[0], duy = -G.eup[1], duz = -G.eup[2];                    // lawn-facing direction ...
        double dd = dux*ux + duy*uy + duz*uz; dux -= dd*ux; duy -= dd*uy; duz -= dd*uz; // ... perpendicular to the axis
        double dl = Math.sqrt(dux*dux + duy*duy + duz*duz); dux /= dl; duy /= dl; duz /= dl;
        double sx = uy*duz-uz*duy, sy = uz*dux-ux*duz, sz = ux*duy-uy*dux;            // u x down: + = right-hand about u
        double siteAz = Math.atan2(nx*sx + ny*sy + nz*sz, nx*dux + ny*duy + nz*duz);
        double baseAz = Math.atan2(px*sx + py*sy + pz*sz, px*dux + py*duy + pz*duz);
        double mis = siteAz - baseAz; mis = Math.atan2(Math.sin(mis), Math.cos(mis));
        double half = 0.5 * f.segLength.get(bs), foot = G.mot.bindArc.get(m) - half;    // site axial offset from seg centre
        double baseAx = (ex - f.coord.get(bs))*ux + (ey - f.coord.get(nSeg+bs))*uy + (ez - f.coord.get(2*nSeg+bs))*uz;
        epSite[m] = e.bindSite.get(m);
        epTel[5*m] = Math.toDegrees(siteAz); epTel[5*m+1] = Math.toDegrees(baseAz); epTel[5*m+2] = Math.toDegrees(mis);
        epTel[5*m+3] = (foot - baseAx) * 1e3; epTel[5*m+4] = EP_ROLL_NOW;
    }
    /** One spikes.tsv row for motor m at step t (output only; pulls the lean demand buffers like the episode log does). */
    static void spikeRow(TwoBodyConverterMotor.Glide2D G, ExplicitCompleteMatHarness.ExMat e, int t, int m, String kind, int ageM, int nb,
                         double[] F, double[] Fp, int[] seg, int[] segP, int[] site, int[] siteP, float[] arc, float[] arcP) throws IOException {
        pullDemand();
        int N = e.N, M = e.M, nSeg = e.nSeg, bs = G.mot.boundSeg.get(m);
        Path p = Path.of(OUT, "spikes.tsv");
        if (!Files.exists(p)) Files.writeString(p, "step\tt_s\tkind\tmotor\tnuc\tage_steps\tnb\tF_pN\tF_prev_pN\tF_ax_pN\tF_perp_pN"
                + "\tseg\tseg_prev\tsite\tsite_prev\tarc_nm\tarc_prev_nm\tsegLen_nm\ts2_ext\ts2_strain_max\ts2_axial_max_pN"
                + "\ts2_lowest_free_node_nm\tfil_floor_clear_nm\tfil_ceil_clear_nm\n");
        double fa = Double.NaN, fp = Double.NaN, sl = Double.NaN;
        if (bs >= 0) {
            int d = m * 13; double fx = G.bondData.get(d+6), fy = G.bondData.get(d+7), fz = G.bondData.get(d+8);
            double ux = G.fil.uVec.get(bs), uy = G.fil.uVec.get(nSeg + bs), uz = G.fil.uVec.get(2 * nSeg + bs);
            double ax = fx * ux + fy * uy + fz * uz; fa = ax * 1e12;
            fp = Math.sqrt(Math.max(0, fx*fx + fy*fy + fz*fz - ax*ax)) * 1e12; sl = G.fil.segLength.get(bs) * 1e3;
        }
        double ks = e.params.get(11 * N + m), l0 = e.params.get(12 * N + m), floorZ = e.params.get(14 * N + m);
        double strainMax = 0, minZ = Double.POSITIVE_INFINITY;
        for (int k = 0; k < M; k++) {
            double dx = e.nodes.get((3 * k + 3) * N + m) - e.nodes.get((3 * k) * N + m), dy = e.nodes.get((3 * k + 4) * N + m) - e.nodes.get((3 * k + 1) * N + m),
                   dz = e.nodes.get((3 * k + 5) * N + m) - e.nodes.get((3 * k + 2) * N + m);
            double st = l0 > 0 ? (Math.sqrt(dx*dx + dy*dy + dz*dz) - l0) / l0 : 0;
            if (Math.abs(st) > Math.abs(strainMax)) strainMax = st;
        }
        for (int k = 1; k <= M; k++) minZ = Math.min(minZ, e.nodes.get((3 * k + 2) * N + m));   // base node 0 sits on the floor
        double[] hz = filHeight(G); double fl = Double.NaN, ce = Double.NaN;
        if (ExplicitCompleteMatHarness.zSlabOn() && !Double.isNaN(ExplicitCompleteMatHarness.Z_LAWN_UM)) {
            fl = (hz[1] - (ExplicitCompleteMatHarness.Z_LAWN_UM + ExplicitCompleteMatHarness.Z_SLAB_LO_NM * 1e-3)) * 1e3;
            ce = ((ExplicitCompleteMatHarness.Z_LAWN_UM + ExplicitCompleteMatHarness.Z_SLAB_HI_NM * 1e-3) - hz[2]) * 1e3;
        }
        Files.writeString(p, String.format(Locale.US,
                "%d\t%.7f\t%s\t%d\t%d\t%d\t%d\t%.2f\t%.2f\t%.2f\t%.2f\t%d\t%d\t%d\t%d\t%.2f\t%.2f\t%.2f\t%.4f\t%.5f\t%.2f\t%.2f\t%.2f\t%.2f%n",
                t, t * DT, kind, m, G.mot.nucleotideState.get(m), ageM, nb, F[m], Fp[m], fa, fp,
                seg[m], segP[m], site[m], siteP[m], arc[m] * 1e3, arcP[m] * 1e3, sl,
                s2Ext(e, m), strainMax, strainMax * l0 * 1e-6 * ks * 1e12, (minZ - floorZ) * 1e3, fl, ce),
                java.nio.file.StandardOpenOption.APPEND);
    }
    /** S2 extension of motor m: 3D end-to-end (base node 0 -> pivot node M) over the contour (sum of node-to-node lengths). */
    static double s2Ext(ExplicitCompleteMatHarness.ExMat e, int m) {
        int N = e.N, M = e.M; double L = 0;
        for (int k = 0; k < M; k++) {
            double dx = e.nodes.get((3 * k + 3) * N + m) - e.nodes.get((3 * k) * N + m), dy = e.nodes.get((3 * k + 4) * N + m) - e.nodes.get((3 * k + 1) * N + m),
                   dz = e.nodes.get((3 * k + 5) * N + m) - e.nodes.get((3 * k + 2) * N + m);
            L += Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
        double cx = e.nodes.get((3 * M) * N + m) - e.nodes.get(m), cy = e.nodes.get((3 * M + 1) * N + m) - e.nodes.get(N + m), cz = e.nodes.get((3 * M + 2) * N + m) - e.nodes.get(2 * N + m);
        return L > 0 ? Math.sqrt(cx * cx + cy * cy + cz * cz) / L : 0;
    }
    static void episodesFlush(double tEnd) throws IOException {   // still-bound episodes at the end of the run (right-censored)
        if (epOn == null) return;
        StringBuilder out = new StringBuilder();
        for (int m = 0; m < epOn.length; m++) if (epOn[m]) epRow(out, m, tEnd - epT0[m], 1);
        if (out.length() > 0) Files.writeString(Path.of(OUT, "episodes.tsv"), out.toString(), java.nio.file.StandardOpenOption.APPEND);
        tetherCurveWrite();
    }
    static void tetherCurveWrite() throws IOException {
        StringBuilder tc = new StringBuilder("s_glide_nm\tn_rigor\tmeanF_rigor_pN\tn_ADP\tmeanF_ADP_pN\n");
        for (int b = 0; b < TC_BINS; b++)
            tc.append(String.format(Locale.US, "%.1f\t%d\t%s\t%d\t%s%n", TC_LO + (b + 0.5) * TC_W, tcN[b],
                    tcN[b] > 0 ? String.format(Locale.US, "%.4f", tcSumF[b] / tcN[b]) : "NA", tcN3[b],
                    tcN3[b] > 0 ? String.format(Locale.US, "%.4f", tcSumF3[b] / tcN3[b]) : "NA"));
        Files.writeString(Path.of(OUT, "tether_curve.tsv"), tc.toString());
    }
    // LAWN HEAD-HEIGHT RECORDER (2026-10-28). Every motor's head centre, S2 pivot and lever end height above its own S2
    // anchor, from the canonical state (outGeom + nodes). Only meaningful with the cull OFF (-cull-queryr huge), else
    // culled motors are frozen at their initial pose. Writes lawn_heights.tsv (percentiles per sample) and, after the
    // burn-in, accumulates 1-nm histograms written to lawn_hist.tsv at the end.
    static int LAWN_HIST = 0, LAWN_HIST_BURN = 0;
    static long[] lhHead, lhPiv, lhElev, lhLev; static long lhBad = 0, lhN = 0;
    static void lawnHist(TwoBodyConverterMotor.Glide2D G, ExplicitCompleteMatHarness.ExMat e, int t, boolean last) throws IOException {
        pullDemand();
        int N = e.N, M = e.M;
        if (lhHead == null) { lhHead = new long[200]; lhPiv = new long[200]; lhElev = new long[91]; lhLev = new long[41]; }
        double[] hz = new double[N], pz = new double[N]; int n = 0, nAct = 0, bound = 0;
        for (int m = 0; m < N; m++) {
            if (e.active.get(m) != 0) nAct++;
            if (G.mot.boundSeg.get(m) >= 0) bound++;
            double Ax = e.nodes.get(m), Ay = e.nodes.get(N+m), Az = e.nodes.get(2*N+m);
            double Px = e.nodes.get((3*M)*N+m), Py = e.nodes.get((3*M+1)*N+m), Pz = e.nodes.get((3*M+2)*N+m);
            double Hx = e.outGeom.get(3*N+m), Hy = e.outGeom.get(4*N+m), Hz = e.outGeom.get(5*N+m);
            double dh = Math.sqrt((Hx-Px)*(Hx-Px) + (Hy-Py)*(Hy-Py) + (Hz-Pz)*(Hz-Pz));
            if (!(dh > 1e-4 && dh < 0.04)) { if (t > LAWN_HIST_BURN) lhBad++; continue; }
            double h = (Hz - Az) * 1e3, pv = (Pz - Az) * 1e3;
            hz[n] = h; pz[n] = pv; n++;
            if (t > LAWN_HIST_BURN) {
                lhN++;
                lhHead[(int) Math.max(0, Math.min(199, Math.floor(h + 20)))]++;
                lhPiv[(int) Math.max(0, Math.min(199, Math.floor(pv + 20)))]++;
                double ch = Math.hypot(Px-Ax, Py-Ay); double el = Math.toDegrees(Math.atan2(Pz-Az, ch));
                lhElev[(int) Math.max(0, Math.min(90, Math.floor(el)))]++;
                double lz = (Hz - Pz) / dh;                  // lever+head direction, vertical component
                lhLev[(int) Math.max(0, Math.min(40, Math.floor((lz + 1) * 20)))]++;
            }
        }
        double[] a = java.util.Arrays.copyOf(hz, n), b2 = java.util.Arrays.copyOf(pz, n);
        java.util.Arrays.sort(a); java.util.Arrays.sort(b2);
        java.nio.file.Path f = java.nio.file.Paths.get(OUT, "lawn_heights.tsv");
        if (!java.nio.file.Files.exists(f)) java.nio.file.Files.writeString(f, "step\tt_s\tn\tactive\tbound\thead_p10\thead_p50\thead_p90\thead_mean\tpivot_p10\tpivot_p50\tpivot_p90\n");
        double mean = 0; for (double v : a) mean += v; mean /= Math.max(1, n);
        java.nio.file.Files.writeString(f, String.format(Locale.US, "%d\t%.6g\t%d\t%d\t%d\t%.2f\t%.2f\t%.2f\t%.2f\t%.2f\t%.2f\t%.2f%n",
                t, t*DT, n, nAct, bound, pct(a,0.1), pct(a,0.5), pct(a,0.9), mean, pct(b2,0.1), pct(b2,0.5), pct(b2,0.9)),
                java.nio.file.StandardOpenOption.APPEND);
        if (last && lhN > 0) {
            StringBuilder sb = new StringBuilder("# samples " + lhN + " (after burn-in step " + LAWN_HIST_BURN + "), rejected " + lhBad + "\n");
            sb.append("# height_nm\thead\tpivot\n");
            for (int k = 0; k < 200; k++) sb.append(k - 20).append('\t').append(lhHead[k]).append('\t').append(lhPiv[k]).append('\n');
            sb.append("# s2_chord_elev_deg\tcount\n");
            for (int k = 0; k <= 90; k++) sb.append("E\t").append(k).append('\t').append(lhElev[k]).append('\n');
            sb.append("# lever_dir_z_bin(-1..1 step 0.05)\tcount\n");
            for (int k = 0; k <= 40; k++) sb.append("L\t").append(String.format(Locale.US, "%.2f", k*0.05 - 1)).append('\t').append(lhLev[k]).append('\n');
            java.nio.file.Files.writeString(java.nio.file.Paths.get(OUT, "lawn_hist.tsv"), sb.toString());
        }
    }
    static double pct(double[] s, double q) { return s.length == 0 ? Double.NaN : s[(int) Math.min(s.length - 1, Math.floor(q * s.length))]; }
    static void cullProbe(TwoBodyConverterMotor.Glide2D G, ExplicitCompleteMatHarness.ExMat e, int t) throws IOException {
        pullDemand();
        int N = e.N; double qr = G.queryR * 1e3, reach = Constants.radius * 1e3 + e.sbP.get(0);
        if (cpWasBound == null) { cpWasBound = new boolean[N]; for (int m = 0; m < N; m++) cpWasBound[m] = G.mot.boundSeg.get(m) >= 0; }
        long nb = 0, nbFar = 0, far = 0, farReach = 0, far10 = 0; double maxSite = 0, minHead = 1e9;
        for (int m = 0; m < N; m++) {
            boolean b = G.mot.boundSeg.get(m) >= 0;
            double sd = siteToFilNm(G, m);
            if (b && !cpWasBound[m]) { nb++; maxSite = Math.max(maxSite, sd); if (sd > qr) nbFar++; }
            if (!b && sd > qr) {
                far++;
                double hd = pointToFilNm(G, e.outGeom.get(6*N+m), e.outGeom.get(7*N+m), e.outGeom.get(8*N+m));
                minHead = Math.min(minHead, hd);
                if (hd < reach) farReach++;
                if (hd < 10.0) far10++;
            }
            cpWasBound[m] = b;
        }
        cpNewBinds += nb; cpNewBeyond += nbFar; cpFarSamples += far; cpFarReach += farReach; cpFar10 += far10;
        cpMaxNewSite = Math.max(cpMaxNewSite, maxSite); cpMinFarHead = Math.min(cpMinFarHead, minHead);
        Path p = Path.of(OUT, "cullprobe.tsv");
        if (!Files.exists(p)) Files.writeString(p, "step\tt_s\tnew_binds\tnew_binds_site_beyond_queryR\tmax_new_bind_site_nm\tfar_unbound\tfar_head_within_reach\tfar_head_within_10nm\tmin_far_head_nm\n");
        Files.writeString(p, String.format(Locale.US, "%d\t%.6f\t%d\t%d\t%.2f\t%d\t%d\t%d\t%.2f%n", t, t*DT, nb, nbFar, maxSite, far, farReach, far10, minHead),
                java.nio.file.StandardOpenOption.APPEND);
    }
    static double[] swivelAzimuths(ExplicitCompleteMatHarness.ExMat e) {
        double[] a = new double[e.N];
        for (int m = 0; m < e.N; m++) a[m] = Math.atan2(e.frame.get(e.N + m), e.frame.get(m));
        return a;
    }
    static double siteToFilNm(TwoBodyConverterMotor.Glide2D G, int m) {
        double best = 1e9;
        for (int s = 0; s < G.nSeg; s++) best = Math.min(best, Math.sqrt(TwoBodyConverterMotor.siteSegDist2(G, m, s)));
        return best * 1e3;
    }
    static void writeCoverage(String rel, TwoBodyConverterMotor.Glide2D G, ExplicitCompleteMatHarness.ExMat e) {
        pullDemand();
        int[] per = perSegCandidates(G, e);
        StringBuilder cov = new StringBuilder("seg\tcandidates\tcx\tcy\tcz\n");
        for (int s = 0; s < G.nSeg; s++)
            cov.append(String.format(Locale.US, "%d\t%d\t%.5f\t%.5f\t%.5f%n", s, per[s],
                    G.fil.coordX(s), G.fil.coordY(s), G.fil.coordZ(s)));
        write(rel, cov.toString());
    }
    static int[] perSegCandidates(TwoBodyConverterMotor.Glide2D G, ExplicitCompleteMatHarness.ExMat e) {
        int[] per = new int[G.nSeg]; double R2 = G.queryR * G.queryR;
        for (int m = 0; m < G.N; m++) for (int s = 0; s < G.nSeg; s++)
            if (TwoBodyConverterMotor.siteSegDist2(G, m, s) <= R2) per[s]++;
        return per;
    }
    static double maxAbsDiff(DoubleArray a, DoubleArray b) {
        double d = 0; for (int i = 0; i < a.getSize(); i++) d = Math.max(d, Math.abs(a.get(i) - b.get(i))); return d; }
    static double maxAbsDiff(FloatArray a, FloatArray b) {
        double d = 0; for (int i = 0; i < a.getSize(); i++) d = Math.max(d, Math.abs(a.get(i) - b.get(i))); return d; }
    static double lsSlope(long n, double sT, double sT2, double sX, double sTX) {
        if (n < 3) return 0; double den = n*sT2 - sT*sT; return Math.abs(den) < 1e-30 ? 0 : (n*sTX - sT*sX)/den; }
    static double slope(ArrayDeque<double[]> w) {
        if (w.size() < 3) return 0; double sT=0,sT2=0,sX=0,sTX=0; long n=0;
        for (double[] p : w) { sT+=p[0]; sT2+=p[0]*p[0]; sX+=p[1]; sTX+=p[0]*p[1]; n++; }
        return lsSlope(n, sT, sT2, sX, sTX);
    }

    // ============================================================================ persistence / reporting
    static void writeRunConfig(TwoBodyConverterMotor.Glide2D G, ExplicitCompleteMatHarness.ExMat e,
                               double[] c0, double[] fwd, double[] pol0) {
        String j = String.format(Locale.US,
                "{\n  \"assay\": \"site-normal long gliding\",\n  \"runner\": \""
              + (GPU_MODE ? "GPU device-resident EXPERIMENTAL site-normal graph (-gpu; bound-branch CPU/GPU gate not green)"
                          : "CPU sequential (site-normal has no validated device path)") + "\",\n"
              + "  \"atp_uM\": " + (ChiralSiteHarness.ATP_UM < 0 ? "null" : String.format(Locale.US, "%.6g", ChiralSiteHarness.ATP_UM))
              + String.format(Locale.US, ",\n  \"atpOn_per_s_as_built\": %.6g,\n", (double) G.mot.nucParams.get(1))
              + "  \"rigor_rupture\": " + (ExplicitCompleteMatHarness.RIGOR_ON ? "\"mode1\"" : "\"off\"")
              + String.format(Locale.US, ",\n  \"rigorParams0_as_built\": %.6g,\n", (double) G.mot.rigorParams.get(0))
              + "  \"seed\": %d,\n  \"max_steps\": %d,\n  \"dt_s\": %.6e,\n  \"eta_Pa_s\": %.6g,\n"
              + "  \"mat_x_um\": %.4f,\n  \"mat_y_um\": %.4f,\n  \"density_heads_per_um2\": %.1f,\n  \"n_motors\": %d,\n"
              + "  \"fil_segments\": %d,\n  \"contour_um\": %.6f,\n  \"beam_nodes_M\": %d,\n  \"queryR_nm\": %.3f,\n"
              + "  \"cull\": \"per-segment UNION (MatSoaSlice.matCull)\",\n  \"s2_workers\": %d,\n"
              + "  \"site_normal_bind\": true,\n  \"head_tilt_3d\": true,\n  \"g6_retired\": true,\n  \"g2_retired\": true,\n"
              + "  \"site_lattice\": \"" + latticeDesc()
              + "\",\n  \"s2dir_gate_deg\": " + (S2DIR_GATE_CLI >= 0 ? String.valueOf(S2DIR_GATE_CLI) : "null")
              + ",\n  \"s2_len_nm\": " + (S2_LEN_NM_CLI > 0 ? String.valueOf(S2_LEN_NM_CLI) : "40.0")
              + ",\n  \"s2_swivel\": " + (SWIVEL_CLI ? "true" : "false")
              + ",\n  \"s2_swivel_restore\": " + (ExplicitCompleteMatHarness.SWIVEL_RESTORE ? "true" : "false")
              + ",\n  \"s2_swivel_floppy\": " + (ExplicitCompleteMatHarness.SWIVEL_FLOPPY ? "true" : "false")
              + ",\n  \"s2_swivel_dock\": " + (ExplicitCompleteMatHarness.SWIVEL_DOCK ? "true" : "false")
              + ",\n  \"motor_steric\": " + (ExplicitCompleteMatHarness.MOTOR_STERIC ? String.format(Locale.US,
                    "{\"r_actin_nm\": %.2f, \"r_head_nm\": %.2f, \"r_lever_nm\": %.2f, \"r_s2_nm\": %.2f, \"k_pN_nm\": %.1f}",
                    ExplicitCompleteMatHarness.STERIC_R_ACTIN_NM, ExplicitCompleteMatHarness.STERIC_R_HEAD_NM,
                    ExplicitCompleteMatHarness.STERIC_R_LEVER_NM, ExplicitCompleteMatHarness.STERIC_R_S2_NM, ExplicitCompleteMatHarness.STERIC_K_PNNM) : "false")
              + ",\n  \"fil_z0_nm\": " + String.format(Locale.US, "%.2f", FIL_Z0_NM)
              + ",\n  \"head_floor\": " + (ExplicitCompleteMatHarness.HEAD_FLOOR ? "true" : "false")
              + ",\n  \"polarity_gate_deg\": " + (POLARITY_CLI ? String.valueOf(POLARITY_TOL_CLI) : "null")
              + ",\n  \"rand_base_azimuth\": " + (RANDBASE ? "true" : "false")
              + ",\n  \"rand_base_seed\": " + (RANDBASE ? String.valueOf(ExplicitCompleteMatHarness.RAND_BASE_SEED) : "null")
              + ",\n  \"detached_rest\": \"" + (STRAIGHTREST ? "straight-stick restC=(1,0,0)" : "native phi_pre/psiActin/chi0")
              + "\",\n  \"binding_skew_deg\": 0.0,\n"
              + String.format(Locale.US, "  \"stroke_skew_deg\": %.4f,\n  \"mirror_sign\": %.1f,\n", STROKE_SKEW_DEG, MIRROR)
              + String.format(Locale.US, "  \"swing_tilt_deg\": %.4f,\n", ExplicitCompleteMatHarness.SWING_TILT_DEG)
              + String.format(Locale.US, "  \"stroke_window_deg\": [%s, %s],\n",
                    Double.isNaN(STROKE_WINDOW_PRE_CLI) ? "null" : String.format(Locale.US, "%.2f", STROKE_WINDOW_PRE_CLI),
                    Double.isNaN(STROKE_WINDOW_POST_CLI) ? "null" : String.format(Locale.US, "%.2f", STROKE_WINDOW_POST_CLI))
              + String.format(Locale.US, "  \"conv_skew_deg\": %.4f,\n  \"conv_skew_ramp\": \"%s\",\n",
                              CONV_SKEW_DEG, CONV_SKEW_DEG != 0.0 ? "linear" : "off")
              + String.format(Locale.US, "  \"registry_switch_deg\": %.4f,\n  \"registry_k_Nm_per_rad\": %.6e,\n",
                              REG_SWITCH_DEG, REG_K_NM)
              + String.format(Locale.US, "  \"s2_catch_factor\": %.4f,\n  \"s2_loadcatch_factor\": %.4f,\n  \"s2_loadcatch_F0_pN\": %.4f,\n  \"two_point_bond\": %s,\n  \"two_point_foot_nm\": %.4f,\n", S2_CATCH, S2_LOADCATCH, S2_LOADF0_PN, TWO_POINT ? "true" : "false", TWO_POINT_FOOT_NM)
              + "  \"canon\": " + ModelCanon.json() + ",\n"
              + "  \"pairs_chain\": \"" + PAIRS_DESC.replace("\"", "'") + "\",\n"
              + "  \"steric\": false,\n"
              + "  \"z_support\": \"" + (ExplicitCompleteMatHarness.zSlabOn() ? String.format(Locale.US, "%s (hard slab, lawn..lawn+%.0f nm)", ExplicitCompleteMatHarness.Z_SLAB_ENDS ? "matZSlabEnds" : "matZSlab", ExplicitCompleteMatHarness.Z_SLAB_HI_NM) : "matZConfine (legacy harmonic well)") + "\",\n"
              + "  \"rod_rot_brownian_scale\": " + (FIL_SEGS == 1 ? (ChiralSiteHarness.ROD_FDT ? "1.0" : String.valueOf(Constants.BRotCoeff)) : "\"chain (BRotCoeff ends, 0 interior)\"") + ",\n"
              + "  \"atp_binding\": \"" + (ChiralSiteHarness.ATP_UM < 0 ? "frozen saturating" : ChiralSiteHarness.ATP_LEGACY_LINEAR ? "legacy linear from 2 mM" : String.format(Locale.US, "k=%.4g /uM/s", ChiralSiteHarness.ATP_K_PER_UM_S)) + "\",\n"
              + "  \"s2_one_surface\": " + S2_ONE_SURFACE_CLI + ",\n  \"s2_hinge_frac_of_kb\": " + S2_HINGE_CLI + ",\n  \"s2_lift_init\": " + S2_LIFT_INIT_CLI + ",\n"
              + "  \"randbase_cull_sites\": " + (ExplicitCompleteMatHarness.RANDBASE_CULL_FIX ? "\"rotated\"" : "\"legacy (stale)\"") + ",\n  \"filament_brownian\": true,\n  \"motor_brownian\": true,\n"
              + "  \"capture_tol_deg\": 25.0,\n  \"target_um\": %.3f,\n"
              + "  \"centroid0\": [%.6f, %.6f, %.6f],\n  \"barbed_dir0\": [%.6f, %.6f, %.6f],\n"
              + "  \"expected_forward_dir\": [%.6f, %.6f, %.6f]\n}\n",
                SEED, STEPS, DT, ETA, MX, MY, DENS, G.N, FIL_SEGS, contour(G), e.M, G.queryR*1e3, WORKERS,
                TARGET_UM, c0[0], c0[1], c0[2], pol0[0], pol0[1], pol0[2], fwd[0], fwd[1], fwd[2]);
        write("run_config.json", j);
    }

    static void writeProgress(int t, int t0, double wall, double fwd, double disp, double vfit, double vwin,
                              double avgB, int nb, int maxNb, long cap, long det, long strokes, long detAtp,
                              double faxPn, double zmin, double zmax, int invalid, int solverFail,
                              ExplicitCompleteMatHarness.MatCullPlan cp, String stop, String state) {
        write("progress.json", String.format(Locale.US,
                "{\n  \"state\": \"%s\",\n  \"stop_reason\": \"%s\",\n  \"wall_s\": %.1f,\n  \"step\": %d,\n"
              + "  \"steps_done\": %d,\n  \"sim_time_s\": %.6f,\n  \"forward_um\": %.6f,\n  \"abs_displacement_um\": %.6f,\n"
              + "  \"v_fit_um_s\": %.5f,\n  \"v_window_um_s\": %.5f,\n  \"avgBound\": %.5f,\n  \"bound_now\": %d,\n"
              + "  \"max_simultaneous_bound\": %d,\n  \"captures\": %d,\n  \"detachments\": %d,\n  \"strokes\": %d,\n"
              + "  \"detach_atp\": %d,\n  \"mean_axial_force_pN\": %.5f,\n  \"z_min_um\": %.6f,\n  \"z_max_um\": %.6f,\n"
              + "  \"active_motors\": %d,\n  \"mean_active_motors\": %.1f,\n  \"invalid\": %d,\n  \"solver_failures\": %d,\n"
              + "  \"steps_per_s\": %.3f,\n  \"eta_to_2um_h\": %.2f\n}\n",
                state, stop, wall, t, t - t0, t*DT, fwd, disp, vfit, vwin, avgB, nb, maxNb, cap, det, strokes,
                detAtp, faxPn, zmin, zmax, cp.lastActive, cp.meanActive(), invalid, solverFail,
                wall > 0 ? (t - t0)/wall : 0,
                (vfit > 1e-6 && wall > 0 && t > t0) ? ((TARGET_UM - fwd)/vfit)/DT/((t - t0)/wall)/3600.0 : Double.NaN));
    }

    static void writeMilestoneSnapshot(TwoBodyConverterMotor.Glide2D G, ExplicitCompleteMatHarness.ExMat e,
                                       double ms, int t, double fwd, int nb, double faxSum) {
        pullDemand();
        StringBuilder b = new StringBuilder();
        b.append(String.format(Locale.US, "# milestone %.2f um  step %d  t %.6f s  forward %.5f um  bound %d  faxSum %.4f pN%n",
                ms, t, t*DT, fwd, nb, faxSum*1e12));
        b.append(String.format(Locale.US, "# filament angle %.2f deg  contour %.5f  e2e %.5f  bend %.2f deg%n",
                angleDeg(G), contour(G), e2e(G), bendDeg(G)));
        int[] per = perSegCandidates(G, e);
        b.append("# per-segment cull-candidate counts:");
        for (int s = 0; s < e.nSeg; s++) b.append(' ').append(per[s]);
        b.append('\n');
        b.append("motor\tseg\tsite\tazim_deg\tazClass\tnuc\tfax_pN\n");
        for (int m = 0; m < e.N; m++) {
            int bs = G.mot.boundSeg.get(m); if (bs < 0) continue;
            int d = m*13;
            double fax = G.bondData.get(d+6)*G.fil.uVec.get(bs) + G.bondData.get(d+7)*G.fil.uVec.get(e.nSeg+bs)
                       + G.bondData.get(d+8)*G.fil.uVec.get(2*e.nSeg+bs);
            b.append(String.format(Locale.US, "%d\t%d\t%d\t%.2f\t%d\t%d\t%.5f%n", m, bs, e.bindSite.get(m),
                    Math.toDegrees(G.mot.bindAzim.get(m)), azClass(G, m, bs, e.nSeg), G.mot.nucleotideState.get(m), fax*1e12));
        }
        write(String.format(Locale.US, "milestone_%03.0fnm.tsv", ms*1000), b.toString());
    }

    /** Resumable state: everything the step reads that is not recomputed within the step. */
    static void writeState(TwoBodyConverterMotor.Glide2D G, ExplicitCompleteMatHarness.ExMat e, int t) {
        pullDemand();
        try {
            Path tmp = Path.of(OUT, "checkpoint.bin.tmp");
            try (var o = new java.io.DataOutputStream(new java.io.BufferedOutputStream(Files.newOutputStream(tmp)))) {
                o.writeInt(t); o.writeInt(e.N); o.writeInt(e.nSeg); o.writeInt(e.M);
                putD(o, e.nodes); putD(o, e.q); putD(o, e.chiHead); putD(o, e.restC);
                putF(o, G.fil.coord); putF(o, G.fil.uVec); putF(o, G.fil.yVec);
                putI(o, G.mot.boundSeg); putI(o, G.mot.nucleotideState); putI(o, e.bindSite);
                putI(o, e.prevBound); putI(o, e.justBound); putI(o, e.prevNuc);
                putF(o, G.mot.bindArc); putF(o, G.mot.bindAzim); putF(o, G.mot.forceDotFil);
                putF(o, G.mot.forceDotAvg); putI(o, G.mot.avgInit); putI(o, G.mot.cooldown);
                putF(o, e.headRef); putF(o, e.headOmega); putF(o, e.headTau); putF(o, e.headMis);
                if (SWIVEL_CLI) { putD(o, e.frame); putD(o, e.params); }   // swivel: the stroke frame is dynamic state
            }
            Files.move(tmp, Path.of(OUT, "checkpoint.bin"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) { System.out.println("  [checkpoint write failed: " + ex + "]"); }
    }
    static int readState(TwoBodyConverterMotor.Glide2D G, ExplicitCompleteMatHarness.ExMat e) {
        try (var in = new java.io.DataInputStream(new java.io.BufferedInputStream(Files.newInputStream(Path.of(OUT, "checkpoint.bin"))))) {
            int t = in.readInt(); in.readInt(); in.readInt(); in.readInt();
            getD(in, e.nodes); getD(in, e.q); getD(in, e.chiHead); getD(in, e.restC);
            getF(in, G.fil.coord); getF(in, G.fil.uVec); getF(in, G.fil.yVec);
            getI(in, G.mot.boundSeg); getI(in, G.mot.nucleotideState); getI(in, e.bindSite);
            getI(in, e.prevBound); getI(in, e.justBound); getI(in, e.prevNuc);
            getF(in, G.mot.bindArc); getF(in, G.mot.bindAzim); getF(in, G.mot.forceDotFil);
            getF(in, G.mot.forceDotAvg); getI(in, G.mot.avgInit); getI(in, G.mot.cooldown);
            getF(in, e.headRef); getF(in, e.headOmega); getF(in, e.headTau); getF(in, e.headMis);
            if (SWIVEL_CLI) { getD(in, e.frame); getD(in, e.params); }
            DerivedGeometrySystem.derive(G.fil.coord, G.fil.uVec, G.fil.yVec, G.fil.zVec, G.fil.end1, G.fil.end2,
                    G.fil.segLength, G.fil.counts);
            return t;
        } catch (IOException ex) { System.out.println("  [no checkpoint to resume: " + ex + "]"); return 0; }
    }
    static void putD(java.io.DataOutputStream o, DoubleArray a) throws IOException {
        o.writeInt(a.getSize()); for (int i = 0; i < a.getSize(); i++) o.writeDouble(a.get(i)); }
    static void putF(java.io.DataOutputStream o, FloatArray a) throws IOException {
        o.writeInt(a.getSize()); for (int i = 0; i < a.getSize(); i++) o.writeFloat(a.get(i)); }
    static void putI(java.io.DataOutputStream o, IntArray a) throws IOException {
        o.writeInt(a.getSize()); for (int i = 0; i < a.getSize(); i++) o.writeInt(a.get(i)); }
    static void getD(java.io.DataInputStream in, DoubleArray a) throws IOException {
        int n = in.readInt(); for (int i = 0; i < n; i++) { double v = in.readDouble(); if (i < a.getSize()) a.set(i, v); } }
    static void getF(java.io.DataInputStream in, FloatArray a) throws IOException {
        int n = in.readInt(); for (int i = 0; i < n; i++) { float v = in.readFloat(); if (i < a.getSize()) a.set(i, v); } }
    static void getI(java.io.DataInputStream in, IntArray a) throws IOException {
        int n = in.readInt(); for (int i = 0; i < n; i++) { int v = in.readInt(); if (i < a.getSize()) a.set(i, v); } }

    static void reportOnly() {
        try { System.out.println(Files.readString(Path.of(OUT, "summary.txt"))); }
        catch (IOException ex) { System.out.println("no summary.txt in " + OUT); }
    }

    static void write(String rel, String s) {
        try { Files.createDirectories(Path.of(OUT)); Files.writeString(Path.of(OUT, rel), s); }
        catch (IOException ex) { throw new RuntimeException(ex); }
    }
    static void writeFrame(String dir, int idx, String json) {
        try { Files.writeString(Path.of(dir, String.format(Locale.US, "frame_%06d.json", idx)), json); }
        catch (IOException ex) { throw new RuntimeException(ex); }
    }

    // ================================================================================== PHASE 14 viewer
    static double SHOW_R   = 0.030;   // full articulation radius from ANY live segment (µm) — union, no midpoint
    static int    POST_SUB = 24;
    // -viz-lawn: write EVERY motor of the lawn (publication renders). Motors outside the articulation set are
    // emitted as state "anchor" (so the viewer's "Lawn shown" slider thins them and the viewer can grey them):
    // rod = the S2 beam chord (node 0 -> pivot node M), lever = pivot -> converter, head sphere. Far-field motors
    // are culled, so their pose is the last one computed (frozen); if a head was never computed (zero / far from
    // the pivot), it is drawn as the straight-rest continuation of the S2 chord. Replaces the subsampled posts.
    // Articulated (near / bound) motors are unchanged and keep their nucleotide colours. Default off.
    static boolean VIZ_LAWN = false;      // far-field anchor-post subsampling (keeps the 7 µm lawn visible)

    /**
     * One canonical {@code sim_viewer_boa.html} frame. Articulation is chosen by the PER-SEGMENT UNION rule
     * ({@code site → ANY live segment ≤ SHOW_R}) plus every bound motor — never a filament-midpoint window, so the
     * 4D viewer defect cannot return. Articulated motors carry the FULL explicit S2 beam (all M elements), the
     * lever P→C, the head ellipsoid drawn along {@code xHeadHat} centred on the true head centre {@code xH}, and
     * the F8 point. Distant motors render as anchor posts (subsampled) so the lawn extent stays visible.
     */
    static String frameJson(TwoBodyConverterMotor.Glide2D G, ExplicitCompleteMatHarness.ExMat e, double t, boolean nearOnly) {
        pullDemand();
        var f = G.fil; int nSeg = G.nSeg, N = G.N, M = e.M, nodeStride = 3*(M+1);
        double Ract = ExplicitCompleteMatHarness.R_ACTIN_NM * 1e-3;
        StringBuilder b = new StringBuilder(1 << 19);
        // bounds: with the slab on, the drawn box IS the slab (zMin..zMax = the walls); otherwise the legacy 0.2 um box.
        if (ExplicitCompleteMatHarness.zSlabOn() && !Double.isNaN(ExplicitCompleteMatHarness.Z_LAWN_UM)) {
            double zMin = ExplicitCompleteMatHarness.Z_LAWN_UM + ExplicitCompleteMatHarness.Z_SLAB_LO_NM * 1e-3;
            double zMax = ExplicitCompleteMatHarness.Z_LAWN_UM + ExplicitCompleteMatHarness.Z_SLAB_HI_NM * 1e-3;
            b.append(String.format(Locale.US, "{\"frame\":0,\"t\":%.7g,\"bounds\":{\"xDim\":%.4g,\"yDim\":%.4g,\"zDim\":%.5g,\"zMin\":%.5g,\"zMax\":%.5g},\"segments\":[",
                    t, MX, MY, zMax - zMin, zMin, zMax));
        } else
        b.append(String.format(Locale.US, "{\"frame\":0,\"t\":%.7g,\"bounds\":{\"xDim\":%.4g,\"yDim\":%.4g,\"zDim\":0.2},\"segments\":[",
                t, MX, MY));
        int sid = 0;
        for (int s = 0; s < nSeg; s++) {
            double h = 0.5*f.segLength.get(s);
            b.append(SingleMotorMovieHarness.seg(sid++,
                    new double[]{ f.coordX(s)-h*f.uVecX(s), f.coordY(s)-h*f.uVecY(s), f.coordZ(s)-h*f.uVecZ(s) },
                    new double[]{ f.coordX(s)+h*f.uVecX(s), f.coordY(s)+h*f.uVecY(s), f.coordZ(s)+h*f.uVecZ(s) },
                    Constants.radius, false, 1.00, sid > 1));
        }
        // sparse every4 lattice stubs — the real binding sites
        double rise = e.sbP.get(16), stepPhase = e.sbP.get(18) != 0.0 ? e.sbP.get(18) : e.sbP.get(17)*e.sbP.get(16);
        for (int s = 0; s < nSeg; s++) {
            double L = f.segLength.get(s), cum = e.segCumArc.get(s);
            int k0 = (int) (cum / rise);
            for (int k = k0; k*rise - cum <= L; k++) {
                double la = k*rise - cum; if (la < 0) continue;
                double tw = k*stepPhase, ph = tw - 2*Math.PI*Math.floor(tw/(2*Math.PI));
                double[] p = SingleMotorMovieHarness.sitePosNormal(G, nSeg, s, la, ph, Ract);
                b.append(SingleMotorMovieHarness.seg(sid++, new double[]{p[0],p[1],p[2]},
                        new double[]{p[0]+0.0008*p[3], p[1]+0.0008*p[4], p[2]+0.0008*p[5]}, 0.00025, true, 0.45, true));
            }
        }
        // per-motor union-cull articulation
        // SHOW_R < queryR, so the step's own cull set (e.active, a per-segment UNION at queryR, with every bound
        // motor forced in) is a strict SUPERSET of the articulation set — refine inside it instead of rescanning
        // all N motors, which keeps a per-timestep frame affordable.
        double R2 = SHOW_R*SHOW_R;
        int[] artic = new int[N]; int nArtic = 0;
        for (int m = 0; m < N; m++) {
            if (e.active.get(m) != 1) continue;
            boolean near = G.mot.boundSeg.get(m) >= 0;
            for (int s = 0; s < nSeg && !near; s++) if (TwoBodyConverterMotor.siteSegDist2(G, m, s) <= R2) near = true;
            if (near) artic[nArtic++] = m;
        }
        for (int i = 0; i < nArtic; i++) {   // the FULL explicit S2 beam of every articulated motor
            int m = artic[i];
            for (int j = 0; j < M; j++)
                b.append(SingleMotorMovieHarness.seg(sid++,
                        new double[]{ e.nodes.get((3*j)*N+m),     e.nodes.get((3*j+1)*N+m),     e.nodes.get((3*j+2)*N+m) },
                        new double[]{ e.nodes.get((3*(j+1))*N+m), e.nodes.get((3*(j+1)+1)*N+m), e.nodes.get((3*(j+1)+2)*N+m) },
                        0.0009, true, 0.55, true));
        }
        // ---- FLUORESCENT PROBES (viewer-only; sparse single-fluorophore labels) --------------------
        // Each probe is a MATERIAL point: fixed contour arc + fixed phase in the segment material frame
        // (uVec, yVec, u x y), so it ORBITS the axis as the filament rolls. `I` is a polarisation-like
        // intensity cos^2(lab azimuth about the glide axis) mimicking the dipole-modulated TIRF signal the
        // experiments actually record; `phase` is the lab-frame azimuth in degrees for plotting.
        String probesJson = "", probeMeta = "";
        if (PROBES > 0 && nSeg > 0) {
            StringBuilder pb = new StringBuilder(256);
            double total = 0; for (int s = 0; s < nSeg; s++) total += f.segLength.get(s);
            double ph0 = PROBE_PHASE_DEG * Math.PI / 180.0;
            for (int i = 0; i < PROBES; i++) {
                double target = total * (i + 0.5) / PROBES;
                double acc = 0; int seg = nSeg - 1; double la = 0;
                for (int s = 0; s < nSeg; s++) {
                    double L = f.segLength.get(s);
                    if (target <= acc + L || s == nSeg - 1) { seg = s; la = target - acc; break; }
                    acc += L;
                }
                if (la < 0) la = 0;
                double rOff = PROBE_RADIUS_UM > 0 ? PROBE_RADIUS_UM : Ract;
                double[] q = SingleMotorMovieHarness.sitePosNormal(G, nSeg, seg, la, ph0, rOff);
                // lab-frame azimuth of the radial offset, measured in the plane transverse to the glide axis (x)
                double azLab = Math.atan2(q[5], q[4]);
                double inten = Math.cos(azLab) * Math.cos(azLab);
                if (i > 0) pb.append(',');
                // `c` = the CENTRELINE point, `n` = the radial unit vector. Emitting both lets the VIEWER
                // place the label at c + r*n for ANY r at playback time, so one run serves a wide shot (offset
                // exaggerated for legibility) and a close-up (the true 3.5 nm) without re-simulating. `p` is
                // kept for backward compatibility with frames/readers that expect an absolute position.
                pb.append(String.format(Locale.US,
                        "{\"id\":%d,\"p\":[%.6f,%.6f,%.6f],\"c\":[%.6f,%.6f,%.6f],\"n\":[%.5f,%.5f,%.5f],"
                      + "\"I\":%.4f,\"phase\":%.2f}",
                        i, q[0], q[1], q[2],
                        q[0]-rOff*q[3], q[1]-rOff*q[4], q[2]-rOff*q[5],
                        q[3], q[4], q[5], inten, azLab * 180.0 / Math.PI));
            }
            probesJson = pb.toString();
            double rOffAll = PROBE_RADIUS_UM > 0 ? PROBE_RADIUS_UM : Ract;
            probeMeta = String.format(Locale.US, ",\"probeExag\":%.3f,\"probeROffset_um\":%.6f,\"actinRadius_um\":%.6f", rOffAll / Ract, rOffAll, Ract);
        }
        b.append("],\"myosins\":[");
        boolean first = true;
        for (int i = 0; i < nArtic; i++) {
            int m = artic[i]; int bs = G.mot.boundSeg.get(m); boolean bnd = bs >= 0;
            double Cx = e.outGeom.get(m), Cy = e.outGeom.get(N+m), Cz = e.outGeom.get(2*N+m);
            double hx = e.outGeom.get(3*N+m), hy = e.outGeom.get(4*N+m), hz = e.outGeom.get(5*N+m);
            double fx = e.outGeom.get(6*N+m), fy = e.outGeom.get(7*N+m), fz = e.outGeom.get(8*N+m);
            double ax = e.outGeom.get(9*N+m), ay = e.outGeom.get(10*N+m), az = e.outGeom.get(11*N+m);
            double Px = e.nodes.get((3*M)*N+m), Py = e.nodes.get((3*M+1)*N+m), Pz = e.nodes.get((3*M+2)*N+m);
            if (!first) b.append(','); first = false;
            b.append(String.format(Locale.US,
                    "{\"id\":%d,\"bound\":%s,\"rod\":{\"end1\":[%.5g,%.5g,%.5g],\"end2\":[%.5g,%.5g,%.5g],\"r\":0.0009},"
                  + "\"lever\":{\"end1\":[%.5g,%.5g,%.5g],\"end2\":[%.5g,%.5g,%.5g],\"r\":0.0011},"
                  + "\"motor\":{\"end1\":[%.5g,%.5g,%.5g],\"end2\":[%.5g,%.5g,%.5g],\"r\":%.5g,\"state\":\"%s\"}}",
                    m, bnd ? "true" : "false",
                    Px, Py, Pz, Px, Py, Pz,                       // (the beam is drawn in `segments`)
                    Px, Py, Pz, Cx, Cy, Cz,                       // lever P -> C
                    // HEAD = SPHERE (2026-09-08). The head is ALREADY a sphere dynamically: its drag is
                    // 6*pi*eta*RHEAD_UM (5 nm) and A_SEMI never enters the drag or the bond. Drawing an
                    // ellipsoid advertised a long-axis orientation the mechanics never uses -- and one that is
                    // biologically wrong: in the real acto-myosin complex the motor domain's long axis lies
                    // roughly ALONG the filament with the converter barbed-proximal, whereas the kbind latch
                    // here holds the head radial ("sticking straight out"). It also disagreed with the drag
                    // body (drawn 4.5 nm semi-major vs 5 nm drag sphere vs 3.03 nm equal-volume).
                    // end1 == end2 makes the viewer render an isotropic sphere (its len<=1e-10 branch).
                    hx, hy, hz,
                    hx, hy, hz,
                    HEAD_DRAW_R, SingleMotorMovieHarness.nucName(G.mot.nucleotideState.get(m))));
            b.append(String.format(Locale.US,                     // the F8 point, at the filament-facing head tip
                    ",{\"id\":%d,\"bound\":false,\"rod\":{\"end1\":[%.5g,%.5g,%.5g],\"end2\":[%.5g,%.5g,%.5g],\"r\":0.0003},"
                  + "\"lever\":{\"end1\":[%.5g,%.5g,%.5g],\"end2\":[%.5g,%.5g,%.5g],\"r\":0.0003},"
                  + "\"motor\":{\"end1\":[%.5g,%.5g,%.5g],\"end2\":[%.5g,%.5g,%.5g],\"r\":0.0007,\"state\":\"%s\"}}",
                    N + m, hx, hy, hz, fx, fy, fz, hx, hy, hz, fx, fy, fz, fx, fy, fz, fx, fy, fz,
                    bnd ? "NONE" : "ATP"));
        }
        if (!nearOnly && VIZ_LAWN) {                              // the FULL lawn, every non-articulated motor
            boolean[] isArtic = new boolean[N];
            for (int i = 0; i < nArtic; i++) isArtic[artic[i]] = true;
            for (int m = 0; m < N; m++) {
                if (isArtic[m]) continue;
                double Ax = e.nodes.get(m), Ay = e.nodes.get(N+m), Az = e.nodes.get(2*N+m);
                double Px = e.nodes.get((3*M)*N+m), Py = e.nodes.get((3*M+1)*N+m), Pz = e.nodes.get((3*M+2)*N+m);
                double Cx = e.outGeom.get(m), Cy = e.outGeom.get(N+m), Cz = e.outGeom.get(2*N+m);
                double hx = e.outGeom.get(3*N+m), hy = e.outGeom.get(4*N+m), hz = e.outGeom.get(5*N+m);
                double dh = Math.sqrt((hx-Px)*(hx-Px) + (hy-Py)*(hy-Py) + (hz-Pz)*(hz-Pz));
                if (!(dh > 1e-4 && dh < 0.03)) {                   // never computed: straight-rest continuation
                    double sx = Px-Ax, sy = Py-Ay, sz = Pz-Az, sl = Math.sqrt(sx*sx + sy*sy + sz*sz);
                    if (sl < 1e-9) { sx = 0; sy = 0; sz = 1; sl = 1; }
                    hx = Px + 0.010*sx/sl; hy = Py + 0.010*sy/sl; hz = Pz + 0.010*sz/sl;
                    Cx = Px; Cy = Py; Cz = Pz;
                }
                if (!first) b.append(','); first = false;
                b.append(String.format(Locale.US,
                        "{\"id\":%d,\"bound\":false,\"rod\":{\"end1\":[%.4g,%.4g,%.4g],\"end2\":[%.4g,%.4g,%.4g],\"r\":0.0009},"
                      + "\"lever\":{\"end1\":[%.4g,%.4g,%.4g],\"end2\":[%.4g,%.4g,%.4g],\"r\":0.0011},"
                      + "\"motor\":{\"end1\":[%.4g,%.4g,%.4g],\"end2\":[%.4g,%.4g,%.4g],\"r\":%.4g,\"state\":\"anchor\"}}",
                        2*N + m, Ax, Ay, Az, Px, Py, Pz, Px, Py, Pz, Cx, Cy, Cz, hx, hy, hz, hx, hy, hz, HEAD_DRAW_R));
            }
        }
        if (!nearOnly && !VIZ_LAWN) {                             // far-field anchor posts (subsampled)
            for (int m = 0; m < N; m += POST_SUB) {
                double[] A = G.A[m];
                if (!first) b.append(','); first = false;
                b.append(String.format(Locale.US,
                        "{\"id\":%d,\"bound\":false,\"rod\":{\"end1\":[%.5g,%.5g,-0.005],\"end2\":[%.5g,%.5g,-0.003],\"r\":0.0007},"
                      + "\"lever\":{\"end1\":[%.5g,%.5g,-0.003],\"end2\":[%.5g,%.5g,-0.002],\"r\":0.0007},"
                      + "\"motor\":{\"end1\":[%.5g,%.5g,-0.002],\"end2\":[%.5g,%.5g,-0.001],\"r\":0.0009,\"state\":\"anchor\"}}",
                        2*N + m, A[0], A[1], A[0], A[1], A[0], A[1], A[0], A[1], A[0], A[1], A[0], A[1]));
            }
        }
        b.append("]");
        if (!probesJson.isEmpty()) b.append(",\"probes\":[").append(probesJson).append("]").append(probeMeta);
        b.append(String.format(Locale.US,
                ",\"polarity\":{\"barbedEnd\":\"end2\",\"barbedDir\":[%.4g,%.4g,%.4g],\"glideAxis\":\"pointed-leading = -x\"}}",
                G.bhat[0], G.bhat[1], G.bhat[2]));
        return b.toString();
    }
}
