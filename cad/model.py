"""T7 Haptics V40. Units in mm. Offline CAD generator."""
import cadquery as cq
from pathlib import Path

X, Y = 19.8, 61.429
pitch = 3.0
back = 1.30
block_h = 1.50
target_z = -0.075
nominal_compression = 0.550
free_height = 4.00
flange_bot = target_z + free_height - nominal_compression
flange_top = flange_bot - 0.50
block_bot = flange_top - block_h
barrel_tip = flange_bot - 2.70
tail_end = flange_bot + 1.50
free_tip = flange_bot - free_height
assert abs(target_z-free_tip-nominal_compression)<1e-8
assert free_tip < target_z < barrel_tip
stop_wall = 0.65

OD, ID = 54.0, 46.0
mag_ring_t = 0.60
mag_total_h = 75.0
bar_w_nom = 6.0
cy = -4.0 # V29 local assembly datum
length,stock_od=163.0,OD
my=-7.59 # preserve existing grip mounting and cable datum only
dy=my-cy
far,near_edge=49.17,35.17
ring_y=Y-(far+near_edge)/2-OD/2
cam_bottom=ring_y+stock_od/2+8.41

ring_xy_tol = 0.25
case_ring_depth = 1.15
mod_ring_depth = 1.20

n52_d, n52_t = 10.0, 1.30
n52_hole_d, n52_hole_depth = 10.60, 1.45

win_w, win_l = 6.0, 14.24
pilot_clearance = .22
play = 0.35
pads = []
keys = []
hall_xy = (26.684, -69.149)

arm_top = 5.4
lid_t = 1.0
groove_floor = 3.55
wire_z = 4.55
rib_z_bot = 4.65
arm_ch_x = 17.8
arm_ch_w = 3.20
rib_w = 2.60
rib_y0, rib_y1 = 14.0, 40.0
lid_screw = (26.5, 49.45)

sh_d, sh_l = 2.50, 3.00
sh_head_d, sh_head_h = 4.80, 2.40
insert_hole_d, insert_hole_depth = 3.20, 5.50

grip_hw = 7.25
spine_bot = -43.8
spine_top = -48.8
rail_x = -46.8
travel = 5.0  # Slot parameter only.
L, W, H = 20.53, 12.26, 11.58           # 0420 Solenoid
z_shift = -17.6                      # Shifts haptic module right so slide recoils past phone screen
front = 46.0 + z_shift               # 28.4 mm (0420 body: Z = 7.87..28.4, right over MagSafe!)
ax = spine_top - 6.0               # -54.8 mm
seat_x = ax + H/2
seat_w, seat_l = 13.0,21.2
spring_len = 8.2                     # Z = 28.4..36.6
rod_tip_z = front + spring_len + 11.8  # 48.4 mm
guide = [20.0 + z_shift, 62.0 + z_shift]  # [2.4, 44.4] (42mm rail span)
base_screws_x = (-19.0, -3.0)        # Inside ID46 ring AND hidden inside compact grip!


def rr(w, h, r, z, t, x=0, y=0):
    p = cq.Workplane("XY", origin=(x, y, z)).box(w, h, t, centered=(True, True, False))
    return p.edges("|Z").fillet(r) if r else p


def pin(w, h, r, z, end):
    return rr(w, h, r, z, end - z, X, Y)


def disk(x, y, d, z, end):
    return cq.Workplane("XY", origin=(x, y, z)).circle(d / 2).extrude(end - z)


def group(parts):
    return cq.Workplane(obj=cq.Compound.makeCompound([p.val() for p in parts]))


def magsafe_ring(tol, z, end):
    r = cq.Workplane("XY", origin=(0, cy, z)).circle(OD / 2 + tol).circle(ID / 2 - tol).extrude(end - z)
    bar_w = bar_w_nom + 2 * tol
    bar_y_top = cy - OD / 2 + 1.5
    bar_y_bot = cy + OD / 2 - mag_total_h - tol
    bar_h = bar_y_top - bar_y_bot
    bar_yc = (bar_y_top + bar_y_bot) / 2
    bar = rr(bar_w, bar_h, min(bar_w / 2 - 0.1, 2.8), z, end - z, 0, bar_yc)
    return r.union(bar)


