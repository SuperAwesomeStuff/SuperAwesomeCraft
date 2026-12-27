package com.superawesomestuff.craft.stronghold;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import com.superawesomestuff.craft.stronghold.Ground.Circle;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer.Stance;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.TrailParticleOption;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The fight in the arena (docs/season-1/nether-stronghold.md), three waves long. In each, worshippers in the yard keep up
 * the shield of the necromancer, who floats in the middle of it all. Kill them and he can be hurt, until he has lost a third of his health. In the last he can die.
 *
 * <p>It stops when nobody is there. Its mobs go, but the wave and his health stay, so it goes on from there and never resets.
 * Once he's beaten, a soul lantern on each circle brings him back for another.
 *
 * <p>His hexes break only what players placed while he was there. Whatever still stands once he's gone is safe for good.
 */
public final class HordeFight {
	public static final int WAVES = 3;

	public enum Phase {
		/** Nobody is in the yard. If anyone is in the arena at all, he and his worshippers are there too, but do nothing. */
		WAITING,
		/** His worshippers are alive. */
		SHIELDED,
		/** He's on the ground. */
		EXPOSED,
		/** He got away, and the rest of the wave has to go before the next one. */
		WITHDRAWN,
		/** He has lost. It counts from the moment he starts dying, whatever his last hex does to the players. */
		WON,
		/** Four lanterns burn and he's on his way back. */
		RETURNING
	}

	private static final int RADIUS = ArenaModel.RADIUS, BELOW = 30, ABOVE = 60;
	/** Players only build on the island itself. */
	private static final int ISLAND = 34;
	private static final int BETWEEN_SPAWNS = 45, REST = 160;
	/** The next wave comes even if someone leaves a piglin stuck in a hole. */
	private static final int LONGEST_WITHDRAWAL = 1200;
	private static final int SOUL = 0x3FE6E0;
	/** How often it looks for lanterns, and for placed blocks that are gone again. */
	private static final int LOOK = 10;
	/** The shield's hum takes 120 ticks, and the next one starts while it fades out. */
	private static final int HUM = 105;

	private final BlockPos middle;
	private final Ground ground;
	private int wave;
	/** Of the necromancer, as a part of all of it. */
	private float health;
	private Phase phase;
	/** Whether he has been beaten at least once and gone. From then on the way home stays open. */
	private boolean beaten;

