package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * The piglin horde (docs/season-1/nether-stronghold.md). These are types of their own, so that the Nether's piglins keep
 * all of vanilla's rules. None of them are saved: {@link HordeFight} brings them back when it goes on.
 */
public final class HordeMobs {
	public static final EntityType<PiglinNecromancer> NECROMANCER = entity("piglin_necromancer",
		EntityType.Builder.of(PiglinNecromancer::new, MobCategory.MONSTER).sized(0.6F, 1.95F).eyeHeight(1.79F).fireImmune().clientTrackingRange(10));
	public static final EntityType<HordePiglin> PIGLIN = entity("horde_piglin",
		EntityType.Builder.of(HordePiglin::new, MobCategory.MONSTER).sized(0.6F, 1.95F).eyeHeight(1.79F).clientTrackingRange(8));
	public static final EntityType<RaisedPiglin> RAISED = entity("raised_piglin",
		EntityType.Builder.of(RaisedPiglin::new, MobCategory.MONSTER).sized(0.6F, 1.95F).eyeHeight(1.79F).fireImmune().clientTrackingRange(8));
	public static final EntityType<HexCircle> HEX = entity("hex_circle",
		EntityType.Builder.<HexCircle>of(HexCircle::new, MobCategory.MISC).sized(0.5F, 0.2F).fireImmune().clientTrackingRange(8));

	private HordeMobs() {
	}

	private static <T extends Entity> EntityType<T> entity(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, SuperAwesomeCraft.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.noLootTable().noSave().build(key));
	}

	/** They never hurt each other. */
	static boolean isHorde(Entity entity) {
		return entity instanceof PiglinNecromancer || entity instanceof HordePiglin || entity instanceof RaisedPiglin;
	}

	public static void init() {
		HordeSounds.init();
		FabricDefaultAttributeRegistry.register(NECROMANCER, PiglinNecromancer.attributes());
		FabricDefaultAttributeRegistry.register(PIGLIN, HordePiglin.attributes());
		FabricDefaultAttributeRegistry.register(RAISED, RaisedPiglin.attributes());
	}
}
