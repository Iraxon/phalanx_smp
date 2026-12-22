package com.github.iraxon.procedures;

import java.util.Optional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.github.iraxon.procedures.deepslate_golem_systems.CommanderUUID;
import com.github.iraxon.procedures.deepslate_golem_systems.Commands;
import com.github.iraxon.procedures.deepslate_golem_systems.PhalanxUtils;
import com.github.iraxon.procedures.deepslate_golem_systems.PlayerLiegeUUID;
import com.github.iraxon.procedures.deepslate_golem_systems.Ranks;
import com.github.iraxon.procedures.deepslate_golem_systems.StandardUUID;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber
public class CommanderRightClickProcedureProcedure {
	@SubscribeEvent
	public static void onRightClickEntity(PlayerInteractEvent.EntityInteract event) {
		if (event.getHand() != InteractionHand.MAIN_HAND)
			return;
		execute(event, event.getTarget(), event.getEntity());
	}

	public static void execute(Entity entity, Entity sourceentity) {
		execute(null, entity, sourceentity);
	}

	private static void execute(@Nullable Event event, Entity entity, Entity sourceentity) {
		if (entity instanceof Mob commander && Ranks.isCommander(commander)
				&& sourceentity instanceof Player player) {
			@SuppressWarnings("null")
			@Nonnull
			final var world = commander.level();
			if (PlayerLiegeUUID.isLoyalTo(commander, player)) {

				final Optional<? extends Mob> new_soldier;

				@SuppressWarnings("null")
				@Nonnull
				final Vec3 commander_pos = commander.position();

				if (commander instanceof Skeleton) {

					// Skeleton
					PhalanxUtils.runCommand(world,
							Commands.SUMMON_SKELETON_SOLDIER,
							commander_pos);
					new_soldier = PhalanxUtils.getNearestEntityWithPredicate(
							world,
							Skeleton.class,
							commander_pos,
							1,
							skeleton -> skeleton != null
									&& !PlayerLiegeUUID.isSet(skeleton));
				} else {

					PhalanxUtils.runCommand(world,
							Commands.SUMMON_ZOMBIE_SOLDIER,
							commander_pos);
					new_soldier = PhalanxUtils.getNearestEntityWithPredicate(
							world,
							Zombie.class,
							commander_pos,
							1,
							zombie -> zombie != null
									&& !PlayerLiegeUUID.isSet(zombie));
				}

				new_soldier.ifPresent(soldier -> {
					PlayerLiegeUUID.tryProgramLoyalty(soldier, player);
					StandardUUID.get(commander)
							.ifPresent(commanderStandardUUID -> StandardUUID.set(soldier, commanderStandardUUID));
					CommanderUUID.tryAssignCommander(soldier, commander);
				});
			} else {
				PlayerLiegeUUID.tryProgramLoyalty(commander, player);
			}
		}
	}
}