def inlay():
    ring=disk(0,ring_y,stock_od,.7,back).cut(disk(0,ring_y,ID,.5,2))
    return ring.union(rr(6,17.6,2.95,.7,.6,0,ring_y-39.0))

def shell():
    a=rr(79.4,length,12.60,-9.45,9.45+back).edges(">Z").fillet(.70).edges("<Z").fillet(.14)
    a=a.cut(rr(77.85,162.62,12.36,-10,10))
    a=a.cut(pin(win_w,win_l,2.99,-1,3))
    for x,w,h,y in [(-11,12.8,3.5,80),(26,3.4,3.4,80),(0,13,6.9,-86),(-25,6,2,-86),(-18,6,2,-86),(-10,3.8,3.8,-86),(11,3,3,-86)]:
        a=a.cut(rr(w,7,0,-4.4-h/2,h,x,y+3.5).edges("|Y").fillet(min(w,h)/2-.02))
    for x in [-36.5,10.9]:
        a=a.cut(rr(1.6,17.4,.77,-1,4,x,43.7))
    for y,span in [(16.6,10.7),(39,26)]:
        a=a.cut(box(-41,-38.8,y-span/2,y+span/2,-6.3,-2.6))
        a=a.union(rr(1.55,span+.5,.68,-6.25,3.6,-39.55,y))
    a=a.cut(box(-39.55,-38,10.9,52.4,-6.15,-2.6))
    c=(cam_bottom+78.35)/2
    a=a.union(rr(45.2,78.35-cam_bottom,11.9,1,3.7,-12.79,c).edges(">Z").fillet(1))
    a=a.cut(rr(43.15,46.85,10.9,-1,4.8,-12.79,53.05))
    for x,y,w,h in [(-21.65,53.95,17.9,39.9),(-2.3,62.9,13.4,21)]:
        a=a.cut(rr(w,h,w/2-.02,3.6,2,x,y))
    return a.cut(inlay())

def arm(z, h):
    return (cq.Workplane("XY", origin=(0, 0, z)).moveTo(13.7, my + 4.0).lineTo(21.8, my + 4.0)
            .lineTo(21.8, 43.5).lineTo(34.8, 47.5).radiusArc((36.8, 51.0), -4.5)
            .lineTo(36.8, 68.0).radiusArc((31.8, 73.0), -5).lineTo(18.7, 73.0).radiusArc((13.7, 68.0), -5)
            .close().extrude(h))


