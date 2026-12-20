package com.github.iraxon.procedures.deepslate_golem_systems;

import java.util.List;
import java.util.Objects;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.github.iraxon.entity.ArmyStandardEntity;
import com.github.iraxon.procedures.deepslate_golem_systems.PhalanxUtils.Vec3NBT;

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

        makeSubordinatesFollowIfCommander(soldier);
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

        makeSubordinatesFollowIfCommander(soldier);
    }

    public static void soldierHalt(Mob soldier) {
        if (soldier == null) {
            return;
        }
        final var data = soldier.getPersistentData();
        data.putString(KEY_STATE_TYPE, STATE_TYPE_STRING_HALT);
        data.remove(KEY_STATE_PAYLOAD);

        makeSubordinatesFollowIfCommander(soldier);

    }

    private static void makeSubordinatesFollowIfCommander(@Nullable Mob maybeCommander) {

        if (maybeCommander instanceof ArmyStandardEntity s) {

            ArmyUnit previous = new ArmyStandardUnit(s);
            for (ArmyUnit current : getUnits(s)) {
                current.formColumnFollowing(previous);
                previous = current;
            }

        } else if (maybeCommander != null && Ranks.isCommander(maybeCommander)) {

            final NormalUnit unit = NormalUnit.of(maybeCommander);

            unit.formColumn();
        }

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

    private static void standAtTick(Mob soldier, @Nullable Vec3 destinationPosition, @Nullable Vec3 lookVector) {
        standAtTick(soldier, destinationPosition, lookVector, 1.0);
    }

    /**
     * @param soldier
     * @param destinationPosition Pass null to make the soldier use its own position
     * @param lookVector          Relative to soldier's eyes. I.e. A (0, 0, 1) makes
     *                            the soldier face due south, not at the point (0, 0
     *                            1)
     * @param walkSpeed
     */
    private static void standAtTick(Mob soldier, @Nullable Vec3 destinationPosition, @Nullable Vec3 lookVector,
            double walkSpeed) {

        if (soldier == null) {
            return;
        }

        @SuppressWarnings("null")
        @Nonnull
        final var currentPosition = soldier.position();

        final double positionRadius = 0.1;
        final boolean atDestination = (destinationPosition == null) || destinationPosition.subtract(currentPosition)
                .horizontalDistanceSqr() < positionRadius * positionRadius;

        if (atDestination) {
            soldier.getNavigation().stop();
            // PhalanxUtils.runCommand(soldier.level(), "say Hello, at destination",
            // soldier.position());
        } else {
            // PhalanxUtils.runCommand(soldier.level(), "say Hello, not yet at destination",
            // soldier.position());
            final var nonnullDestination = Objects.requireNonNull(destinationPosition);
            // Null destination is impossible in this branch
            soldier.getNavigation().moveTo(nonnullDestination.x, nonnullDestination.y,
                    nonnullDestination.z, 1.0);
        }

        if ((atDestination || soldier.getNavigation().isDone()) && lookVector != null) {

            @SuppressWarnings("null")
            @Nonnull
            final var lookPosition = soldier.getEyePosition().add(lookVector);

            attentionForceLookIfUndisturbed(soldier, lookPosition);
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

        standAtTick(soldier, movePosition, /* offset.scale(-1) */ null, 1.3);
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

    private static void attentionForceLookIfUndisturbed(@Nonnull Mob mob, @Nonnull Vec3 lookPosition) {
        // PhalanxUtils.runCommand(mob.level(), "say Hello, force look is starting",
        // targetPosition);
        final var motionWithoutGravity = mob.getDeltaMovement().add(new Vec3(0, 0.07, 0)).length();
        if (mob.onGround()
                && motionWithoutGravity < 0.04
                && mob.getLastDamageSource() == null
                && !mob.isInWater()
                && !mob.isInLava()
                && !mob.isInPowderSnow
                && !mob.isOnFire()) {

            final String lookPosString = lookPosition.x + " " + lookPosition.y + " " + lookPosition.z;
            PhalanxUtils.runCommandAsEntity(
                    "/execute anchored eyes facing " + lookPosString
                            + " run tp @s ~ ~ ~ ~ ~",
                    mob);

            // PhalanxUtils.runCommand(mob.level(), "say Hello, force look is passing
            // conditions", targetPosition);
        }
    }

    // NOTE: This code did NOT work when it was tried!

    // private static void forceLook(Mob mob, Vec3 target) {
    // if (mob == null || target == null)
    // return;

    // final float yawSpeedDeg = mob.getHeadRotSpeed();
    // final float pitchSpeedDeg = mob.getMaxHeadXRot();

    // // --- copied from LookControl#getYRotD / getXRotD ---
    // double dx = target.x - mob.getX();
    // double dy = target.y - mob.getEyeY();
    // double dz = target.z - mob.getZ();
    // double distXZ = Math.sqrt(dx * dx + dz * dz);

    // if (distXZ < 1.0E-5 && Math.abs(dy) < 1.0E-5) {
    // return;
    // }

    // float desiredYaw = (float) (Mth.atan2(dz, dx) * (180F / (float) Math.PI)) -
    // 90.0F;
    // float desiredPitch = (float) (-(Mth.atan2(dy, distXZ) * (180F / (float)
    // Math.PI)));

    // // mob.setYRot(rotateTowards(mob.getYRot(), desiredYaw, yawSpeedDeg));
    // // mob.setXRot(rotateTowards(mob.getXRot(), desiredPitch, pitchSpeedDeg));

    // PhalanxUtils.setRotation(mob, desiredYaw, desiredPitch);

    // }

    // private static float rotateTowards(float current, float target, float
    // maxDelta) {
    // float diff = Mth.degreesDifference(current, target);
    // float clamped = Mth.clamp(diff, -maxDelta, maxDelta);
    // return current + clamped;
    // }

    public static List<? extends ArmyUnit> getUnits(@Nonnull ArmyStandardEntity standard) {
        return Ranks.getSubordinates(standard).orElse(List.of()).stream()
                .map(NormalUnit::of).toList();
    }

    public static interface ArmyUnit {

        /**
         * Get the trailing mob in this commander's unit, who should be followed by the
         * next in column
         */
        public Mob getTrailingSoldier();

        public void formColumn();

        public void formColumnFollowing(ArmyUnit followTarget);

        public void formColumnFollowing(LivingEntity entity);
    }

    public static record NormalUnit(@Nonnull Mob commander, List<Mob> subordinates)
            implements ArmyUnit {

        public static NormalUnit of(@Nonnull Mob commander) {
            return new NormalUnit(commander, Ranks.getSubordinates(commander).orElse(List.of()));
        }

        public Mob getTrailingSoldier() {
            final var size = subordinates.size();
            if (size >= 1) {
                return subordinates.get(size - 1);
            }
            return commander;
        }

        public void formColumn() {
            Mob previous = commander;
            for (Mob current : subordinates) {
                SoldierState.soldierFollow(current, previous);
                previous = current;
            }
        }

        public void formColumnFollowing(ArmyUnit followTarget) {
            final Mob trailing = followTarget.getTrailingSoldier();
            SoldierState.soldierFollow(commander, trailing);

            formColumn();
        }

        public void formColumnFollowing(LivingEntity followTarget) {
            SoldierState.soldierFollow(commander, followTarget);

            formColumn();
        }
    }

    public static record ArmyStandardUnit(@Nonnull ArmyStandardEntity standard)
            implements ArmyUnit {

        public Mob getTrailingSoldier() {
            return standard;
        }

        public void formColumn() {
            // A unit of one does not need to do anything to form column
        }

        public void formColumnFollowing(ArmyUnit followTarget) {
            SoldierState.soldierFollow(standard, followTarget.getTrailingSoldier());
        }

        public void formColumnFollowing(LivingEntity followTarget) {
            SoldierState.soldierFollow(standard, followTarget);
        }

    }
}
