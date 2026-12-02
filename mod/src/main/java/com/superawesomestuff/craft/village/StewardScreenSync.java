package com.superawesomestuff.craft.village;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.village.quest.Quest;
import com.superawesomestuff.craft.village.quest.QuestBoard;
import com.superawesomestuff.craft.village.quest.QuestTemplate;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;

/**
 * The Steward's screen (docs/season-1/villages/README.md#the-steward): the server works out the Village's state and
 * sends it, the client shows it, and the client's buttons come back as {@link Action}s.
 */
public final class StewardScreenSync {
	/** One quest as the screen shows it. {@code available} is how many items the player could hand in now. */
	public record QuestView(int id, Component title, ItemStack icon, int category, boolean handIn, int progress, int amount,
		int emeralds, int mine, boolean started, int available, boolean dimension) {
		public static final StreamCodec<RegistryFriendlyByteBuf, QuestView> CODEC = new StreamCodec<>() {
			@Override
			public QuestView decode(RegistryFriendlyByteBuf buf) {
				return new QuestView(ByteBufCodecs.VAR_INT.decode(buf), ComponentSerialization.STREAM_CODEC.decode(buf),
					ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), buf.readBoolean(),
					ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
					ByteBufCodecs.VAR_INT.decode(buf), buf.readBoolean(), ByteBufCodecs.VAR_INT.decode(buf), buf.readBoolean());
			}

			@Override
			public void encode(RegistryFriendlyByteBuf buf, QuestView q) {
				ByteBufCodecs.VAR_INT.encode(buf, q.id);
				ComponentSerialization.STREAM_CODEC.encode(buf, q.title);
				ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, q.icon);
				ByteBufCodecs.VAR_INT.encode(buf, q.category);
				buf.writeBoolean(q.handIn);
				ByteBufCodecs.VAR_INT.encode(buf, q.progress);
				ByteBufCodecs.VAR_INT.encode(buf, q.amount);
				ByteBufCodecs.VAR_INT.encode(buf, q.emeralds);
				ByteBufCodecs.VAR_INT.encode(buf, q.mine);
				buf.writeBoolean(q.started);
				ByteBufCodecs.VAR_INT.encode(buf, q.available);
				buf.writeBoolean(q.dimension);
			}
		};
	}

	/** One buy trade's demand today. */
	public record MarketRow(ItemStack item, int sold, int demand) {
		public static final StreamCodec<RegistryFriendlyByteBuf, MarketRow> CODEC = StreamCodec.composite(
			ItemStack.OPTIONAL_STREAM_CODEC, MarketRow::item,
			ByteBufCodecs.VAR_INT, MarketRow::sold,
			ByteBufCodecs.VAR_INT, MarketRow::demand,
			MarketRow::new
		);
	}

	/**
	 * What the Steward shows. {@code level} 0 means the Steward's bell belongs to no Village yet. The {@code need*}
	 * fields are the next level's requirements; {@code needVillagers} 0 means the Village is at the top level.
	 */
	public record Payload(
		int steward, String name, int level, int members, int withBedAndJob, int questsAtLevel, int dimensionQuestsAtLevel,
		int needVillagers, int needQuests, int needDimensionQuests, String dimension, int raidOmen,
		List<QuestView> quests, int inProgress, long refreshSeconds, boolean ready, boolean raidActive,
		int standingQuests, int standingRaids, int standingPresence, int presenceToday, int band, int rerollFee, int maxInProgress,
		int maxWaves, List<MarketRow> market, long marketResetSeconds, int bandOff, int nextBandFrom, int nextBandOff
	) implements CustomPacketPayload {
		public static final Type<Payload> TYPE = new Type<>(SuperAwesomeCraft.id("steward"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = new StreamCodec<>() {
			@Override
			public Payload decode(RegistryFriendlyByteBuf buf) {
				int steward = ByteBufCodecs.VAR_INT.decode(buf);
				String name = ByteBufCodecs.STRING_UTF8.decode(buf);
				int[] n = new int[9];
				for (int i = 0; i < n.length; i++) {
					n[i] = ByteBufCodecs.VAR_INT.decode(buf);
				}
				String dimension = ByteBufCodecs.STRING_UTF8.decode(buf);
				int raidOmen = ByteBufCodecs.VAR_INT.decode(buf);
				List<QuestView> quests = QuestView.CODEC.apply(ByteBufCodecs.list()).decode(buf);
				int inProgress = ByteBufCodecs.VAR_INT.decode(buf);
				long refresh = ByteBufCodecs.VAR_LONG.decode(buf);
				boolean ready = buf.readBoolean();
				boolean raidActive = buf.readBoolean();
				int[] s = new int[8];
				for (int i = 0; i < s.length; i++) {
					s[i] = ByteBufCodecs.VAR_INT.decode(buf);
				}
				List<MarketRow> market = MarketRow.CODEC.apply(ByteBufCodecs.list()).decode(buf);
				long marketReset = ByteBufCodecs.VAR_LONG.decode(buf);
				int bandOff = ByteBufCodecs.VAR_INT.decode(buf);
				int nextBandFrom = ByteBufCodecs.VAR_INT.decode(buf);
				int nextBandOff = ByteBufCodecs.VAR_INT.decode(buf);
				return new Payload(steward, name, n[0], n[1], n[2], n[3], n[4], n[5], n[6], n[7], dimension, raidOmen,
					quests, inProgress, refresh, ready, raidActive, s[0], s[1], s[2], s[3], s[4], s[5], s[6], s[7], market, marketReset, bandOff, nextBandFrom, nextBandOff);
			}

			@Override
			public void encode(RegistryFriendlyByteBuf buf, Payload p) {
				ByteBufCodecs.VAR_INT.encode(buf, p.steward);
				ByteBufCodecs.STRING_UTF8.encode(buf, p.name);
				for (int value : new int[] {p.level, p.members, p.withBedAndJob, p.questsAtLevel, p.dimensionQuestsAtLevel,
					p.needVillagers, p.needQuests, p.needDimensionQuests, 0}) {
					ByteBufCodecs.VAR_INT.encode(buf, value);
				}
				ByteBufCodecs.STRING_UTF8.encode(buf, p.dimension);
				ByteBufCodecs.VAR_INT.encode(buf, p.raidOmen);
				QuestView.CODEC.apply(ByteBufCodecs.list()).encode(buf, p.quests);
				ByteBufCodecs.VAR_INT.encode(buf, p.inProgress);
				ByteBufCodecs.VAR_LONG.encode(buf, p.refreshSeconds);
				buf.writeBoolean(p.ready);
				buf.writeBoolean(p.raidActive);
				for (int value : new int[] {p.standingQuests, p.standingRaids, p.standingPresence, p.presenceToday, p.band,
					p.rerollFee, p.maxInProgress, p.maxWaves}) {
					ByteBufCodecs.VAR_INT.encode(buf, value);
				}
				MarketRow.CODEC.apply(ByteBufCodecs.list()).encode(buf, p.market);
				ByteBufCodecs.VAR_LONG.encode(buf, p.marketResetSeconds);
				ByteBufCodecs.VAR_INT.encode(buf, p.bandOff);
				ByteBufCodecs.VAR_INT.encode(buf, p.nextBandFrom);
				ByteBufCodecs.VAR_INT.encode(buf, p.nextBandOff);
			}
		};

		@Override
		public Type<Payload> type() {
			return TYPE;
		}
	}

	/** A button on the Steward's screen. */
	public record Action(int steward, int action, int quest) implements CustomPacketPayload {
		public static final int HAND_IN = 1;
		/** Swap a quest for a new one, for {@link QuestBoard#REROLL_FEE} Emeralds. */
		public static final int REROLL = 2;
		public static final int START_LEVEL_UP = 3;
		/** The screen was closed: the Steward can go about his day. */
		public static final int CLOSE = 4;
		public static final Type<Action> TYPE = new Type<>(SuperAwesomeCraft.id("steward_action"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Action::steward,
			ByteBufCodecs.VAR_INT, Action::action,
			ByteBufCodecs.VAR_INT, Action::quest,
			Action::new
		);

		@Override
		public Type<Action> type() {
			return TYPE;
		}
	}

	private StewardScreenSync() {
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Action.TYPE, Action.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Action.TYPE, (action, context) -> handle(context.player(), action));
	}

	public static void open(ServerPlayer player, ServerLevel level, Villager steward) {
		Village village = VillageMembers.villageOf(level, steward);
		if (village != null) {
			QuestBoard.refreshIfDue(level, village);
			QuestBoard.collectOwed(level.getServer(), village, player);
		}
		Payload payload = build(level, steward, player);
		if (ServerPlayNetworking.canSend(player, Payload.TYPE)) {
			Talking.start(steward, player);
			ServerPlayNetworking.send(player, payload);
		} else {
			player.sendSystemMessage(Component.literal(payload.name));
		}
	}

	private static void handle(ServerPlayer player, Action action) {
		ServerLevel level = player.level();
		Entity entity = level.getEntity(action.steward);
		if (action.action == Action.CLOSE) {
			if (entity instanceof Villager villager) {
				Talking.stop(villager, player);
			}
			return;
		}
		if (!(entity instanceof Villager steward) || !Stewards.isSteward(steward) || !steward.isAlive()
			|| steward.distanceToSqr(player) > 10 * 10) {
			return;
		}
		Village village = VillageMembers.villageOf(level, steward);
		if (village == null) {
			return;
		}
		if (action.action == Action.START_LEVEL_UP) {
			LevelUps.Start result = LevelUps.start(level, village, player);
			if (result != LevelUps.Start.STARTED) {
				player.sendSystemMessage(Component.translatable("superawesomecraft.village.level_up_" + result.name().toLowerCase()));
			}
			open(player, level, steward);
			return;
		}
		Quest quest = QuestBoard.find(village, action.quest);
		if (quest != null) {
			if (action.action == Action.HAND_IN) {
				QuestBoard.handIn(level, village, quest, player);
			} else if (action.action == Action.REROLL) {
				QuestBoard.Reroll result = QuestBoard.reroll(level, village, quest, player);
				if (result != QuestBoard.Reroll.REROLLED) {
					player.sendSystemMessage(Component.translatable("superawesomecraft.quest.reroll_" + result.name().toLowerCase(), QuestBoard.rerollFee()));
				}
			}
		}
		open(player, level, steward);
	}

	public static Payload build(ServerLevel level, Villager steward) {
		return build(level, steward, null);
	}

	public static Payload build(ServerLevel level, Villager steward, ServerPlayer viewer) {
		Village village = VillageMembers.villageOf(level, steward);
		if (village == null) {
			return new Payload(steward.getId(), "", 0, 0, 0, 0, 0, 0, 0, 0, "", 0, List.of(), 0, 0, false, false, 0, 0, 0, 0, 0, QuestBoard.rerollFee(), QuestBoard.maxInProgress(), 0, List.of(), 0, 0, 0, 0);
		}
		VillageMembers.Census census = VillageMembers.census(level, village);
		Prosperity.Requirement next = Prosperity.next(village.level);
		List<QuestView> quests = new ArrayList<>();
		for (Quest quest : village.quests) {
			QuestTemplate template = quest.template();
			if (template == null) {
				continue;
			}
			int mine = viewer == null ? 0 : quest.contributions.getOrDefault(viewer.getUUID(), 0);
			int available = viewer == null ? 0 : QuestBoard.handInAvailable(viewer, quest);
			boolean forNext = next != null && next.dimension() != null && next.dimension().equals(template.dimension());
			quests.add(new QuestView(quest.id, QuestBoard.title(template, quest), template.icon(), template.category().ordinal(),
				template.kind() == QuestTemplate.Kind.HAND_IN, quest.progress, quest.amount, quest.emeralds(), mine, quest.started(), available, forNext));
		}
		long refresh = Math.max(0, (village.nextRefresh - QuestBoard.clock.getAsLong()) / 1000);
		int inProgress = QuestBoard.inProgress(village);
		boolean ready = LevelUps.ready(village, census);
		boolean raidActive = village.raidId > 0;
		java.util.UUID me = viewer == null ? new java.util.UUID(0, 0) : viewer.getUUID();
		int sq = Standing.quests(village, me);
		int sr = Standing.raids(village, me);
		int sp = Standing.presence(village, me);
		int today = Standing.presenceToday(village, me);
		Standing.Band myBand = Standing.band(village, me);
		int band = myBand.ordinal();
		Standing.Band nextBand = myBand.next();
		int bandOff = myBand.percentOff();
		int nextBandFrom = nextBand == null ? -1 : nextBand.from();
		int nextBandOff = nextBand == null ? 0 : nextBand.percentOff();
		List<MarketRow> market = new ArrayList<>();
		java.util.Set<String> seen = new java.util.HashSet<>();
		for (var entries : com.superawesomestuff.craft.village.trade.Catalogue.all().values()) {
			for (var entry : entries) {
				if (!entry.sell() && entry.level() <= village.level && seen.add(entry.item())) {
					var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(entry.item()));
					market.add(new MarketRow(new ItemStack(item), com.superawesomestuff.craft.village.trade.Market.soldToday(village, item), entry.dailyDemand()));
				}
			}
		}
		if (next == null) {
			return new Payload(steward.getId(), village.name, village.level, census.members().size(), census.withBedAndJob(),
				village.questsAtLevel, village.dimensionQuestsAtLevel, 0, 0, 0, "", 0, quests, inProgress, refresh, false, raidActive, sq, sr, sp, today, band,
				QuestBoard.rerollFee(), QuestBoard.maxInProgress(), 0, market, com.superawesomestuff.craft.village.trade.Market.secondsToNextDay(),
				bandOff, nextBandFrom, nextBandOff);
		}
		return new Payload(steward.getId(), village.name, village.level, census.members().size(), census.withBedAndJob(),
			village.questsAtLevel, village.dimensionQuestsAtLevel, next.villagers(), next.quests(), next.dimensionQuests(),
			next.dimension() == null ? "" : next.dimension(), next.raidOmen(), quests, inProgress, refresh, ready, raidActive, sq, sr, sp, today, band,
			QuestBoard.rerollFee(), QuestBoard.maxInProgress(), next.maxWaves() == Integer.MAX_VALUE ? 0 : next.maxWaves(), market,
			com.superawesomestuff.craft.village.trade.Market.secondsToNextDay(), bandOff, nextBandFrom, nextBandOff);
	}
}