def frame():
    bar_tab = rr(12.2, 27.0, 4.8, back, 6.4-back, 0, my - 38.0)
    r = disk(0, my, 59.6, back, 6.4).union(bar_tab).union(arm(back, arm_top - back))
    r = r.cut(arm(arm_top, 2.0)).cut(box(-3.0, 21.8, my + 1.9, my + 10.5, arm_top, 7.0))
    slot=magsafe_ring(ring_xy_tol,.1,back+mod_ring_depth).translate((0,ring_y-cy,0))
    r=r.cut(slot)
    for x in base_screws_x:
        r = r.cut(disk(x, my, 2.35, 0, 7)).cut(disk(x, my, 5.8, 0, 4.1))
    for x, y in pads:
        r = r.cut(disk(x, y, n52_hole_d, 1.0, 2.0 + n52_hole_depth))
    for x, y, d in keys:
        r = r.union(disk(x, y, d, 0.74, 2).edges("<Z").chamfer(0.28))
    r = r.union(pin(win_w-2*pilot_clearance,win_l-2*pilot_clearance,2.74,.30,1.5).edges("<Z").chamfer(.08))
    pad=.23
    r=r.cut(pin(2.50+2*pad,12+2*pad,pad,.15,flange_top))
    for axis,half,span,lead in [('XZ',1.48,5.55,.20),('YZ',6.23,.55,.14)]:
        wedge=(cq.Workplane(axis,origin=(X,Y,0))
               .polyline([(half-.04,.30+lead+.04),(half+lead+.05,.25),(half-.04,.25)])
               .close().extrude(span,both=True))
        r=r.cut(wedge).cut(wedge.rotate((X,Y,0),(X,Y,1),180))
    for i in range(4):
        py = Y + (i - 1.5) * pitch
        r = r.cut(rr(2.30, 2.30, 0.15, flange_top - 0.1, stop_wall + 0.25, X, py))
    r = r.cut(pin(4.2, 13.4, 0.4, flange_top + stop_wall, arm_top + 1.0))
    r=r.cut(rr(4.4,8.8,.55,2.60,4,32.6,61.35))
    r=r.cut(rr(4.2,9.2,.55,2.60,4,27.25,61.35))
    for pts,rad in [(d_hi,1.07),(d_lo,1.07),(r_hi,.87),(r_lo,.87)]:
        r=groove(r,[(x,y) for x,y,z in pts],rad,3.28,8.5)
    shelf = flange_top + .60
    pocket=pin(9.6,17.6,1.55,shelf,arm_top+1).edges("<Z").chamfer(1.15)
    r=r.cut(pocket)
    for j in range(4):
        y=Y+(j-1.5)*pitch
        r=r.cut(rr(7.25,2.30,.38,flange_bot-.22,3.4,X,y))
    r=r.cut(box(15.35,19.95,-1.14+dy,56.95,3.85,6))
    r=r.cut(box(15.35,17.86,55,66.95,3.85,6))
    r=r.cut(box(-2.55,19.95,-1.14+dy,2.14+dy,3.85,6))
    corner=(cq.Workplane('XY',origin=(0,0,3.85)).moveTo(9,1).lineTo(19.95,1).lineTo(19.95,11).lineTo(15.35,11).lineTo(15.35,9).radiusArc((10,3.65),5.35).lineTo(9,3.65).close().extrude(1.7))
    r=r.cut(corner.translate((0,-1.53+dy,0)))
    r = r.cut(disk(lid_screw[0], lid_screw[1], 1.65, 2.40, arm_top + 0.5))
    return r


def header():
    h = pin(2.5, 12.0, 0, block_bot, flange_top)
    for i in range(4):
        py = Y + (i - 1.5) * pitch
        h = (h.union(disk(X, py, 0.90, target_z, barrel_tip))
              .union(disk(X, py, 1.50, barrel_tip, flange_top))
              .union(disk(X, py, 2.00, flange_top, flange_bot))
              .union(disk(X, py, 0.80, flange_bot, tail_end)))
    return h


folder = Path(__file__).resolve().parents[1] / "models"


def box(x, X_, y, Y_, z, Z_):
    return rr(X_ - x, Y_ - y, 0, z, Z_ - z, (x + X_) / 2, (y + Y_) / 2)


def yc(x, y, z, d, l):
    return cq.Workplane(obj=cq.Solid.makeCylinder(d / 2, l, (x, y, z), (0, 1, 0)))


def xc(x, y, z, d, l):
    return cq.Workplane(obj=cq.Solid.makeCylinder(d / 2, l, (x, y, z), (1, 0, 0)))


def line(points, r):
    path = cq.Wire.makePolygon([cq.Vector(*v) for v in points])
    if len(points) > 2:
        mid = [v for v in path.Vertices() if min((v.Center() - cq.Vector(*p)).Length for p in points[1:-1]) < 0.001]
        path = path.fillet2D(0.7 if r < 0.5 else 1.15, mid)
    pl = cq.Plane(origin=points[0], normal=cq.Vector(*points[1]) - cq.Vector(*points[0]))
    return cq.Workplane(pl).circle(r).sweep(cq.Workplane(obj=path), isFrenet=True)


def groove(a, points, r, lo, hi, side=False):
    for u, v in zip(points, points[1:]):
        x, y = u
        X_, Y_ = v
        x, X_ = min(x, X_) - r, max(x, X_) + r
        y, Y_ = min(y, Y_) - r, max(y, Y_) + r
        a = a.cut(box(x, X_, lo, hi, y, Y_) if side else box(x, X_, y, Y_, lo, hi))
    return a


p1y = Y + 1.5 * pitch
p3y = Y - 0.5 * pitch
p4y = Y - 1.5 * pitch

