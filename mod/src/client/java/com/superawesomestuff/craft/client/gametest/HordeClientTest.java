package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.client.stronghold.BeamShake;
import com.superawesomestuff.craft.gametest.ArenaFightTests;
import com.superawesomestuff.craft.gametest.ArenaGallery;
import com.superawesomestuff.craft.stronghold.Arenas;
import com.superawesomestuff.craft.stronghold.HexCircle;
import com.superawesomestuff.craft.stronghold.HordeFight;
import com.superawesomestuff.craft.stronghold.HordeSounds;
import com.superawesomestuff.craft.stronghold.Island;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer.Cast;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The fight in the Nether, seen and heard: the shield, the worshippers, every attack as it shows and as it lands, and bringing him back. */
public class HordeClientTest implements FabricClientGameTest {
	/** Soul fire and the shield. Nothing else in the arena is blue or green. */
	private static final Pixels.Colour SOUL = (r, g, b) -> g > 110 && b > 110 && r < g * 0.75;

	/** The beam. The Nether is red too, but not as bright. */
	private static final Pixels.Colour RED = (r, g, b) -> r > 200 && g < r * 0.75 && b < r * 0.6;

	/** The Nether's sky with night vision, and nothing in front of it. */
	private static final Pixels.Colour SKY = Pixels.exactly(0xFF2828);

	/** The beam from far off, through the dark haze. */
	private static final Pixels.Colour FAR_RED = (r, g, b) -> r > 110 && g < r * 0.5 && b < r * 0.4;

	/** The beam's bright core from far off. The glow round it is redder. */
	private static final Pixels.Colour FAR_CORE = (r, g, b) -> r > 150 && g > r * 0.5 && g < r * 0.8 && b < r * 0.5;

	/** The hex. */
	private static final Pixels.Colour PURPLE = (r, g, b) -> b > 120 && b > r * 1.3 && r > g * 1.3;

	/** The same from far off, through the red haze. */
	private static final Pixels.Colour HAZY_PURPLE = (r, g, b) -> b > 90 && b > g * 1.5 && b > r * 0.8;

	/** A circle in the yard from far above, darker than the haze. */
	private static final Pixels.Colour CIRCLE = (r, g, b) -> r > 110 && r < 200 && g < r * 0.22 && b < r * 0.24;

