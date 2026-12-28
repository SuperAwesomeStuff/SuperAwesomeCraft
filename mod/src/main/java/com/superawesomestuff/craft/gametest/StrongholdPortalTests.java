package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.stronghold.ArenaPiece;
import com.superawesomestuff.craft.stronghold.ArenaPortal;
import com.superawesomestuff.craft.stronghold.Arenas;
import com.superawesomestuff.craft.stronghold.Arenas.Arena;
import com.superawesomestuff.craft.stronghold.CryingPortalBlock;
import com.superawesomestuff.craft.stronghold.HordeFight.Phase;
import com.superawesomestuff.craft.stronghold.Island;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer;
import com.superawesomestuff.craft.stronghold.StrongholdItems;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Run with {@code ./gradlew runGametest}. Covers the way into the Nether arena and out of it (docs/season-1/nether-stronghold.md). */
public class StrongholdPortalTests {
	/** A world builds it one chunk at a time, in any order. Nothing may be cut off,  and every block is as drawn. */
	@GameTest(maxTicks = 2400)
	public void theArenaIsWholeWhenChunksBuildIt(GameTestHelper helper) {
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		BlockPos middle = new BlockPos(-6000, Island.FLOOR, 0);
		ArenaPiece piece = new ArenaPiece(middle, 9);
		BoundingBox box = piece.getBoundingBox();
		List<ChunkPos> chunks = ChunkPos.rangeClosed(ChunkPos.containing(new BlockPos(box.minX(), 0, box.minZ())), ChunkPos.containing(new BlockPos(box.maxX(), 0, box.maxZ()))).toList();
		ChunkPos start = ChunkPos.containing(middle);
		helper.assertTrue(chunks.stream().allMatch(chunk -> Math.abs(chunk.x() - start.x()) <= 8 && Math.abs(chunk.z() - start.z()) <= 8), "a structure can only reach 8 chunks");
		ArenaGallery.preload(nether, chunks);
		for (ChunkPos chunk : chunks.reversed()) {
			piece.postProcess(nether, nether.structureManager(), nether.getChunkSource().getGenerator(), RandomSource.create(1),
				new BoundingBox(chunk.getMinBlockX(), nether.getMinY(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), nether.getMaxY(), chunk.getMaxBlockZ()), chunk, middle);
		}
		int[] loot = {0};
		List<String> differ = BlockPos.betweenClosedStream(box).filter(pos -> {
			if (nether.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest && chest.getLootTable() != null) {
				loot[0]++;
			}
			Block old = Island.blockAt(9, pos.subtract(middle));
			return old != null && !nether.getBlockState(pos).is(old);
		}).map(pos -> pos.subtract(middle) + " is " + nether.getBlockState(pos)).toList();
		helper.assertTrue(differ.isEmpty(), differ.size() + " blocks differ: " + differ.stream().limit(5).toList());
		helper.assertTrue(loot[0] >= 11, "only " + loot[0] + " chests with loot");
		helper.succeed();
	}

