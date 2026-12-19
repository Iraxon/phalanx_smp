package com.github.iraxon.procedures;

import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.github.iraxon.entity.ArmyStandardEntity;
import com.github.iraxon.procedures.deepslate_golem_systems.Ranks;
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

				// Skeleton
				PhalanxUtils.runCommand(world,
						"summon skeleton ~ ~ ~ {HandItems:[{id:\"minecraft:air\",Count:1b},{}],ArmorItems:[{},{},{},{id:\"minecraft:golden_helmet\",Count:1b,tag:{Unbreakable:1b,Enchantments:[{id:\"minecraft:vanishing_curse\",lvl:1s}]}}],ArmorDropChances:[0.085F,0.085F,0.085F,0.000F]}",
						standard_pos);
				final Optional<Skeleton> new_soldier = PhalanxUtils.getNearestEntityWithPredicate(
						world,
						Skeleton.class,
						standard_pos,
						1,
						skeleton -> skeleton != null
								&& !PlayerLiegeUUID.isSet(skeleton));

				new_soldier.ifPresent(g -> {
					PlayerLiegeUUID.tryProgramLoyalty(g, player);
					StandardUUID.tryAssignStandard(g, standard);
					Ranks.makeCommander(g);
				});
			} else {
				PlayerLiegeUUID.tryProgramLoyalty(standard, player);
			}
		}
	}
}
