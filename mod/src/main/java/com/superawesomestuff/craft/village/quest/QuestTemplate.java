package com.superawesomestuff.craft.village.quest;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jspecify.annotations.Nullable;

/**
 * A kind of quest the board can offer. {@code target} is an item id or {@code #tag} (hand-in), an entity id
 * (kill, breed) or {@link #ANY_MONSTER}, a structure or biome id or {@code #tag} (visit), {@code potion:brewed} for any
 * brewed potion, or a vanilla custom stat id (stat quests, such as {@code minecraft:fish_caught}; distance stats count
 * blocks). Tame and cure quests ignore it.
 *
 * @param minLevel the Village level it starts appearing at (docs/season-1/villages/README.md#quests)
 * @param dimension {@code nether} or {@code end} for the quests a dimension's level needs, else null
 * @param emeralds the total pay: half is paid as people contribute, half as the completion bonus
 * @param place for kill quests: where kills count
 * @param title the English line on the board; {@code %1$s} is the amount and {@code %2$s} the place, if any
 */
public record QuestTemplate(
	String id, Category category, Kind kind, String target, int amount, int emeralds, int minLevel, @Nullable String dimension, Place place,
	String title
) {
	public enum Category {
		GATHERING, CRAFTING, COMBAT, EXPLORATION, ANIMALS
	}

	public enum Kind {
		HAND_IN, KILL, BREED, VISIT_STRUCTURE, VISIT_BIOME,
		/** A vanilla statistic going up: fish caught, blocks ridden. */
		STAT,
		/** Taming any animal. */
		TAME,
		/** Curing a Zombie Villager. */
		CURE
	}

	/** A kill target meaning any monster (hostile mob). */
	public static final String ANY_MONSTER = "group:monster";

	public enum Place {
		ANYWHERE,
		/** Within {@link QuestBoard#VILLAGE_RADIUS} of the Village's bell. */
		VILLAGE,
		/** Within {@link QuestBoard#OUTPOST_RADIUS} of a named pillager outpost. */
		OUTPOST,
		/** Anywhere on the Overworld's surface (under open sky), at night. */
		SURFACE_AT_NIGHT;

		/** Whether a kill only counts at one place (and for that place's Village). */
		public boolean tied() {
			return this == VILLAGE || this == OUTPOST;
		}
	}

	public boolean isTag() {
		return this.target.startsWith("#");
	}

	Identifier targetId() {
		if (this.kind == Kind.TAME || this.kind == Kind.CURE || this.target.equals(ANY_MONSTER)) {
			return Identifier.withDefaultNamespace("none");
		}
		return Identifier.parse(this.isTag() ? this.target.substring(1) : this.target);
	}

	public boolean matchesItem(ItemStack stack) {
		if (stack.isEmpty() || this.kind != Kind.HAND_IN) {
			return false;
		}
		if (this.target.equals("potion:brewed")) {
			if (!stack.is(Items.POTION) && !stack.is(Items.SPLASH_POTION) && !stack.is(Items.LINGERING_POTION)) {
				return false;
			}
			PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
			return contents != null && contents.potion().isPresent()
				&& !contents.is(Potions.WATER) && !contents.is(Potions.MUNDANE) && !contents.is(Potions.THICK) && !contents.is(Potions.AWKWARD);
		}
		if (this.isTag()) {
			return stack.is(TagKey.create(Registries.ITEM, this.targetId()));
		}
		return stack.is(BuiltInRegistries.ITEM.getValue(this.targetId()));
	}

	/** The item shown for the quest: the hand-in item (a tag's first item), or a fitting icon. */
	public ItemStack icon() {
		return switch (this.kind) {
			case HAND_IN -> {
				if (this.target.equals("potion:brewed")) {
					yield PotionContents.createItemStack(Items.POTION, Potions.HEALING);
				}
				if (this.isTag()) {
					var tag = BuiltInRegistries.ITEM.get(TagKey.create(Registries.ITEM, this.targetId()));
					yield tag.flatMap(set -> set.stream().findFirst()).map(h -> new ItemStack(h.value())).orElse(new ItemStack(Items.CHEST));
				}
				Item item = BuiltInRegistries.ITEM.getValue(this.targetId());
				yield new ItemStack(item);
			}
			case KILL -> new ItemStack(this.place == Place.SURFACE_AT_NIGHT ? Items.LANTERN : Items.IRON_SWORD);
			case BREED -> new ItemStack(Items.WHEAT);
			case VISIT_STRUCTURE, VISIT_BIOME -> new ItemStack(Items.COMPASS);
			case STAT -> new ItemStack(switch (this.targetId().getPath()) {
				case "fish_caught" -> Items.FISHING_ROD;
				case "horse_one_cm" -> Items.SADDLE;
				case "strider_one_cm" -> Items.WARPED_FUNGUS_ON_A_STICK;
				default -> Items.CLOCK;
			});
			case TAME -> new ItemStack(Items.LEAD);
			case CURE -> new ItemStack(Items.GOLDEN_APPLE);
		};
	}

	public boolean matchesEntity(Entity entity) {
		if (this.kind != Kind.KILL && this.kind != Kind.BREED) {
			return false;
		}
		if (this.target.equals(ANY_MONSTER)) {
			return entity.getType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER;
		}
		return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).equals(this.targetId());
	}

	/** Whether a stat quest counts {@code stat} (a vanilla custom stat id). */
	public boolean matchesStat(Identifier stat) {
		return this.kind == Kind.STAT && this.targetId().equals(stat);
	}

	/** Whether a stat quest's stat is a distance, counted in centimetres; the quest counts blocks. */
	public boolean distanceStat() {
		return this.kind == Kind.STAT && this.targetId().getPath().endsWith("_one_cm");
	}

	public @Nullable EntityType<?> entityType() {
		if (this.target.equals(ANY_MONSTER)) {
			return null;
		}
		return BuiltInRegistries.ENTITY_TYPE.getOptional(this.targetId()).orElse(null);
	}

	public boolean matchesStructure(Holder<Structure> structure) {
		if (this.kind != Kind.VISIT_STRUCTURE) {
			return false;
		}
		return this.isTag()
			? structure.is(TagKey.create(Registries.STRUCTURE, this.targetId()))
			: structure.is(ResourceKey.create(Registries.STRUCTURE, this.targetId()));
	}

	public boolean matchesBiome(Holder<Biome> biome) {
		if (this.kind != Kind.VISIT_BIOME) {
			return false;
		}
		return this.isTag()
			? biome.is(TagKey.create(Registries.BIOME, this.targetId()))
			: biome.is(ResourceKey.create(Registries.BIOME, this.targetId()));
	}

	/** How much each level above {@link #minLevel} adds to a quest's amount and pay (config: half the base again). */
	public static double growthPerLevel() {
		return com.superawesomestuff.craft.village.VillageConfig.get().quests.growthPerLevel;
	}

	/**
	 * How much the quest asks for at a Village of {@code villageLevel}: the base amount, plus half again for each level
	 * the Village is above the quest's own, so an early quest isn't trivial for a grown Village. Visits stay at 1.
	 */
	public int amountAt(int villageLevel) {
		if (this.amount <= 1) {
			return this.amount;
		}
		return (int) Math.round(this.amount * (1 + growthPerLevel() * Math.max(0, villageLevel - this.minLevel)));
	}

	/** The total pay for a quest asking for {@code asked}: the same Emeralds per item (or kill) as the base. */
	public int emeraldsFor(int asked) {
		if (this.amount <= 1) {
			return this.emeralds;
		}
		return Math.max(1, (int) Math.round((double) this.emeralds * asked / this.amount));
	}

	/** The translation key for the quest's line on the board, such as "Kill %s Pillagers near the outpost at %s". */
	public String titleKey() {
		return "superawesomecraft.quest." + this.id;
	}
}
