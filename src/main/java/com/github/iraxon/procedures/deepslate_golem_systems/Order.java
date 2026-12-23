package com.github.iraxon.procedures.deepslate_golem_systems;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public enum Order {
    BLOCK_FORMATION("▼▼▼"),
    COLUMN_FOLLOW("▼▲▼"),
    COLUMN_FOLLOW_WIDE("▼▲▲▲▼"),
    ADVANCE("▲▲▲");

    private static final Order DEFAULT = BLOCK_FORMATION;

    private final List<OrderInput> code;
    private final String displayName;

    private Order(@Nonnull String s) {
        this(s, null);
    }

    private Order(@Nonnull String s, @Nullable String displayName) {
        this.code = codeFromString(s);
        this.displayName = displayName == null ? this.name().replace('_', ' ') : displayName;
    }

    @SuppressWarnings("null")
    public static void issueOrder(@Nonnull Order order, @Nonnull Mob soldier, @Nullable Entity orderIssuer) {
        switch (order) {
            case BLOCK_FORMATION -> SoldierState.soldierHalt(soldier);
            case COLUMN_FOLLOW -> {
                if (orderIssuer instanceof LivingEntity l) {
                    SoldierState.soldierFollow(soldier, l);
                } else {
                    PlayerLiegeUUID.get(soldier).flatMap(
                            uuid -> PhalanxUtils.getEntityByUUID(
                                    soldier.level(),
                                    Player.class,
                                    soldier.position(),
                                    128,
                                    uuid))
                            .ifPresentOrElse(
                                    liege -> SoldierState.soldierFollow(soldier, liege),
                                    () -> SoldierState.soldierHalt(soldier));
                }
            }
            case COLUMN_FOLLOW_WIDE -> {
                if (orderIssuer instanceof LivingEntity l) {
                    SoldierState.soldierFollow(soldier, l, true);
                } else {
                    PlayerLiegeUUID.get(soldier).flatMap(
                            uuid -> PhalanxUtils.getEntityByUUID(
                                    soldier.level(),
                                    Player.class,
                                    soldier.position(),
                                    128,
                                    uuid))
                            .ifPresentOrElse(
                                    liege -> SoldierState.soldierFollow(soldier, liege),
                                    () -> SoldierState.soldierHalt(soldier));
                }
            }
            case ADVANCE -> {
                final Vec3 direction = (orderIssuer instanceof LivingEntity l ? l : soldier).getForward();
                final Vec3 advanceVector = direction.normalize().scale(25);
                SoldierState.soldierRelativeMove(soldier, advanceVector);
            }
        }
        PhalanxUtils.sendMessage(orderIssuer, "Order sent: " + order.toString());
    }

    // Code stuff

    public static Order decodeOrDefault(@Nonnull String s) {
        return decode(s).orElse(DEFAULT);
    }

    public static Optional<Order> decode(@Nonnull String s) {
        return Arrays.stream(values()).filter(order -> stringFromCode(order.code).equals(s)).findAny();
    }

    @SuppressWarnings("null")
    @Nonnull
    public static List<OrderInput> codeFromString(@Nonnull String s) {
        return s.chars().mapToObj(c -> c == '▲' ? OrderInput.UP : OrderInput.DOWN).toList();
    }

    @SuppressWarnings("null")
    @Nonnull
    public static String stringFromCode(List<OrderInput> code) {
        return code.stream().map(OrderInput::asString).collect(Collectors.joining());
    }

    // Display
    public String toString() {
        return this.displayName;
    }
}
