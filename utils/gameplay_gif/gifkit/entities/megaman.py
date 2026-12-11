"""Mega Man: run, jump (variable height), fall, land, shoot, hurt.

Kotlin sources:
- core/.../players/PlayerBody.kt (`playerBody`: fixtures, preProcess gravity/friction/clamp), PlayerRun.kt and
  entities/movement/Run.kt (`runStep`), PlayerJump.kt + entities/megaman/behaviors/JumpBehavior.kt,
  world/contacts/rules/FeetBlockRule.kt, HeadBlockRule.kt, world/collisions/MegaCollisionHandler.kt;
- entities/megaman/constants/MegamanValues.kt (all numbers), components/SpritesComponent.kt (sprite size, offsets),
  sprites/MegamanAnimationDefs.kt + MegamanAnimationKeySupplier.kt + MegamanAnimations.buildStandAnimation;
- entities/megaman/handlers/MegamanWeaponsHandler.getSpawnPosition, weapons/MegamanWeaponFire.fireMegaBuster;
- entities/state/Knockbacks.kt, DamageRecoveryComponent.kt, players/MegaPlayer.kt (damage timers).

The scenario drives it with actions (CHOREO_INPUT); each action becomes held buttons for the frames it lasts.
"""
from .. import physics
from ..assets import Animation, Animator, Chain, frames
from ..sources import S
from ..world import DrawItem, Entity, PLAYGROUND, Timer, register

ATLAS = 'Megaman_v3'


class Action:
    def __init__(self, kind, at, **kw):
        self.kind, self.at = kind, at
        self.kw = kw
        self.done = False


