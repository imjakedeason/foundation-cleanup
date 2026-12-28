package io.github.imjakedeason.foundation.cleanup.fabric;

import io.github.imjakedeason.foundation.cleanup.core.entity.EntityCategory;
import io.github.imjakedeason.foundation.cleanup.core.entity.EntitySnapshot;
import io.github.imjakedeason.foundation.cleanup.core.entity.Traits;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/**
 * Converts Minecraft entities into {@code core} snapshots. Only dropped items, experience orbs
 * and living mobs are candidates. Players, armor stands and the two bosses are never offered
 * for removal; vehicles, frames and projectiles are not living and are skipped too.
 */
final class EntityMapper {

    private static final EquipmentSlot[] CARRIED_SLOTS = {
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private EntityMapper() { }

    static Optional<EntitySnapshot> snapshot(Entity entity, String worldName) {
        EntityCategory category = categoryOf(entity);
        if (category == null) {
            return Optional.empty();
        }
        BlockPos pos = entity.blockPosition();
        return Optional.of(new EntitySnapshot(
                entity.getUUID(),
                EntityType.getKey(entity.getType()).toString(),
                category,
                worldName,
                pos.getX() >> 4,
                pos.getZ() >> 4,
                Math.max(0, entity.tickCount),
                traitsOf(entity)));
    }

    private static EntityCategory categoryOf(Entity entity) {
        EntityType<?> type = entity.getType();
        if (entity instanceof Player || type == EntityType.ARMOR_STAND
                || type == EntityType.ENDER_DRAGON || type == EntityType.WITHER) {
            return null;
        }
        if (entity instanceof ItemEntity) {
            return EntityCategory.ITEM;
        }
        if (entity instanceof ExperienceOrb) {
            return EntityCategory.XP_ORB;
        }
        if (entity instanceof LivingEntity) {
            MobCategory group = type.getCategory();
            return switch (group) {
                case MONSTER -> EntityCategory.HOSTILE;
                case CREATURE, AMBIENT, AXOLOTLS, UNDERGROUND_WATER_CREATURE, WATER_CREATURE, WATER_AMBIENT ->
                        EntityCategory.PASSIVE;
                default -> EntityCategory.OTHER;
            };
        }
        return null;
    }

    private static Traits traitsOf(Entity entity) {
        boolean tamed = entity instanceof OwnableEntity owned && owned.getOwnerReference() != null;
        boolean leashed = entity instanceof Mob mob && mob.isLeashed();
        boolean thrownByPlayer = entity instanceof ItemEntity item && item.getOwner() instanceof Player;
        return new Traits(
                entity.hasCustomName(),
                tamed,
                leashed,
                entity.isVehicle(),
                carriesItems(entity),
                thrownByPlayer);
    }

    private static boolean carriesItems(Entity entity) {
        if (!(entity instanceof LivingEntity living)) {
            return false;
        }
        for (EquipmentSlot slot : CARRIED_SLOTS) {
            if (!living.getItemBySlot(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
