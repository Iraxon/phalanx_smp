// package com.github.iraxon.procedures.deepslate_golem_systems;

// import java.util.NoSuchElementException;
// import java.util.Optional;

// import javax.annotation.Nonnull;

// import net.minecraft.nbt.CompoundTag;
// import net.minecraft.world.entity.Entity;
// import net.minecraft.world.entity.player.Player;

// public sealed interface Allegiance {

// /**
// * Allegiance
// *
// * @param factionUUID Ultimate allegiance (team-level); identical to
// playerUUID
// * for unaligned
// * @param playerUUID Player this unit belongs to; own UUID for players
// * @param superiorUUID Commanders this unit takes orders from; own UUID for
// * players and commanding units
// */
// public static record ConcreteAllegiance(@Nonnull String factionUUID, @Nonnull
// String playerUUID,
// @Nonnull String superiorUUID) implements Allegiance {

// private static final String FACTION_KEY = "phalanx_allegiance_faction";
// private static final String PLAYER_KEY = "phalanx_allegiance_player";
// private static final String SUPERIOR_KEY = "phalanx_allegiance_superior";

// public void assign(Entity entity) {
// if (entity == null) {
// return;
// }
// final CompoundTag data = entity.getPersistentData();
// if (entity instanceof Player p) {
// @Nonnull
// @SuppressWarnings("null")
// final String ownUUID = p.getStringUUID();
// // Players always have to have themselves as player and superior,
// // but they can have their faction set
// data.putString(FACTION_KEY, factionUUID);
// data.putString(PLAYER_KEY, ownUUID);
// data.putString(SUPERIOR_KEY, ownUUID);
// return;
// }
// // Set all three for normal entities
// data.putString(FACTION_KEY, factionUUID);
// data.putString(PLAYER_KEY, playerUUID);
// data.putString(SUPERIOR_KEY, superiorUUID);
// }

// public static Optional<Allegiance> retrieve(Entity entity) {
// final CompoundTag data = entity.getPersistentData();

// final var factionOpt = getStringOptional(data, FACTION_KEY).or(() ->
// PhalanxUtils.getTeam(entity));
// final var playerOpt = getStringOptional(data, PLAYER_KEY);
// final var superiorOpt = getStringOptional(data, SUPERIOR_KEY);

// // Special treatment for players:
// // Always has self as player and commander
// // Falls back to vanilla team and then to own UUID for faction
// if (entity instanceof Player player) {

// @Nonnull
// @SuppressWarnings("null")
// final String ownUUID = player.getStringUUID();

// @Nonnull
// @SuppressWarnings("null")
// final String factionUUID = factionOpt.orElse(ownUUID);

// return Optional.of(new ConcreteAllegiance(
// factionUUID,
// ownUUID,
// ownUUID));
// }

// try {
// @Nonnull
// @SuppressWarnings("null")
// final String factionUUID = factionOpt.orElseThrow();
// @Nonnull
// @SuppressWarnings("null")
// final String playerUUID = playerOpt.orElseThrow();
// @Nonnull
// @SuppressWarnings("null")
// final String superiorUUID = superiorOpt.orElseThrow();

// return Optional.of(new ConcreteAllegiance(factionUUID, playerUUID,
// superiorUUID));

// } catch (NoSuchElementException e) {
// // This catches if any required .orElseThrow() failed, indicating missing
// data.
// return Optional.empty();
// }
// }

// private static Optional<String> getStringOptional(CompoundTag t, String key)
// {
// if (t == null || key == null || !t.contains(key)) {
// return Optional.empty();
// }
// return Optional.of(t.getString(key));
// }
// }

// }
