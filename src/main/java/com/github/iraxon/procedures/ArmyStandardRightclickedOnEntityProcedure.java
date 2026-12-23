package com.github.iraxon.procedures;

import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

import com.github.iraxon.entity.ArmyStandardEntity;
import com.github.iraxon.procedures.deepslate_golem_systems.PlayerLiegeUUID;
import com.github.iraxon.procedures.deepslate_golem_systems.UnitSpawning;

public class ArmyStandardRightclickedOnEntityProcedure {

	public static void execute(@Nullable LevelAccessor world, @Nullable Entity entity, @Nullable Entity sourceentity) {
		if (world == null) {
			return;
		}
		if (entity instanceof ArmyStandardEntity standard && sourceentity instanceof Player player) {
			if (PlayerLiegeUUID.isLoyalTo(standard, player)) {

				if (player.isCrouching()) {
					UnitSpawning.spawnSkeletonManiple(standard);
				} else {
					UnitSpawning.spawnZombieManiple(standard);
				}

			} else {
				PlayerLiegeUUID.tryProgramLoyalty(standard, player);
			}
		}
	}
}
