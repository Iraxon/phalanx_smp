package com.github.iraxon.procedures.deepslate_golem_systems;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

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

    public static void demote(@Nullable Mob soldier) {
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
}
