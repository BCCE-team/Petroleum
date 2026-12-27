package buildcraft.petroleum;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * Viscous drag, not cobweb physics. Entity.makeStuckInBlock clears velocity
 * during the next move even with a multiplier very close to one.
 * Apply at most the strongest contact drag once per entity tick; multiple
 * intersecting source/flowing blocks must not multiply the penalty.
 */
final class FractionMotion {
    private record Contact(int tick, double horizontal, double vertical) {}

    // A client and an integrated server can both run in this process. Weak
    // keys avoid retaining discarded entities or old worlds.
    private static final Map<Level, Map<Entity, Contact>> WORLDS = new WeakHashMap<>();

    private FractionMotion() {}

    static void contact(Level level, Entity entity, PetroleumFraction fraction) {
        if (fraction.isGas() || entity.isSpectator()) return;
        entity.resetFallDistance();
        synchronized (WORLDS) {
            // Entity equality uses the network ID, which can be shared by
            // the client and integrated server copies. Scope by level first.
            Map<Entity, Contact> contacts = WORLDS.computeIfAbsent(level, ignored -> new WeakHashMap<>());
            Contact last = contacts.get(entity);
            double previousH = last != null && last.tick() == entity.tickCount ? last.horizontal() : 1.0;
            double previousV = last != null && last.tick() == entity.tickCount ? last.vertical() : 1.0;
            double horizontal = Math.min(previousH, fraction.contactDrag.x);
            double vertical = Math.min(previousV, fraction.contactDrag.y);
            if (horizontal == previousH && vertical == previousV) return;
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(
                    horizontal / previousH, vertical / previousV, horizontal / previousH));
            contacts.put(entity, new Contact(entity.tickCount, horizontal, vertical));
        }
    }
}
