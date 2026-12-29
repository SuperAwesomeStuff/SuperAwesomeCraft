package com.superawesomestuff.craft.playtest;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /note <text>}: any player writes what they think, where they are, into the playtest log. */
final class NoteCommand {
	private NoteCommand() {
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> dispatcher.register(Commands.literal("note")
			.then(Commands.argument("text", StringArgument.greedyString()).executes(context -> {
				ServerPlayer player = context.getSource().getPlayerOrException();
				JsonObject data = Snapshots.where(player);
				data.addProperty("text", StringArgument.getString(context, "text"));
				PlaytestLog.event(player, "note", data);
				// Not command feedback, which a server can turn off: the player needs to know whether it was kept.
				player.sendSystemMessage(Component.translatable(
					PlaytestLog.saving() ? "superawesomecraft.playtest.note.saved" : "superawesomecraft.playtest.note.off"));
				return 1;
			}))));
	}
}
