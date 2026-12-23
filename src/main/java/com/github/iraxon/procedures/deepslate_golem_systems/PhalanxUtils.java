package com.github.iraxon.procedures.deepslate_golem_systems;

import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;

public class PhalanxUtils {

    /**
     * Stream of entities that satisfy predicate
     *
     * @param <T>
     * @param world
     * @param cls
     * @param center
     * @param size
     * @param predicate
     * @return
     */
    @SuppressWarnings("null")
    public static <T extends Entity> Stream<T> getEntitiesWithPredicate(
            @Nonnull LevelAccessor world,
            @Nonnull Class<T> cls,
            @Nonnull Vec3 center,
            double size,
            @Nonnull Predicate<? super T> predicate) {

        Objects.requireNonNull(world);
        Objects.requireNonNull(cls);
        Objects.requireNonNull(center);
        Objects.requireNonNull(predicate);

        return world.getEntitiesOfClass(cls, new AABB(center, center).inflate(size / 2), predicate).stream();
    }

    /**
     * Nearest entity that matches predicate
     *
     * @param <T>
     * @param world
     * @param cls
     * @param center
     * @param size
     * @param predicate
     * @return
     */
    public static <T extends Entity> Optional<T> getNearestEntityWithPredicate(
            @Nonnull LevelAccessor world,
            @Nonnull Class<T> cls,
            @Nonnull Vec3 center,
            double size,
            @Nonnull Predicate<? super T> predicate) {

        return getEntitiesWithPredicate(world, cls, center, size, predicate)
                .min(Comparator.comparingDouble(_entcnd -> _entcnd.distanceToSqr(center)));
    }

    /**
     * Entity from UUID
     *
     * @param <T>
     * @param world
     * @param cls
     * @param center
     * @param size
     * @param uuidString
     * @return
     */
    public static <T extends Entity> Optional<T> getEntityByUUID(
            @Nonnull LevelAccessor world,
            @Nonnull Class<T> cls,
            @Nonnull Vec3 center,
            double size,
            String uuidString) {

        if (uuidString == null) {
            return null;
        }
        return getNearestEntityWithPredicate(world, cls, center, size,
                (T entity) -> entity.getStringUUID().equals(uuidString));
    }

    /**
     * Displays an actionbar message to the entity if it's a player
     * and this is being done from server side
     *
     * @param recipient
     * @param msg
     */
    public static void sendMessage(@Nullable Entity recipient, @Nonnull String msg) {
        sendMessage(recipient, msg, true);
    }

    /**
     * Displays a message to the entity if it's a player
     * and this is being done from server side
     *
     * @param recipient
     * @param msg
     * @param useActionBar Uses chat if false
     */
    @SuppressWarnings("null")
    public static void sendMessage(@Nullable Entity recipient, @Nonnull String msg, boolean useActionbar) {
        if (recipient instanceof Player player && !player.level().isClientSide())
            player.displayClientMessage(Component.literal(msg), useActionbar);
    }

