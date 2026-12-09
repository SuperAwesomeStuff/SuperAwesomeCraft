package com.superawesomestuff.craft.loot;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * One player's copy of a loot container. It's what their menu shows; the real container stays empty with its loot
 * table. Opening and closing it opens and closes the real one, so lids, sounds and sculk still react, and every change
 * is written straight back to {@link PersonalLootData}.
 */
public final class PersonalContainer extends SimpleContainer {
	private final Container source;
	private final PersonalLootData data;
	private final String key;
	private final UUID player;
	private final @Nullable BlockPos pos;

	PersonalContainer(Container source, PersonalLootData data, String key, UUID player, @Nullable BlockPos pos, List<ItemStack> items) {
		super(items.size());
		this.source = source;
		this.data = data;
		this.key = key;
		this.player = player;
		this.pos = pos;
		for (int i = 0; i < items.size(); i++) {
			super.setItem(i, items.get(i));
		}
	}

	/** The block this is a copy of, or null for a chest minecart. */
	public @Nullable BlockPos pos() {
		return pos;
	}

	@Override
	public void setChanged() {
		super.setChanged();
		List<ItemStack> items = new ArrayList<>(getContainerSize());
		for (int i = 0; i < getContainerSize(); i++) {
			items.add(getItem(i).copy());
		}
		data.putInventory(key, player, items);
	}

	@Override
	public boolean stillValid(Player player) {
		return source.stillValid(player);
	}

	@Override
	public void startOpen(ContainerUser user) {
		PersonalLoot.opened(user, this);
		source.startOpen(user);
	}

	@Override
	public void stopOpen(ContainerUser user) {
		PersonalLoot.closed(user, this);
		source.stopOpen(user);
		setChanged();
	}
}
