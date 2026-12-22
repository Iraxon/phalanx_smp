package com.github.iraxon.procedures;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;

import javax.annotation.Nullable;

@Mod.EventBusSubscriber
public class WorldTickProcedure {
	@SubscribeEvent
	public static void onWorldTick(TickEvent.LevelTickEvent event) {
		if (event.phase == TickEvent.Phase.END) {
			execute(event);
		}
	}

	public static void execute() {
		execute(null);
	}

	@SuppressWarnings("null")
	private static void execute(@Nullable Event event) {
		if (!(event instanceof TickEvent.LevelTickEvent t) || t.phase != TickEvent.Phase.END) {
			return;
		}

		if (!(t.level instanceof ServerLevel world)) {
			return;
		}

		for (Entity e : world.getAllEntities()) {

			final var pos = e.position();

			if (world.isPositionEntityTicking(BlockPos.containing(pos)) && e.isAlive()) {

				DeepslateGolemAIProcedure.execute(world, pos.x, pos.y, pos.z, e);
			}
		}
	}
}
