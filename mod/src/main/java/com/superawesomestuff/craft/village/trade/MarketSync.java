package com.superawesomestuff.craft.village.trade;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.village.Village;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Tells the client how much a Village still buys today, so the trade screen can show it on the trade itself
 * (docs/season-1/villages/README.md#trades): pick a buy trade and the bar under the title, where vanilla shows a
 * Villager's level progress, shows what's been bought today. Sent when someone starts trading and after each sale.
 */
public final class MarketSync {
	/** One item the Village buys: how many today, out of the daily amount. */
	public record Row(ItemStack item, int sold, int demand) {
		public static final StreamCodec<RegistryFriendlyByteBuf, Row> CODEC = StreamCodec.composite(
			ItemStack.OPTIONAL_STREAM_CODEC, Row::item,
			ByteBufCodecs.VAR_INT, Row::sold,
			ByteBufCodecs.VAR_INT, Row::demand,
			Row::new
		);
	}

	/** The Village's name, every item it buys at its level, and real seconds until the next Market day. */
	public record Payload(String village, List<Row> rows, long resetSeconds) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(SuperAwesomeCraft.id("market"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, Payload::village,
			Row.CODEC.apply(ByteBufCodecs.list()), Payload::rows,
			ByteBufCodecs.VAR_LONG, Payload::resetSeconds,
			Payload::new
		);

		@Override
		public Type<Payload> type() {
			return TYPE;
		}
	}

	private MarketSync() {
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC);
	}

	/** What {@code village} buys today, or nothing (no rows) for a Villager outside a Village. */
	public static Payload build(@Nullable Village village) {
		List<Row> rows = new ArrayList<>();
		if (village != null) {
			Set<String> seen = new HashSet<>();
			for (var entries : Catalogue.all().values()) {
				for (Catalogue.Entry entry : entries) {
					if (!entry.sell() && entry.level() <= village.level && seen.add(entry.item())) {
						var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(entry.item()));
						rows.add(new Row(new ItemStack(item), Market.soldToday(village, item), entry.dailyDemand()));
					}
				}
			}
		}
		return new Payload(village == null ? "" : village.name, rows, Market.secondsToNextDay());
	}

	public static void send(ServerPlayer player, @Nullable Village village) {
		if (ServerPlayNetworking.canSend(player, Payload.TYPE)) {
			ServerPlayNetworking.send(player, build(village));
		}
	}
}
