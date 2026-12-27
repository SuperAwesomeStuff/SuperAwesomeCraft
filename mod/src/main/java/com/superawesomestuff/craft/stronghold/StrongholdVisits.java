package com.superawesomestuff.craft.stronghold;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jspecify.annotations.Nullable;

/** Tells the playtest log when a player finds their first Nether Stronghold, and whether they had used an Eye of Nether. */
public final class StrongholdVisits {
	private static final AttachmentType<Boolean> VISITED = AttachmentRegistry.create(SuperAwesomeCraft.id("visited_nether_stronghold"),
		builder -> builder.persistent(Codec.BOOL).copyOnDeath());

	private StrongholdVisits() {
	}

	static void init() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == Level.OVERWORLD && level.getGameTime() % 20 == 0) {
				level.players().forEach(StrongholdVisits::look);
			}
		});
	}

	/** Creative and spectating players are only looking round. */
	private static void look(ServerPlayer player) {
		if (player.isCreative() || player.isSpectator() || player.hasAttached(VISITED)) {
			return;
		}
		@Nullable StructureStart fort = player.level().structureManager().getStructureWithPieceAt(player.blockPosition(), EyeOfNetherItem.LOCATED);
		if (fort != null) {
			player.setAttached(VISITED, true);
			BoundingBox box = fort.getBoundingBox();
			JsonObject data = new JsonObject();
			data.addProperty("used_eye", player.getStats().getValue(Stats.ITEM_USED.get(StrongholdItems.EYE_OF_NETHER)) > 0);
			data.addProperty("x", box.getCenter().getX());
			data.addProperty("z", box.getCenter().getZ());
			PlaytestLog.event(player, "stronghold_found", data);
		}
	}
}
