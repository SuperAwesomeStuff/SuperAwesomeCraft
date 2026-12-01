package com.superawesomestuff.craft.village.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import org.jspecify.annotations.Nullable;

/**
 * One quest on a Village's board (docs/season-1/villages/README.md#quests). It belongs to the Village: anyone can
 * contribute, and each contribution is remembered per player so pay and the completion bonus can be split fairly.
 */
public final class Quest {
	public static final Codec<Quest> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(q -> q.id),
		Codec.STRING.fieldOf("template").forGetter(q -> q.template),
		Codec.INT.fieldOf("amount").forGetter(q -> q.amount),
		Codec.INT.optionalFieldOf("progress", 0).forGetter(q -> q.progress),
		GlobalPos.CODEC.optionalFieldOf("location").forGetter(q -> Optional.ofNullable(q.location)),
		Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT).optionalFieldOf("contributions", Map.of()).forGetter(q -> q.contributions),
		Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT).optionalFieldOf("paid", Map.of()).forGetter(q -> q.paid)
	).apply(i, (id, template, amount, progress, location, contributions, paid) ->
		new Quest(id, template, amount, progress, location.orElse(null), new HashMap<>(contributions), new HashMap<>(paid))));

	public final int id;
	/** The {@link QuestTemplate} id. */
	public final String template;
	/** How much the quest needs (items, kills, breeds or visits). */
	public final int amount;
	public int progress;
	/** Where a kill quest happens (an outpost, or the Village), if it's tied to a place. */
	public final @Nullable GlobalPos location;
	/** How much each player has contributed. */
	public final Map<UUID, Integer> contributions;
	/** Emeralds already paid to each player for their contributions. */
	public final Map<UUID, Integer> paid;

	public Quest(int id, String template, int amount, int progress, @Nullable GlobalPos location, Map<UUID, Integer> contributions, Map<UUID, Integer> paid) {
		this.id = id;
		this.template = template;
		this.amount = amount;
		this.progress = progress;
		this.location = location;
		this.contributions = contributions;
		this.paid = paid;
	}

	public boolean started() {
		return this.progress > 0;
	}

	public int remaining() {
		return Math.max(0, this.amount - this.progress);
	}

	/** The quest's total pay, which grows with its amount (see {@link QuestTemplate#emeraldsFor}). 0 if it was retired. */
	public int emeralds() {
		QuestTemplate template = this.template();
		return template == null ? 0 : template.emeraldsFor(this.amount);
	}

	public @Nullable QuestTemplate template() {
		return QuestTemplates.get(this.template);
	}
}
