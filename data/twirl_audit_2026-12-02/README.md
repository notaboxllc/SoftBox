# Twirl sign-audit data bundle (2026-12-02)

Run outputs copied from the gitignored `RUN_LOGS/` so a reviewer can check the numbers in
`docs/twirl/SIGN_AUDIT_BRIEF_2026-12-02.md` without access to our machine. 10 runs, about 16 MB.

| folder | source run (`RUN_LOGS/motor_audit/...`) | conditions | chiral input |
|---|---|---|---|
| `lowatp10_psi4_lawn0{2,3,4}` | `campaigns_2026-11/LOWATP10_PAIR/psi4_lawn0N` | canon v5, 10 uM ATP, d400, 3 s | psi +4 deg |
| `lowatp10_psi0_lawn0{2,3,4}` | `campaigns_2026-11/LOWATP10_PAIR/psi0_lawn0N` | as above | psi 0 |
| `canonv4_2mM_lawn0{2,3,4}` | `campaigns_2026-11/CANON_V4/canon4_lawn0N` | canon v4, 2 mM ATP, d1600, 0.3 s | psi +4 deg |
| `sep2026_eps-1.25_d800` | `campaigns_2026-09/TWIRL_LONG_STRUCTURAL/d800_epsM1p25_fdt_maty6` | older model, 2 mM, d800, 3.5 s | stroke skew eps -1.25 deg (sign chosen) |

Lawn 0N = motor-lawn seed 2026090N. Same lawn number = same quenched lawn across arms.

## Files in each folder

- `summary.txt`: end-of-run summary. The `TWIRL:` line gives net roll and turns/um. Negative = RIGHT-handed (brief §6).
- `trajectory_summary.csv` (tab-separated): one row per 2000 steps. Useful columns are `t_s`, `fwd_um` (glide
  distance, positive = pointed-first) and `rollTurns` (cumulative roll, right-hand about the barbed direction).
- `run_config.json`: every resolved parameter, including the canon manifest.
- `episodes.tsv`: one row per motor attachment. Axial impulses by nucleotide state are in pN.us. The J_* roll-torque
  columns exist only in runs made after 2026-12-02.
- `height_hist.tsv`: filament axis height above the lawn, in 1 nm bins.
- `probe_track.tsv`: extracted from the viewer frames (the frames themselves are about 1 GB per run). Columns: time,
  filament axis u (pointed -> barbed, summed over segments), filament centroid (um), and the fluorescent probe label's
  radial unit vector n.
  - Frames are 1 ms apart, except canon v4, where they are 10 ms apart.
  - Check handedness independently of the harness with
    `python3 scripts/twirl_handedness_frames.py --tsv data/twirl_audit_2026-12-02/*/probe_track.tsv`.

Block standard errors (brief §3): split `rollTurns` and `fwd_um` into 0.25 s blocks after t = 5 ms. Then
SE(turns/um) = sd(block roll) * sqrt(n_blocks) / total glide.
