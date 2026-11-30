package com.superawesomestuff.craft.village;

import com.google.gson.JsonObject;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BellBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/**
 * Starting, moving and ending Villages through their marked bell (docs/season-1/villages/README.md#the-village-and-its-bell).
 */
public final class Villages {
	/** What happens when a Steward tries to take a bell. */
	public enum Claim {
		/** An unmarked bell outside every Village: a new Village starts and the bell is marked. */
		NEW_VILLAGE,
		/** A marked bell: its Village continues here (it may have moved). */
		CONTINUED,
		/** An unmarked bell inside a Village: just another Steward bell for it. */
		EXTRA_BELL,
		/** A marked bell inside another Village: Stewards refuse it. */
		REFUSED
	}

	private Villages() {
	}

	public static @Nullable VillageMark markAt(ServerLevel level, BlockPos pos) {
		BlockEntity blockEntity = level.getBlockEntity(pos);
		return blockEntity instanceof BellBlockEntity ? blockEntity.components().get(VillageComponents.VILLAGE) : null;
	}

	private static void setMark(ServerLevel level, BlockPos pos, VillageMark mark) {
		if (level.getBlockEntity(pos) instanceof BellBlockEntity bell) {
			bell.setComponents(DataComponentMap.builder().addAll(bell.components()).set(VillageComponents.VILLAGE, mark).build());
			bell.setChanged();
		}
	}

	/** Decides what claiming the bell at {@code pos} does, without changing anything. */
	public static Claim check(ServerLevel level, BlockPos pos) {
		VillageMark mark = markAt(level, pos);
		Village own = mark == null ? null : VillageData.get(level.getServer()).get(mark.id());
		Village covering = VillageMembers.villageCovering(level, pos, own);
		if (mark != null) {
			return covering != null ? Claim.REFUSED : Claim.CONTINUED;
		}
		return covering != null ? Claim.EXTRA_BELL : Claim.NEW_VILLAGE;
	}

	/** Claims the bell at {@code pos} for a Steward: starts or moves a Village as {@link #check} says. */
	public static Claim claim(ServerLevel level, BlockPos pos) {
		Claim claim = check(level, pos);
		VillageData data = VillageData.get(level.getServer());
		GlobalPos here = GlobalPos.of(level.dimension(), pos);
		switch (claim) {
			case NEW_VILLAGE -> {
				Village village = new Village(UUID.randomUUID(), VillageNames.generate(level.getRandom()), here, 1, 0);
				data.add(village);
				setMark(level, pos, village.mark());
				log("village_created", village);
			}
			case CONTINUED -> {
				VillageMark mark = markAt(level, pos);
				Village village = data.get(mark.id());
				if (village == null) {
					// The record went missing (an old world, a deleted file): pick up where the bell says.
					village = new Village(mark.id(), mark.name(), here, 1, 0);
					data.add(village);
					log("village_created", village);
				} else if (!village.bell.equals(here)) {
					village.bell = here;
					data.changed();
					log("village_moved", village);
				}
			}
			default -> {
			}
		}
		return claim;
	}

	/** Deletes a Village's record after its bell was cleared in the crafting grid. */
	public static void clear(ServerLevel level, UUID id, @Nullable ServerPlayer player) {
		Village village = VillageData.get(level.getServer()).remove(id);
		if (village == null) {
			return;
		}
		JsonObject data = describe(village);
		if (player != null) {
			PlaytestLog.event(player, "village_cleared", data);
			player.sendSystemMessage(Component.translatable("superawesomecraft.village.cleared", village.name));
		} else {
			PlaytestLog.worldEvent("village_cleared", data);
		}
	}

	public static JsonObject describe(Village village) {
		JsonObject data = new JsonObject();
		data.addProperty("village", village.id.toString());
		data.addProperty("village_name", village.name);
		data.addProperty("level", village.level);
		data.addProperty("dim", village.bell.dimension().identifier().toString());
		data.addProperty("x", village.bellPos().getX());
		data.addProperty("y", village.bellPos().getY());
		data.addProperty("z", village.bellPos().getZ());
		return data;
	}

	private static void log(String type, Village village) {
		PlaytestLog.worldEvent(type, describe(village));
	}
}
