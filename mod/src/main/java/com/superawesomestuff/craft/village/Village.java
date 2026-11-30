package com.superawesomestuff.craft.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;

/**
 * One Village's record. It belongs to the Village's marked bell: {@link #bell} is where that bell was last claimed by a
 * Steward, which is where the Village is. See docs/season-1/villages/README.md.
 */
public final class Village {
	public static final Codec<Village> CODEC = RecordCodecBuilder.create(i -> i.group(
		UUIDUtil.CODEC.fieldOf("id").forGetter(v -> v.id),
		Codec.STRING.fieldOf("name").forGetter(v -> v.name),
		GlobalPos.CODEC.fieldOf("bell").forGetter(v -> v.bell),
		Codec.INT.optionalFieldOf("level", 1).forGetter(v -> v.level),
		Codec.INT.optionalFieldOf("quests_at_level", 0).forGetter(v -> v.questsAtLevel)
	).apply(i, Village::new));

	public final UUID id;
	public String name;
	public GlobalPos bell;
	/** Prosperity, 1 to {@link Prosperity#MAX_LEVEL}. */
	public int level;
	/** Quests completed since the Village reached its current level. */
	public int questsAtLevel;

	public Village(UUID id, String name, GlobalPos bell, int level, int questsAtLevel) {
		this.id = id;
		this.name = name;
		this.bell = bell;
		this.level = level;
		this.questsAtLevel = questsAtLevel;
	}

	public VillageMark mark() {
		return new VillageMark(this.id, this.name);
	}

	public BlockPos bellPos() {
		return this.bell.pos();
	}
}