d_hi=[(32.6,63.955,4.20),(32.6,69.25,4.20),(22.5,69.25,4.20),(22.5,p1y,4.20),(20.28,p1y,4.28)]
d_lo=[(32.6,58.745,4.20),(32.6,53.35,4.20),(22.2,53.35,4.20),(22.2,p4y-.83,4.20),(20.28,p4y-.56,4.28)]
r_hi=[(27.25,64.85,4.20),(27.25,67.29,4.20),(24.5,67.29,4.20),(24.5,p3y,4.20),(22.65,p3y,4.20),(20.28,p3y,4.25)]
r_lo=[(27.25,57.85,4.20),(27.25,55.48,4.20),(24.55,55.48,4.20),(24.55,p4y+.70,4.20),(22.65,p4y+.70,4.20),(20.28,p4y+.55,4.25)]

def lid():
    a=arm(arm_top,lid_t).union(box(1.96,21.8,-2.0+dy,6.4+dy,arm_top,6.4))
    for x,w,h in [(27.25,4.9,10.2),(32.6,5.1,9.8)]:
        a=a.cut(rr(w,h,.75,5.20,.60,x,61.35))
    a=a.cut(rr(7.2,16.3,.95,5.20,.55,19.8,Y))
    a=a.cut(box(1.95,5.25,-1.3+dy,2.25+dy,5.25,5.86))
    a = a.cut(disk(lid_screw[0], lid_screw[1], 2.40, arm_top - 0.5, arm_top + lid_t + 0.5))
    return a


def tube(pts,rad,radius):
    import math
    vv=[cq.Vector(*q) for q in pts]; start=vv[0]; edges=[]
    for j,(a,b,c) in enumerate(zip(vv,vv[1:],vv[2:])):
        u=(a-b).normalized(); v=(c-b).normalized()
        h=math.acos(max(-1,min(1,u.dot(v))))/2
        R=radius[j] if isinstance(radius,list) else radius
        t=R/math.tan(h)
        p=b+u*t; q=b+v*t
        assert (p-start).dot(b-a)>0, (j,p,start)
        m=b+(u+v).normalized()*(R/math.sin(h)-R)
        edges.extend([cq.Edge.makeLine(start,p),cq.Edge.makeThreePointArc(p,m,q)])
        start=q
    edges.append(cq.Edge.makeLine(start,vv[-1]))
    path=cq.Workplane(obj=cq.Wire.assembleEdges(edges))
    return cq.Workplane(cq.Plane(origin=vv[0],normal=vv[1]-vv[0])).circle(rad).sweep(path,isFrenet=True)

def sense(i):
    if i>=2:return tube([r_hi,r_lo][i-2],.28,.70)
    x,y,b,z,end=(16.55,1.00,-.40,16.20,p1y) if i==0 else (18.55,-.28,-1.75,14.85,p4y)
    y+=dy
    pts=[(19.20,end,wire_z),(x,end,wire_z),(x,y,wire_z),(b,y,wire_z),(b,y,z),(-9,y,z)]
    return tube(pts,.55,[1.65 if i==0 else .62,5,4.15,4.72 if i==0 else 3.40])

def feed(i,rad=.55):
    y,z,sy=(-.28,12.85,-4.8) if i==0 else (1.00,14.2,-3.2)
    return tube([(seat_x,sy,9.85),(-44,sy,9.85),(-32,y,z),(-9,y,z)],rad,6)

feed_single = [(spine_top - 2.0, 12.8), (-1.0, 12.8)]
caplocks = []