    @SuppressWarnings("null")
    @Nonnull
    public static GameType getGameMode(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return serverPlayer.gameMode.getGameModeForPlayer();
        } else if (player.level().isClientSide()) {
            var playerInfo = Minecraft.getInstance().getConnection().getPlayerInfo(player.getGameProfile().getId());
            if (playerInfo != null)
                return playerInfo.getGameMode();
        }
        throw new RuntimeException("Player was neither ServerPlayer nor client player: " + player.getName());
    }

    public static class Vec3NBT {

        public static void storeVec3(CompoundTag nbt, String key, @Nullable Vec3 vec3) {
            if (nbt == null || key == null) {
                return;
            }
            if (vec3 == null) {
                nbt.remove(key);
                return;
            }

            var storedVector = new CompoundTag();
            storedVector.putDouble("x", vec3.x);
            storedVector.putDouble("y", vec3.y);
            storedVector.putDouble("z", vec3.z);
            nbt.put(key, storedVector);
        }

        @Nullable
        public static Vec3 retrieveVec3(@Nonnull CompoundTag nbt, @Nonnull String key) {
            Objects.requireNonNull(nbt);
            Objects.requireNonNull(key);

            if (nbt.contains(key)) {
                final var storedVector = nbt.getCompound(key);
                return new Vec3(
                        storedVector.getDouble("x"), storedVector.getDouble("y"), storedVector.getDouble("z"));
            }
            return null;
        }

    }

    @SuppressWarnings("null")
    public static void setItemInHand(LivingEntity entity, InteractionHand hand, ItemStack itemstack) {
        if (entity == null || hand == null || itemstack == null)
            return;
        final var stackCopy = itemstack.copy();
        entity.setItemInHand(hand, stackCopy);
        if (entity instanceof Player p) {
            p.getInventory().setChanged();
        }
    }

    public static void setItemInHand(LivingEntity entity, InteractionHand hand, int count, Item item) {
        if (entity == null || hand == null || item == null)
            return;
        entity.setItemInHand(hand, new ItemStack(item, count));
    }

    public static void spawnItem(
            @Nonnull LevelAccessor world,
            @Nonnull Vec3 pos,
            @Nonnull Supplier<ItemStack> itemstackSupplier) {

        if (world instanceof ServerLevel serverWorld) {
            @SuppressWarnings("null")
            final var toSpawn = new ItemEntity(serverWorld, pos.x, pos.y, pos.z, itemstackSupplier.get());
            toSpawn.setPickUpDelay(10);
            serverWorld.addFreshEntity(toSpawn);
        }
    }

    /**
     * Attempt to spawn a mob.
     *
     * @param <T>
     * @param world
     * @param pos
     * @param entityType For vanilla entities, from EntityType.WHATEVER;
     *                   For modded ones, from
     *                   ModEntities.WHATEVER.get()
     * @return
     */
    @SuppressWarnings("null")
    public static <T extends Entity> Optional<T> spawnMob(
            @Nullable LevelAccessor world,
            @Nullable Vec3 pos,
            @Nullable EntityType<T> entityType) {

        if (entityType == null || world == null || pos == null || !(world instanceof ServerLevel serverWorld)) {
            return Optional.empty();
        }

        final T summonedMob = entityType.spawn(serverWorld,
                BlockPos.containing(pos), MobSpawnType.MOB_SUMMONED);
        return Optional.of(summonedMob);

    }

    /**
     * Minimal wrapper of MCreator generated code for this purpose
     *
     * @param entity
     * @return
     */
    public static Optional<String> getTeam(@Nullable Entity entity) {
        if (entity instanceof LivingEntity _teamEnt) {
            @SuppressWarnings("null")
            final PlayerTeam team = _teamEnt.level().getScoreboard()
                    .getPlayersTeam(_teamEnt instanceof Player _pl ? _pl.getGameProfile().getName()
                            : _teamEnt.getStringUUID());
            return team != null
                    ? Optional.of(team.getName())
                    : Optional.empty();
        }
        return Optional.empty();
    }

    /**
     * Check if entity is in given tag. DATA TAGS, NOT SCOREBOARD TAGS!
     *
     * @param entity
     * @param entityTag Namespaced ID of tag
     * @return
     */
    public static boolean isTaggedAs(Entity entity, String entityTag) {
        if (entity == null)
            return false;

        @SuppressWarnings("null")
        @Nonnull
        final var tagKey = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse(entityTag));
        return entity.getType().is(tagKey);
    }

    /**
     * Run a command on the server
     *
     * @param world
     * @param cmd
     * @param pos
     */
    @SuppressWarnings("null")
    public static void runCommand(@Nullable LevelAccessor world, @Nonnull String cmd, @Nonnull Vec3 pos) {
        if (world instanceof ServerLevel _level)
            _level.getServer().getCommands()
                    .performPrefixedCommand(
                            new CommandSourceStack(CommandSource.NULL, new Vec3(pos.x, pos.y, pos.z), Vec2.ZERO, _level,
                                    4, "", Component.literal(""), _level.getServer(), null).withSuppressedOutput(),
                            cmd);
    }

    /**
     * Run a command on the server as a specific entity
     *
     * @param cmd
     * @param executor
     */
    @SuppressWarnings("null")
    public static void runCommandAsEntity(@Nonnull String cmd,
            @Nonnull Entity executor) {
        Entity _ent = executor;
        if (!_ent.level().isClientSide() && _ent.getServer() != null) {
            _ent.getServer().getCommands().performPrefixedCommand(
                    new CommandSourceStack(CommandSource.NULL, _ent.position(), _ent.getRotationVector(),
                            _ent.level() instanceof ServerLevel ? (ServerLevel) _ent.level() : null, 4,
                            _ent.getName().getString(), _ent.getDisplayName(), _ent.level().getServer(), _ent),
                    cmd);
        }
    }

    public static void setRotation(Entity entity, float yaw, float pitch) {
        Entity _ent = entity;
        _ent.setYRot(yaw);
        _ent.setXRot(pitch);
        _ent.setYBodyRot(_ent.getYRot());
        _ent.setYHeadRot(_ent.getYRot());
        _ent.yRotO = _ent.getYRot();
        _ent.xRotO = _ent.getXRot();
        if (_ent instanceof LivingEntity _entity) {
            _entity.yBodyRotO = _entity.getYRot();
            _entity.yHeadRotO = _entity.getYRot();
        }
    }

    public static void setRotation(Entity entity, double yaw, double pitch) {
        setRotation(entity, (float) yaw, (float) pitch);
    }
}
