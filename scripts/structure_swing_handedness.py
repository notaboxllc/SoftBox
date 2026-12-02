#!/usr/bin/env python3
"""Handedness of the myosin lever swing from PDB 8R9V (primed, ADP.Pi) -> 8RBF (post-stroke, ADP), Klebl et al. 2025.

Usage: scripts/structure_swing_handedness.py <dir with 8R9V.cif.gz and 8RBF.cif.gz>
       (download: curl -O https://files.rcsb.org/download/8R9V.cif.gz ; same for 8RBF)

Everything is computed from C-alpha coordinates; no library beyond numpy. Steps and conventions:
 1. Actin screw. Each structure has 3 actin subunits. For every pair, the rigid motion mapping one subunit onto the
    other (Kabsch on common residues) is a screw: rotation theta about an axis k plus translation d along k. With k
    chosen so that d > 0, theta > 0 is a right-handed screw. Consecutive subunits of the genetic (1-start) helix should
    give d ~ 27.5 A, theta ~ -166.6 deg (LEFT-handed); same-strand neighbours d ~ 55 A, theta ~ +27 deg (RIGHT-handed).
 2. Polarity of u (pointed -> barbed), from two independent markers:
      (a) actin subdomain 2 (D-loop side, residues 33-69) faces the POINTED end; subdomain 3 (145-180, 270-337) the
          BARBED end. u is the axis direction from the SD2 centroid toward the SD3 centroid.
      (b) myosin moves to the barbed end, so in the stroke the lever tip moves toward the barbed end.
    The two must agree. The swing handedness below does not depend on this choice (flipping u flips both the axial
    and the tangential component), but the sign of each component does.
 3. 8RBF is superposed onto 8R9V on the actin C-alpha atoms (all 3 chains), so displacements are relative to actin.
 4. For a marker point on the myosin, Delta = r_post - r_pre. Axial part dz = Delta.u. Azimuth change dphi about the
    axis, right-hand about u. Tangential direction at a point whose outward radial unit is n is t = u x n (right-hand
    about u). The swing is RIGHT-handed when dz * dphi > 0, i.e. (Delta.u)(Delta.(u x n)) > 0.
    psi_struct = atan2(Delta.(u x n), Delta.u) with n the radial unit at the marker (and, separately, at the
    myosin-actin contact site): positive = right-handed for a barbed-ward displacement. This is the quantity the
    model's swing-plane tilt psi is meant to represent (docs/twirl/SIGN_AUDIT_BRIEF_2026-12-02.md, link L6).
"""
import gzip, sys, os
import numpy as np

def read_ca(path):
    """C-alpha atoms of model 1: {entity: {chain: {resnum: xyz}}} using auth_asym_id / auth_seq_id."""
    cols, rows, inloop = [], [], False
    with gzip.open(path, 'rt') as f:
        for line in f:
            if line.startswith('_atom_site.'):
                cols.append(line.strip().split('.', 1)[1]); inloop = True; continue
            if inloop:
                if line.startswith('#') or line.startswith('loop_') or line.startswith('_'):
                    if rows: break
                    continue
                rows.append(line.split())
    ix = {c: i for i, c in enumerate(cols)}
    out = {}
    for r in rows:
        if r[ix['label_atom_id']] != 'CA' or r[ix['group_PDB']] != 'ATOM': continue
        if 'pdbx_PDB_model_num' in ix and r[ix['pdbx_PDB_model_num']] != '1': continue
        alt = r[ix['label_alt_id']] if 'label_alt_id' in ix else '.'
        if alt not in ('.', '?', 'A'): continue
        ent, ch, rn = r[ix['label_entity_id']], r[ix['auth_asym_id']], int(r[ix['auth_seq_id']])
        out.setdefault(ent, {}).setdefault(ch, {})[rn] = np.array([float(r[ix['Cartn_x']]), float(r[ix['Cartn_y']]), float(r[ix['Cartn_z']])])
    return out

def kabsch(P, Q):
    """R, t minimising |R P + t - Q| (rows = points)."""
    pc, qc = P.mean(0), Q.mean(0)
    H = (P - pc).T @ (Q - qc)
    U, S, Vt = np.linalg.svd(H)
    D = np.diag([1, 1, np.sign(np.linalg.det(Vt.T @ U.T))])
    R = Vt.T @ D @ U.T
    return R, qc - R @ pc

def screw(R, t):
    """Rotation angle theta (right-hand about k), axis k, translation d along k, with k oriented so that d >= 0."""
    w, V = np.linalg.eig(R)
    k = np.real(V[:, np.argmin(np.abs(w - 1))]); k /= np.linalg.norm(k)
    c = (np.trace(R) - 1) / 2
    s = np.dot(k, [R[2, 1] - R[1, 2], R[0, 2] - R[2, 0], R[1, 0] - R[0, 1]]) / 2
    th = np.degrees(np.arctan2(s, c)); d = np.dot(t, k)
    if d < 0: k, th, d = -k, -th, -d
    return th, k, d

def common(a, b, rng=None):
    ks = sorted(set(a) & set(b))
    if rng: ks = [k for k in ks if any(lo <= k <= hi for lo, hi in rng)]
    return ks, np.array([a[k] for k in ks]), np.array([b[k] for k in ks])

def axis_point(R, t, k):
    """A point on the screw axis: solve (I - R) p = t - d k in the plane perpendicular to k (least squares)."""
    d = np.dot(t, k)
    p, *_ = np.linalg.lstsq(np.eye(3) - R, t - d * k, rcond=None)
    return p - np.dot(p, k) * k

