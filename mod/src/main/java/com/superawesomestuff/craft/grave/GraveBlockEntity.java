package com.superawesomestuff.craft.grave;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jspecify.annotations.Nullable;

/**
 * A grave's record (docs/season-1/graves/README.md): whose it is, the items with the slots they came from, and how
 * the body looks. The items stay on the server; clients are only sent {@link #saveLook what's needed to draw the body}
 * (the owner, skin, pose, droop, and the armour and hand items it wears), so nobody can read what's inside. However the
 * block goes, whatever is still inside drops on the ground ({@link #preRemoveSideEffects}).
 */
public class GraveBlockEntity extends BlockEntity {
	/** One stored item and the inventory slot it came from ({@code -1}: no slot, such as the cursor). */
	public record Stored(int slot, ItemStack stack) {
		public static final Codec<Stored> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("slot").forGetter(Stored::slot),
			ItemStack.CODEC.fieldOf("item").forGetter(Stored::stack)
		).apply(i, Stored::new));
	}

	/** Body parts that droop, in this order in {@link #droop}. */
	public static final int HEAD = 0, RIGHT_ARM = 1, LEFT_ARM = 2, RIGHT_LEG = 3, LEFT_LEG = 4, PARTS = 5;
	/** The worn items shown on the body, in this order in {@link #worn}. */
	public static final int WORN_HEAD = 0, WORN_CHEST = 1, WORN_LEGS = 2, WORN_FEET = 3, WORN_MAINHAND = 4, WORN_OFFHAND = 5, WORN = 6;

	// Server only
	private final List<Stored> items = new ArrayList<>();
	private long deathMillis;
	private long deathGameTime;
	/** Set once the items were handed back, so removing the block doesn't drop them again. */
	private boolean emptied;

	// Sent to clients too
	private @Nullable UUID owner;
	private String ownerName = "";
	private @Nullable ResolvableProfile profile;
	private GraveCause cause = GraveCause.NONE;
	/** Which way the body lies, in degrees like an entity's yaw: the head points this way. */
	private float yaw;
	/** For {@link GraveCause#ATTACK} and {@link GraveCause#EXPLOSION}: true if the hit came from in front, so the body falls on its back. */
	private boolean onBack;
	private long seed;
	private int arrows;
	private int stingers;
	private final ItemStack[] worn = new ItemStack[WORN];
	/** How far each part hangs down past flat, in degrees, or folds up against a wall if negative (see {@link GraveDroop}). */
	private final float[] droop = new float[PARTS];
	/** How far the body sits below the block's floor, in blocks (0 to 1), for slabs, paths and snow layers. */
	private float lowered;
	/** No ground under the body at all: it floats, lying flat. */
	private boolean floating;
	private boolean inSnow;
	/** Client only: whether the server lets anyone open graves ({@code owner_only} off), so mining predicts right. */
	private boolean openToAll;

	public GraveBlockEntity(BlockPos pos, BlockState state) {
		super(Graves.BLOCK_ENTITY, pos, state);
		java.util.Arrays.fill(this.worn, ItemStack.EMPTY);
	}

	// Filling it

	void fill(UUID owner, String ownerName, ResolvableProfile profile, List<Stored> items, GraveCause cause, float yaw, boolean onBack,
		long seed, int arrows, int stingers, ItemStack[] worn, long deathMillis, long deathGameTime) {
		this.owner = owner;
		this.ownerName = ownerName;
		this.profile = profile;
		this.items.clear();
		this.items.addAll(items);
		this.cause = cause;
		this.yaw = yaw;
		this.onBack = onBack;
		this.seed = seed;
		this.arrows = arrows;
		this.stingers = stingers;
		for (int i = 0; i < WORN; i++) {
			this.worn[i] = worn[i].copy();
		}
		this.deathMillis = deathMillis;
		this.deathGameTime = deathGameTime;
		this.setChanged();
	}

	/** Sets how the body rests on what's around it, sending the change to clients if anything moved. */
	void settle(float[] droop, float lowered, boolean floating, boolean inSnow) {
		boolean changed = this.lowered != lowered || this.floating != floating || this.inSnow != inSnow;
		for (int i = 0; i < PARTS; i++) {
			changed |= this.droop[i] != droop[i];
			this.droop[i] = droop[i];
		}
		this.lowered = lowered;
		this.floating = floating;
		this.inSnow = inSnow;
		if (changed) {
			this.setChanged();
			if (this.level != null) {
				this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
			}
		}
	}

	/** Takes every item out, leaving the grave empty so removing it drops nothing. */
	List<Stored> takeItems() {
		List<Stored> taken = List.copyOf(this.items);
		this.items.clear();
		this.emptied = true;
		java.util.Arrays.fill(this.worn, ItemStack.EMPTY);
		this.setChanged();
		return taken;
	}

	// Reading it

	public @Nullable UUID owner() {
		return this.owner;
	}

	public String ownerName() {
		return this.ownerName;
	}

	public @Nullable ResolvableProfile profile() {
		return this.profile;
	}

	public List<Stored> items() {
		return List.copyOf(this.items);
	}

	public int stackCount() {
		return this.items.size();
	}

	public GraveCause cause() {
		return this.cause;
	}

	public float yaw() {
		return this.yaw;
	}

	public boolean onBack() {
		return this.onBack;
	}

	public long seed() {
		return this.seed;
	}

	public int arrows() {
		return this.arrows;
	}

	public int stingers() {
		return this.stingers;
	}

	public ItemStack worn(int index) {
		return this.worn[index];
	}

	public float droop(int part) {
		return this.droop[part];
	}

	public float lowered() {
		return this.lowered;
	}

	public boolean floating() {
		return this.floating;
	}

	public boolean inSnow() {
		return this.inSnow;
	}

	public boolean openToAll() {
		return this.openToAll;
	}

	public long deathMillis() {
		return this.deathMillis;
	}

	public long deathGameTime() {
		return this.deathGameTime;
	}

	// Saving

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		this.saveLook(output);
		output.store("items", Stored.CODEC.listOf(), this.items);
		output.putLong("death_millis", this.deathMillis);
		output.putLong("death_game_time", this.deathGameTime);
		output.putBoolean("emptied", this.emptied);
	}

	/** Only what a client needs to draw the body. Never the items. */
	private void saveLook(ValueOutput output) {
		output.storeNullable("owner", UUIDUtil.CODEC, this.owner);
		output.putString("owner_name", this.ownerName);
		output.storeNullable("profile", ResolvableProfile.CODEC, this.profile);
		output.store("cause", GraveCause.CODEC, this.cause);
		output.putFloat("yaw", this.yaw);
		output.putBoolean("on_back", this.onBack);
		output.putLong("seed", this.seed);
		output.putInt("arrows", this.arrows);
		output.putInt("stingers", this.stingers);
		List<ItemStack> wornList = java.util.Arrays.asList(this.worn);
		output.store("worn", ItemStack.OPTIONAL_CODEC.listOf(), wornList);
		List<Float> droopList = new ArrayList<>();
		for (float f : this.droop) {
			droopList.add(f);
		}
		output.store("droop", Codec.FLOAT.listOf(), droopList);
		output.putFloat("lowered", this.lowered);
		output.putBoolean("floating", this.floating);
		output.putBoolean("in_snow", this.inSnow);
		output.putBoolean("open_to_all", !GraveConfig.get().ownerOnly);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		this.owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
		this.ownerName = input.getStringOr("owner_name", "");
		this.profile = input.read("profile", ResolvableProfile.CODEC).orElse(null);
		this.cause = input.read("cause", GraveCause.CODEC).orElse(GraveCause.NONE);
		this.yaw = input.getFloatOr("yaw", 0);
		this.onBack = input.getBooleanOr("on_back", false);
		this.seed = input.getLongOr("seed", 0);
		this.arrows = input.getIntOr("arrows", 0);
		this.stingers = input.getIntOr("stingers", 0);
		java.util.Arrays.fill(this.worn, ItemStack.EMPTY);
		List<ItemStack> wornList = input.read("worn", ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of());
		for (int i = 0; i < Math.min(WORN, wornList.size()); i++) {
			this.worn[i] = wornList.get(i);
		}
		java.util.Arrays.fill(this.droop, 0);
		List<Float> droopList = input.read("droop", Codec.FLOAT.listOf()).orElse(List.of());
		for (int i = 0; i < Math.min(PARTS, droopList.size()); i++) {
			this.droop[i] = droopList.get(i);
		}
		this.lowered = input.getFloatOr("lowered", 0);
		this.floating = input.getBooleanOr("floating", false);
		this.inSnow = input.getBooleanOr("in_snow", false);
		this.openToAll = input.getBooleanOr("open_to_all", false);
		this.items.clear();
		this.items.addAll(input.read("items", Stored.CODEC.listOf()).orElse(List.of()));
		this.deathMillis = input.getLongOr("death_millis", 0);
		this.deathGameTime = input.getLongOr("death_game_time", 0);
		this.emptied = input.getBooleanOr("emptied", false);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(this.problemPath(), Graves.LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			this.saveLook(output);
			return output.buildResult();
		}
	}

	// Removal

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		if (this.level instanceof ServerLevel serverLevel) {
			if (!this.emptied) {
				for (Stored stored : this.items) {
					Containers.dropItemStack(serverLevel, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, stored.stack().copy());
				}
				this.items.clear();
			}
			GraveIndex.get(serverLevel.getServer()).remove(serverLevel.dimension(), pos);
		}
	}
}
