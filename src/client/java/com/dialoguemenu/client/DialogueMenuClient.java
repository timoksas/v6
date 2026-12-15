package com.dialoguemenu.client;

import com.dialoguemenu.DialogueMenuMod;
import com.dialoguemenu.OpenPayload;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

public class DialogueMenuClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		DialogueManager.copyDefaults();
		DialogueManager.reloadFiles();

		// Диалоги, лежащие внутри ресурспака: assets/<namespace>/dialogues/<имя>.json
		ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
			@Override
			public ResourceLocation getFabricId() {
				return ResourceLocation.fromNamespaceAndPath(DialogueMenuMod.MOD_ID, "dialogues");

			}

			@Override
			public void onResourceManagerReload(ResourceManager manager) {
				DialogueManager.reloadPacks(manager);
				PortraitCache.clear();
			}
		});

		ClientTickEvents.END_CLIENT_TICK.register(DialogueManager::tick);

		// Команда сервера /dialogue open ... присылает пакет
		ClientPlayNetworking.registerGlobalReceiver(OpenPayload.TYPE, (payload, context) ->
	DialogueManager.queueOpen(payload.id()));


		// ПКМ по существу, привязанному в bindings.json (Shift + ПКМ = обычное поведение)
		UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			if (!world.isClientSide() || hand != InteractionHand.MAIN_HAND || player.isShiftKeyDown()) {
				return InteractionResult.PASS;
			}
			String id = Bindings.match(entity);
			if (id == null) {
				return InteractionResult.PASS;
			}
			DialogueManager.queueOpen(id);
			return InteractionResult.SUCCESS;
		});

		// Клиентские команды: /dlg open <id>, /dlg reload, /dlg list
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
			dispatcher.register(ClientCommandManager.literal("dlg")
				.then(ClientCommandManager.literal("reload").executes(ctx -> {
					DialogueManager.reloadFiles();
					PortraitCache.clear();
					ctx.getSource().sendFeedback(Component.literal("Диалогов загружено: " + DialogueManager.ids().size())
						.withStyle(ChatFormatting.GREEN));
					for (String err : DialogueManager.errors()) {
						ctx.getSource().sendFeedback(Component.literal("⚠ " + err).withStyle(ChatFormatting.RED));
					}
					return 1;
				}))
				.then(ClientCommandManager.literal("list").executes(ctx -> {
					ctx.getSource().sendFeedback(Component.literal("Диалоги: " + String.join(", ", DialogueManager.ids())));
					return 1;
				}))
				.then(ClientCommandManager.literal("open")
					.then(ClientCommandManager.argument("id", StringArgumentType.greedyString()).executes(ctx -> {
						DialogueManager.queueOpen(StringArgumentType.getString(ctx, "id").trim());
						return 1;
					})))));
	}
}
