#!/usr/bin/env python3
# usage: scripts/twirl_handedness_frames.py <run_dir> [...]   (reads <run>/simviewer/longrun/frame_*.json; needs -probes)
# Independent handedness readout from viewer frames only: probe label radial unit n, filament axis u (end1->end2 = barbed),
# centroid motion v. Handedness of the helix traced by the label = sign(omega . v): + right-handed, - left-handed.
import json,glob,sys,numpy as np
for run in sys.argv[1:]:
    fs=sorted(glob.glob(run+'/simviewer/longrun/frame_*.json'))
    prev=None; rot=0.0; c0=None; cl=None; ubar=np.zeros(3); wv=0.0
    for fn in fs:
        j=json.load(open(fn)); seg=[s for s in j['segments'] if not s['motorSeg']]
        if j['t']<0.005 or not j.get('probes'): continue
        e1=np.array([s['end1'] for s in seg]); e2=np.array([s['end2'] for s in seg])
        u=(e2-e1).sum(0); u/=np.linalg.norm(u); c=(e1+e2).mean(0)/2
        pr=j['probes'][0]; n=np.array(pr['n']); n=n-np.dot(n,u)*u; n/=np.linalg.norm(n)
        if prev is not None:
            pn,pc=prev; pn=pn-np.dot(pn,u)*u; pn/=np.linalg.norm(pn)
            dth=np.arctan2(np.dot(np.cross(pn,n),u),np.dot(pn,n)); rot+=dth
            wv+=dth*np.dot(c-pc,u)          # omega.v accumulator (rad*um), sign = handedness
        prev=(n,c); c0=c if c0 is None else c0; cl=c; ubar+=u
    ubar/=np.linalg.norm(ubar); dx=np.dot(cl-c0,ubar)
    print(f"{run:12s} frames {len(fs)}  probe rot about u(barbed) {rot/2/np.pi:+.2f} turns  disp along u {dx:+.3f} um  "
          f"turns per um glided {rot/2/np.pi/abs(dx):+.2f}  => {'LEFT' if rot*dx<0 else 'RIGHT'}-handed")
