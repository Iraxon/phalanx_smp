package com.github.iraxon.procedures.deepslate_golem_systems;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.github.iraxon.entity.ArmyStandardEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

public class Ranks {

    @Nonnull
    private static String RANK_KEY = "phalanx_soldier_rank";

    @Nonnull
    private static String RANK_DEFAULT = "phalanx_common_soldier";
    @Nonnull
    private static String RANK_COMMANDER = "phalanx_commander";

    public static void makeCommander(@Nullable Mob soldier) {
        if (soldier == null) {
            return;
        }
        soldier.getPersistentData().putString(RANK_KEY, RANK_COMMANDER);
    }

    public static void demoteToCommonSoldier(@Nullable Mob soldier) {
        if (soldier == null) {
            return;
        }
        soldier.getPersistentData().putString(RANK_KEY, RANK_DEFAULT);
    }

    public static boolean isCommander(@Nullable Mob soldier) {
        if (soldier == null) {
            return false;
        }
        final String rankString = soldier.getPersistentData().getString(RANK_KEY);

        return rankString.equals(RANK_COMMANDER);
    }

    public static Optional<List<Mob>> getSubordinates(@Nullable Entity entity) {
        if (entity instanceof Mob commanderOfInterest && PlayerLiegeUUID.isSet(commanderOfInterest)) {

            @SuppressWarnings("null")
            @Nonnull
            final var world = commanderOfInterest.level();
            @SuppressWarnings("null")
            @Nonnull
            final var pos = commanderOfInterest.position();
            @SuppressWarnings("null")
            @Nonnull
            final String interestUUID = commanderOfInterest.getStringUUID();

            // If the entity is an army standard, find commanders who have it as their
            // standard
            if (commanderOfInterest instanceof ArmyStandardEntity) {
                return Optional.of(PhalanxUtils.getEntitiesWithPredicate(
                        world,
                        Mob.class,
                        pos,
                        180,
                        e -> Ranks.isCommander(e) && StandardUUID.isAssignedTo(e, interestUUID))
                        .sorted((a, b) -> {
                            return a.getStringUUID().compareTo(b.getStringUUID());
                        }).toList());
            }

            // Otherwise get soldiers who have this mob as their commander
            return Optional.of(PhalanxUtils.getEntitiesWithPredicate(
                    world,
                    Mob.class,
                    pos,
                    90,
                    e -> CommanderUUID.isAssignedTo(e, interestUUID)).sorted((a, b) -> {
                        return a.getStringUUID().compareTo(b.getStringUUID());
                    }).toList());
        } else {
            return Optional.empty();
        }
    }
}
