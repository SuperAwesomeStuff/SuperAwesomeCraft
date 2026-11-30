package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.village.StewardScreenSync;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The Steward's screen (docs/season-1/villages/README.md#the-steward): the Village's name and level, and what the next
 * level still needs. Quests and standing join it as they're built.
 */
public class StewardScreen extends Screen {
	private static final int WIDTH = 220;
	private static final int BACKGROUND = 0xFFC6BEA6;
	private static final int LIGHT = 0xFFF2ECD8;
	private static final int DARK = 0xFF5A5040;
	private static final int TEXT = 0xFF3A3226;
	private static final int DONE = 0xFF2E7D32;
	private static final int TODO = 0xFF8A2A1E;
	private static final int LINE = 11;

	private final StewardScreenSync.Payload info;

	public StewardScreen(StewardScreenSync.Payload info) {
		super(Component.translatable("superawesomecraft.steward.title"));
		this.info = info;
	}

	private record Line(Component text, int color) {
	}

	private List<Line> lines() {
		List<Line> lines = new ArrayList<>();
		StewardScreenSync.Payload p = this.info;
		if (p.level() == 0) {
			lines.add(new Line(Component.translatable("superawesomecraft.steward.no_village"), TEXT));
			return lines;
		}
		lines.add(new Line(Component.translatable("superawesomecraft.steward.level", p.level(), 5), TEXT));
		lines.add(new Line(Component.translatable("superawesomecraft.steward.members", p.members()), TEXT));
		lines.add(new Line(Component.empty(), TEXT));
		if (p.needVillagers() == 0) {
			lines.add(new Line(Component.translatable("superawesomecraft.steward.max_level"), TEXT));
		} else {
			lines.add(new Line(Component.translatable("superawesomecraft.steward.next", p.level() + 1), TEXT));
			lines.add(progress("superawesomecraft.steward.need_villagers", p.withBedAndJob(), p.needVillagers()));
			lines.add(progress("superawesomecraft.steward.need_jobs", p.jobs(), p.needJobs()));
			lines.add(progress("superawesomecraft.steward.need_quests", p.questsAtLevel(), p.needQuests()));
			if (p.needDimensionQuests() > 0) {
				lines.add(progress("superawesomecraft.steward.need_dimension_quests." + p.dimension(), 0, p.needDimensionQuests()));
			}
			lines.add(new Line(Component.translatable("superawesomecraft.steward.raid", roman(p.raidOmen())), TEXT));
		}
		lines.add(new Line(Component.empty(), TEXT));
		lines.add(new Line(Component.translatable("superawesomecraft.steward.quests_soon"), DARK));
		return lines;
	}

	private static Line progress(String key, int have, int need) {
		return new Line(Component.translatable(key, have, need), have >= need ? DONE : TODO);
	}

	private static String roman(int n) {
		return switch (n) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			case 5 -> "V";
			default -> Integer.toString(n);
		};
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		List<Line> lines = this.lines();
		int height = 30 + lines.size() * LINE + 8;
		int x = (this.width - WIDTH) / 2;
		int y = (this.height - height) / 2;
		graphics.fill(x, y, x + WIDTH, y + height, BACKGROUND);
		graphics.horizontalLine(x, x + WIDTH - 1, y, LIGHT);
		graphics.verticalLine(x, y, y + height - 1, LIGHT);
		graphics.horizontalLine(x, x + WIDTH - 1, y + height - 1, DARK);
		graphics.verticalLine(x + WIDTH - 1, y, y + height - 1, DARK);
		Component title = this.info.level() == 0 ? this.title : Component.literal(this.info.name());
		graphics.text(this.font, title, x + (WIDTH - this.font.width(title)) / 2, y + 10, TEXT, false);
		int lineY = y + 28;
		for (Line line : lines) {
			graphics.text(this.font, line.text(), x + 12, lineY, line.color(), false);
			lineY += LINE;
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
