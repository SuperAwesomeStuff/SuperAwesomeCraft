package com.superawesomestuff.craft.village;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DamageResistant;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/**
 * A marked bell can't be lost by accident (docs/season-1/villages/README.md#the-village-and-its-bell): as an item it's
 * immune to fire, lava, cactus and explosions, never despawns, and comes back from the void to where it was last
 * claimed. The only way to end a Village is clearing its bell with Paper.
 */
public final class MarkedBells {
	public static final TagKey<DamageType> IMMUNE_TO = TagKey.create(Registries.DAMAGE_TYPE, SuperAwesomeCraft.id("marked_bell_immune"));

	private MarkedBells() {
	}

	public static void init() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof ItemEntity item && isMarked(item.getItem())) {
				protect(level, item);
			}
		});
	}

	public static boolean isMarked(ItemStack stack) {
		return stack.has(VillageComponents.VILLAGE);
	}

	private static void protect(ServerLevel level, ItemEntity item) {
		item.setUnlimitedLifetime();
		ItemStack stack = item.getItem();
		if (!stack.has(DataComponents.DAMAGE_RESISTANT)) {
			level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).get(IMMUNE_TO)
				.ifPresent(types -> stack.set(DataComponents.DAMAGE_RESISTANT, new DamageResistant(types)));
		}
	}

	/** Called when an item falls out of the world. Returns true if it was a marked bell and has been brought back. */
	public static boolean rescueFromVoid(ItemEntity item) {
		if (!(item.level() instanceof ServerLevel level) || !isMarked(item.getItem())) {
			return false;
		}
		MinecraftServer server = level.getServer();
		VillageMark mark = item.getItem().get(VillageComponents.VILLAGE);
		Village village = VillageData.get(server).get(mark.id());
		ServerLevel target = village == null ? null : server.getLevel(village.bell.dimension());
		BlockPos pos;
		if (target == null) {
			target = server.overworld();
			pos = target.getRespawnData().pos();
		} else {
			pos = village.bellPos();
		}
		item.setDeltaMovement(Vec3.ZERO);
		item.teleport(new TeleportTransition(target, Vec3.atBottomCenterOf(pos.above()), Vec3.ZERO, item.getYRot(), item.getXRot(),
			TeleportTransition.DO_NOTHING));
		return true;
	}
}