	/** A few small souls in the dark. */
	private static final Pixels.Colour SPECK = (r, g, b) -> g > 60 && g > r * 1.3 && b > r * 1.2;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(HordeClientTest::everySoundCanBePlayed);
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false)
			.adjustSettings(settings -> settings.setSeed("3")).create()) {
			for (String command : List.of("gamemode spectator @a", "gamerule spawn_monsters false")) {
				game.getServer().runCommand(command);
			}
			context.runOnClient(client -> client.options.gamma().set(1.0));
			game.getServer().computeOnServer(server -> {
				ArenaGallery.build(server.getLevel(Level.NETHER), 0);
				return true;
			});
			context.runOnClient(client -> {
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});
			Set<Identifier> heard = ConcurrentHashMap.newKeySet();
			SoundEventListener ears = (sound, event, range, loaded) -> heard.add(sound.getIdentifier());
			context.runOnClient(client -> client.getSoundManager().addListener(ears));
			fight(context, game);
			group(context, game);
			ritual(context, game);
			context.runOnClient(client -> client.getSoundManager().removeListener(ears));
			for (HordeSounds sound : List.of(HordeSounds.HORN, HordeSounds.SHIELD_HUM, HordeSounds.SHIELD_BREAK, HordeSounds.LAND, HordeSounds.HEX_CAST, HordeSounds.HEX_FUSE, HordeSounds.HEX_BLAST,
				HordeSounds.BEAM_CHARGE, HordeSounds.BEAM_FIRE, HordeSounds.BEAM_HIT, HordeSounds.RAISE,
				HordeSounds.DYING, HordeSounds.BURST, HordeSounds.LAST_FUSE, HordeSounds.SKY_BEAM, HordeSounds.LAST_BLAST, HordeSounds.FREED, HordeSounds.RETURN)) {
				if (!sound.layers().stream().map(SoundEvent::location).allMatch(heard::contains)) {
					throw new AssertionError("The fight never played all of " + sound + ", only " + heard);
				}
			}
		}
	}

	/** Each of the necromancer's sounds has a subtitle, unless it's only a layer, and a file in one channel, so that it has a place. */
	private static void everySoundCanBePlayed(Minecraft client) {
		List<Identifier> sounds = BuiltInRegistries.SOUND_EVENT.keySet().stream().filter(id -> id.getPath().startsWith("entity.piglin_necromancer.")).toList();
		if (sounds.isEmpty()) {
			throw new AssertionError("The necromancer has no sounds");
		}
		for (Identifier id : sounds) {
			WeighedSoundEvents event = client.getSoundManager().getSoundEvent(id);
			Sound sound = event == null ? null : event.getSound(RandomSource.create());
			if (sound == null) {
				throw new AssertionError(id + " has nothing to play");
			}
			boolean layer = Character.isDigit(id.getPath().charAt(id.getPath().length() - 1));
			if (!layer && (event.getSubtitle() == null || !(event.getSubtitle().getContents() instanceof TranslatableContents subtitle) || !Language.getInstance().has(subtitle.getKey()))) {
				throw new AssertionError(id + " has no subtitle");
			}
			try (InputStream file = client.getResourceManager().open(sound.getPath()); JOrbisAudioStream audio = new JOrbisAudioStream(file)) {
				if (audio.getFormat().getChannels() != 1 || audio.readAll().remaining() == 0) {
					throw new AssertionError(sound.getPath() + " is empty or not mono");
				}
			} catch (IOException e) {
				throw new AssertionError("Can't read " + sound.getPath(), e);
			}
		}
	}

	/** Every stage of the fight and every attack, seen by a player with far too much health to die. */
	private static void fight(ClientGameTestContext context, TestSingleplayerContext game) {
		BlockPos middle = ArenaGallery.middle(0);
		// Where you arrive. He's there already, but the fight isn't on yet.
		ArenaClientTest.look(game, middle, Island.ARRIVAL, Island.GROUND.waits());
		context.waitTicks(10);
		game.getServer().runCommand("gamemode survival @a");
		context.waitTicks(60);
		Pixels.shoot(context, "fight-arrival").shows("him and the souls that stream to him", 150, SOUL);
		ArenaClientTest.look(game, middle, new BlockPos(10, 8, 0), new BlockPos(21, 1, 0));
		context.waitTicks(10);
		context.takeScreenshot("fight-worshippers");
		onFight(game, middle, (level, fight) -> {
			if (fight.phase() != HordeFight.Phase.WAITING) {
				throw new AssertionError("The fight started before anyone went down");
			}
		});
		game.getServer().runCommand("gamemode spectator @a");
		// Past the first circle, with him behind it over the portal.
		BlockPos camera = new BlockPos(28, 0, 4), circle = new BlockPos(21, 3, 0);
		ArenaClientTest.look(game, middle, camera, circle);
		context.waitTicks(10);
		for (String command : List.of("gamemode survival @a", "attribute @p minecraft:max_health base set 1000", "effect give @a instant_health 1 10 true", "effect give @a night_vision infinite 0 true")) {
			game.getServer().runCommand(command);
		}
		context.waitTicks(130);
		BlockPos seat = new BlockPos(31, 1, 3), over = new BlockPos(0, 11, 0);
		ArenaClientTest.look(game, middle, seat, over);
		context.waitTicks(5);
		Pixels.shoot(context, "fight-shield").shows("the shield", 150, SOUL);
		// He can hit the edge of the yard from up there.
		game.getServer().runCommand("attribute @p minecraft:gravity base set 0");
		ArenaClientTest.look(game, middle, new BlockPos(18, 0, 14), over);
		onFight(game, middle, (level, fight) -> fight.boss().test(Cast.BEAM, level.players().getFirst()));
		context.waitTicks(30);
		// He starts over just before it fires, so they should see the thin line again first.
		onFight(game, middle, (level, fight) -> fight.boss().test(Cast.BEAM, level.players().getFirst()));
		context.waitTicks(10);
		context.runOnClient(client -> {
			if (BeamShake.strength() > 0) {
				throw new AssertionError("The beam he started over burns already");
			}
		});
		// Piglins shoot from the towers, and more of the horde keeps coming. A hit from any of them would tilt or move the camera.
		game.getServer().runCommand("attribute @p minecraft:knockback_resistance base set 1");
		context.runOnClient(client -> client.options.damageTiltStrength().set(0.0));
		ArenaClientTest.look(game, middle, new BlockPos(27, 6, -6), new BlockPos(8, 9, 6));
		context.waitTicks(Cast.BEAM.windUp + 10);
		Pixels.shoot(context, "fight-seat-beam").shows("the beam from his seat", 3000, 450, 280, 650, 480, FAR_CORE);
		// As when the server is slow: it burns on for longer than the client reckons.
		onFight(game, middle, (level, fight) -> fight.boss().setNoAi(true));
		context.waitTicks(Cast.BEAM.lasts);
		Pixels.shoot(context, "fight-beam-late").shows("a beam that still burns", 3000, 450, 280, 650, 480, FAR_CORE).shows("the sky beside a beam of the usual width", 30000, 200, 220, 420, 360, SKY);
		onFight(game, middle, (level, fight) -> fight.boss().setNoAi(false));
		context.waitTicks(Cast.BEAM.lasts - 10);
		onFight(game, middle, (level, fight) -> {
			fight.worshippers().forEach(mob -> mob.kill(level));
			fight.horde().forEach(mob -> mob.kill(level));
		});
		ArenaClientTest.look(game, middle, camera, circle.below(2));
		context.waitTicks(25);
		context.takeScreenshot("fight-stunned");
		context.waitTicks(60);
		Vec3 stage = Vec3.atBottomCenterOf(middle.offset(0, 0, 25));
		for (Cast cast : List.of(Cast.HEX, Cast.BEAM, Cast.RAISE)) {
			onFight(game, middle, (level, fight) -> {
				fight.horde().forEach(mob -> mob.discard());
				// Always from the same place, with nothing in the way.
				fight.boss().teleportTo(stage.x - 8, stage.y, stage.z);
				ServerPlayer player = level.players().getFirst();
				player.teleportTo(level, stage.x, stage.y, stage.z, Set.of(), 0, 0, true);
				fight.boss().test(cast, player);
			});
			context.waitTicks(2);
			// Seen from the side. The attack lands where they stood.
			ArenaClientTest.look(game, middle, cast == Cast.RAISE ? new BlockPos(0, 0, 25) : new BlockPos(0, 2, 31), new BlockPos(cast == Cast.RAISE ? -8 : -3, 1, 25));
			String name = "fight-" + cast.name().toLowerCase(Locale.ROOT);
			if (cast == Cast.HEX) {
				// It has to land under them first.
				context.waitTicks(4);
				ArenaClientTest.look(game, middle, new BlockPos(-3, 0, 25), new BlockPos(-8, 1, 25));
				context.waitTicks(12);
				ArenaClientTest.look(game, middle, new BlockPos(0, 3, 31), new BlockPos(-3, 0, 25));
				context.waitTicks(12);
				Pixels.shoot(context, name + "-shows").shows("the circle", 3000, PURPLE);
				context.waitTicks(HexCircle.FUSE - 12 - 1);
				Pixels.shoot(context, name + "-lands").shows("the blast", 3000, PURPLE);
			} else {
				context.waitTicks(cast.windUp - 20);
				Pixels shown = Pixels.shoot(context, name + "-shows");
				context.waitTicks(17);
				ArenaClientTest.look(game, middle, cast == Cast.RAISE ? new BlockPos(0, 0, 25) : new BlockPos(0, 2, 31), new BlockPos(cast == Cast.RAISE ? -8 : -3, 1, 25));
				context.waitTicks(3);
				Pixels landed = Pixels.shoot(context, name + "-lands");
				if (cast == Cast.BEAM) {
					shown.shows("where it's aimed", 300, RED);
					landed.shows("the beam", 25000, RED);
					context.runOnClient(client -> {
						if (BeamShake.strength() <= 0) {
							throw new AssertionError("The view doesn't shake near the beam");
						}
					});
				}
			}
			context.waitTicks(30);
		}
		// How he dies, from the yard and then from above. His beams go anywhere at least 35 degrees up, so the camera stays under that.
		onFight(game, middle, (level, fight) -> {
			fight.boss().teleportTo(stage.x - 8, stage.y, stage.z);
			fight.boss().kill(level);
		});
		BlockPos near = new BlockPos(2, 1, 28), far = new BlockPos(8, 13, 13), him = new BlockPos(-8, 3, 25);
		ArenaClientTest.look(game, middle, near, him);
		context.waitTicks(PiglinNecromancer.LAST_HEX - 5);
		context.takeScreenshot("death-cracks");
		context.waitTicks(40);
		Pixels.shoot(context, "death-near").shows("beams into the sky", 3000, RED);
		ArenaClientTest.look(game, middle, far, him);
		context.waitTicks(23);
		ArenaClientTest.look(game, middle, far, him);
		context.waitTicks(2);
		Pixels grown = Pixels.shoot(context, "death-far");
		grown.shows("the giant hex", 5000, HAZY_PURPLE);
		grown.shows("beams into the sky", 3000, RED);
		context.waitTicks(PiglinNecromancer.DEATH - PiglinNecromancer.LAST_HEX - 40 - 25 - 5 - 2);
		ArenaClientTest.look(game, middle, far, him);
		context.waitTicks(2);
		Pixels.shoot(context, "death-last").shows("the giant hex, full", 8000, HAZY_PURPLE);
		context.waitTicks(8);
		ArenaClientTest.look(game, middle, far, him);
		context.waitTicks(2);
		Pixels.shoot(context, "death-blast").shows("the last blast", 8000, HAZY_PURPLE);
		context.waitTicks(30);
		context.takeScreenshot("death-over");
		game.getServer().runCommand("gamemode spectator @a");
	}

	/** One in front of him and two at his sides. The rest are in the crypt. */
	private static final List<BlockPos> GROUP = List.of(new BlockPos(0, 0, 28), new BlockPos(-26, 0, 6), new BlockPos(26, 0, 6), new BlockPos(-3, -9, 0), new BlockPos(3, -9, 0), new BlockPos(0, -9, 3), new BlockPos(0, -9, -3));

	/** Seven players, three of them in his sight: he has worshippers in every circle, and fires three beams at once that are no louder than one. */
	private static void group(ClientGameTestContext context, TestSingleplayerContext game) {
		BlockPos middle = ArenaGallery.middle(0);
		List<ServerPlayer> group = new ArrayList<>();
		game.getServer().runCommand("effect give @p night_vision infinite 0 true");
		ArenaClientTest.look(game, middle, new BlockPos(0, 52, 1), BlockPos.ZERO);
		onFight(game, middle, (level, fight) -> {
			for (int i = 0; i < GROUP.size(); i++) {
				ServerPlayer player = ArenaFightTests.player(level, HordeFight.stand(level, Vec3.atBottomCenterOf(middle.offset(GROUP.get(i)))));
				player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
				player.setHealth(1000);
				group.add(player);
			}
			if (!fight.skipTo(level, 2) || fight.worshippers().size() != 12) {
				throw new AssertionError("Seven players should face 12 worshippers in the second wave, not " + fight.worshippers().size());
			}
		});
		context.waitTicks(25);
		Pixels circles = Pixels.shoot(context, "group-circles");
		int w = circles.width(), h = circles.height();
		circles.shows("the north circle", 1500, w * 2 / 5, 0, w * 3 / 5, h * 2 / 5, CIRCLE).shows("the south circle", 1500, w * 2 / 5, h * 3 / 5, w * 3 / 5, h, CIRCLE)
			.shows("the west circle", 1500, 0, h * 2 / 5, w * 2 / 5, h * 3 / 5, CIRCLE).shows("the east circle", 1500, w * 3 / 5, h * 2 / 5, w, h * 3 / 5, CIRCLE);
		BlockPos camera = new BlockPos(0, 20, 36), at = new BlockPos(0, 12, 0);
		ArenaClientTest.look(game, middle, camera, at);
		// Night vision makes the haze as red as the beams.
		game.getServer().runCommand("effect clear @a");
		context.waitTicks(10);
		Pixels before = Pixels.shoot(context, "group-before");
		Map<Identifier, Integer> played = new ConcurrentHashMap<>();
		SoundEventListener ears = (sound, event, range, loaded) -> played.merge(sound.getIdentifier(), 1, Integer::sum);
		context.runOnClient(client -> client.getSoundManager().addListener(ears));
		onFight(game, middle, (level, fight) -> {
			fight.horde().forEach(Entity::discard);
			// From here the portal hides none of them.
			Vec3 seat = Vec3.atBottomCenterOf(middle.offset(Island.GROUND.seat()));
			fight.boss().teleportTo(seat.x, seat.y, seat.z + 4);
			fight.boss().test(Cast.BEAM, group.getFirst());
			if (fight.boss().beamEnds().size() != 3) {
				throw new AssertionError("Seven players should get three beams, not " + fight.boss().beamEnds().size());
			}
		});
		context.waitTicks(Cast.BEAM.windUp - 4);
		threeBeams(before, Pixels.shoot(context, "group-beams-show"), "a line", 100, FAR_RED);
		context.waitTicks(10);
		Pixels beams = Pixels.shoot(context, "group-beams-land");
		threeBeams(before, beams, "a beam", 1500, FAR_RED);
		threeBeams(before, beams, "a bright core", 1500, FAR_CORE);
		context.runOnClient(client -> {
			if (BeamShake.strength() <= 0 || BeamShake.strength() > 1) {
				throw new AssertionError("Three beams should shake the view as one does, not by " + BeamShake.strength());
			}
			client.getSoundManager().removeListener(ears);
		});
		for (HordeSounds sound : List.of(HordeSounds.BEAM_CHARGE, HordeSounds.BEAM_FIRE, HordeSounds.BEAM_HIT)) {
			for (SoundEvent layer : sound.layers()) {
				if (!Integer.valueOf(1).equals(played.get(layer.location()))) {
					throw new AssertionError("Three beams should make each sound once, not " + played);
				}
			}
		}
		onFight(game, middle, (level, fight) -> {
			fight.reset(1);
			group.forEach(ArenaFightTests::leave);
		});
	}

	/** Once he's beaten, a lantern in hand shows where they go, and four of them close a teal circle that brings him back. */
	private static void ritual(ClientGameTestContext context, TestSingleplayerContext game) {
		BlockPos middle = ArenaGallery.middle(0);
		game.getServer().runCommand("gamemode survival @a");
		ArenaClientTest.look(game, middle, new BlockPos(28, 4, 6), new BlockPos(21, 0, 0));
		onFight(game, middle, (level, fight) -> {
			if (!fight.skipTo(level, 1)) {
				throw new AssertionError("Nobody is there to fight him");
			}
			fight.boss().kill(level);
		});
		context.waitTicks(PiglinNecromancer.DEATH + 40);
		onFight(game, middle, (level, fight) -> {
			if (!fight.isOver()) {
				throw new AssertionError("He should be gone, not " + fight.phase());
			}
			level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(60)).forEach(Entity::discard);
		});
		Pixels empty = Pixels.shoot(context, "ritual-empty-hand");
		game.getServer().runCommand("item replace entity @p weapon.offhand with minecraft:soul_lantern");
		context.waitTicks(30);
		Pixels hint = Pixels.shoot(context, "ritual-hint");
		int w = hint.width(), h = hint.height();
		hint.shows("souls over the circle", empty.count(w / 4, h / 4, w * 3 / 4, h * 3 / 4, SPECK) + 40, w / 4, h / 4, w * 3 / 4, h * 3 / 4, SPECK);
		game.getServer().runCommand("item replace entity @p weapon.offhand with minecraft:air");

		BlockPos camera = new BlockPos(23, 17, 19);
		ArenaClientTest.look(game, middle, camera, BlockPos.ZERO);
		context.waitTicks(30);
		Pixels before = Pixels.shoot(context, "ritual-before");
		onFight(game, middle, (level, fight) -> Island.GROUND.circles()
			.forEach(circle -> level.setBlock(middle.offset(circle.middle()), Blocks.SOUL_LANTERN.defaultBlockState(), Block.UPDATE_ALL)));
		// The fight only looks for the lanterns now and then, so go by the circle's age to take the same picture every time.
		context.waitFor(client -> !client.level.getEntitiesOfClass(HexCircle.class, new AABB(middle).inflate(60), hex -> hex.tickCount >= 28).isEmpty());
		Pixels.shoot(context, "ritual").shows("the closing circle", before.count(0, 0, before.width(), before.height(), SOUL) + 8000, SOUL);
		ArenaClientTest.look(game, middle, new BlockPos(0, 52, 1), BlockPos.ZERO);
		context.waitTicks(50);
		context.takeScreenshot("ritual-above");
		ArenaClientTest.look(game, middle, camera, new BlockPos(0, 8, 0));
		context.waitTicks(45);
		Pixels.shoot(context, "ritual-climbs").shows("the circle climbing to his seat", before.count(0, 0, before.width(), before.height(), SOUL) + 3000, SOUL);
		context.waitTicks(HexCircle.LAST_FUSE);
		onFight(game, middle, (level, fight) -> {
			if (fight.phase() != HordeFight.Phase.SHIELDED || fight.wave() != 1) {
				throw new AssertionError("He should be back in wave 1, not " + fight.phase() + " in wave " + fight.wave());
			}
			fight.reset(1);
		});
		game.getServer().runCommand("gamemode spectator @a");
	}

	/** One to each side, and one towards the camera. */
	private static void threeBeams(Pixels before, Pixels picture, String what, int atLeast, Pixels.Colour colour) {
		int w = picture.width(), h = picture.height();
		int[][] boxes = {{0, h / 4, w * 2 / 5, h * 3 / 4}, {w * 3 / 5, h / 4, w, h * 3 / 4}, {w * 2 / 5, h * 3 / 5, w * 3 / 5, h}};
		for (int[] box : boxes) {
			// Lava in the distance is red too.
			picture.shows(what + " in each direction", before.count(box[0], box[1], box[2], box[3], colour) + atLeast, box[0], box[1], box[2], box[3], colour);
		}
	}

	private interface OnFight {
		void run(ServerLevel level, HordeFight fight);
	}

	private static void onFight(TestSingleplayerContext game, BlockPos middle, OnFight run) {
		game.getServer().computeOnServer(server -> {
			ServerLevel level = server.getLevel(Level.NETHER);
			run.run(level, Arenas.get(level).at(Vec3.atBottomCenterOf(middle)).orElseThrow().fight());
			return true;
		});
	}
}