def plate():
    """V40 compact haptic grip frame with integrated finger guard and actuator cradle."""
    a = box(spine_top, spine_bot, cy - grip_hw, cy + grip_hw, 14.0 + z_shift, 67.0 + z_shift)
    for u in guide:
        a = a.union(box(spine_top - 1.0, spine_bot, cy - grip_hw, cy + grip_hw, u - 4.5, u + 4.5))
    dust = (cq.Workplane("XZ", origin=(0, cy + grip_hw, 0))
            .moveTo(spine_bot + 0.25, 27.4).lineTo(spine_bot + 0.25, 54.4)
            .lineTo(spine_bot + 2.8, 54.4).lineTo(spine_bot + 4.0, 50.0)
            .lineTo(spine_bot + 4.0, 27.4).close().extrude(2 * grip_hw))
    a = a.union(dust)
    a = a.union(box(spine_bot - 0.5, spine_bot + 1.0, cy - grip_hw, cy + grip_hw, 14.0 + z_shift, 67.0 + z_shift))

    grip = (cq.Workplane("XZ", origin=(0, cy + grip_hw, 0))
            .moveTo(spine_bot + 0.25, -4.6)
            .bezier([(spine_bot + 0.25, -5.8), (-42.0, -5.8), (-42.0, -3.5)], includeCurrent=True)
            .lineTo(-42.0, -1.2)
            .bezier([(-42.0, 2.6), (-38.2, 4.4), (-32.3, 4.4)], includeCurrent=True)
            .lineTo(1.2, 4.4)
            .lineTo(2.4,5.8).lineTo(2.4,17.55)
            .bezier([(2.4,18.55),(1.76,19.15),(.80,19.28)],includeCurrent=True)
            .bezier([(-10.4,20.80),(-22.0,20.78),(-33.6,21.78)],includeCurrent=True)
            .bezier([(-36.5,22.03),(-38.2,23.5),(-40.6,23.5)],includeCurrent=True)
            .lineTo(spine_bot + 0.25, 23.5)
            .close().extrude(2 * grip_hw))
    a = a.union(grip)

    tg_hw = grip_hw
    tg_outer = (cq.Workplane("XZ", origin=(0, cy + tg_hw, 0))
                .moveTo(spine_bot + 0.25, 20.5).lineTo(-33.5, 20.5)
                .bezier([(-31.4, 20.5), (-31.0, 23.0), (-31.0, 29.5)], includeCurrent=True)
                .lineTo(-32.0, 33.0)
                .bezier([(-33.2, 34.6), (-36.5, 35.0), (-39.8, 38.5)], includeCurrent=True)
                .lineTo(spine_bot + 0.25, 38.5)
                .close().extrude(2 * tg_hw))
    tg_inner = (cq.Workplane("XZ", origin=(0, cy + tg_hw + 1.0, 0))
                .moveTo(spine_bot + 1.0, 22.6).lineTo(-34.8, 22.6)
                .bezier([(-33.4, 22.6), (-33.1, 24.4), (-33.1, 29.5)], includeCurrent=True)
                .lineTo(-33.9, 31.8)
                .bezier([(-34.8, 32.8), (-38.2, 32.8), (spine_bot + 1.0, 32.8)], includeCurrent=True)
                .close().extrude(2 * tg_hw + 2.0))
    a = a.union(tg_outer.cut(tg_inner))

    trig = (cq.Workplane("XZ", origin=(0, cy + grip_hw, 0))
            .moveTo(spine_bot + 0.5, 25.4)
            .bezier([(-40.2, 25.0), (-37.4, 26.4), (-35.2, 28.4)], includeCurrent=True)
            .lineTo(-36.0, 30.0)
            .bezier([(-38.6, 28.4), (-41.0, 27.2), (spine_bot + 0.5, 27.5)], includeCurrent=True)
            .close().extrude(2*grip_hw))
    a=a.union(trig)
    ly=cy-grip_hw
    def front_edge(x):
        return 19.45-(x+31)*.065
    def panel(x0,x1,low,inset,depth,radius):
        pts=[(x0,low),(x1,low),(x1,front_edge(x1)-inset),(x0,front_edge(x0)-inset)]
        return cq.Workplane("XZ",origin=(0,ly+depth,0)).polyline(pts).close().extrude(depth+.25).edges("|Y").fillet(radius)
    cut=panel(-31.4,-2.9,6.55,0,.50,1.5).cut(panel(-30.48,-3.82,7.47,.92,.80,.70))
    def stripe(x,f):
        return 7.47+f*(front_edge(x)-.92-7.47)
    for gx in range(-28,-5,3):
        cut=cut.union(box(gx-.40,gx+.40,ly-.1,ly+.48,7.97,front_edge(gx)-1.42))
    for f in (.2,.4,.6,.8):
        ends=[(x,stripe(x,f)+off) for x,off in [(-29.88,-.4),(-4.42,-.4),(-4.42,.4),(-29.88,.4)]]
        cut=cut.union(cq.Workplane("XZ",origin=(0,ly+.48,0)).polyline(ends).close().extrude(.65))
    a=a.cut(cut).cut(cut.mirror("XZ",(0,cy,0)))
    for fx in range(-25,-1,3):
        t=(.8-fx)/34.4
        edge=19.28*(1-t)**3+3*20.8*t*(1-t)**2+3*20.78*t*t*(1-t)+21.78*t**3
        a=a.cut(box(fx-.40,fx+.40,ly-.2,cy+grip_hw+.2,edge-.55,22.6))

    zc=front-L/2
    lo,hi=zc-seat_l/2,zc+seat_l/2
    cradle=box(seat_x-5,spine_top+.45,cy-grip_hw,cy+grip_hw,lo-1.35,hi+1.35)
    cradle=cradle.cut(box(seat_x-6,seat_x,cy-seat_w/2,cy+seat_w/2,lo,hi))
    cradle=cradle.cut(disk(ax,cy,8.5,hi-.25,hi+2))
    a=a.union(cradle)
    for z in (14,19,25):
        a=a.cut(box(seat_x-.2,seat_x+.4,cy-4.4,cy+3.5,z-1.25,z+1.25))

    for z in guide:
        a = a.cut(yc(rail_x, cy - grip_hw - 0.2, z, insert_hole_d, insert_hole_depth)).cut(
            yc(rail_x, cy + grip_hw + 0.2 - insert_hole_depth, z, insert_hole_d, insert_hole_depth)
        )

    for x in base_screws_x:
        a = a.cut(disk(x, cy, 1.65, 3.0, 11.0))


    exit_relief=box(-2.80,1.70,-1.2,1.87,3.65,7.90).edges("|Z").fillet(.52).edges(">Z").fillet(.68)
    return a.cut(passage()).cut(exit_relief)

