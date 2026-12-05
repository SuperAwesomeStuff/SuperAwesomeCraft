package com.superawesomestuff.craft.beacon;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.core.Registry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

/**
 * The power beacon's screen (docs/season-1/beacons/README.md#the-beacon-screen). No slots: the client sees the pyramid's
 * power, the settings it needs to work out costs and range, and each effect's level (set, and running), and sends a button
 * per effect: {@code effect * 2} adds a level, {@code effect * 2 + 1} takes one off.
 */
public class PowerBeaconMenu extends AbstractContainerMenu {
	public static final MenuType<PowerBeaconMenu> TYPE = Registry.register(
		BuiltInRegistries.MENU, com.superawesomestuff.craft.SuperAwesomeCraft.id("power_beacon"), new MenuType<>(PowerBeaconMenu::new, FeatureFlags.VANILLA_SET));

	private static final int POWER_LOW = 0;
	private static final int POWER_HIGH = 1;
	private static final int LAYERS = 2;
	private static final int BASE_RANGE = 3;
	private static final int STEP_COST = 4;
	private static final int LEVELS = 5;
	private static final int ACTIVE = LEVELS + BeaconPower.EFFECTS.size();
	private static final int COUNT = ACTIVE + BeaconPower.EFFECTS.size();

	private final ContainerData data;
	private final ContainerLevelAccess access;
	private final @Nullable PowerBeacon beacon;

	/** The client's copy. */
	public PowerBeaconMenu(int containerId, Inventory inventory) {
		super(TYPE, containerId);
		this.data = new SimpleContainerData(COUNT);
		this.access = ContainerLevelAccess.NULL;
		this.beacon = null;
		this.addDataSlots(this.data);
	}

	public PowerBeaconMenu(int containerId, Inventory inventory, PowerBeacon beacon, ContainerLevelAccess access) {
		super(TYPE, containerId);
		this.beacon = beacon;
		this.access = access;
		this.data = new ContainerData() {
			@Override
			public int get(int id) {
				BeaconConfig.Settings settings = BeaconConfig.get();
				int power = beacon.superawesomecraft$power();
				var steps = beacon.superawesomecraft$steps();
				if (id >= LEVELS && id < ACTIVE) {
					return BeaconPower.levels(steps, steps.size())[id - LEVELS];
				}
				if (id >= ACTIVE && id < COUNT) {
					return BeaconPower.levels(steps, BeaconPower.affordable(steps, power, settings.stepCost))[id - ACTIVE];
				}
				return switch (id) {
					case POWER_LOW -> power & 0x7FFF;
					case POWER_HIGH -> (power >> 15) & 0x7FFF;
					case LAYERS -> beacon.superawesomecraft$layers();
					case BASE_RANGE -> settings.baseRange;
					case STEP_COST -> settings.stepCost;
					default -> 0;
				};
			}

			@Override
			public void set(int id, int value) {
			}

			@Override
			public int getCount() {
				return COUNT;
			}
		};
		this.addDataSlots(this.data);
	}

	public int power() {
		return (this.data.get(POWER_LOW) & 0x7FFF) | (this.data.get(POWER_HIGH) & 0x7FFF) << 15;
	}

	public int layers() {
		return this.data.get(LAYERS);
	}

	public int baseRange() {
		return this.data.get(BASE_RANGE);
	}

	public int stepCost() {
		return Math.max(1, this.data.get(STEP_COST));
	}

	/** The level set for an effect. */
	public int level(int effect) {
		return this.data.get(LEVELS + effect);
	}

	/** The level the pyramid's power is running for an effect (lower than {@link #level} if power was lost). */
	public int active(int effect) {
		return this.data.get(ACTIVE + effect);
	}

	public int steps() {
		int steps = 0;
		for (int i = 0; i < BeaconPower.EFFECTS.size(); i++) {
			steps += this.level(i);
		}
		return steps;
	}

	public int activeSteps() {
		int steps = 0;
		for (int i = 0; i < BeaconPower.EFFECTS.size(); i++) {
			steps += this.active(i);
		}
		return steps;
	}

	public int spent() {
		return BeaconPower.cost(this.steps(), this.stepCost());
	}

	public int range() {
		return BeaconPower.range(this.power(), this.activeSteps(), this.baseRange(), this.stepCost());
	}

	/** Whether one more level of an effect can go on, worked out from what the client sees. */
	public boolean canAdd(int effect) {
		return this.level(effect) < BeaconPower.maxLevel(effect) && this.activeSteps() == this.steps()
			&& BeaconPower.cost(this.steps() + 1, this.stepCost()) <= this.power();
	}

	public static int button(int effect, boolean add) {
		return effect * 2 + (add ? 0 : 1);
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		int effect = id / 2;
		boolean add = id % 2 == 0;
		if (id < 0 || effect >= BeaconPower.EFFECTS.size()) {
			return false;
		}
		if (this.beacon == null) {
			return add ? this.canAdd(effect) : this.level(effect) > 0;
		}
		return player instanceof ServerPlayer serverPlayer && this.beacon.superawesomecraft$click(serverPlayer, effect, add);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int slot) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return stillValid(this.access, player, Blocks.BEACON);
	}

	public static void init() {
	}
}
