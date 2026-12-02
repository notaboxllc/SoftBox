#!/usr/bin/env python3
# usage: scripts/twirl_handedness_frames.py <run_dir> [...]      reads <run>/simviewer/longrun/frame_*.json (needs -probes)
#        scripts/twirl_handedness_frames.py --extract <run_dir> <out.tsv>   writes the probe track (t, u, centroid, n) only
#        scripts/twirl_handedness_frames.py --tsv <track.tsv> [...]         same readout from an extracted track
# Independent handedness readout from viewer frames only: probe label radial unit n, filament axis u (end1->end2 = barbed),
# centroid motion v. Handedness of the helix traced by the label = sign(omega . v): + right-handed, - left-handed.
import json,glob,sys,numpy as np

def frames(run):
    for fn in sorted(glob.glob(run+'/simviewer/longrun/frame_*.json')):
        j=json.load(open(fn)); seg=[s for s in j['segments'] if not s['motorSeg']]
        if not j.get('probes'): continue
        e1=np.array([s['end1'] for s in seg]); e2=np.array([s['end2'] for s in seg])
        u=(e2-e1).sum(0); u/=np.linalg.norm(u); c=(e1+e2).mean(0)/2
        yield j['t'], u, c, np.array(j['probes'][0]['n'])

def tsv(path):
    for r in np.loadtxt(path, skiprows=1): yield r[0], r[1:4], r[4:7], r[7:10]

def readout(name, rows):
    prev=None; rot=0.0; c0=None; cl=None; ubar=np.zeros(3); nf=0
    for t,u,c,n in rows:
        if t<0.005: continue
        nf+=1; n=n-np.dot(n,u)*u; n/=np.linalg.norm(n)
        if prev is not None:
            pn=prev-np.dot(prev,u)*u; pn/=np.linalg.norm(pn)
            rot+=np.arctan2(np.dot(np.cross(pn,n),u),np.dot(pn,n))
        prev=n; c0=c if c0 is None else c0; cl=c; ubar+=u
    ubar/=np.linalg.norm(ubar); dx=np.dot(cl-c0,ubar)
    print(f"{name:12s} frames {nf}  probe rot about u(barbed) {rot/2/np.pi:+.2f} turns  disp along u {dx:+.3f} um  "
          f"turns per um glided {rot/2/np.pi/abs(dx):+.2f}  => {'LEFT' if rot*dx<0 else 'RIGHT'}-handed")

if sys.argv[1]=='--extract':
    with open(sys.argv[3],'w') as f:
        f.write('t_s\tux\tuy\tuz\tcx_um\tcy_um\tcz_um\tnx\tny\tnz\n')
        for t,u,c,n in frames(sys.argv[2]): f.write('\t'.join(f'{v:.6g}' for v in (t,*u,*c,*n))+'\n')
    sys.exit()
if sys.argv[1]=='--tsv':
    for p in sys.argv[2:]: readout(p.split('/')[-1], tsv(p))
    sys.exit()
for run in sys.argv[1:]: readout(run.rstrip('/').split('/')[-1], frames(run))
