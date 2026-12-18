"""Port of the engine body physics.

Sources:
- `engine/.../world/body/Body.kt` `process(delta)`: friction, gravity, clamp, translate, in that order.
- `engine/.../world/body/PhysicsData.kt`: the defaults.
- `engine/.../world/WorldSystem.kt` `process`/`cycle`: the accumulator and the step order.
- `engine/.../world/collisions/StandardCollisionHandler.kt` and `core/.../world/collisions/MegaCollisionHandler.kt`
  (the COLLIDE_DOWN_ONLY rule): the collision resolution.

Units are game px (y up) and seconds. Approximations: WORLD_SINGLE_PASS.
"""
import math

DYNAMIC, STATIC, ABSTRACT = 'dynamic', 'static', 'abstract'
BIG = 3.4028235e38  # Float.MAX_VALUE, the default velocity clamp


class Rect:
    __slots__ = ('x', 'y', 'w', 'h')

    def __init__(self, x, y, w, h):
        self.x, self.y, self.w, self.h = x, y, w, h

    @property
    def max_x(self):
        return self.x + self.w

    @property
    def max_y(self):
        return self.y + self.h

    @property
    def cx(self):
        return self.x + self.w / 2

    @property
    def cy(self):
        return self.y + self.h / 2

    def overlaps(self, o):
        # com.badlogic.gdx.math.Rectangle.overlaps: strict, so touching edges do not overlap
        return self.x < o.x + o.w and self.x + self.w > o.x and self.y < o.y + o.h and self.y + self.h > o.y

    def overlaps_circle(self, cx, cy, r):
        nx = min(max(cx, self.x), self.max_x)
        ny = min(max(cy, self.y), self.max_y)
        return (nx - cx) ** 2 + (ny - cy) ** 2 < r * r

    def copy(self):
        return Rect(self.x, self.y, self.w, self.h)

    def __repr__(self):
        return f'Rect({self.x:.2f},{self.y:.2f},{self.w:.2f},{self.h:.2f})'


def intersection(a, b):
    """Intersector.intersectRectangles: the overlap rectangle, or None."""
    if not a.overlaps(b):
        return None
    x, y = max(a.x, b.x), max(a.y, b.y)
    return Rect(x, y, min(a.max_x, b.max_x) - x, min(a.max_y, b.max_y) - y)


class Body(Rect):
    """Body + PhysicsData. (x, y) is the bottom left corner."""
    __slots__ = ('type', 'vx', 'vy', 'gx', 'gy', 'clamp_x', 'clamp_y', 'fric_x', 'fric_y', 'def_fric_x',
                 'def_fric_y', 'fric_apply_x', 'fric_apply_y', 'gravity_on', 'apply_fric_x', 'apply_fric_y',
                 'receive_fric_x', 'receive_fric_y')

    def __init__(self, type_, x=0.0, y=0.0, w=0.0, h=0.0):
        super().__init__(x, y, w, h)
        self.type = type_
        self.vx = self.vy = 0.0
        self.gx = self.gy = 0.0
        self.clamp_x = self.clamp_y = BIG
        self.fric_x = self.fric_y = 1.0          # frictionOnSelf
        self.def_fric_x = self.def_fric_y = 1.0  # defaultFrictionOnSelf
        self.fric_apply_x = self.fric_apply_y = 0.0  # frictionToApply (blocks)
        self.gravity_on = True
        self.apply_fric_x = self.apply_fric_y = True
        self.receive_fric_x = self.receive_fric_y = True

    def set_center(self, cx, cy):
        self.x, self.y = cx - self.w / 2, cy - self.h / 2

    def set_bottom_center(self, cx, by):
        self.x, self.y = cx - self.w / 2, by


def process(body, dt):
    """Body.process(delta), line for line."""
    if body.apply_fric_x and body.fric_x > 0:
        body.vx *= math.exp(-body.fric_x * dt)
    if body.apply_fric_y and body.fric_y > 0:
        body.vy *= math.exp(-body.fric_y * dt)
    body.fric_x, body.fric_y = body.def_fric_x, body.def_fric_y
    if body.gravity_on:
        body.vx += body.gx * dt
        body.vy += body.gy * dt
    body.vx = max(-abs(body.clamp_x), min(abs(body.clamp_x), body.vx))
    body.vy = max(-abs(body.clamp_y), min(abs(body.clamp_y), body.vy))
    body.x += body.vx * dt
    body.y += body.vy * dt


def standard_collision(dyn, static):
    """StandardCollisionHandler.handleCollision for a DYNAMIC body and a STATIC body."""
    o = intersection(dyn, static)
    if o is None:
        return False
    if o.w > o.h:
        if dyn.receive_fric_x:
            dyn.fric_x += static.fric_apply_x
        dyn.y += o.h if dyn.y > static.y else -o.h
    else:
        if dyn.receive_fric_y:
            dyn.fric_y += static.fric_apply_y
        dyn.x += o.w if dyn.x > static.x else -o.w
    return True


def one_way_collision(dyn, static, has_feet_block):
    """MegaCollisionHandler, COLLIDE_DOWN_ONLY and Direction.UP. True = handled (no standard resolution)."""
    if dyn.vy > 0:
        return True
    if has_feet_block:
        dyn.y = static.max_y
        dyn.fric_x += static.fric_apply_x
        return True
    return dyn.y < static.max_y


class StepClock:
    """WorldSystem's accumulator: how many fixed steps run in each game frame."""

    def __init__(self, fixed_step, frame_dt):
        self.fixed_step = fixed_step
        self.frame_dt = frame_dt
        self.acc = 0.0

    def steps(self):
        self.acc += self.frame_dt
        n = 0
        # the float32 accumulator of the game can differ from this double one by a step every few seconds
        while self.acc >= self.fixed_step - 1e-12:
            self.acc -= self.fixed_step
            n += 1
        return n
