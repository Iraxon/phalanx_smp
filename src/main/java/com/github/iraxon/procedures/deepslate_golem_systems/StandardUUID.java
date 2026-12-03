package com.github.iraxon.procedures.deepslate_golem_systems;

import java.util.Optional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.github.iraxon.entity.ArmyStandardEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

public class StandardUUID {
    // Common NBT variable functionality
    private static final String KEY = "phalanx_soldier_standard_uuid";

    public static boolean set(@Nonnull Mob entity, @Nonnull String standardUUID) {
        if (isSet(entity)) {
            return false;
        } else {
            entity.getPersistentData().putString(KEY, standardUUID);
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
    public static boolean set(@Nonnull Mob entity, @Nonnull ArmyStandardEntity standard) {
        return set(entity, standard.getStringUUID());
    }

    @SuppressWarnings("null")
    public static boolean isAssignedTo(@Nonnull Mob entity, @Nonnull ArmyStandardEntity standard) {
        return isAssignedTo(entity, standard.getStringUUID());
    }

    public static boolean isAssignedTo(@Nonnull Mob entity, @Nonnull String standardUUID) {
        return get(entity).filter(standardUUID::equals).isPresent();
    }

    public static boolean tryAssignStandard(@Nullable Entity entity, @Nullable Entity standard) {

        if (entity instanceof Mob m && standard instanceof ArmyStandardEntity s && !StandardUUID.isSet(m)) {
            StandardUUID.set(m, s);
            return true;
        }
        return false;
    }
}
