package com.dialoguemenu;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.Collection;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DialogueMenuMod implements ModInitializer {
	public static final String MOD_ID = "dialoguemenu";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.playS2C().register(OpenPayload.TYPE, OpenPayload.CODEC);

		// /dialogue open <игроки> <id> -- для командных блоков, функций датапаков и операторов
		// /dialogue open <игроки> <id>  -- для командных блоков, функций датапаков и операторов
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
			dispatcher.register(Commands.literal("dialogue")
				.requires(source -> source.hasPermission(2))
				.then(Commands.literal("open")
					.then(Commands.argument("targets", EntityArgument.players())
						.then(Commands.argument("id", StringArgumentType.greedyString())
							.executes(ctx -> {
								Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
								String id = StringArgumentType.getString(ctx, "id").trim();
								for (ServerPlayer player : players) {
									ServerPlayNetworking.send(player, new OpenPayload(id));

								}
								int count = players.size();
								ctx.getSource().sendSuccess(
									() -> Component.literal("Диалог «" + id + "» отправлен игрокам: " + count), true);
								return count;
							}))))));
		LOGGER.info("Dialogue Menu загружен");
	}
}
