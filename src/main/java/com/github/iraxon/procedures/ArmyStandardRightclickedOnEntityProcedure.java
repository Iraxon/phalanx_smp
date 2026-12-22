package com.github.iraxon.procedures;

import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.github.iraxon.entity.ArmyStandardEntity;
import com.github.iraxon.procedures.deepslate_golem_systems.Ranks;
import com.github.iraxon.procedures.deepslate_golem_systems.Commands;
import com.github.iraxon.procedures.deepslate_golem_systems.PhalanxUtils;
import com.github.iraxon.procedures.deepslate_golem_systems.PlayerLiegeUUID;
import com.github.iraxon.procedures.deepslate_golem_systems.StandardUUID;

public class ArmyStandardRightclickedOnEntityProcedure {

	public static void execute(@Nullable LevelAccessor world, @Nullable Entity entity, @Nullable Entity sourceentity) {
		if (world == null) {
			return;
		}
		if (entity instanceof ArmyStandardEntity standard && sourceentity instanceof Player player) {
			if (PlayerLiegeUUID.isLoyalTo(standard, player)) {

				@SuppressWarnings("null")
				@Nonnull
				final Vec3 standard_pos = standard.position();

				// Golem
				// PhalanxUtils.spawnMob(world, standard_pos,
				// PhalanxSmpModEntities.DEEPSLATE_GOLEM);
				// // Find the golem we just spawned
				// new_soldier = PhalanxUtils.getNearestEntityWithPredicate(
				// world,
				// DeepslateGolemEntity.class,
				// standard_pos,
				// 1,
				// golem -> golem != null
				// && !PlayerLiegeUUID.isSet(golem));

				final Optional<? extends Mob> new_soldier;

				if (player.isCrouching()) {

					// Skeleton
					PhalanxUtils.runCommand(world,
							Commands.SUMMON_SKELETON_COMMANDER,
							standard_pos);
					new_soldier = PhalanxUtils.getNearestEntityWithPredicate(
							world,
							Skeleton.class,
							standard_pos,
							1,
							skeleton -> skeleton != null
									&& !PlayerLiegeUUID.isSet(skeleton));
				} else {

					PhalanxUtils.runCommand(world,
							Commands.SUMMON_ZOMBIE_COMMANDER,
							standard_pos);
					new_soldier = PhalanxUtils.getNearestEntityWithPredicate(
							world,
							Zombie.class,
							standard_pos,
							1,
							zombie -> zombie != null
									&& !PlayerLiegeUUID.isSet(zombie));
				}

				new_soldier.ifPresent(soldier -> {
					PlayerLiegeUUID.tryProgramLoyalty(soldier, player);
					StandardUUID.tryAssignStandard(soldier, standard);
					Ranks.makeCommander(soldier);
				});
			} else {
				PlayerLiegeUUID.tryProgramLoyalty(standard, player);
			}
		}
	}
}
