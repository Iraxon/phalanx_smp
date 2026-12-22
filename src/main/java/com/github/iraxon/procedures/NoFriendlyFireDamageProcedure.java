package com.github.iraxon.procedures;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

import javax.annotation.Nullable;

import com.github.iraxon.procedures.deepslate_golem_systems.PlayerLiegeUUID;

@Mod.EventBusSubscriber
public class NoFriendlyFireDamageProcedure {
	@SubscribeEvent
	public static void onEntityAttacked(LivingAttackEvent event) {
		if (event != null && event.getEntity() != null) {
			execute(event, event.getEntity(), event.getSource().getEntity());
		}
	}

	public static void execute(Entity entity, Entity sourceentity) {
		execute(null, entity, sourceentity);
	}

	private static void execute(@Nullable Event event, Entity entity, Entity sourceentity) {
		if (entity == null || sourceentity == null)
			return;
		if (event != null && sourceentity instanceof Mob soldier && PlayerLiegeUUID.isSet(soldier)
				&& PlayerLiegeUUID.areAllies(soldier, entity)) {
			event.setCanceled(true);
		}
	}
}
