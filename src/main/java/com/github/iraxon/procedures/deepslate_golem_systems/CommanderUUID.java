package com.github.iraxon.procedures.deepslate_golem_systems;

import java.util.Optional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

public class CommanderUUID {
    // Common NBT variable functionality
    private static final String KEY = "phalanx_soldier_commander_uuid";

    public static boolean set(@Nonnull Mob entity, @Nonnull String commanderUUID) {
        if (isSet(entity)) {
            return false;
        } else {
            entity.getPersistentData().putString(KEY, commanderUUID);
            return true;
        }
    }

    public static boolean reset(@Nonnull Mob entity) {
        final var result = isSet(entity);
        entity.getPersistentData().remove(KEY);
        return result;
    }

    public static Optional<String> get(@Nonnull Mob entity) {
        final var data = entity.getPersistentData();
        return isSet(entity) ? Optional.of(data.getString(KEY)) : Optional.empty();
    }

    public static boolean isSet(@Nonnull Mob entity) {
        return entity.getPersistentData().contains(KEY);
    }

    // More utilities

    @SuppressWarnings("null")
    public static boolean set(@Nonnull Mob entity, @Nonnull Mob commander) {
        return set(entity, commander.getStringUUID());
    }

    @SuppressWarnings("null")
    public static boolean isAssignedTo(@Nonnull Mob entity, @Nonnull Mob commander) {
        return isAssignedTo(entity, commander.getStringUUID());
    }

    public static boolean isAssignedTo(@Nonnull Mob entity, @Nonnull String commanderUUID) {
        return get(entity).filter(commanderUUID::equals).isPresent();
    }

    public static boolean tryAssignCommander(@Nullable Entity entity, @Nullable Entity maybeCommander) {

        if (entity instanceof Mob soldier && maybeCommander instanceof Mob commander && Ranks.isCommander(commander)
                && !CommanderUUID.isSet(soldier)) {
            CommanderUUID.set(soldier, commander);
            return true;
        }
        return false;
    }
}