	private @Nullable ServerLevel level;
	private List<ServerPlayer> players = List.of();
	/** Players in creative. He stays while they're there, but nothing goes for them and they don't count. */
	private List<ServerPlayer> onlookers = List.of();
	/** The most players there at once since it last went on. */
	private int fighters;
	/** How many players {@code /arena players} says there are, or 0 to count them. */
	private int madeUp;
	/** Whether an {@code /arena} command ever started or changed it, or it started with only players in creative there. The playtest log says so. */
	private boolean tested;
	private @Nullable PiglinNecromancer boss;
	private final List<RaisedPiglin> worshippers = new ArrayList<>();
	private final List<Mob> horde = new ArrayList<>();
	/** The ones on the towers. They stay there, so the next wave doesn't wait for them. */
	private final List<HordePiglin> watch = new ArrayList<>();
	/** Where players put blocks while he was there. */
	private final Set<BlockPos> placed = new LinkedHashSet<>();
	/** How many piglins of this wave still have to walk in. */
	private int coming;
	private int ticks, resting;
	/** Everyone who took part in this fight. */
	private final Set<UUID> fought = new LinkedHashSet<>();
	/** Everyone who still has prizes coming from a fight that's over. */
	private final Map<UUID, Owed> owed = new LinkedHashMap<>();
	private final Deque<Vec3> graves = new ArrayDeque<>();
	private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);

	/**
	 * Prizes that haven't reached a player yet.
	 *
	 * @param again whether he had been beaten before that fight
	 * @param test  whether a command had touched that fight
	 */
	public record Owed(UUID player, boolean again, boolean test) {
		static final Codec<Owed> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.fieldOf("player").forGetter(Owed::player),
			Codec.BOOL.optionalFieldOf("again", false).forGetter(Owed::again),
			Codec.BOOL.optionalFieldOf("test", false).forGetter(Owed::test)
		).apply(i, Owed::new));
	}

	public HordeFight(BlockPos middle, Ground ground) {
		this(middle, ground, 1, 1, false, List.of(), false, false, List.of(), List.of());
	}

	/** One that was saved. In a won one he's gone, so whoever fought is owed and nothing placed can be broken. */
	public HordeFight(BlockPos middle, Ground ground, int wave, float health, boolean won, List<UUID> fought, boolean tested, boolean beaten, List<Owed> owed, List<BlockPos> placed) {
		this.middle = middle;
		this.ground = ground;
		this.wave = wave;
		this.health = health;
		this.phase = won ? Phase.WON : Phase.WAITING;
		this.tested = tested;
		this.beaten = beaten;
		owed.forEach(prize -> this.owed.put(prize.player(), prize));
		this.fought.addAll(fought);
		if (won) {
			this.forget();
		} else {
			this.placed.addAll(placed);
		}
	}

	/** Whether it's won and he's gone. */
	public boolean isOver() {
		return this.phase == Phase.WON && this.boss == null;
	}

	/** Whether it's won, even while he's on his way back. */
	public boolean isWon() {
		return this.phase == Phase.WON || this.phase == Phase.RETURNING;
	}

	public boolean isBeaten() {
		return this.beaten;
	}

	public Set<UUID> fought() {
		return this.fought;
	}

	public List<Owed> owed() {
		return List.copyOf(this.owed.values());
	}

	/** They have their prizes now. */
	void paid(UUID player) {
		this.owed.remove(player);
	}

	List<BlockPos> placedBlocks() {
		return List.copyOf(this.placed);
	}

	/** A player put a block here. False if it makes no difference, because he isn't around to break it. */
	boolean placed(BlockPos pos) {
		return this.boss != null && this.placed.add(pos.immutable());
	}

	/** The arena has its own block back here. */
	void mended(BlockPos pos) {
		this.placed.remove(pos);
	}

	public Phase phase() {
		return this.phase;
	}

	public int wave() {
		return this.wave;
	}

	/** How much of his health he has left, from 0 to 1. */
	public float health() {
		return this.boss != null ? this.boss.getHealth() / this.boss.getMaxHealth() : this.health;
	}

	public @Nullable PiglinNecromancer boss() {
		return this.boss;
	}

	public List<RaisedPiglin> worshippers() {
		return List.copyOf(this.worshippers);
	}

	public List<Mob> horde() {
		return List.copyOf(this.horde);
	}

	public List<HordePiglin> watch() {
		return List.copyOf(this.watch);
	}

	public boolean isTested() {
		return this.tested;
	}

	/** From now on, what it does depends on this many players, however many there are. 0 counts them again. */
	public void actAs(int players) {
		this.tested = true;
		this.madeUp = players;
		if (this.phase == Phase.WAITING) {
			// The worshippers who are there already are for another number.
			this.fighters = 0;
		}
	}

	/** How many players are alive in it right now. */
	private int living() {
		return this.madeUp > 0 ? this.madeUp : this.players().size();
	}

	/** How many hexes he casts at once. */
	int hexes() {
		return (this.living() + 1) / 2;
	}

	/** How many beams he fires at once. */
	int beams() {
		return Math.clamp((this.living() + 2) / 3, 1, PiglinNecromancer.MOST_BEAMS);
	}

	/** Somewhere in the yard for each player who's only made up. */
	List<Vec3> madeUp() {
		RandomSource random = this.level.getRandom();
		return IntStream.range(this.players().size(), this.madeUp).mapToObj(i -> {
			double angle = random.nextDouble() * Math.PI * 2, out = Mth.lerp(random.nextDouble(), 14, 29);
			return this.stand(this.at(BlockPos.ZERO).add(Math.cos(angle) * out, 0, Math.sin(angle) * out));
		}).toList();
	}

	List<ServerPlayer> players() {
		return this.players.stream().filter(this::isIn).toList();
	}

	/** Whether they're in it right now. Someone who has just left for another dimension is still in the list until the next tick. */
	boolean isIn(LivingEntity who) {
		return who instanceof ServerPlayer player && this.players.contains(player) && player.isAlive() && player.level() == this.level;
	}

	// ---- The waves

	public void tick(ServerLevel level) {
		this.level = level;
		List<ServerPlayer> before = this.players;
		this.players = this.fitToFight(level);
		this.onlookers = level.players().stream().filter(p -> p.isAlive() && p.isCreative() && this.contains(p.position())).toList();
		if (!this.everyone().isEmpty() && level.getGameTime() % LOOK == 0) {
			this.placed.removeIf(pos -> level.isLoaded(pos) && level.getBlockState(pos).isAir());
		}
		if (this.phase == Phase.RETURNING) {
			this.comeBack();
			return;
		}
		if (this.phase == Phase.WON) {
			if (this.boss == null) {
				this.awaitRitual();
			} else if (this.boss.isRemoved()) {
				this.end();
			}
			return;
		}
		// Even if he took the last of them with him.
		if (this.boss != null && this.boss.isDeadOrDying()) {
			this.win();
			return;
		}
		boolean died = before.stream().anyMatch(LivingEntity::isDeadOrDying);
		// Once everyone who fights has died, the try is over, whoever else looks on.
		if (this.everyone().isEmpty() || this.players.isEmpty() && died || level.getDifficulty() == Difficulty.PEACEFUL) {
			this.pause(died);
			return;
		}
		if (this.phase == Phase.WAITING) {
			this.await();
			return;
		}
		if (this.boss.isRemoved()) {
			this.pause(false);
			return;
		}
		this.ticks++;
		this.players.stream().filter(this::isOnIsland).forEach(player -> this.fought.add(player.getUUID()));
		if (this.living() > this.fighters) {
			this.coming += 2 * (this.living() - this.fighters);
			this.fighters = this.living();
			this.toughen(this.health());
		}
		this.worshippers.removeIf(mob -> !mob.isAlive());
		this.horde.removeIf(mob -> {
			if (!mob.isAlive() && !mob.isRemoved() || mob.isDeadOrDying()) {
				this.graves.addLast(mob.position());
				if (this.graves.size() > 8) {
					this.graves.removeFirst();
				}
			}
			return !mob.isAlive();
		});
		this.watch.removeIf(piglin -> {
			if (piglin.isAlive() && !piglin.keepsWatch()) {
				this.horde.add(piglin);
			}
			return !piglin.isAlive() || !piglin.keepsWatch();
		});
		this.command();
		switch (this.phase) {
			case SHIELDED -> {
				this.walkIn();
				this.worship();
				if (this.worshippers.isEmpty()) {
					this.breakShield();
				}
			}
			case EXPOSED -> {
				this.walkIn();
				if (this.wave < WAVES && this.boss.getHealth() <= this.leastHealth() + 0.01F) {
					this.withdraw();
				}
			}
			case WITHDRAWN -> this.waitForNextWave();
			default -> {
			}
		}
		this.showBar();
	}

	private List<ServerPlayer> everyone() {
		return Stream.concat(this.players.stream(), this.onlookers.stream()).toList();
	}

	private List<ServerPlayer> fitToFight(ServerLevel level) {
		return level.players().stream().filter(p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && this.contains(p.position())).toList();
	}

	/** Not on the shore, or further out in the lake. Whoever lives there may not have come to fight. */
	private boolean isOnIsland(ServerPlayer player) {
		return Math.hypot(player.getX() - this.middle.getX(), player.getZ() - this.middle.getZ()) <= ISLAND;
	}

	/** The fight starts once someone goes down into the yard, or hurts a worshipper from above. */
	private void await() {
		if (this.players.stream().anyMatch(p -> this.isOnIsland(p) && this.ground.yard().test(p.blockPosition().subtract(this.middle)))
			|| this.worshippers.stream().anyMatch(mob -> mob.getHealth() < mob.getMaxHealth())) {
			this.fighters = Math.max(this.fighters, this.living());
			// Someone in creative is only trying it out.
			this.tested |= this.players.isEmpty();
			HordeSounds.SHIELD_HUM.stop(this.level);
			this.log("fight_started", new JsonObject());
			this.beginWave();
		} else {
			if (this.boss == null || this.living() > this.fighters) {
				this.fighters = Math.max(1, this.living());
				this.ticks = 0;
				Vec3 spot = this.at(this.ground.waits());
				this.summonBoss(spot);
				this.boss.fly(Stance.WITHDRAWN, spot);
				this.worshippers.forEach(Mob::discard);
				this.worshippers.clear();
				this.callWorshippers();
			}
			this.worship();
			this.ticks++;
		}
	}

	private void summonBoss(Vec3 at) {
		if (this.boss == null) {
			this.boss = new PiglinNecromancer(HordeMobs.NECROMANCER, this.level);
			this.boss.snapTo(at);
			this.boss.join(this);
			this.level.addFreshEntity(this.boss);
		}
		this.toughen(this.health);
	}

	private void callWorshippers() {
		int all = Math.min(2 + 2 * this.wave + this.fighters - 1, 16);
		// Every circle has one across from it that has to look the same.
		int[] share = this.ground.share(all + all % 2);
		for (int c = 0; c < share.length; c++) {
			Circle in = this.ground.circles().get(c);
			// Each ring faces the portal.
			double front = Math.atan2(-in.middle().getZ(), -in.middle().getX());
			for (int i = 0; i < share[c]; i++) {
				double angle = front + (i + 0.5) * Math.PI * 2 / share[c];
				Vec3 spot = this.stand(this.at(in.middle()).add(Math.cos(angle) * in.radius(), 0, Math.sin(angle) * in.radius()));
				RaisedPiglin worshipper = new RaisedPiglin(HordeMobs.RAISED, this.level);
				worshipper.worship();
				worshipper.snapTo(spot);
				this.level.addFreshEntity(worshipper);
				this.worshippers.add(worshipper);
			}
		}
	}

	private void beginWave() {
		this.phase = Phase.SHIELDED;
		this.ticks = 0;
		this.resting = 0;
		this.coming = 4 + this.wave + 2 * (this.fighters - 1);
		Vec3 seat = this.at(this.ground.seat());
		if (this.boss == null) {
			this.summonBoss(seat);
		}
		this.boss.fly(Stance.SHIELDED, seat);
		// They're already there if he was waiting for someone to come down.
		if (this.worshippers.isEmpty()) {
			this.callWorshippers();
		}
		this.postWatch();
		HordeSounds.HORN.play(this.level, this.boss.position());
		this.log("wave_started", new JsonObject());
	}

	private void breakShield() {
		this.phase = Phase.EXPOSED;
		this.ticks = 0;
		HordeSounds.SHIELD_HUM.stop(this.level);
		HordeSounds.SHIELD_BREAK.play(this.level, this.boss.position());
		Vec3 at = this.boss.position();
		this.level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, true, false, at.x, at.y + 1.3, at.z, 80, 0.6, 1.2, 0.6, 0.12);
		this.boss.fall(this.landing(), this.leastHealth());
	}

	private void withdraw() {
		this.phase = Phase.WITHDRAWN;
		this.ticks = 0;
		this.coming = 0;
		this.wave++;
		this.boss.fly(Stance.WITHDRAWN, this.at(this.ground.seat()));
		HordeSounds.ROAR.play(this.level, this.boss.position());
	}

	private void waitForNextWave() {
		if (!this.horde.isEmpty() && this.ticks < LONGEST_WITHDRAWAL) {
			if (this.horde.size() <= 3 && this.ticks % 40 == 0) {
				this.horde.forEach(mob -> mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false)));
			}
		} else if (++this.resting >= REST) {
			this.beginWave();
		}
	}

	private void win() {
		this.phase = Phase.WON;
		this.health = 0;
		this.horde.forEach(mob -> mob.kill(this.level));
		this.worshippers.forEach(mob -> mob.kill(this.level));
		this.watch.forEach(mob -> mob.kill(this.level));
		this.horde.clear();
		this.worshippers.clear();
		this.watch.clear();
		this.bar.removeAllPlayers();
		this.log("fight_won", new JsonObject());
	}

	/** Once he's gone, after his last hex. He leaves a lantern behind, to show how to get him back. */
	private void end() {
		// A fight out in the open can't bring him back.
		if (this.ground != Ground.ANYWHERE) {
			Vec3 floor = floor(this.level, this.boss.position(), 1, 30);
			Vec3 at = floor == null ? this.boss.position() : floor;
			this.level.addFreshEntity(new ItemEntity(this.level, at.x, at.y, at.z, new ItemStack(Items.SOUL_LANTERN), 0, 0.2, 0));
		}
		this.boss = null;
		this.forget();
	}

	/** He's gone. What players placed is safe from now on, and whoever fought is owed their prizes. */
	private void forget() {
		this.fought.forEach(player -> this.owed.putIfAbsent(player, new Owed(player, this.beaten, this.tested)));
		this.fought.clear();
		this.placed.clear();
		this.graves.clear();
		this.beaten = true;
	}

	// ---- Bringing him back

	/** Once he's gone. */
	private void awaitRitual() {
		if (this.level.getGameTime() % LOOK != 0) {
			return;
		}
		this.hint();
		if (this.canReturn()) {
			this.phase = Phase.RETURNING;
			this.ticks = 0;
			HexCircle.placeReturning(this.level, this, this.at(BlockPos.ZERO));
			HordeSounds.RETURN.play(this.level, this.at(this.ground.seat()));
		}
	}

	private boolean canReturn() {
		return this.level.getDifficulty() != Difficulty.PEACEFUL && this.everyone().stream().anyMatch(this::isOnIsland)
			&& this.ground.circles().stream().allMatch(this::hasLantern);
	}

	private boolean hasLantern(Circle circle) {
		return this.level.getBlockState(this.middle.offset(circle.middle())).is(Blocks.SOUL_LANTERN);
	}

	/** Whoever holds a soul lantern sees where one is still missing. */
	private void hint() {
		List<ServerPlayer> holders = this.level.players().stream().filter(player -> this.contains(player.position())
			&& (player.getMainHandItem().is(Items.SOUL_LANTERN) || player.getOffhandItem().is(Items.SOUL_LANTERN))).toList();
		// Looking at the circles loads them, so not while nobody needs it.
		if (holders.isEmpty()) {
			return;
		}
		for (Circle circle : this.ground.circles()) {
			if (!this.hasLantern(circle)) {
				Vec3 at = this.at(circle.middle());
				holders.forEach(player -> this.level.sendParticles(player, ParticleTypes.SOUL, true, false, at.x, at.y + 0.8, at.z, 10, 0.2, 0.6, 0.2, 0.02));
			}
		}
	}

	private void comeBack() {
		if (!this.canReturn()) {
			this.phase = Phase.WON;
			HordeSounds.RETURN.stop(this.level);
			return;
		}
		if (++this.ticks % 2 == 0) {
			Vec3 seat = this.at(this.ground.seat()).add(0, 1.4, 0);
			this.ground.circles().forEach(circle -> trail(this.level, this.at(circle.middle()).add(0, 0.4, 0), seat, 24));
		}
		if (this.ticks >= HexCircle.LAST_FUSE) {
			this.summon();
		}
	}

	/** The lanterns burn out, and a new fight starts at once. */
	private void summon() {
		for (Circle circle : this.ground.circles()) {
			Vec3 at = this.at(circle.middle());
			this.level.removeBlock(this.middle.offset(circle.middle()), false);
			this.level.sendParticles(ParticleTypes.SOUL, true, false, at.x, at.y + 0.5, at.z, 40, 0.2, 0.3, 0.2, 0.12);
		}
		this.phase = Phase.WAITING;
		this.startAnew(1);
		this.tested = this.madeUp > 0 || this.players.isEmpty();
		this.fighters = Math.max(1, this.living());
		this.log("summoned", new JsonObject());
		this.log("fight_started", new JsonObject());
		this.beginWave();
		HordeSounds.ROAR.play(this.level, this.boss.position());
	}

	/** Stops it until someone comes back. */
	private void pause(boolean died) {
		if (this.boss == null) {
			return;
		}
		if (this.phase != Phase.WAITING) {
			JsonObject data = new JsonObject();
			data.addProperty("how", died ? "died" : "left");
			data.addProperty("phase", this.phase.name().toLowerCase(Locale.ROOT));
			this.log("fight_stopped", data);
		}
		this.health = this.health();
		this.phase = Phase.WAITING;
		// The next try is for whoever comes back.
		this.fighters = 0;
		HordeSounds.SHIELD_HUM.stop(this.level);
		this.clear();
	}

	/** Starts it over from this wave, with as much of his health as he has left by then. The way home shuts until he's beaten. */
	public void reset(int wave) {
		if (this.isWon()) {
			this.clear();
			this.forget();
		}
		this.startAnew(wave);
		this.beaten = false;
	}

	private void startAnew(int wave) {
		this.clear();
		this.phase = Phase.WAITING;
		this.wave = wave;
		this.health = (WAVES + 1F - wave) / WAVES;
		this.fighters = 0;
		this.fought.clear();
	}

	/** For {@code /arena reset}: all of it from the start, for as many players as there are. */
	void startOver() {
		this.reset(1);
		this.placed.clear();
		this.madeUp = 0;
		this.tested = true;
	}

	/** Goes straight into this wave, wherever everyone stands. False if nobody is there to fight it, and then nothing changes. */
	public boolean skipTo(ServerLevel level, int wave) {
		this.level = level;
		this.players = this.fitToFight(level);
		if (this.players.isEmpty() || level.getDifficulty() == Difficulty.PEACEFUL) {
			return false;
		}
		this.reset(wave);
		this.tested = true;
		this.fighters = this.living();
		this.log("fight_started", new JsonObject());
		this.beginWave();
		return true;
	}

	/** Goes to the very end: he's alone and stunned, and any hit finishes him. False if nobody is there to do it. */
	public boolean skipToLastHit(ServerLevel level) {
		if (!this.skipTo(level, WAVES)) {
			return false;
		}
		this.players.forEach(player -> this.fought.add(player.getUUID()));
		this.coming = 0;
		this.worshippers.forEach(Mob::discard);
		this.worshippers.clear();
		this.watch.forEach(Mob::discard);
		this.watch.clear();
		this.breakShield();
		// His armour would let him live through a bare fist with more than this.
		this.boss.setHealth(0.5F);
		this.boss.stayDown();
		return true;
	}

	private void clear() {
		if (this.phase == Phase.RETURNING) {
			HordeSounds.RETURN.stop(this.level);
		}
		if (this.boss != null) {
			this.boss.discard();
			this.boss = null;
		}
		this.worshippers.forEach(Mob::discard);
		this.horde.forEach(Mob::discard);
		this.watch.forEach(Mob::discard);
		this.worshippers.clear();
		this.horde.clear();
		this.watch.clear();
		this.graves.clear();
		this.bar.removeAllPlayers();
	}

	/** More players only ever give him more health. */
	private void toughen(float health) {
		this.boss.leastHealth(0);
		this.boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200 + 75 * (this.fighters - 1));
		this.boss.setHealth(this.boss.getMaxHealth() * health);
		this.boss.leastHealth(this.leastHealth());
	}

	/** He loses a third of his health in each wave. */
	private float leastHealth() {
		return this.boss.getMaxHealth() * (WAVES - this.wave) / WAVES;
	}

	// ---- The horde

	private void walkIn() {
		if (this.coming > 0 && this.ticks % BETWEEN_SPAWNS == 0 && this.horde.size() < 6 + 2 * this.fighters) {
			this.coming--;
			HordePiglin piglin = new HordePiglin(HordeMobs.PIGLIN, this.level);
			piglin.arm(this.level.getRandom().nextInt(3) == 0);
			this.add(piglin, this.stand(this.entrance()));
		}
	}

	/** One of those in use in this wave, but not one that somebody is standing at, if there's another. */
	private Vec3 entrance() {
		List<Vec3> all = this.ground.entrances().stream().map(this::at).toList();
		List<Vec3> clear = all.stream().filter(at -> this.players.stream().noneMatch(p -> p.distanceToSqr(at) < 100)).toList();
		List<Vec3> used = clear.isEmpty() ? all : clear;
		return used.get(this.level.getRandom().nextInt(Math.min(this.wave, used.size())));
	}

	/** Fills the towers again for a new wave, with one more each time. */
	private void postWatch() {
		int most = Math.min(this.ground.posts().size(), this.wave + 1 + (this.fighters - 1) / 2);
		for (BlockPos post : this.ground.posts()) {
			Vec3 at = this.at(post);
			if (this.watch.size() < most && this.watch.stream().noneMatch(piglin -> piglin.position().closerThan(at, 3)) && floor(this.level, at, 0, 0) != null) {
				HordePiglin piglin = new HordePiglin(HordeMobs.PIGLIN, this.level);
				piglin.arm(true);
				piglin.keepWatch(at);
				piglin.snapTo(at.x, at.y, at.z, (float) (Mth.atan2(-post.getZ(), -post.getX()) * Mth.RAD_TO_DEG) - 90, 0);
				this.level.addFreshEntity(piglin);
				this.watch.add(piglin);
			}
		}
	}

	private void add(Mob mob, Vec3 at) {
		mob.snapTo(at.x, at.y, at.z, this.level.getRandom().nextFloat() * 360, 0);
		this.level.addFreshEntity(mob);
		this.horde.add(mob);
	}

	/** Sends each of them after whoever is closest. */
	private void command() {
		if (this.ticks % 20 != 1) {
			return;
		}
		for (Mob mob : this.horde) {
			ServerPlayer nearest = this.players.stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
			if (!(mob instanceof HordePiglin piglin)) {
				mob.setTarget(nearest);
			} else if (nearest != null) {
				piglin.hunt(nearest);
			}
		}
	}

	boolean canRaise() {
		return this.horde.stream().filter(mob -> mob instanceof RaisedPiglin).count() < 2 + this.fighters;
	}

	/** Where the next ones get up: where piglins fell, or else close to someone. */
	List<Vec3> graves() {
		List<Vec3> spots = new ArrayList<>();
		RandomSource random = this.level.getRandom();
		List<ServerPlayer> players = this.players();
		for (int i = 0; i < 1 + (this.wave + this.fighters) / 2; i++) {
			Vec3 fell = this.graves.pollLast();
			if (fell == null) {
				double angle = random.nextDouble() * Math.PI * 2, out = 5 + random.nextDouble() * 4;
				Vec3 near = players.isEmpty() ? this.landing() : players.get(random.nextInt(players.size())).position();
				fell = near.add(Math.cos(angle) * out, 0, Math.sin(angle) * out);
			}
			spots.add(this.stand(fell));
		}
		return spots;
	}

	void raise(Vec3 at) {
		RaisedPiglin raised = new RaisedPiglin(HordeMobs.RAISED, this.level);
		raised.arm();
		this.add(raised, at);
		this.sound(at, SoundEvents.SOUL_ESCAPE.value(), 0.6F);
		this.sound(at, SoundEvents.ZOMBIFIED_PIGLIN_ANGRY, 0.7F);
		this.level.sendParticles(ParticleTypes.SOUL, at.x, at.y + 0.3, at.z, 12, 0.3, 0.2, 0.3, 0.04);
	}

	// ---- The shield

	/** Shows who feeds it. Call it once a tick. */
	private void worship() {
		if (this.ticks % HUM == 0) {
			HordeSounds.SHIELD_HUM.play(this.level, this.boss.position());
		}
		if (this.ticks % 2 == 0) {
			Vec3 to = this.boss.position().add(0, 1.4, 0);
			for (RaisedPiglin mob : this.worshippers) {
				// All of them look up at him, wherever he is.
				float turn = (float) (Mth.atan2(to.z - mob.getZ(), to.x - mob.getX()) * Mth.RAD_TO_DEG) - 90;
				mob.setYRot(turn);
				mob.setYHeadRot(turn);
				mob.setYBodyRot(turn);
				mob.setXRot(-40);
				trail(this.level, mob.getEyePosition().add(0, 0.5, 0), to, 24);
			}
		}
	}

	/** Whoever hurts him takes part, from however far away. */
	void hurtBy(ServerPlayer player) {
		if (this.phase != Phase.WAITING && this.isIn(player)) {
			this.fought.add(player.getUUID());
		}
	}

	void shieldHit(Player player) {
		HordeSounds.SHIELD_HIT.play(this.level, this.boss.position());
		if (this.phase == Phase.SHIELDED || this.phase == Phase.WAITING) {
			this.worshippers.forEach(mob -> mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false)));
			player.sendOverlayMessage(Component.translatable("superawesomecraft.horde.shielded"));
		}
	}

	static void trail(ServerLevel level, Vec3 from, Vec3 to, int ticks) {
		level.sendParticles(new TrailParticleOption(to, SOUL, ticks), true, false, from.x, from.y, from.z, 3, 0.12, 0.2, 0.12, 0);
	}

	private void showBar() {
		this.bar.setName(this.boss.getDisplayName());
		this.bar.setProgress(this.health());
		this.bar.setColor(switch (this.phase) {
			case EXPOSED -> BossEvent.BossBarColor.RED;
			case WITHDRAWN -> BossEvent.BossBarColor.WHITE;
			default -> BossEvent.BossBarColor.BLUE;
		});
		for (ServerPlayer player : List.copyOf(this.bar.getPlayers())) {
			if (!this.everyone().contains(player)) {
				this.bar.removePlayer(player);
			}
		}
		this.everyone().forEach(this.bar::addPlayer);
	}

	// ---- What players put in the way

	/** Whatever stores something is left alone, and so are liquids. */
	private static boolean canBreak(BlockState state) {
		return !state.isAir() && !state.hasBlockEntity() && !(state.getBlock() instanceof LiquidBlock);
	}

	/** The nearest thing players built on the island, if there's any within reach. */
	Optional<Vec3> defence(Vec3 near) {
		return this.placed.stream().filter(pos -> {
			BlockPos from = pos.subtract(this.middle);
			return Math.abs(from.getX()) <= ISLAND && Math.abs(from.getZ()) <= ISLAND && from.getY() >= -9 && from.getY() <= 16;
		}).filter(pos -> {
			BlockState state = this.level.getBlockState(pos);
			return canBreak(state) && !state.getCollisionShape(this.level, pos).isEmpty();
		}).map(Vec3::atBottomCenterOf).filter(at -> at.closerThan(near, 32)).min(Comparator.comparingDouble(near::distanceToSqr));
	}

	/** Breaks everything players put in this circle, and nothing else. */
	void shatter(Vec3 at, double radius, double down, double up) {
		for (BlockPos pos : List.copyOf(this.placed)) {
			Vec3 way = Vec3.atBottomCenterOf(pos).subtract(at);
			if (way.horizontalDistance() <= radius + 0.5 && pos.getY() >= Mth.floor(at.y - down) && pos.getY() <= Mth.floor(at.y + up)
				&& canBreak(this.level.getBlockState(pos))) {
				this.level.destroyBlock(pos, true);
				this.placed.remove(pos);
			}
		}
	}

	// ---- Where things are

	boolean contains(Vec3 at) {
		Vec3 from = at.subtract(Vec3.atBottomCenterOf(this.middle));
		return Math.abs(from.x) <= RADIUS && Math.abs(from.z) <= RADIUS && from.y >= -BELOW && from.y <= ABOVE;
	}

	/** The one he lands in when his shield breaks in this wave. */
	private Circle circle() {
		return this.ground.circles().get((this.wave - 1) % this.ground.circles().size());
	}

	Vec3 landing() {
		return this.stand(this.at(this.circle().landing()));
	}

	/** Of the places he comes down, the furthest from here. */
	Vec3 awayFrom(Vec3 from) {
		return this.ground.circles().stream().map(circle -> this.at(circle.landing())).max(Comparator.comparingDouble(from::distanceToSqr)).map(this::stand).orElseThrow();
	}

	private Vec3 at(BlockPos from) {
		return Vec3.atBottomCenterOf(this.middle.offset(from));
	}

	private Vec3 stand(Vec3 near) {
		return stand(this.level, near);
	}

	/** The nearest place to stand, or the same place if there is none. */
	public static Vec3 stand(Level level, Vec3 near) {
		for (int r = 0; r <= 5; r++) {
			Vec3 best = null;
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) == r) {
						Vec3 floor = floor(level, near.add(dx, 0, dz), 3, 5);
						if (floor != null && (best == null || floor.distanceToSqr(near) < best.distanceToSqr(near))) {
							best = floor;
						}
					}
				}
			}
			if (best != null) {
				return best;
			}
		}
		return near;
	}

	/** The first floor with room to stand on it, looking down from {@code up} blocks above to {@code down} below. */
	static @Nullable Vec3 floor(Level level, Vec3 at, int up, int down) {
		BlockPos start = BlockPos.containing(at);
		// Its own height first, then whatever is nearest.
		for (int off = 0; off <= Math.max(up, down); off++) {
			for (int dy : off == 0 ? new int[] {0} : new int[] {-off, off}) {
				if (dy > up || dy < -down) {
					continue;
				}
				BlockPos pos = start.above(dy);
				BlockState below = level.getBlockState(pos.below());
				if (below.isFaceSturdy(level, pos.below(), Direction.UP) && free(level, pos) && free(level, pos.above())) {
					return new Vec3(at.x, pos.getY(), at.z);
				}
			}
		}
		return null;
	}

	private static boolean free(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty();
	}

	/** For the playtest log. */
	private void log(String what, JsonObject data) {
		data.addProperty("players", this.players().stream().filter(this::isOnIsland).count());
		data.addProperty("scaled_for", this.fighters);
		data.addProperty("wave", this.wave);
		data.addProperty("health", Math.round(this.health() * 100) / 100.0);
		if (this.tested) {
			data.addProperty("test", true);
		}
		if (this.beaten) {
			data.addProperty("again", true);
		}
		PlaytestLog.worldEvent("necromancer_" + what, data);
	}

	private void sound(Vec3 at, SoundEvent sound, float pitch) {
		this.level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, 3, pitch);
	}
}
