package io.github.imjakedeason.foundation.cleanup.paper;

import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntitySnapshot;
import io.github.imjakedeason.foundation.cleanup.core.entity.Traits;
import org.bukkit.entity.Ambient;
import org.bukkit.entity.Animals;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.NPC;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.WaterMob;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;

import java.util.Optional;

/**
 * Converts Bukkit entities into {@code core} snapshots. Only dropped items, experience orbs
 * and living mobs are candidates; players, armor stands, the two bosses, vehicles, frames and projectiles
 * are never offered for removal.
 */
final class EntityMapper {

    private static final EquipmentSlot[] CARRIED_SLOTS = {
            EquipmentSlot.HAND, EquipmentSlot.OFF_HAND,
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private EntityMapper() { }

    static Optional<EntitySnapshot> snapshot(Entity entity) {
        EntityCategory category = categoryOf(entity);
        if (category == null) {
            return Optional.empty();
        }
        return Optional.of(new EntitySnapshot(
                entity.getUniqueId(),
                entity.getType().key().asString(),
                category,
                entity.getWorld().getName(),
                (int) Math.floor(entity.getX()) >> 4,
                (int) Math.floor(entity.getZ()) >> 4,
                Math.max(0, entity.getTicksLived()),
                traitsOf(entity)));
    }

    private static EntityCategory categoryOf(Entity entity) {
        if (entity instanceof Player || entity instanceof ArmorStand
                || entity.getType() == EntityType.ENDER_DRAGON || entity.getType() == EntityType.WITHER) {
            return null;
        }
        if (entity instanceof Item) {
            return EntityCategory.ITEM;
        }
        if (entity instanceof ExperienceOrb) {
            return EntityCategory.XP_ORB;
        }
        if (entity instanceof LivingEntity) {
            if (entity instanceof Enemy) {
                return EntityCategory.HOSTILE;
            }
            if (entity instanceof Animals || entity instanceof WaterMob
                    || entity instanceof Ambient || entity instanceof NPC) {
                return EntityCategory.PASSIVE;
            }
            return EntityCategory.OTHER;
        }
        return null;
    }

    private static Traits traitsOf(Entity entity) {
        boolean tamed = entity instanceof Tameable t && t.isTamed();
        boolean leashed = entity instanceof LivingEntity living && living.isLeashed();
        boolean thrownByPlayer = entity instanceof Item item && item.getThrower() != null;
        return new Traits(
                entity.customName() != null,
                tamed,
                leashed,
                !entity.getPassengers().isEmpty(),
                carriesItems(entity),
                thrownByPlayer);
    }

    private static boolean carriesItems(Entity entity) {
        if (!(entity instanceof LivingEntity living)) {
            return false;
        }
        EntityEquipment equipment = living.getEquipment();
        if (equipment == null) {
            return false;
        }
        for (EquipmentSlot slot : CARRIED_SLOTS) {
            if (!equipment.getItem(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
