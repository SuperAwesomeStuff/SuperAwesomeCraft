package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.stronghold.ArenaPiece;
import com.superawesomestuff.craft.stronghold.Arenas;
import com.superawesomestuff.craft.stronghold.Island;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/**
 * The arena in the Nether, and copies of it along x to see how it fits different land, with signs that run {@code /arena}.
 * {@code tools/prism.py --arenas} makes a world of them. The command that builds them only exists when the mod runs from its source.
 */
public final class ArenaGallery {
	public static final int PLACES = 3;
	/** From one to the next. */
	private static final int APART = 400;

	private ArenaGallery() {
	}

	public static void init() {
		if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
			CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> dispatcher.register(Commands.literal("arena_gallery")
				.executes(context -> {
					for (int place = 0; place < PLACES; place++) {
						build(context.getSource().getServer().getLevel(Level.NETHER), place);
					}
					context.getSource().sendSuccess(() -> Component.literal("The arenas are ready"), false);
					return 1;
				})));
		}
	}

	/** The middle of its floor. */
	public static BlockPos middle(int place) {
		return new BlockPos(place * APART, Island.FLOOR, 0);
	}

	/** Loads all of these at once. Asked for one by one, each would keep the server waiting in turn. */
	static void preload(ServerLevel level, List<ChunkPos> chunks) {
		chunks.forEach(chunk -> level.getChunkSource().addTicketWithRadius(TicketType.UNKNOWN, chunk, 0));
		chunks.forEach(chunk -> level.getChunk(chunk.x(), chunk.z()));
	}

	/** Ready to play. The first is the world's own, if it generates structures. */
	public static void build(ServerLevel level, int place) {
		BlockPos middle = middle(place);
		level.getChunk(middle);
		if (Arenas.get(level).at(Vec3.atCenterOf(middle)).isEmpty()) {
			long seed = level.getSeed() + place;
			preload(level, ChunkPos.rangeClosed(ChunkPos.containing(middle), 8).toList());
			ArenaPiece.build(level, middle, seed);
			Arenas.get(level).add(middle, seed);
		}
		BlockPos arrival = middle.offset(Island.ARRIVAL);
		sign(level, arrival.offset(-5, 0, 2), "/arena spawn", "Start the", "fight now");
		sign(level, arrival.offset(-4, 0, 2), "/arena wave 3", "Skip to", "wave 3");
		sign(level, arrival.offset(-3, 0, 2), "/arena reset", "Start over", "from wave 1");
		sign(level, arrival.offset(-2, 0, 2), "/arena next", "Same arena,", "other land");
		sign(level, arrival.offset(2, 0, 2), "/arena kit iron", "Survival with", "iron gear");
		sign(level, arrival.offset(3, 0, 2), "/arena kit diamond", "Survival with", "diamond gear");
		sign(level, arrival.offset(4, 0, 2), "/arena finish", "Skip to the", "last hit");
	}

	private static void sign(ServerLevel level, BlockPos pos, String command, String first, String second) {
		level.setBlock(pos, Blocks.CRIMSON_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 8), Block.UPDATE_CLIENTS);
		SignBlockEntity sign = (SignBlockEntity) level.getBlockEntity(pos);
		Component line = Component.literal(first).withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand(command)));
		List<Component> lines = List.of(line, Component.literal(second), Component.empty(), Component.literal("(click)"));
		sign.setText(new SignText(lines, lines, DyeColor.WHITE, true), SignTextSlot.FRONT);
		// A sign only runs commands when it was loaded with this.
		CompoundTag saved = sign.saveWithoutMetadata(level.registryAccess());
		saved.putBoolean("allow_op_features", true);
		saved.putBoolean("is_waxed", true);
		sign.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
		sign.setChanged();
	}
}
