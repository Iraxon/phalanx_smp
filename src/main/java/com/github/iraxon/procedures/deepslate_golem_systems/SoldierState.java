package com.github.iraxon.procedures.deepslate_golem_systems;

import java.util.Objects;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.github.iraxon.entity.DeepslateGolemEntity;
import com.github.iraxon.procedures.deepslate_golem_systems.PhalanxUtils.Vec3NBT;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * This is the home of low-level methods
 * to micromanage the troops. They are meant
 * to be called as part of more complicated
 * orders.
 */
public class SoldierState {

    private static final String KEY_STATE_TYPE = "phalanx_soldier_state_type";
    private static final String KEY_STATE_PAYLOAD = "phalanx_soldier_state_payload";

    private static final String STATE_TYPE_STRING_MOVE = "move";
    private static final String STATE_TYPE_STRING_FOLLOW = "follow";
    private static final String STATE_TYPE_STRING_HALT = "halt";

    private static final String KEY_MOVE_STATE_MOVE_POSITION = "movePosition";
    private static final String KEY_MOVE_STATE_LOOK_VECTOR = "lookVector";

    private static final String KEY_FOLLOW_STATE_TARGET = "target";

    public static void soldierMove(Mob soldier, @Nullable Vec3 moveTarget, @Nullable Vec3 lookVector) {
        if (soldier == null) {
            return;
        }
        final var data = soldier.getPersistentData();
        data.putString(KEY_STATE_TYPE, STATE_TYPE_STRING_MOVE);
        var payload = new CompoundTag();
        Vec3NBT.storeVec3(payload, KEY_MOVE_STATE_MOVE_POSITION, moveTarget);
        Vec3NBT.storeVec3(payload, KEY_MOVE_STATE_LOOK_VECTOR, lookVector);
        data.put(KEY_STATE_PAYLOAD, payload);
    }

    public static void soldierFollow(Mob soldier, LivingEntity followTarget) {
        if (soldier == null) {
            return;
        }
        final var data = soldier.getPersistentData();
        data.putString(KEY_STATE_TYPE, STATE_TYPE_STRING_FOLLOW);
        var payload = new CompoundTag();
        payload.putString(KEY_FOLLOW_STATE_TARGET, Objects.requireNonNull(followTarget.getStringUUID()));
        data.put(KEY_STATE_PAYLOAD, payload);
    }

    public static void soldierHalt(Mob soldier) {
        if (soldier == null) {
            return;
        }
        final var data = soldier.getPersistentData();
        data.putString(KEY_STATE_TYPE, STATE_TYPE_STRING_HALT);
        data.remove(KEY_STATE_PAYLOAD);
    }

    public static void soldierTick(Mob soldier) {
        if (soldier == null) {
            return;
        }

        final String typeString;
        final CompoundTag payload;
        {
            final var data = soldier.getPersistentData();
            typeString = data.getString(KEY_STATE_TYPE);
            payload = Objects.requireNonNull(data.getCompound(KEY_STATE_PAYLOAD));
        }

        switch (typeString) {
            case STATE_TYPE_STRING_MOVE -> {
                final var move_target = Vec3NBT.retrieveVec3(payload, KEY_MOVE_STATE_MOVE_POSITION);
                final var look_vector = Vec3NBT.retrieveVec3(payload, KEY_MOVE_STATE_LOOK_VECTOR);
                standAtTick(soldier, move_target, look_vector);
            }
            case STATE_TYPE_STRING_FOLLOW -> {
                final var follow_target = PhalanxUtils.getEntityByUUID(
                        Objects.requireNonNull(soldier.level()),
                        LivingEntity.class,
                        Objects.requireNonNull(soldier.position()), 64,
                        payload.getString(KEY_FOLLOW_STATE_TARGET));

                follow_target.ifPresent(target -> followEntityTick(soldier, target));
            }

            // default is "halt"
            default -> standAtTick(soldier, null, null);
        }
    }

    /**
     * @param soldier
     * @param destinationPosition Pass null to make the soldier use its own position
     * @param lookVector          Relative to soldier's eyes. I.e. A (0, 0, 1) makes
     *                            the soldier face due south, not at the point (0, 0
     *                            1)
     */
    private static void standAtTick(Mob soldier, @Nullable Vec3 destinationPosition, @Nullable Vec3 lookVector) {

        if (soldier == null) {
            return;
        }

        @SuppressWarnings("null")
        @Nonnull
        final var currentPosition = soldier.position();

        final double positionRadius = 0.75;
        final boolean atDestination = (destinationPosition == null) || destinationPosition.subtract(currentPosition)
                .horizontalDistanceSqr() < positionRadius * positionRadius;

        if (atDestination) {
            soldier.getNavigation().stop();
        } else {
            final var nonnullDestination = Objects.requireNonNull(destinationPosition);
            // Null destination is impossible in this branch
            soldier.getNavigation().moveTo(nonnullDestination.x, nonnullDestination.y,
                    nonnullDestination.z, 1.0);
        }

        if (atDestination && lookVector != null) {

            @SuppressWarnings("null")
            @Nonnull
            final var lookPosition = soldier.getEyePosition().add(lookVector);

            soldier.lookAt(EntityAnchorArgument.Anchor.EYES, lookPosition);
        }
    }

    private static void followEntityTick(Mob soldier, Entity target) {
        if (soldier == null || target == null) {
            return;
        }

        final var followDistance = 0.5;

        @SuppressWarnings("null")
        @Nonnull
        final var offset = soldier.position().subtract(target.position()).normalize().scale(followDistance);
        final var movePosition = target.position().add(offset);

        soldier.getNavigation().moveTo(movePosition.x, movePosition.y, movePosition.z, 1.3);
    }

    private static void attackEntity(Mob soldier, LivingEntity target) {
        if (soldier == null || target == null) {
            return;
        }
        followEntityTick(soldier, target);
        soldier.setTarget(target);
    }

    public static String manifest(Mob soldier) {
        if (soldier == null) {
            return "Null entity";
        }
        final var data = soldier.getPersistentData();
        return "\n" + data.getString(KEY_STATE_TYPE) + "\n" + data.getCompound(KEY_STATE_PAYLOAD).toString();
    }
}