def main(d):
    pre = read_ca(os.path.join(d, '8R9V.cif.gz')); post = read_ca(os.path.join(d, '8RBF.cif.gz'))
    myo_e, act_e = '1', '2'   # entity 1 = myosin-Va heavy chain, entity 2 = skeletal actin (both files)
    A0, A1 = pre[act_e], post[act_e]
    print(f"8R9V actin chains {sorted(A0)} myosin {sorted(pre[myo_e])};  8RBF actin chains {sorted(A1)} myosin {sorted(post[myo_e])}")

    # 1. actin screw in the primed structure
    chains = sorted(A0)
    print("\n1. Actin screw (8R9V), every subunit pair (k oriented so translation d > 0):")
    best = None
    for i in range(len(chains)):
        for j in range(len(chains)):
            if i >= j: continue
            ks, P, Q = common(A0[chains[i]], A0[chains[j]])
            R, t = kabsch(P, Q); th, k, dd = screw(R, t)
            rms = np.sqrt(((P @ R.T + t - Q) ** 2).sum(1).mean())
            print(f"   {chains[i]} -> {chains[j]}: theta {th:+8.2f} deg  rise {dd:6.2f} A  ({len(ks)} CA, rmsd {rms:.2f} A)"
                  f"  => {'RIGHT' if th > 0 else 'LEFT'}-handed screw")
            if abs(dd - 27.5) < 5 and best is None: best = (R, t, k, chains[i], chains[j])
    R, t, k, ci, cj = best
    p0 = axis_point(R, t, k)
    # 2. polarity: SD2 -> SD3 along the axis
    allact = np.array([x for c in chains for x in A0[c].values()])
    sd2 = np.array([x for c in chains for r, x in A0[c].items() if 33 <= r <= 69]).mean(0)
    sd3 = np.array([x for c in chains for r, x in A0[c].items() if 145 <= r <= 180 or 270 <= r <= 337]).mean(0)
    u = k if np.dot(sd3 - sd2, k) > 0 else -k
    print(f"\n2. Polarity: SD2->SD3 projection on the axis {np.dot(sd3 - sd2, u):+.1f} A along u (u = pointed->barbed by marker a)")
    th_u = screw(R, t)[0] * (1 if np.dot(k, u) > 0 else 1)   # handedness is independent of the axis sign
    # 3. superpose post onto pre on actin
    P, Q = [], []
    for c in chains:
        if c in A1:
            ks, a, b = common(A1[c], A0[c]); P.append(a); Q.append(b)
    Rs, ts = kabsch(np.vstack(P), np.vstack(Q))
    rms = np.sqrt(((np.vstack(P) @ Rs.T + ts - np.vstack(Q)) ** 2).sum(1).mean())
    print(f"3. 8RBF superposed on 8R9V via {sum(len(x) for x in P)} actin CA, rmsd {rms:.2f} A")
    M0 = list(pre[myo_e].values())[0]; M1 = {r: Rs @ x + ts for r, x in list(post[myo_e].values())[0].items()}
    ks = sorted(set(M0) & set(M1))
    print(f"   myosin residues resolved in both: {ks[0]}..{ks[-1]} ({len(ks)} CA)")

    def cyl(x):
        v = x - p0; z = np.dot(v, u); rv = v - z * u; r = np.linalg.norm(rv); return z, rv / r, r
    # contact site: myosin CA within 8 A of any actin CA (primed structure)
    near = [M0[r] for r in ks if np.min(np.linalg.norm(allact - M0[r], axis=1)) < 8.0]
    site = np.mean(near, 0); _, n_site, r_site = cyl(site)
    print(f"   myosin-actin contact centroid ({len(near)} CA within 8 A): radius {r_site/10:.2f} nm")

    # lever-tip markers: the last resolved common residues (lever helix), and the converter
    tip = ks[-8:]
    markers = [('lever tip (last 8 common CA, %d-%d)' % (tip[0], tip[-1]), tip)]
    for lo, hi, nm in ((ks[-20], ks[-9], 'lever helix, next 12 common CA'), (690, 760, 'converter region 690-760')):
        sel = [r for r in ks if lo <= r <= hi]
        if sel: markers.append((f'{nm} ({sel[0]}-{sel[-1]})', sel))
    print("\n4. Swing of myosin markers relative to actin (A); RH = right-handed when dz*dphi > 0:")
    for nm, sel in markers:
        a = np.mean([M0[r] for r in sel], 0); b = np.mean([M1[r] for r in sel], 0); D = b - a
        za, na, ra = cyl(a); zb, nb, rb = cyl(b)
        dphi = np.degrees(np.arctan2(np.dot(np.cross(na, nb), u), np.dot(na, nb)))
        nm_ = cyl((a + b) / 2)[1]
        t_mark, t_site = np.cross(u, nm_), np.cross(u, n_site)
        dz = np.dot(D, u)
        print(f"   {nm}")
        print(f"     |D| {np.linalg.norm(D):6.1f}  dz {dz:+6.1f}  radius {ra/10:.2f}->{rb/10:.2f} nm  dphi {dphi:+6.2f} deg"
              f"  => {'RIGHT' if dz * dphi > 0 else 'LEFT'}-handed")
        print(f"     tangential D.(u x n): at marker {np.dot(D, t_mark):+6.2f}, at contact site {np.dot(D, t_site):+6.2f}"
              f"   psi_struct = atan2(tangential, dz): {np.degrees(np.arctan2(np.dot(D, t_mark), dz)):+6.2f} (marker n), "
              f"{np.degrees(np.arctan2(np.dot(D, t_site), dz)):+6.2f} deg (site n)")
    print("\n   Marker (b), polarity check: the lever tip should move toward the barbed end (dz > 0 above).")

if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else '.')