@register('Megaman')
class Megaman(Entity):
    SOURCES = ['MM_CLAMP_X', 'MM_CLAMP_Y', 'MM_RUN_1_SCALAR', 'MM_RUN_1_TIME', 'MM_RUN_2_SCALAR', 'MM_RUN_2_TIME',
               'MM_RUN_3_SCALAR', 'MM_RUN_MAX_SPEED', 'MM_RUN_IMPULSE', 'MM_JUMP_VEL', 'MM_GROUND_GRAVITY',
               'MM_JUMP_GRAVITY', 'MM_FALL_GRAVITY', 'MM_BODY_WIDTH', 'MM_BODY_HEIGHT', 'MM_SPRITE_SIZE',
               'MM_SPRITE_AIR_OFFSET_Y', 'PB_FEET_SIZE', 'PB_FEET_GRAVITY_HEIGHT', 'PB_HEAD_SIZE', 'PB_MIN_SPEED',
               'PJ_INIT_FRICTION_Y', 'PJ_END_STOPS_VY', 'STANDARD_RESISTANCE_X', 'STANDARD_RESISTANCE_Y',
               'MM_DEFAULT_FRAME_DUR', 'MM_ANIM_STAND', 'MM_ANIM_RUN', 'MM_ANIM_RUN_TRANS', 'MM_ATLAS']
    APPROX = ['CHOREO_INPUT', 'ONLY_MOVES_RUN_JUMP']

    def __init__(self, world, props=None):
        super().__init__(world, props)
        ppm = world.ppm
        self.body = physics.Body(physics.DYNAMIC, 0, 0, S('MM_BODY_WIDTH') * ppm, S('MM_BODY_HEIGHT') * ppm)
        self.facing = 1 if self.props.get('facing', 'right') == 'right' else -1
        self.actions = []
        self.held = set()
        self.prev_held = set()
        self.running = False
        self.run_time = 0.0
        self.jumping = False
        self.feet_blocks = set()
        self.feet_gravity_blocks = set()
        self.head_blocks = set()
        self.on_ground = False       # BodySense.FEET_ON_GROUND
        self.over_ground = False     # bodyOverGround (feet gravity fixture)
        self.head_touching = False   # BodySense.HEAD_TOUCHING_BLOCK
        self.damage_timer = Timer(S('MM_DAMAGE_DURATION')).set_to_end()
        self.recovery_timer = Timer(S('MM_DAMAGE_RECOVERY_TIME')).set_to_end()
        self.flash_timer = Timer(S('MM_DAMAGE_FLASH_DURATION'))
        self.flash = False
        self.shoot_timer = Timer(S('MM_SHOOT_ANIM_TIME')).set_to_end()
        self.cooldown = Timer(S('BUSTER_COOLDOWN')).set_to_end()
        self._jump_hold_until = None
        self.animator = None

    # ---- state ----
    @property
    def damaged(self):
        return not self.damage_timer.finished()

    @property
    def recovering(self):
        return not self.recovery_timer.finished()

    @property
    def shooting(self):
        return not self.shoot_timer.finished()

    def pressed(self, b):
        return b in self.held

    def just_pressed(self, b):
        return b in self.held and b not in self.prev_held

    def just_released(self, b):
        return b not in self.held and b in self.prev_held

    # ---- choreography (CHOREO_INPUT) ----
    def add_action(self, kind, at, **kw):
        self.actions.append(Action(kind, at, **kw))
        self.actions.sort(key=lambda a: a.at)

    def _intents(self):
        t, ppm = self.world.t, self.ppm
        held = set()
        eps = 1e-9
        # a newer run or run_to replaces an older one that is still going
        started = [a for a in self.actions if a.kind in ('run', 'run_to') and not a.done and t + eps >= a.at]
        for a in started[:-1]:
            a.done = True
        for a in self.actions:
            if a.done or t + eps < a.at:
                continue
            if a.kw.get('at_x') is not None and not a.kw.get('armed'):
                # a position trigger: the action starts on the frame the body center crosses at_x (either way)
                d = self.body.cx - a.kw['at_x'] * ppm
                prev = a.kw.get('prev_d')
                a.kw['prev_d'] = d
                if prev is None or (d != 0 and (prev < 0) == (d < 0)):
                    continue
                a.kw['armed'] = True
                a.at = t
            if a.kind == 'run_to':
                target = a.kw['x'] * ppm
                d = target - self.body.cx
                if 'dir' not in a.kw:
                    a.kw['dir'] = 1 if d > 0 else -1
                if d * a.kw['dir'] <= 0:
                    a.done = True
                    self.log(f'reached x={self.body.cx / ppm:.2f} (run_to {a.kw["x"]})')
                    continue
                held.add('right' if a.kw['dir'] > 0 else 'left')
            elif a.kind == 'run':
                if a.kw.get('until') is not None and t + eps >= a.kw['until']:
                    a.done = True
                    continue
                held.add(a.kw['direction'])
            elif a.kind == 'jump':
                hold = a.kw.get('hold')
                end = a.at + (hold if hold is not None else 2.0)
                if t + eps >= end:
                    a.done = True
                    continue
                if hold is None and t > a.at + 0.05 and not self.jumping:
                    a.done = True   # a full jump: held until the jump ends by itself
                    continue
                held.add('a')
            elif a.kind == 'shoot':
                # the buster fires on B release (onJustReleased): press for one frame, release the next
                if t < a.at + self.world.frame_dt - eps:
                    held.add('b')
                else:
                    a.done = True
            elif a.kind == 'face':
                self.facing = 1 if a.kw['direction'] == 'right' else -1
                a.done = True
        return held

    # ---- frame parts ----
    def controller(self, dt):
        self.prev_held = self.held
        self.held = self._intents()
        for side, name, other in ((1, 'right', 'left'), (-1, 'left', 'right')):
            if self.pressed(name):
                self._run(side, dt)
            elif self.just_released(name) and not self.pressed(other):
                # stopMomentum(true) (the post-action momentum timer is finished outside ice): vx = 0
                self.body.vx = 0.0
                self.run_time = 0.0
                self.running = False
            elif not self.pressed(other):
                self.running = False
        if self.just_released('b') and not self.damaged and self.cooldown.finished():
            self._fire()

    def _run(self, side, dt):
        """PlayerRun.playerRun + Run.runStep, Direction.UP."""
        if self.damaged:
            self.running = False
            return
        self.facing = side
        self.running = True
        self.run_time += dt
        ppm = self.ppm
        threshold = S('MM_RUN_MAX_SPEED') * ppm
        impulse = S('MM_RUN_IMPULSE') * dt * ppm * side
        if self.on_ground:
            if self.run_time < S('MM_RUN_1_TIME'):
                impulse *= S('MM_RUN_1_SCALAR')
            elif self.run_time < S('MM_RUN_2_TIME'):
                impulse *= S('MM_RUN_2_SCALAR')
            else:
                impulse *= S('MM_RUN_3_SCALAR')
        if abs(self.body.vx) < threshold:
            self.body.vx += impulse

    def behaviors(self, dt):
        """PlayerJump.playerJumpBehavior through AbstractBehaviorImpl.update."""
        was = self.jumping
        if self.damaged or self.head_touching or not self.pressed('a'):
            now = False
        elif was:
            now = self.body.vy > 0
        else:
            # canStart: aButtonTask == JUMP; the task is JUMP while the feet touch a block (ONLY_MOVES_RUN_JUMP)
            now = self.just_pressed('a') and self.over_ground
        self.jumping = now
        if now and not was:
            self.body.fric_y = S('PJ_INIT_FRICTION_Y')
            self.body.vy = S('MM_JUMP_VEL') * self.ppm
            self.log(f'jump at x={self.body.cx / self.ppm:.2f}')
        if was and not now:
            self.body.vy = 0.0

    def pre_step(self, dt):
        """PlayerBody preProcess (Direction.UP, standing height)."""
        b, ppm = self.body, self.ppm
        if abs(b.vx) < S('PB_MIN_SPEED') * ppm:
            b.vx = 0.0
        if abs(b.vy) < S('PB_MIN_SPEED') * ppm:
            b.vy = 0.0
        if self.over_ground:
            g = S('MM_GROUND_GRAVITY')
        elif self.jumping:
            g = S('MM_JUMP_GRAVITY')
        else:
            g = S('MM_FALL_GRAVITY')
        b.gx, b.gy = 0.0, g * ppm
        b.def_fric_x, b.def_fric_y = S('STANDARD_RESISTANCE_X'), S('STANDARD_RESISTANCE_Y')
        b.clamp_x, b.clamp_y = S('MM_CLAMP_X') * ppm, S('MM_CLAMP_Y') * ppm

    def _fixtures(self):
        b, ppm = self.body, self.ppm
        fw, fh = S('PB_FEET_SIZE') * ppm, 0.25 * ppm
        feet = physics.Rect(b.cx - fw / 2, b.y - fh / 2, fw, fh)
        gw, gh = (S('MM_BODY_WIDTH') - 0.1) * ppm, S('PB_FEET_GRAVITY_HEIGHT') * ppm
        feet_gravity = physics.Rect(b.cx - gw / 2, b.y - gh / 2, gw, gh)
        hw, hh = S('PB_HEAD_SIZE') * ppm, 0.25 * ppm
        head = physics.Rect(b.cx - hw / 2, b.max_y - hh / 2, hw, hh)
        return feet, feet_gravity, head

    def after_step(self, dt):
        b = self.body
        feet, feet_gravity, head = self._fixtures()
        # contacts (FeetBlockRule, the feet gravity consumer, HeadBlockRule), then collisions
        feet_now, grav_now, head_now = set(), set(), set()
        for i, blk in enumerate(self.world.blocks):
            if feet.overlaps(blk.body):
                feet_now.add(i)
            if feet_gravity.overlaps(blk.body) and not (blk.one_way and b.vy > 0):
                grav_now.add(i)
            if head.overlaps(blk.body) and not blk.one_way:
                head_now.add(i)
        if head_now - self.head_blocks:
            b.vy = 0.0   # HeadBlockRule BEGIN
        self.feet_blocks, self.feet_gravity_blocks, self.head_blocks = feet_now, grav_now, head_now
        was_ground = self.on_ground
        self.on_ground = bool(feet_now)
        self.over_ground = bool(grav_now)
        self.head_touching = bool(head_now)
        if self.on_ground and not was_ground and b.vy <= 0:
            self.log(f'land at x={b.cx / self.ppm:.2f} y={b.y / self.ppm:.2f}')
        for i, blk in enumerate(self.world.blocks):
            if not b.overlaps(blk.body):
                continue
            if blk.one_way and physics.one_way_collision(b, blk.body, i in self.feet_blocks):
                continue
            physics.standard_collision(b, blk.body)
        self._check_damage()

    def _check_damage(self):
        if self.damaged or self.recovering:
            return
        for e in self.world.entities:
            if e.is_damager and not e.dead and e.body is not None and e.body.overlaps(self.body):
                self.take_damage(e)
                return

    def take_damage(self, damager):
        """MegaPlayer.takeDamageFrom + Knockbacks.knockBackFrom (Direction.UP)."""
        self.world.touch(['MM_DAMAGE_DURATION', 'MM_DAMAGE_RECOVERY_TIME', 'MM_DAMAGE_FLASH_DURATION', 'MM_DMG_X',
                          'MM_DMG_Y', 'MM_ANIM_DAMAGED'], ['DAMAGE_SIMPLE'])
        self.damage_timer.reset()
        ppm = self.ppm
        self.body.vx = -S('MM_DMG_X') * ppm if damager.body.x > self.body.x else S('MM_DMG_X') * ppm
        self.body.vy = S('MM_DMG_Y') * ppm
        self.log(f'hurt by {damager.NAME}')
        if hasattr(damager, 'on_damage_inflicted'):
            damager.on_damage_inflicted(self)

    def _fire(self):
        self.world.touch(['MM_BULLET_VEL', 'BULLET_CLAMP', 'BULLET_BODY', 'BULLET_SPRITE', 'BULLET_SPAWN_X_RUN',
                          'BULLET_SPAWN_X_AIR', 'BULLET_SPAWN_Y_AIR', 'BUSTER_COOLDOWN', 'MM_SHOOT_ANIM_TIME',
                          'MM_ANIM_RUN_SHOOT'], ['BUSTER_UNCHARGED'])
        b, ppm = self.body, self.ppm
        if not self.on_ground:
            ox, oy = S('BULLET_SPAWN_X_AIR'), S('BULLET_SPAWN_Y_AIR')
        elif self.running:
            ox, oy = S('BULLET_SPAWN_X_RUN'), 0.0
        else:
            ox, oy = 1.0, 0.0
        x, y = b.cx + ox * ppm * self.facing, b.cy + oy * ppm
        self.world.spawn('Bullet', {'x': x, 'y': y, 'facing': self.facing, 'owner': self})
        self.shoot_timer.reset()
        self.cooldown.reset()
        self.log('shoot')

    def update(self, dt):
        just = False
        if not self.damage_timer.finished():
            self.damage_timer.update(dt)
            just = self.damage_timer.just
        # DamageRecoveryComponent.update(delta, damaged, justFinished)
        if just:
            self.recovery_timer.reset()
            self.flash_timer.reset()
        if self.recovering:
            self.recovery_timer.update(dt)
            self.flash_timer.update(dt)
            if self.flash_timer.finished():
                self.flash_timer.reset()
                self.flash = not self.flash
            if not self.recovering:
                self.flash = False
        self.shoot_timer.update(dt)
        self.cooldown.update(dt)

    # ---- sprite ----
    def _build_animations(self):
        def anim(key, rows, cols, durs, loop=True):
            return Animation(frames(ATLAS, key, rows, cols), durs, loop)
        dur = S('MM_DEFAULT_FRAME_DUR')
        a = {}
        for sfx in ('', '_shoot'):
            trans = anim('run_trans' + sfx, 1, 1, S('MM_ANIM_RUN_TRANS'), loop=False)
            stand = anim('stand', 2, 1, [1.5, 0.15]) if not sfx else anim('stand_shoot', 1, 1, 1.0)
            a['stand' + sfx] = Chain(trans, stand)
            a['run' + sfx] = anim('run' + sfx, 2, 2, dur)
            a['jump' + sfx] = anim('jump' + sfx, 1, 1, 1.0)
        a['damaged'] = anim('damaged', 3, 1, S('MM_ANIM_DAMAGED'))
        return Animator(a)

    def anim_key(self):
        """MegamanAnimationKeySupplier.getAnimationKey + amendKey (uncharged buster)."""
        if self.damaged:
            return 'damaged'
        if self.jumping or not self.over_ground:
            base = 'jump'
        elif self.running:
            base = 'run'
        else:
            base = 'stand'
        return base + ('_shoot' if self.shooting else '')

    def draw(self, dt):
        if self.animator is None:
            self.animator = self._build_animations()
        img = self.animator.animate(self.anim_key(), dt)
        ppm, b = self.ppm, self.body
        size = S('MM_SPRITE_SIZE') * ppm
        y = b.y
        if not self.over_ground:
            y += S('MM_SPRITE_AIR_OFFSET_Y') * ppm
        alpha = 0.0 if self.flash else 1.0
        return [DrawItem(img, (size, size), b.cx, y, 'bottom_center', flip_x=self.facing < 0,
                         priority=(PLAYGROUND, 1), alpha=alpha)]
