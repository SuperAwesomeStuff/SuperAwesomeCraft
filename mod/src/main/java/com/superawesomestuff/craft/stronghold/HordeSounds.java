package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * What the necromancer sounds like. All of it is the game's own recordings, slowed down or sped up and played over each other;
 * {@code sounds.json} says which. The build-up of the hex and the beam lasts as long as their warning.
 *
 * @param layers played together. Only the first has a subtitle
 */
public record HordeSounds(List<SoundEvent> layers) {
	public static final HordeSounds AMBIENT = of("ambient", 1), HURT = of("hurt", 2), DEATH = of("death", 2), STEP = of("step", 1);
	public static final HordeSounds ROAR = of("roar", 2), HORN = of("horn", 1), BLINK = of("blink", 1), LAND = of("land", 1);
	public static final HordeSounds HEX_CAST = of("hex_cast", 2), HEX_FUSE = of("hex_fuse", 2), HEX_BLAST = of("hex_blast", 3);
	public static final HordeSounds BEAM_CHARGE = of("beam_charge", 2), BEAM_AGAIN = of("beam_again", 2), BEAM_FIRE = of("beam_fire", 5), BEAM_HIT = of("beam_hit", 1), RAISE = of("raise", 2);
	public static final HordeSounds SHIELD_HUM = of("shield_hum", 1), SHIELD_HIT = of("shield_hit", 2), SHIELD_BREAK = of("shield_break", 3);
	/** What he does while he dies: the first cracks, the hex under him, and each beam into the sky. */
	public static final HordeSounds DYING = of("dying", 2), BURST = of("burst", 1), LAST_FUSE = of("last_fuse", 3), SKY_BEAM = of("sky_beam", 2), LAST_BLAST = of("last_blast", 5);
	/** Souls gather to bring him back. It builds up for as long as that takes. */
	public static final HordeSounds RETURN = of("return", 2);
	/** He's gone, and every soul he held is free. */
	public static final HordeSounds FREED = of("freed", 2);

	private static HordeSounds of(String name, int layers) {
		return new HordeSounds(IntStream.rangeClosed(1, layers).mapToObj(i -> {
			Identifier id = SuperAwesomeCraft.id("entity.piglin_necromancer." + name + (i == 1 ? "" : "." + i));
			// Loud enough for the whole arena. sounds.json has the distance at which each has faded out.
			return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createFixedRangeEvent(id, 64));
		}).toList());
	}

	SoundEvent main() {
		return this.layers.getFirst();
	}

	void play(ServerLevel level, Vec3 at) {
		this.layers.forEach(sound -> level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, 1, 1));
	}

	/** Everyone hears it once, from the nearest of these places, so that several at once are no louder than one. */
	void playNearest(ServerLevel level, List<Vec3> places) {
		long seed = level.getRandom().nextLong();
		for (ServerPlayer player : level.players()) {
			Vec3 at = places.stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElseThrow();
			for (SoundEvent sound : this.layers) {
				if (player.position().closerThan(at, sound.getRange(1))) {
					player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), SoundSource.HOSTILE, at.x, at.y, at.z, 1, 1, seed));
				}
			}
		}
	}

	/** Cuts it off, for an attack that didn't happen after all. */
	void stop(ServerLevel level) {
		for (SoundEvent sound : this.layers) {
			ClientboundStopSoundPacket packet = new ClientboundStopSoundPacket(sound.location(), SoundSource.HOSTILE);
			level.players().forEach(player -> player.connection.send(packet));
		}
	}

	static void init() {
	}
}