	/** A player who stands in the fort's portal arrives in the arena. Monsters don't. Whatever players left where you arrive is cleared away. */
	@GameTest(maxTicks = 400)
	public void theFortsPortalLeadsToTheArena(GameTestHelper helper) {
		ServerLevel level = helper.getLevel(), nether = level.getServer().getLevel(Level.NETHER);
		ArenaGallery.build(nether, 0);
		BlockPos arrival = ArenaPortal.ARENA.offset(Island.ARRIVAL);
		nether.setBlockAndUpdate(arrival, Blocks.OBSIDIAN.defaultBlockState());
		nether.setBlockAndUpdate(arrival.above(), Blocks.OBSIDIAN.defaultBlockState());
		nether.setBlockAndUpdate(arrival.below(), Blocks.AIR.defaultBlockState());
		nether.setBlockAndUpdate(arrival.offset(-3, 4, -5), Blocks.AIR.defaultBlockState());

		BlockPos portal = helper.absolutePos(new BlockPos(3, 2, 3));
		level.setBlockAndUpdate(portal.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(portal, StrongholdItems.PORTAL.defaultBlockState());
		level.setBlockAndUpdate(portal.above(), StrongholdItems.PORTAL.defaultBlockState());
		helper.assertTrue(level.getBlockState(portal).is(StrongholdItems.PORTAL), "it stays lit without a frame");
		helper.assertFalse(level.getBlockState(portal).canBeReplaced(Fluids.WATER), "water doesn't put it out");
		var piglin = EntityTypes.ZOMBIFIED_PIGLIN.create(level, EntitySpawnReason.COMMAND);
		piglin.snapTo(Vec3.atBottomCenterOf(portal));
		piglin.setNoAi(true);
		// Or it's removed for being far from every player, once this one has gone through.
		piglin.setPersistenceRequired();
		level.addFreshEntity(piglin);
		ServerPlayer player = ArenaFightTests.player(level, Vec3.atBottomCenterOf(portal));
		helper.onEachTick(() -> {
			// What a real player's game would make it do.
			if (player.level() == level) {
				player.applyEffectsFromBlocks(player.position(), player.position());
				player.doTick();
			}
		});
		helper.runAfterDelay(200, () -> {
			helper.assertTrue(player.level() == nether && player.position().closerThan(Vec3.atBottomCenterOf(arrival), 1.5), "arrived in the arena, not at " + player.position() + " in " + player.level().dimension());
			helper.assertTrue(piglin.level() == level && piglin.isAlive(), "the piglin stayed");
			helper.assertTrue(Stream.of(arrival, arrival.above()).allMatch(pos -> nether.getBlockState(pos).isAir()), "nothing in the way");
			helper.assertTrue(!nether.getBlockState(arrival.below()).isAir() && nether.getBlockState(arrival.offset(-3, 4, -5)).is(Blocks.CRYING_OBSIDIAN), "the floor and the frame are whole again");
			BlockPos sill = ArenaPortal.ARENA.offset(0, 8, 0);
			useAt(player, StrongholdItems.SOUL_FLINT_AND_STEEL, sill, Direction.UP);
			helper.assertTrue(nether.getBlockState(sill).is(Blocks.CRYING_OBSIDIAN) && nether.getBlockState(sill.above()).is(Blocks.SOUL_FIRE), "a soul flame only burns in the arena's frame, not " + nether.getBlockState(sill.above()));
			nether.removeBlock(sill.above(), false);
			helper.assertFalse(nether.getBlockState(ArenaPortal.ARENA.offset(0, 12, 0)).is(StrongholdItems.PORTAL), "the way home is shut until he's beaten");
			piglin.discard();
			ArenaFightTests.leave(player);
			level.removeBlock(portal, false);
			level.removeBlock(portal.above(), false);
			helper.succeed();
		});
	}

	/**
	 * One hit from the end, by command: he dies, everyone who fought gets his head and a soul flint and steel once he's gone, and
	 * the portal lights and leads home. An ordinary portal nearby never links to it. Like the Dragon, he doesn't come back by himself.
	 */
	@GameTest(maxTicks = 900)
	public void winningOpensTheWayHome(GameTestHelper helper) {
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		ArenaGallery.build(nether, 2);
		BlockPos middle = ArenaGallery.middle(2), inside = middle.offset(0, 12, 0);
		ChunkPos.rangeClosed(ChunkPos.containing(middle), 3).forEach(chunk -> nether.setChunkForced(chunk.x(), chunk.z(), true));
		ServerPlayer player = ArenaFightTests.player(nether, Vec3.atBottomCenterOf(middle.offset(Island.ARRIVAL)));
		Arena arena = Arenas.get(nether).at(Vec3.atCenterOf(middle)).orElseThrow();
		run(player, "arena finish");
		PiglinNecromancer boss = arena.fight().boss();
		helper.assertTrue(arena.fight().phase() == Phase.EXPOSED && boss.getHealth() <= 1 && boss.stance() == PiglinNecromancer.Stance.STUNNED, "stunned with one health left");
		helper.assertTrue(arena.fight().worshippers().isEmpty() && arena.fight().horde().isEmpty() && arena.fight().watch().isEmpty(), "nobody else is there");
		helper.onEachTick(() -> player.setHealth(20));
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(boss.stance() == PiglinNecromancer.Stance.STUNNED && arena.fight().horde().isEmpty(), "he waits for it");
			boss.hurtServer(nether, nether.damageSources().playerAttack(player), 1);
		});
		helper.runAfterDelay(110, () -> helper.assertTrue(arena.fight().phase() == Phase.WON && count(player, StrongholdItems.HEAD_ITEM) == 0, "won, but he isn't gone yet: " + arena.fight().phase() + ", he has " + boss.getHealth() + ", " + count(player, StrongholdItems.HEAD_ITEM) + " heads"));
		helper.runAfterDelay(110 + PiglinNecromancer.DEATH + 60, () -> {
			helper.assertTrue(count(player, StrongholdItems.HEAD_ITEM) == 1 && count(player, StrongholdItems.SOUL_FLINT_AND_STEEL) == 1 && arena.fight().fought().isEmpty() && arena.fight().owed().isEmpty(), "the prizes, once");
			helper.assertTrue(nether.getBlockState(inside).is(StrongholdItems.PORTAL), "the portal is lit");
			TeleportTransition home = ((CryingPortalBlock) StrongholdItems.PORTAL).getPortalDestination(nether, player, inside);
			helper.assertTrue(home.newLevel() != nether, "it leads home");
			helper.assertTrue(nether.getPortalForcer().findClosestPortalPosition(inside, true, nether.getWorldBorder()).isEmpty(), "ordinary portals don't link to it");
			// Down in the yard, where the fight would start.
			Vec3 yard = Vec3.atBottomCenterOf(middle.offset(0, 0, 25));
			player.teleportTo(yard.x, yard.y, yard.z);
		});
		helper.runAfterDelay(110 + PiglinNecromancer.DEATH + 160, () -> {
			helper.assertTrue(arena.fight().phase() == Phase.WON && arena.fight().boss() == null && ArenaFightTests.around(nether, middle).isEmpty(), "he stays dead, not " + arena.fight().phase() + " with " + ArenaFightTests.around(nether, middle));
			Arenas loaded = Arenas.CODEC.parse(NbtOps.INSTANCE, Arenas.CODEC.encodeStart(NbtOps.INSTANCE, Arenas.get(nether)).getOrThrow()).getOrThrow();
			helper.assertTrue(loaded.at(Vec3.atCenterOf(middle)).orElseThrow().fight().isOver(), "he's still dead once the world is loaded again");
			player.setGameMode(GameType.CREATIVE);
			run(player, "arena wave 2");
			helper.assertTrue(arena.fight().isOver(), "a command he refuses doesn't bring him back");
			player.setGameMode(GameType.SURVIVAL);
			run(player, "arena reset");
			helper.assertTrue(nether.getBlockState(inside).isAir() && arena.fight().phase() == Phase.WAITING, "it can be fought again");
			player.teleportTo(middle.getX() + 80, middle.getY() + 10, middle.getZ());
		});
		helper.runAfterDelay(110 + PiglinNecromancer.DEATH + 170, () -> {
			helper.assertTrue(arena.fight().phase() == Phase.WAITING && arena.fight().boss() != null, "he's there again, but doesn't fight someone out over the lake: " + arena.fight().phase());
			ArenaFightTests.leave(player);
			helper.succeed();
		});
	}

	/** He can be called anywhere, for a fight in the open. */
	@GameTest(maxTicks = 100)
	public void aCommandCallsHimAnywhere(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = ArenaFightTests.floor(level, 8);
		ServerPlayer player = ArenaFightTests.player(level, Vec3.atBottomCenterOf(middle));
		run(player, "arena kit iron");
		helper.assertTrue(player.getMainHandItem().is(Items.IRON_SWORD), "an iron kit");
		run(player, "arena spawn");
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(ArenaFightTests.around(level, middle).stream().filter(mob -> mob instanceof PiglinNecromancer).count() == 1, "he came");
			run(player, "arena wave 2");
			helper.assertTrue(ArenaFightTests.around(level, middle).size() == 7, "he and the six worshippers of wave 2, not " + ArenaFightTests.around(level, middle));
			run(player, "arena reset");
			helper.assertTrue(ArenaFightTests.around(level, middle).isEmpty(), "all of them left");
			ArenaFightTests.leave(player);
			helper.succeed();
		});
	}

	/** Only a soul flint and steel opens an obsidian frame. Its fire burns blue on any floor. */
	@GameTest
	public void onlyASoulFlameOpensAPortal(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int x = 0; x <= 3; x++) {
			for (int y = 1; y <= 5; y++) {
				helper.setBlock(new BlockPos(x, y, 2), x == 0 || x == 3 || y == 1 || y == 5 ? Blocks.OBSIDIAN : Blocks.AIR);
			}
		}
		BlockPos inside = new BlockPos(1, 2, 2);
		ServerPlayer player = ArenaFightTests.player(level, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 5))));
		use(helper, player, Items.FLINT_AND_STEEL, inside.below());
		helper.assertBlockPresent(Blocks.FIRE, inside);
		helper.setBlock(inside, Blocks.AIR);
		use(helper, player, StrongholdItems.SOUL_FLINT_AND_STEEL, inside.below());
		helper.assertBlockPresent(Blocks.NETHER_PORTAL, inside);
		helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "it wears down");

		for (int y = 2; y <= 4; y++) {
			helper.setBlock(new BlockPos(1, y, 2), Blocks.AIR);
			helper.setBlock(new BlockPos(2, y, 2), Blocks.AIR);
		}
		BlockPos dispenser = new BlockPos(1, 2, 3);
		helper.setBlock(dispenser, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.NORTH));
		helper.getBlockEntity(dispenser, DispenserBlockEntity.class).setItem(0, new ItemStack(StrongholdItems.SOUL_FLINT_AND_STEEL));
		BlockPos at = helper.absolutePos(dispenser);
		level.getBlockState(at).tick(level, at, level.getRandom());
		helper.assertBlockPresent(Blocks.NETHER_PORTAL, inside);
		helper.assertTrue(helper.getBlockEntity(dispenser, DispenserBlockEntity.class).getItem(0).getDamageValue() == 1, "it wears down in a dispenser");
		helper.setBlock(dispenser, Blocks.AIR);

		BlockPos cake = new BlockPos(5, 1, 5);
		helper.setBlock(cake.below(), Blocks.STONE);
		helper.setBlock(cake, Blocks.CANDLE_CAKE);
		ItemStack lighter = new ItemStack(StrongholdItems.SOUL_FLINT_AND_STEEL);
		player.setItemInHand(InteractionHand.MAIN_HAND, lighter);
		player.getFoodData().setFoodLevel(10);
		player.gameMode.useItemOn(player, level, lighter, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(cake)), Direction.UP, helper.absolutePos(cake), false));
		helper.assertTrue(helper.getBlockState(cake).is(Blocks.CANDLE_CAKE) && helper.getBlockState(cake).getValue(BlockStateProperties.LIT), "a candle cake is lit, not eaten: " + helper.getBlockState(cake));
		helper.setBlock(cake, Blocks.AIR);

		BlockPos stone = new BlockPos(6, 1, 6);
		helper.setBlock(stone, Blocks.STONE);
		use(helper, player, StrongholdItems.SOUL_FLINT_AND_STEEL, stone);
		helper.setBlock(stone.above().east(), Blocks.STONE);
		helper.assertBlockPresent(Blocks.SOUL_FIRE, stone.above());
		helper.setBlock(stone, Blocks.AIR);
		helper.assertBlockPresent(Blocks.AIR, stone.above());
		helper.assertTrue(CartTests.craft(helper, 3, 1, Items.REDSTONE, Items.ENDER_PEARL, Items.OBSIDIAN).is(StrongholdItems.EYE_OF_NETHER), "an Eye of Nether");
		helper.assertTrue(CartTests.craft(helper, 2, 1, Items.ENDER_PEARL, Items.GOLD_INGOT).isEmpty(), "gold no longer makes an Eye of Nether");
		helper.assertTrue(CartTests.craft(helper, 3, 1, Items.IRON_INGOT, Items.FLINT, Items.SOUL_SOIL).is(StrongholdItems.SOUL_FLINT_AND_STEEL), "a soul flint and steel");
		ArenaFightTests.leave(player);
		for (int x = 1; x <= 2; x++) {
			for (int y = 2; y <= 4; y++) {
				helper.setBlock(new BlockPos(x, y, 2), Blocks.AIR);
			}
		}
		helper.succeed();
	}

	/** A soul flint and steel lights a crying obsidian frame too, by hand and from a dispenser. Unlike the generated ones, it goes out with its frame. */
	@GameTest
	public void aSoulFlameOpensACryingObsidianPortal(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos inside = new BlockPos(1, 2, 2), side = new BlockPos(0, 3, 2);
		cryingFrame(helper);
		ServerPlayer player = ArenaFightTests.player(level, Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 5))));
		List<Component> told = recordOverlayMessages(player);
		List<Component> why = List.of(Component.translatable("superawesomecraft.portal.needs_soul_flame"));
		use(helper, player, Items.FLINT_AND_STEEL, inside.below());
		helper.assertBlockPresent(Blocks.FIRE, inside);
		helper.assertTrue(told.equals(why), "ordinary fire says why it's dark: " + told);
		helper.setBlock(inside, Blocks.AIR);
		told.clear();
		useAt(player, Items.FLINT_AND_STEEL, helper.absolutePos(side), Direction.EAST);
		assertInside(helper, Blocks.AIR);
		helper.assertTrue(told.equals(why), "and so does one held to its side: " + told);

		helper.setBlock(side, Blocks.OBSIDIAN);
		use(helper, player, StrongholdItems.SOUL_FLINT_AND_STEEL, inside.below());
		helper.assertBlockPresent(Blocks.SOUL_FIRE, inside);
		helper.setBlock(side, Blocks.CRYING_OBSIDIAN);
		helper.setBlock(inside, Blocks.AIR);

		use(helper, player, StrongholdItems.SOUL_FLINT_AND_STEEL, inside.below());
		assertInside(helper, StrongholdItems.PORTAL);
		helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "it wears down");
		helper.setBlock(new BlockPos(1, 3, 3), Blocks.STONE);
		helper.setBlock(new BlockPos(1, 3, 3), Blocks.AIR);
		assertInside(helper, StrongholdItems.PORTAL);
		helper.setBlock(side, Blocks.AIR);
		assertInside(helper, Blocks.AIR);

		helper.setBlock(side, Blocks.CRYING_OBSIDIAN);
		BlockPos dispenser = new BlockPos(1, 2, 3);
		helper.setBlock(dispenser, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.NORTH));
		helper.getBlockEntity(dispenser, DispenserBlockEntity.class).setItem(0, new ItemStack(StrongholdItems.SOUL_FLINT_AND_STEEL));
		BlockPos at = helper.absolutePos(dispenser);
		level.getBlockState(at).tick(level, at, level.getRandom());
		assertInside(helper, StrongholdItems.PORTAL);
		helper.setBlock(dispenser, Blocks.AIR);
		helper.assertTrue(helper.getBlockState(inside).canBeReplaced(Fluids.WATER), "a bucket of water puts it out, as an ordinary one");
		helper.setBlock(inside, Blocks.WATER);
		helper.setBlock(inside, Blocks.AIR);
		assertInside(helper, Blocks.AIR);

		// As worlds from before players could light one saved it.
		CompoundTag saved = new CompoundTag(), properties = new CompoundTag();
		saved.putString("id", "superawesomecraft:crying_obsidian_portal");
		properties.putString("axis", "z");
		saved.put("properties", properties);
		helper.setBlock(inside, BlockState.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow());
		helper.setBlock(inside.below(), Blocks.AIR);
		helper.assertBlockPresent(StrongholdItems.PORTAL, inside);
		helper.setBlock(inside, Blocks.AIR);
		ArenaFightTests.leave(player);
		helper.succeed();
	}

	/** The smallest there is, dark. */
	private static void cryingFrame(GameTestHelper helper) {
		for (int x = 0; x <= 3; x++) {
			for (int y = 1; y <= 5; y++) {
				helper.setBlock(new BlockPos(x, y, 2), x == 0 || x == 3 || y == 1 || y == 5 ? Blocks.CRYING_OBSIDIAN : Blocks.AIR);
			}
		}
	}

	private static void assertInside(GameTestHelper helper, Block block) {
		BlockPos.betweenClosed(1, 2, 2, 2, 4, 2).forEach(pos -> helper.assertBlockPresent(block, pos));
	}

	private static void use(GameTestHelper helper, ServerPlayer player, Item item, BlockPos on) {
		useAt(player, item, helper.absolutePos(on), Direction.UP);
	}

	private static void useAt(ServerPlayer player, Item item, BlockPos pos, Direction face) {
		ItemStack stack = new ItemStack(item);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false)));
	}

	/** Everything shown above this player's hotbar from now on. */
	private static List<Component> recordOverlayMessages(ServerPlayer player) {
		List<Component> shown = new ArrayList<>();
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		player.connection = new ServerGamePacketListenerImpl(player.level().getServer(), connection, player, CommonListenerCookie.createInitial(player.getGameProfile(), false)) {
			@Override
			public void send(Packet<?> packet, @Nullable ChannelFutureListener listener) {
				if (packet instanceof ClientboundSystemChatPacket message && message.overlay()) {
					shown.add(message.content());
				}
			}
		};
		return shown;
	}

	private static int count(ServerPlayer player, Item item) {
		return player.getInventory().countItem(item);
	}

	/** As an operator would type it. */
	private static void run(ServerPlayer player, String command) {
		var server = player.level().getServer();
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withEntity(player).withLevel(player.level()).withPosition(player.position()), command);
	}
}
