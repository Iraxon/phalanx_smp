package com.github.iraxon.procedures.deepslate_golem_systems;

import java.util.Optional;

import javax.annotation.Nonnull;

import com.github.iraxon.entity.ArmyStandardEntity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

public class UnitSpawning {

    public static void spawnZombieManiple(@Nonnull ArmyStandardEntity standard) {
        final var commander = spawnHumanoidCommander(standard, EntityType.ZOMBIE);
        commander.ifPresent(c -> {
            for (int i = 0; i < 19; i++) {
                spawnHumanoidSoldier(c, EntityType.ZOMBIE);
            }
        });
    }

    public static void spawnSkeletonManiple(@Nonnull ArmyStandardEntity standard) {
        final var commander = spawnHumanoidCommander(standard, EntityType.SKELETON);
        commander.ifPresent(c -> {
            for (int i = 0; i < 12; i++) {
                spawnHumanoidSoldier(c, EntityType.SKELETON);
            }
        });
    }

    private static <T extends Mob> Optional<T> spawnHumanoidCommander(ArmyStandardEntity standard,
            EntityType<T> entityType) {
        final var newCommander = PhalanxUtils.spawnMob(standard.level(), standard.position(), entityType);

        newCommander.ifPresent(commander -> {
            PlayerLiegeUUID.get(standard).ifPresent(playerUUID -> PlayerLiegeUUID.set(commander, playerUUID));
            StandardUUID.tryAssignStandard(commander, standard);
            Ranks.makeCommander(commander);

            commander.setPersistenceRequired();

            commander.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            commander.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);

            commander.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            commander.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
            commander.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);

            ItemStack helmet = new ItemStack(Items.GOLDEN_HELMET);
            helmet.getOrCreateTag().putBoolean("Unbreakable", true);
            helmet.enchant(Enchantments.VANISHING_CURSE, 1);
            commander.setItemSlot(EquipmentSlot.HEAD, helmet);

            commander.setDropChance(EquipmentSlot.HEAD, 0.0F);
        });

        return newCommander;

    }

    public static <T extends Mob> Optional<T> spawnHumanoidSoldier(Mob commander, EntityType<T> entityType) {

        final var newSoldier = PhalanxUtils.spawnMob(commander.level(), commander.position(), entityType);

        newSoldier.ifPresent(soldier -> {
            PlayerLiegeUUID.get(commander).ifPresent(playerUUID -> PlayerLiegeUUID.set(soldier, playerUUID));
            StandardUUID.get(commander).ifPresent(standardUUID -> StandardUUID.set(soldier, standardUUID));
            CommanderUUID.tryAssignCommander(soldier, commander);

            soldier.setPersistenceRequired();

            final var isRanged = soldier instanceof Skeleton;

            if (isRanged) {
                soldier.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                soldier.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            } else {
                final var sword = new ItemStack(Items.IRON_SWORD);
                sword.enchant(Enchantments.SHARPNESS, 3);

                soldier.setItemSlot(EquipmentSlot.MAINHAND,
                        sword);
                soldier.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }

            soldier.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            soldier.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
            soldier.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);

            ItemStack helmet = new ItemStack(Items.IRON_HELMET);
            helmet.getOrCreateTag().putBoolean("Unbreakable", true);
            helmet.enchant(Enchantments.VANISHING_CURSE, 1);
            soldier.setItemSlot(EquipmentSlot.HEAD, helmet);

            soldier.setDropChance(EquipmentSlot.HEAD, 0.0F);
        });

        return newSoldier;

    }
}
