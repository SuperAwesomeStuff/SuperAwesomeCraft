package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.teleport.Teleportation;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * The Potion of Teleportation's targets (docs/season-1/teleportation/README.md). While the player holds one, a faint face
 * floats on screen in the direction of every other player in the dimension (from the locator bar's tracking, so at any
 * distance), and a home symbol sits straight down. The one closest to where the player looks, within a few degrees, is
 * selected: drawn solid with its name. The selection is sent to the server whenever it changes.
 */
public final class TeleportationClient {
	/** How close to a player's direction you must look, in degrees. */
	private static final double PLAYER_REACH = 8.0;
	/** How close to straight down you must look for home, in degrees. */
	private static final double HOME_REACH = 20.0;
	private static final int FACE = 16;
	private static final Vec3 DOWN = new Vec3(0, -1, 0);

	/** One thing the player can pick: a player (with their face) or home. */
	public record Target(@Nullable UUID player, @Nullable PlayerInfo info, Component name, Vec3 direction) {
		boolean home() {
			return player == null;
		}
	}

	private static @Nullable Target selected;
	private static Teleportation.@Nullable Selection sent;

	private TeleportationClient() {
	}

	public static void init() {
		Teleportation.clientHasSelection = () -> selected != null;
		ClientTickEvents.END_CLIENT_TICK.register(TeleportationClient::tick);
		HudElementRegistry.addLast(SuperAwesomeCraft.id("teleport_targets"), TeleportationClient::render);
	}

	public static @Nullable Target selected() {
		return selected;
	}

	private static boolean holding(Player player) {
		return Teleportation.isPotion(player.getMainHandItem()) || Teleportation.isPotion(player.getOffhandItem());
	}

	/** Every target, with its direction from the camera. */
	public static List<Target> targets(Minecraft mc, float partial) {
		List<Target> targets = new ArrayList<>();
		if (mc.player == null || mc.level == null || mc.getConnection() == null) {
			return targets;
		}
		targets.add(new Target(null, null, Component.translatable("superawesomecraft.teleport.home"), DOWN));
		Camera camera = mc.gameRenderer.mainCamera();
		Vec3 eye = camera.position();
		mc.player.connection.getWaypointManager().forEachWaypoint(mc.player, waypoint -> waypoint.id().left().ifPresent(id -> {
			if (id.equals(mc.player.getUUID())) {
				return;
			}
			PlayerInfo info = mc.getConnection().getPlayerInfo(id);
			if (info == null) {
				return;
			}
			Player near = mc.level.getPlayerByUUID(id);
			Vec3 direction;
			if (near != null) {
				direction = near.getEyePosition(partial).subtract(eye).normalize();
			} else {
				double angle = waypoint.yawAngleToCamera(mc.level, camera, entity -> partial);
				direction = Vec3.directionFromRotation(0.0F, (float) (camera.yRot() + angle));
			}
			targets.add(new Target(id, info, Component.literal(info.getProfile().name()), direction));
		}));
		return targets;
	}

	/** The target the player is looking at, or null. */
	public static @Nullable Target pick(List<Target> targets, Vec3 look) {
		Target best = null;
		double bestAngle = Double.MAX_VALUE;
		for (Target target : targets) {
			double angle = Math.toDegrees(Math.acos(Mth.clamp(look.dot(target.direction()), -1.0, 1.0)));
			if (angle <= (target.home() ? HOME_REACH : PLAYER_REACH) && angle < bestAngle) {
				best = target;
				bestAngle = angle;
			}
		}
		return best;
	}

	private static void tick(Minecraft mc) {
		Target now = null;
		if (mc.player != null && holding(mc.player)) {
			now = pick(targets(mc, 1.0F), mc.player.getViewVector(1.0F));
		}
		selected = now;
		Teleportation.Selection selection = now == null ? null : now.home() ? Teleportation.Selection.HOME : new Teleportation.Selection(false, now.player());
		if (!java.util.Objects.equals(selection, sent) && mc.getConnection() != null) {
			sent = selection;
			ClientPlayNetworking.send(new Teleportation.Select(selection != null && selection.home(),
				selection == null || selection.home() ? Optional.empty() : Optional.of(selection.player())));
		}
	}

	private static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.gui.screen() != null || !holding(mc.player)) {
			return;
		}
		float partial = delta.getGameTimeDeltaPartialTick(true);
		List<Target> targets = targets(mc, partial);
		Target hovered = pick(targets, mc.player.getViewVector(partial));
		Camera camera = mc.gameRenderer.mainCamera();
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		double tanY = Math.tan(Math.toRadians(mc.options.fov().get() / 2.0));
		double tanX = tanY * width / height;
		for (Target target : targets) {
			int[] at = project(camera, target.direction(), width, height, tanX, tanY);
			if (at == null) {
				continue;
			}
			boolean on = hovered != null && target.direction().equals(hovered.direction());
			int alpha = on ? 0xE0 : 0x60;
			if (target.home()) {
				drawHome(graphics, mc, at[0], at[1], alpha, on);
			} else {
				PlayerFaceExtractor.extractRenderState(graphics, target.info().getSkin(), at[0] - FACE / 2, at[1] - FACE / 2, FACE, alpha << 24 | 0xFFFFFF);
				if (on) {
					graphics.centeredText(mc.font, target.name(), at[0], at[1] - FACE / 2 - 11, 0xFFFFFFFF);
				}
			}
		}
		if (hovered == null) {
			Component hint = Component.translatable("superawesomecraft.teleport.hint");
			graphics.centeredText(mc.font, hint, width / 2, height / 2 + 12, 0xA0FFFFFF);
		}
	}

	private static void drawHome(GuiGraphicsExtractor graphics, Minecraft mc, int x, int y, int alpha, boolean on) {
		int color = alpha << 24 | 0xFFFFFF;
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(2.0F, 2.0F);
		graphics.centeredText(mc.font, Component.literal("⌂"), 0, -4, color);
		graphics.pose().popMatrix();
		if (on) {
			graphics.centeredText(mc.font, Component.translatable("superawesomecraft.teleport.home"), x, y - 20, 0xFFFFFFFF);
		}
	}

	/** Where a direction from the camera lands on screen, or null if it's behind the camera. */
	private static int @Nullable [] project(Camera camera, Vec3 direction, int width, int height, double tanX, double tanY) {
		Vector3fc forward = camera.forwardVector();
		Vector3fc up = camera.upVector();
		Vector3fc left = camera.leftVector();
		double z = direction.x * forward.x() + direction.y * forward.y() + direction.z * forward.z();
		if (z <= 0.05) {
			return null;
		}
		double right = -(direction.x * left.x() + direction.y * left.y() + direction.z * left.z());
		double upward = direction.x * up.x() + direction.y * up.y() + direction.z * up.z();
		int x = (int) Math.round(width / 2.0 + right / z / tanX * width / 2.0);
		int y = (int) Math.round(height / 2.0 - upward / z / tanY * height / 2.0);
		return new int[] {x, y};
	}
}
