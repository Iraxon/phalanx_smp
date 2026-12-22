package com.github.iraxon.procedures;

import com.github.iraxon.entity.ArmyStandardEntity;
import com.github.iraxon.procedures.deepslate_golem_systems.PlayerLiegeUUID;
import com.github.iraxon.procedures.deepslate_golem_systems.Ranks;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber
public class NoFriendlyFireProcedure {

	/**
	 * Checks every assignment of attack target for validity.
	 * If the old and new targets are both forbidden, the target is set
	 * to null.
	 * If only the new target is forbidden, the old target is used.
	 *
	 * @param event
	 */
	@SubscribeEvent
	public static void onEntitySetsAttackTarget(LivingChangeTargetEvent event) {
		final LivingEntity attacker = event.getEntity();
		final LivingEntity newTarget = event.getNewTarget();
		final LivingEntity oldTarget = event.getOriginalTarget();

		final boolean shouldNotAttack = attacker instanceof ArmyStandardEntity;

		final boolean newTargetForbidden = newTarget != null && (newTarget instanceof ArmyStandardEntity
				|| PlayerLiegeUUID.areAllies(attacker, newTarget));
		final boolean oldTargetForbidden = oldTarget != null && PlayerLiegeUUID.areAllies(attacker, oldTarget);

		if (shouldNotAttack || (newTargetForbidden && oldTargetForbidden)) {
			event.setNewTarget(null);
		} else if (newTargetForbidden) {
			event.setCanceled(true);
		}
	}

	/**
	 * Does nothing; here in case MCreator needs it
	 */
	public static void execute() {
	}
}
