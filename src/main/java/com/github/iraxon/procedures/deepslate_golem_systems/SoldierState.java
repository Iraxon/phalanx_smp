package com.github.iraxon.procedures.deepslate_golem_systems;

import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.github.iraxon.entity.ArmyStandardEntity;
import com.github.iraxon.procedures.deepslate_golem_systems.PhalanxUtils.Vec3NBT;

import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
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
    // private static final String STATE_TYPE_STRING_HALT = "halt";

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

        unitFormColumnIfCommander(soldier, false);
    }

    public static void soldierRelativeMove(Mob soldier, @Nullable Vec3 moveVector) {
        if (soldier == null) {
            return;
        }
        if (moveVector == null) {
            soldierHalt(soldier);
            return;
        }
        final var data = soldier.getPersistentData();

        data.putString(KEY_STATE_TYPE, STATE_TYPE_STRING_MOVE);
        var payload = new CompoundTag();
        Vec3NBT.storeVec3(payload, KEY_MOVE_STATE_MOVE_POSITION, soldier.position().add(moveVector));
        Vec3NBT.storeVec3(payload, KEY_MOVE_STATE_LOOK_VECTOR, new Vec3(moveVector.x, 0, moveVector.z).normalize());
        data.put(KEY_STATE_PAYLOAD, payload);

        // Propagate the advance if commander
        if (soldier instanceof ArmyStandardEntity s) {

            for (ArmyUnit current : getUnits(s)) {
                if (current instanceof NormalUnit n) {
                    soldierRelativeMove(n.commander, moveVector);
                }
            }

        } else if (soldier != null && Ranks.isCommander(soldier)) {

            final NormalUnit unit = NormalUnit.of(soldier);

            for (Mob subordinate : unit.subordinates()) {
                soldierRelativeMove(subordinate, moveVector);
            }
        }
    }

    public static void soldierFollow(Mob soldier, LivingEntity followTarget) {
        soldierFollow(soldier, followTarget, false);
    }

    public static void soldierFollow(Mob soldier, LivingEntity followTarget, boolean wide) {
        if (soldier == null) {
            return;
        }
        final var data = soldier.getPersistentData();
        data.putString(KEY_STATE_TYPE, STATE_TYPE_STRING_FOLLOW);
        var payload = new CompoundTag();
        payload.putString(KEY_FOLLOW_STATE_TARGET, Objects.requireNonNull(followTarget.getStringUUID()));
        data.put(KEY_STATE_PAYLOAD, payload);

        unitFormColumnIfCommander(soldier, wide);
    }

    public static void soldierHalt(Mob soldier) {
        if (soldier == null) {
            return;
        }
        final var data = soldier.getPersistentData();
        data.putString(KEY_STATE_TYPE, STATE_TYPE_STRING_MOVE);
        var payload = new CompoundTag();
        Vec3NBT.storeVec3(payload, KEY_MOVE_STATE_MOVE_POSITION, soldier.position());
        Vec3NBT.storeVec3(payload, KEY_MOVE_STATE_LOOK_VECTOR, soldier.getForward().normalize());
        data.put(KEY_STATE_PAYLOAD, payload);

        unitFormSquareIfCommander(soldier);

    }

    private static void unitFormColumnIfCommander(@Nullable Mob maybeCommander, boolean wide) {

        if (wide) {

            if (maybeCommander instanceof ArmyStandardEntity s) {

                ArmyUnit lead = new ArmyStandardUnit(s);
                for (ArmyUnit current : getUnits(s)) {
                    current.formColumnFollowing(lead);
                }

            } else if (maybeCommander != null && Ranks.isCommander(maybeCommander)) {

                final NormalUnit unit = NormalUnit.of(maybeCommander);

                for (Mob soldier : unit.subordinates()) {
                    soldierFollow(soldier, maybeCommander);
                }
            }

            return;
        }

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

    private static void unitFormSquareIfCommander(@Nullable Mob maybeCommander) {

        if (maybeCommander instanceof ArmyStandardEntity s) {
            for (ArmyUnit current : getUnits(s)) {
                current.formBlock(null);
            }

        } else if (maybeCommander != null && Ranks.isCommander(maybeCommander)) {

            final NormalUnit unit = NormalUnit.of(maybeCommander);

            unit.formBlock(null);
        }

    }

    @SuppressWarnings("null")
    public static Vec3 getDesiredPosition(@Nonnull Mob soldier) {
        final String typeString;
        final CompoundTag payload;
        {
            final var data = soldier.getPersistentData();
            typeString = data.getString(KEY_STATE_TYPE);
            payload = Objects.requireNonNull(data.getCompound(KEY_STATE_PAYLOAD));
        }
        return switch (typeString) {
            case STATE_TYPE_STRING_MOVE -> Vec3NBT.retrieveVec3(payload, KEY_MOVE_STATE_MOVE_POSITION);
            case STATE_TYPE_STRING_FOLLOW -> PhalanxUtils.getEntityByUUID(
                    Objects.requireNonNull(soldier.level()),
                    LivingEntity.class,
                    Objects.requireNonNull(soldier.position()), 64,
                    payload.getString(KEY_FOLLOW_STATE_TARGET)).map(LivingEntity::position)
                    .orElse(soldier.position());
            default -> soldier.position();
        };
    }

    /**
     * Main entry point to be run every tick
     *
     * @param soldier
     */
    public static void soldierTick(@Nullable Mob soldier) {
        if (soldier == null) {
            return;
        }

        @SuppressWarnings("null")
        @Nonnull
        final Vec3 desiredPosition = getDesiredPosition(soldier);

        // Target stuff

        if (!(soldier instanceof ArmyStandardEntity)) {

            final var oldTarget = soldier.getTarget();
            if (oldTarget == null || !oldTarget.isAlive()) {
                soldier.setTarget(null); // Get rid of dead targets (in case that's how oldTarget passed)

                @SuppressWarnings("null")
                final var maybeTarget = PhalanxUtils
                        .getEntitiesWithPredicate(soldier.level(), LivingEntity.class, soldier.position(), 64,
                                entity -> soldier.hasLineOfSight(entity) && PlayerLiegeUUID.areEnemies(soldier, entity))
                        .max(
                                (targetA, targetB) -> {
                                    final double scoreA = targetPriorityScore(soldier, targetA);
                                    final double scoreB = targetPriorityScore(soldier, targetB);
                                    return Double.compare(scoreA, scoreB);
                                });

                maybeTarget.ifPresent(target -> {
                    if (!Ranks.isCommander(soldier) && !(soldier instanceof ArmyStandardEntity)) {
                        soldier.setTarget(target);
                    }
                });
            }

            final var target = soldier.getTarget();
            if (target != null) {
                final var attackLeashRangeSqr = soldier instanceof Skeleton
                        ? (target instanceof Player ? 20 * 20 : 16 * 16)
                        : (target instanceof Player ? 8 * 8 : 6 * 6);
                if (target.position().distanceToSqr(desiredPosition) < attackLeashRangeSqr) {
                    return; // Supress soldier AI to allow vanilla combat
                } else {
                    soldier.setTarget(null);
                }
            }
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
                final var moveTarget = desiredPosition;
                final var lookVector = Vec3NBT.retrieveVec3(payload, KEY_MOVE_STATE_LOOK_VECTOR);
                standAtTick(soldier, moveTarget, lookVector, 1.3);
            }
            case STATE_TYPE_STRING_FOLLOW -> {
                final var followTarget = PhalanxUtils.getEntityByUUID(
                        Objects.requireNonNull(soldier.level()),
                        LivingEntity.class,
                        Objects.requireNonNull(soldier.position()), 64,
                        payload.getString(KEY_FOLLOW_STATE_TARGET));

                followTarget.ifPresent(t -> followEntityTick(soldier, t));
            }

            // default is "halt"
            default -> standAtTick(soldier, null, null);
        }
    }

    /**
     * It is assumed that this entity has already been checked
     * for enemy status
     *
     * @param target
     * @return
     */
    private static double targetPriorityScore(Mob soldier, LivingEntity target) {
        if (soldier == null || target == null) {
            return 0;
        }
        // We want close targets. Use squared for extra weighting on this.
        @SuppressWarnings("null")
        final double distanceSquaredFactor = 1 / soldier.position().distanceToSqr(target.position());
        // We prefer easy targets (low health) and prefer against hard ones (high
        // health)
        final double enemyHealthRatio = target.getHealth() / target.getMaxHealth();
        // We like it when we have more health than them;
        final double relativeHealthRatio = target.getHealth() / soldier.getHealth();
        // We prioritize players because they are dangerous if left alone but prone to
        // running if low
        final double playerFactor = target instanceof Player ? 2 : 1;

        return distanceSquaredFactor * enemyHealthRatio * relativeHealthRatio * playerFactor;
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
    @SuppressWarnings("null")
    private static void standAtTick(Mob soldier, @Nullable Vec3 destinationPosition, @Nullable Vec3 lookVector,
            double walkSpeed) {

        if (soldier == null) {
            return;
        }

        @Nonnull
        final var currentPosition = soldier.position();

        final double POSITION_RADIUS = 1.5;
        final boolean atDestination = (destinationPosition == null) || destinationPosition.subtract(currentPosition)
                .lengthSqr() < POSITION_RADIUS * POSITION_RADIUS;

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
                    nonnullDestination.z, walkSpeed);
        }

        final boolean navigationStoppedByVanilla = soldier.getNavigation().isDone();

        if ((atDestination || navigationStoppedByVanilla) && lookVector != null) {

            @Nonnull
            final var lookPosition = soldier.getEyePosition().add(lookVector);

            attentionForceLookIfUndisturbed(soldier,
                    destinationPosition == null ? soldier.position() : destinationPosition, lookPosition);
        }
    }

    @Nonnull
    private static final Vec3 ANTIGRAVITY = new Vec3(0, 0.07, 0);

    @SuppressWarnings("null")
    private static void attentionForceLookIfUndisturbed(@Nonnull Mob mob, @Nonnull Vec3 destination,
            @Nonnull Vec3 lookPosition) {
        final var motionWithoutGravity = mob.getDeltaMovement().add(ANTIGRAVITY).length();
        if (mob.onGround()
                && motionWithoutGravity < 0.04
                && mob.getLastDamageSource() == null
                && !mob.isInWater()
                && !mob.isInLava()
                && !mob.isInPowderSnow
                && !mob.isOnFire()) {

            final Vec3 forwardError = destination.subtract(mob.position());
            final Vec3 nudge = new Vec3(forwardError.x, 0, forwardError.z).normalize()
                    .scale(Math.min(0.25, forwardError.horizontalDistance()));

            Vec3 placePos = mob.position().add(nudge);
            final AABB newBox = mob.getBoundingBox().move(nudge);

            // Check for collisions at nudged position
            if (!mob.level().noCollision(mob, newBox)) {
                placePos = mob.position();
            }

            mob.setPos(placePos);
            mob.lookAt(Anchor.EYES, lookPosition);
        }
    }

    private static void followEntityTick(Mob soldier, Entity target) {
        if (soldier == null || target == null) {
            return;
        }

        final var followDistance = 1.0;

        @SuppressWarnings("null")
        @Nonnull
        final var offset = soldier.position().subtract(target.position()).normalize().scale(followDistance);
        final var movePosition = target.position().add(offset);

        standAtTick(soldier, movePosition, offset.scale(-1), 1.3);
    }

    public static String manifest(Mob soldier) {
        if (soldier == null) {
            return "Null entity";
        }
        final var data = soldier.getPersistentData();
        return "\n" + data.getString(KEY_STATE_TYPE) + "\n" + data.getCompound(KEY_STATE_PAYLOAD).toString();
    }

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

        public void formBlock(@Nullable Double rot);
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

        @SuppressWarnings("null")
        public void formBlock(@Nullable Double rot) {

            // 1 2 3 4 5 <--- C
            // 1 2 3 4 5
            // 1 2 3 4 5
            //
            // 3 4
            // C
            // 2 1

            // Math to determine dimensions
            final int soldierCount = subordinates.size();
            final int bodyguardCount = soldierCount % 5; // If there aren't enough soldiers for another row, they get
                                                         // assigned to guard the commander

            final List<Mob> mainFormationSoldiers = subordinates.subList(bodyguardCount, soldierCount);
            final List<Mob> bodyguardSoldiers = subordinates.subList(0, bodyguardCount);
            // We take bodyguards from the front instead of the back of the column
            // So that forming back into column is faster (the first few soldiers are
            // already around the commander)

            final int halfColumnWidth = 2; // Cannot be changed without altering bodyguard logic
            final int mainRowsCount = mainFormationSoldiers.size() / 5; // Likewise

            final int first_row_offset = bodyguardCount > 2 ? 3 : 2; // Less room needed if no leftovers are standing in
            // front of commander

            // Work out vectors
            final float yaw = rot == null ? commander.getYRot() : rot.floatValue();

            final Vec3 forward = Vec3.directionFromRotation(0, yaw).normalize().scale(1.5);
            final Vec3 right = Vec3.directionFromRotation(0, yaw + 90).normalize().scale(1.5);
            final Vec3 front_center = commander.position();

            final int commander_offset = ((bodyguardCount > 2 ? 1 : 0) // Space in front if enough bodyguards
                    + (mainRowsCount > 0 ? 1 : 0) // Gap between main and bodyguard blocks
                    + mainRowsCount); // Main block
            final Vec3 commander_offset_vector = forward.reverse().scale(commander_offset);
            final Vec3 origin = front_center.add(commander_offset_vector);

            // Place the formation so that the front rank is at the commander's previous
            // location

            // Place the commander
            soldierMove(commander, origin, forward);
            // The soldierMove column doesn't happen because we override it
            // with the move orders below

            final Iterator<Mob> mainFormationSoldiersIterator = mainFormationSoldiers.iterator();
            final Iterator<Mob> leftoverSoldiersIterator = bodyguardSoldiers.iterator();

            // Place main body of troops
            try {
                for (int row = first_row_offset; row < first_row_offset + mainRowsCount; row++) {
                    for (int column = -halfColumnWidth; column <= halfColumnWidth; column++) {
                        soldierMove(mainFormationSoldiersIterator.next(),
                                origin.add(forward.scale(row).add(right.scale(column))), forward);
                    }
                }
            } catch (NoSuchElementException e) {
            }

            // Place leftovers around commander
            try {
                soldierMove(leftoverSoldiersIterator.next(),
                        origin.add(forward.scale(-1).add(right.scale(1))), forward);
                soldierMove(leftoverSoldiersIterator.next(),
                        origin.add(forward.scale(-1).add(right.scale(-1))), forward);
                soldierMove(leftoverSoldiersIterator.next(),
                        origin.add(forward.scale(1).add(right.scale(-1))), forward);
                soldierMove(leftoverSoldiersIterator.next(),
                        origin.add(forward.scale(1).add(right.scale(1))), forward);
            } catch (NoSuchElementException e) {
            }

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
            // Commented out for infinite recursion avoidance
            // SoldierState.soldierFollow(standard, followTarget.getTrailingSoldier());
        }

        public void formColumnFollowing(LivingEntity followTarget) {
            // Infinite recursion avoidance
            // SoldierState.soldierFollow(standard, followTarget);
        }

        public void formBlock(@Nullable Double rot) {
            SoldierState.soldierHalt(standard);
        }

    }
}
