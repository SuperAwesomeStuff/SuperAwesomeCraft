package com.superawesomestuff.craft.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The mark on a Village's bell: which Village it carries, and the Village's name for the tooltip. Lives on the bell block
 * entity while placed and on the item while carried, so breaking and placing the bell keeps it
 * (docs/season-1/villages/README.md#the-village-and-its-bell).
 */
public record VillageMark(UUID id, String name) {
	public static final Codec<VillageMark> CODEC = RecordCodecBuilder.create(i -> i.group(
		UUIDUtil.CODEC.fieldOf("id").forGetter(VillageMark::id),
		Codec.STRING.fieldOf("name").forGetter(VillageMark::name)
	).apply(i, VillageMark::new));
	public static final StreamCodec<ByteBuf, VillageMark> STREAM_CODEC = StreamCodec.composite(
		UUIDUtil.STREAM_CODEC, VillageMark::id,
		ByteBufCodecs.STRING_UTF8, VillageMark::name,
		VillageMark::new
	);
}