def passage():
    return tube([(-50,-4,9.85),(-44,-4,9.85),(-32,-.20,13.525),(-1.075,-.20,13.525),(-1.075,-.20,3.15)],2.42,[6,6,4.05])

def diode():
    return yc(32.6,58.745,4.20,2.72,5.21).union(tube(d_hi,.43,1.1)).union(tube(d_lo,.43,1.1))

def slide():
    """V40 compact recoil haptic slide (66 x 20.5 x 20 mm, Z=-7.6..+58.4)."""
    shw = 10.50
    siw = 7.75
    shw = 10.25         # even slimmer 20.5mm slide width!
    s_top = -63.8
    s_bot = spine_bot   # -43.8 (2.60mm above phone case top edge -> sails right over phone & screen!)
    z0, z1 = 10.0 + z_shift, 76.0 + z_shift  # [-7.6, +58.4] -> recoils 5mm to Z=-12.6 (2.95mm past phone screen!)

    a = box(s_top, s_bot, cy - shw, cy + shw, z0, z1)
    for side in (-1, 1):
        bevel_tri = (cq.Workplane("XY", origin=(0, 0, z0 - 1.0))
                     .moveTo(s_top - 0.5, cy + side * (shw + 0.5))
                     .lineTo(s_top - 0.5, cy + side * (shw - 3.1))
                     .lineTo(s_top + 3.1, cy + side * (shw + 0.5))
                     .close().extrude(z1 - z0 + 2.0))
        a = a.cut(bevel_tri)
    a = a.edges(">Z").chamfer(1.15).edges("<Z").fillet(0.85)
    a = a.cut(box(s_top + 1.8, s_bot + 3.0, cy - siw, cy + siw, z0 + 1.8, z1 - 3.2))

    a = a.cut(disk(ax, cy, 9.0, z1 - 2.0, z1 + 1.0))
    a = a.union(disk(ax, cy, 8.0, z1 - 3.0, z1 - 0.4))
    a = a.cut(disk(ax, cy, 5.4, z1 - 3.6, z1 + 1.0))
    a = a.cut(disk(s_bot - 3.0, cy, 4.0, z1 - 1.4, z1 + 1.0))
    a = a.union(disk(s_bot - 3.0, cy, 2.6, z1 - 2.8, z1 - 0.4))

    a = a.cut(box(s_top - 0.5, s_top + 0.75, cy - 2.1, cy + 2.1, z0 + 7.0, z1 - 6.5))
    a = a.union(box(s_top - 1.60, s_top + 0.5, cy - 1.10, cy + 1.10, z1 - 5.5, z1 - 2.2).edges("|Y").fillet(0.35))
    rear_s = box(s_top - 1.80, s_top + 0.5, cy - 4.0, cy + 4.0, z0 + 2.0, z0 + 5.5).edges("|Y").fillet(0.35)
    rear_s = rear_s.cut(box(s_top - 2.5, s_top - 0.35, cy - 1.30, cy + 1.30, z0 + 1.0, z0 + 6.5))
    a = a.union(rear_s)

    a = a.cut(box(s_top - 0.5, s_top + 4.6, cy - 2.8, cy + shw + 1.0, 34.0 + z_shift, 48.5 + z_shift))
    a = a.union(box(s_top + 1.3, s_top + 2.6, cy - 3.0, cy + shw - 1.2, 33.6 + z_shift, 48.9 + z_shift))

    for side in (-1, 1):
        y_face = cy + side * shw
        for sz in range(14, 27, 2):
            zz = sz + z_shift
            a = a.cut(box(s_top + 3.8, rail_x - 4.45, min(y_face - side * 0.70, y_face + side * 0.2),
                          max(y_face - side * 0.70, y_face + side * 0.2), zz - 0.45, zz + 0.45))
        for sz in range(59, 66, 2):
            zz = sz + z_shift
            a = a.cut(box(s_top + 3.8, rail_x - 4.45, min(y_face - side * 0.65, y_face + side * 0.2),
                          max(y_face - side * 0.65, y_face + side * 0.2), zz - 0.45, zz + 0.45))

    bore_end = front + spring_len + .85 + 7.50
    sock = box(s_top + 1.5, ax + 4.2, cy - 4.6, cy + 4.6, front + spring_len + .85, rod_tip_z + .50)
    sock = sock.cut(disk(ax, cy, 4.60, front + spring_len, bore_end))
    sock = sock.cut(xc(ax, cy, bore_end-1.4, 1.8, 5.5))
    for land in (39.0,41.1):
        sock=sock.cut(disk(ax,cy,5.3,land,land+1.1))
    a = a.union(sock)

    for side in (-1, 1):
        y = cy + side * shw
        a=a.cut(box(rail_x-3.60,s_bot+1,min(y-side*.30,y+side),max(y-side*.30,y+side),z0-1,z1+1))
        for z in guide:
            w = 2.80 if side < 0 else 3.15
            a = a.cut(cq.Workplane("XZ", origin=(rail_x, y + 4.0, z + travel / 2)).slot2D(travel + w + 0.6, w, 90).extrude(8.0))


            mid=z+travel/2
            def Ywall(d): return cy+side*(siw+d)
            pts=[(Ywall(d),mid+t) for d,t in [(-.1,-5.65),(.4,-4.9),(.4,4.9),(-.1,5.65)]]
            a=a.cut(cq.Workplane('YZ',origin=(rail_x-.15,0,0)).polyline(pts).close().extrude(3.5))
            def edge(d):
                h=w+2*(.7-d)
                return cq.Workplane('XZ',origin=(rail_x,Ywall(d),mid)).slot2D(travel+h+.6,h,90).val()
            tool=cq.Workplane(obj=cq.Solid.makeLoft([edge(.30),edge(.70)],ruled=True))
            a=a.cut(tool.intersect(box(rail_x,s_bot+1,cy-11,cy+11,mid-5,mid+5)))

    for side in (-1, 1):
        for z in (34.0 + z_shift, 54.0 + z_shift):
            y0 = cy + side * siw
            nub = yc(rail_x, y0 - (0.35 if side > 0 else 0.0), z, 2.4, 0.35).edges("<Y" if side>0 else ">Y").fillet(.18)
            a = a.union(nub)
    return a


