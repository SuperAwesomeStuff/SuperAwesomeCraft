package com.superawesomestuff.craft.village;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;

/**
 * Opens the Steward's screen: the server works out the Village's state and sends it, and the client shows it
 * (docs/season-1/villages/README.md#the-steward).
 */
public final class StewardScreenSync {
	/**
	 * What the Steward shows. {@code level} 0 means the Steward's bell belongs to no Village yet. The {@code need*}
	 * fields are the next level's requirements; {@code needVillagers} 0 means the Village is at the top level.
	 */
	public record Payload(
		String name, int level, int members, int withBedAndJob, int jobs, int questsAtLevel,
		int needVillagers, int needJobs, int needQuests, int needDimensionQuests, String dimension, int raidOmen
	) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(SuperAwesomeCraft.id("steward"));
		public static final StreamCodec<ByteBuf, Payload> CODEC = new StreamCodec<>() {
			@Override
			public Payload decode(ByteBuf buf) {
				return new Payload(
					ByteBufCodecs.STRING_UTF8.decode(buf),
					ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
					ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
					ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
					ByteBufCodecs.STRING_UTF8.decode(buf), ByteBufCodecs.VAR_INT.decode(buf)
				);
			}

			@Override
			public void encode(ByteBuf buf, Payload p) {
				ByteBufCodecs.STRING_UTF8.encode(buf, p.name);
				ByteBufCodecs.VAR_INT.encode(buf, p.level);
				ByteBufCodecs.VAR_INT.encode(buf, p.members);
				ByteBufCodecs.VAR_INT.encode(buf, p.withBedAndJob);
				ByteBufCodecs.VAR_INT.encode(buf, p.jobs);
				ByteBufCodecs.VAR_INT.encode(buf, p.questsAtLevel);
				ByteBufCodecs.VAR_INT.encode(buf, p.needVillagers);
				ByteBufCodecs.VAR_INT.encode(buf, p.needJobs);
				ByteBufCodecs.VAR_INT.encode(buf, p.needQuests);
				ByteBufCodecs.VAR_INT.encode(buf, p.needDimensionQuests);
				ByteBufCodecs.STRING_UTF8.encode(buf, p.dimension);
				ByteBufCodecs.VAR_INT.encode(buf, p.raidOmen);
			}
		};

		@Override
		public Type<Payload> type() {
			return TYPE;
		}
	}

	private StewardScreenSync() {
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC);
	}

	public static void open(ServerPlayer player, ServerLevel level, Villager steward) {
		Payload payload = build(level, steward);
		if (ServerPlayNetworking.canSend(player, Payload.TYPE)) {
			ServerPlayNetworking.send(player, payload);
		} else {
			player.sendSystemMessage(Component.literal(payload.name));
		}
	}

	public static Payload build(ServerLevel level, Villager steward) {
		Village village = VillageMembers.villageOf(level, steward);
		if (village == null) {
			return new Payload("", 0, 0, 0, 0, 0, 0, 0, 0, 0, "", 0);
		}
		VillageMembers.Census census = VillageMembers.census(level, village);
		Prosperity.Requirement next = Prosperity.next(village.level);
		if (next == null) {
			return new Payload(village.name, village.level, census.members().size(), census.withBedAndJob(), census.jobs(),
				village.questsAtLevel, 0, 0, 0, 0, "", 0);
		}
		return new Payload(village.name, village.level, census.members().size(), census.withBedAndJob(), census.jobs(),
			village.questsAtLevel, next.villagers(), next.jobs(), next.quests(), next.dimensionQuests(),
			next.dimension() == null ? "" : next.dimension(), next.raidOmen());
	}
}
