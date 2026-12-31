# Hit box parts

Vanilla gives a mob one upright box. Use parts when that is badly wrong: a long limb, a body lying down, a head that
should be hit on its own. A mob that is merely big should just have a bigger box.

```java
public class Boss extends Mob implements PartedMob {
    private final MobParts parts = new MobParts(this);

    public MobParts parts() { return parts; }
    public int partCount() { return 2; } // 0 torso, 1 head

    public PartBox partBox(int index) { // runs on both sides: use only synced state
        return new PartBox(position().add(0, 2 + 2 * index, 0), 2 - index, 2);
    }
    public boolean hurtPart(int index, DamageSource source, float amount) {
        return hurt(source, index == 1 ? amount * 1.5F : amount);
    }
    public boolean hurt(DamageSource source, float amount) { return parts.hurt(source, amount, super::hurt); }
    public void tick() { super.tick(); parts.tick(); }
}
```

The last two methods are required. `parts.tick()` creates, moves and removes the `hitbox_part` entities. `parts.hurt`
makes one swing or blast count once, and hands a melee hit on a part to `hurtPart`.

- A sword swing on a part is run as a swing at the mob, so attack strength, crits, enchantments, durability and
  statistics work. Sweep and crit particles appear at the mob's own box.
- Parts aren't `LivingEntity`, so area attacks and target searches never pick them up. A projectile's `onHitEntity`
  should hurt the entity it hit and put effects on `HitboxPartEntity.livingBehind(hit)`.
- A search for `LivingEntity` only finds the mob's own box. Code that should reach a limb (every player power) uses
  `PartSearch.living(level, area, wanted, fits)` or `PartSearch.ray(shooter, from, to, wanted)`. Both give each mob
  once, with the box that was found. Measure range, cones and sight against that box (`position()`, `centre()`),
  not the mob, or a part far from the base is thrown out again.
- Those searches call the mob's `hurt`, not `hurtPart`. A rule for the whole mob (the stuck tentacle's 1.5 times)
  belongs in `hurt`; `hurtPart` only fits what a melee hit or projectile on one part should change.
- Another mod's attack event (Forge `AttackEntityEvent`, Fabric `AttackEntityCallback`) fires twice for a swing at a
  part: once for the part, once for the mob. Our own code must not put per-swing effects in such an event.
- Tipped arrow effects and punch knockback are lost on a part.
- F3+B shows the boxes.

Diagon's tentacle is the working example: `DiagonTentacleEntity.partBox` follows `data/bentenmod/diagon_tentacle/arc.json`,
which also builds its animation clips.