def inserts():
    b = []
    for z in guide:
        p = yc(rail_x, cy + grip_hw - 4.0, z, 3.50, 4.0).cut(yc(rail_x, cy + grip_hw - 4.2, z, 2.0, 4.4))
        b.extend([p, p.mirror("XZ", (0, cy, 0))])
    return group(b)


def coil():
    a = box(seat_x - H, seat_x, cy - W / 2, cy + W / 2, front - L, front).edges("|Z").fillet(0.45)
    return a.cut(disk(ax, cy, 4.4, front - L + 2.0, front + 1.0))


def rod():
    return disk(ax, cy, 4.0, front - 13.5, rod_tip_z).union(disk(ax, cy, 7.2, front + spring_len - 0.6, front + spring_len))


def spring(t=0):
    h = spring_len - 0.8 - t
    path = cq.Wire.makeHelix(h / 5, h, 3.0)
    return cq.Workplane("XZ").center(3.0, 0).circle(0.22).sweep(path, isFrenet=True).translate((ax, cy, front + 0.2))


def fix():
    b = []
    for x in base_screws_x:
        b.append(disk(x, my, 5.2, 2.55, 4.1).union(disk(x, my, 1.62, 4.1, 12.1)))
    b.append(disk(lid_screw[0], lid_screw[1], 4.0, arm_top + lid_t, arm_top + lid_t + 1.5).union(
        disk(lid_screw[0], lid_screw[1], 1.62, 2.40, arm_top + lid_t)
    ))
    for x, z in caplocks:
        b.append(yc(x, cy + grip_hw + 1.20, z, 5.2, 1.55).union(yc(x, cy + grip_hw - 4.80, z, 1.62, 6.0)))
    for z in guide:
        p = (yc(rail_x, cy + grip_hw + sh_l, z, sh_head_d, sh_head_h)
             .union(yc(rail_x, cy + grip_hw, z, sh_d, sh_l))
             .union(yc(rail_x, cy + grip_hw - 4.0, z, 2.0, 4.0)))
        b.extend([p.translate((0,dy,2)), p.mirror("XZ", (0, cy, 0)).translate((0,dy,2))])
    return group(b)


