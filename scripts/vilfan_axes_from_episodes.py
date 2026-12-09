# Places a site-normal gliding run on Vilfan (2009) axes from episodes.tsv: bound/um, duty, k_D, k_A (per-motor rebind gaps).
# Usage: python3 -I scripts/vilfan_axes_from_episodes.py <run dir name under CANON_V6_PAIR> ...  (2026-12-08)
import sys, csv, re, math, statistics as st
from collections import defaultdict
base="/home/jba/Code/SoftBox/RUN_LOGS/motor_audit/campaigns_2026-12/CANON_V6_PAIR/"
for lawn in sys.argv[1:]:
    d=base+lawn
    rows=list(csv.DictReader(open(d+"/episodes.tsv"),delimiter="\t"))
    summ=open(d+"/summary.txt").read() if __import__('os').path.exists(d+"/summary.txt") else ""
    # run span from episodes
    t0=min(float(r["t_bind_s"]) for r in rows); t1=max(float(r["t_bind_s"])+float(r["dur_s"]) for r in rows)
    T=t1-t0
    by=defaultdict(list)
    for r in rows: by[int(r["motor"])].append((float(r["t_bind_s"]),float(r["dur_s"]),int(r["censored"])))
    nd=len(by)
    durs=[float(r["dur_s"]) for r in rows if r["censored"]=="0"]
    bound_time=sum(float(r["dur_s"]) for r in rows)
    avgB=bound_time/T
    gaps=[]; reb=0
    for m,eps in by.items():
        eps.sort()
        for (a,da,_),(b,db,_) in zip(eps,eps[1:]):
            gaps.append(b-(a+da)); reb+=1
    multi=sum(1 for e in by.values() if len(e)>1)
    fr=[float(r["frac_rigor"]) for r in rows]
    ra=[float(r["frac_ADP"]) for r in rows]
    gaps.sort()
    med=gaps[len(gaps)//2] if gaps else float('nan')
    meangap=st.mean(gaps) if gaps else float('nan')
    m=re.search(r"contour = ([\d.]+)",summ); L=float(m.group(1)) if m else 4.212
    # per-motor duty among motors that ever bound
    duty_binders=avgB/nd
    # duty among motors that bound >=2 times (in reach for a while)
    print(f"{lawn}: span {T:.3f}s episodes {len(rows)} distinct motors {nd} (>=2 eps: {multi})")
    print(f"  avgBound(ep) {avgB:.1f}  per um {avgB/L:.2f}  -> per 5.5um {avgB/L*5.5:.1f}")
    print(f"  mean dur {st.mean(durs)*1e3:.2f} ms  median {st.median(durs)*1e3:.2f} ms  => k_off_eff {1/st.mean(durs):.1f}/s")
    print(f"  mean frac rigor {st.mean(fr):.3f} ADP {st.mean(ra):.3f}")
    print(f"  rebind gaps n={len(gaps)} median {med*1e3:.1f} ms mean {meangap*1e3:.1f} ms => k_A_eff(1/mean) {1/meangap:.2f}/s ; frac gaps<10ms {sum(g<0.01 for g in gaps)/max(1,len(gaps)):.2f}")
    print(f"  duty over ever-binders {duty_binders:.3f}; within-rebinders duty ~ meanDur/(meanDur+meanGap) {st.mean(durs)/(st.mean(durs)+meangap):.3f}")
    print(f"  kD/kA (rebinders) {(1/st.mean(durs))/(1/meangap):.2f}")