def build():
    wA=feed(0)
    wB=feed(1)
    return dict(
        case=shell(),
        steel=inlay(),
        hall_mag=disk(hall_xy[0], hall_xy[1], n52_d, back+.1, back+.1+n52_t),
        frame=frame(),
        magnets=magsafe_ring(0, back+.05, back+.65).translate((0,ring_y-cy,0)),
        pins=header(),
        resistor=yc(27.25,57.85,4.20,2.70,7.0),
        targets=group([disk(X, Y + (i - 1.5) * 2.9, 1.6, -0.34, target_z) for i in range(4)]),
        bracket=plate().translate((0,dy,2)),
        slide=slide().translate((0,dy,2.45)),
        screws=fix(),
        lid=lid(),
        coil=coil().translate((0,dy,2)),
        rod=rod().translate((0,dy,-1)),
        spring=spring(3).translate((0,dy,2)),
        sense=sense(0),
        ground=sense(1),
        jumpers=group([sense(2), sense(3)]),
        wireA=wA.translate((0,dy,2)),
        wireB=wB.translate((0,dy,2)),
        inserts=inserts().translate((0,dy,2)),
        diode=diode(),
        joints=group([disk(X,y,2.10,3.88,4.96) for y in (p1y,p3y,p4y)]),
    )


printable = ["frame","bracket","slide","lid"]



def export():
    import trimesh
    for fmt in ['step','stl']:
        (folder/fmt).mkdir(exist_ok=True,parents=True)
    asm=cq.Assembly(name='T7_V40')
    for name,o in build().items():
        assert o.val().isValid(),name
        asm.add(o,name=name)
        if name not in printable:
            continue
        o.val().exportStep(str(folder/'step'/f'{name}.step'))
        a=dict(frame=180,lid=180,bracket=90,slide=0)[name]
        shape=o.val().rotate((0,0,0),(1,0,0),a)
        b=shape.BoundingBox()
        path=folder/'stl'/f'{name}.stl'
        shape.translate((-b.center.x,-b.center.y,-b.zmin)).exportStl(str(path), tolerance=.01,angularTolerance=.085,relative=False)
        m=trimesh.load(path)
        if not m.is_volume:
            m.update_faces(m.nondegenerate_faces(height=1e-8))
            m.remove_unreferenced_vertices()
            m.export(path)
        assert m.is_volume and m.body_count==1
        print(name,m.extents,m.volume,flush=True)
    asm.export(str(folder/'step'/'assembly.step'))

if __name__=='__main__':
    export()
