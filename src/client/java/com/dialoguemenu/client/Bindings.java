package com.dialoguemenu.client;

import com.dialoguemenu.DialogueMenuMod;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;

/** Привязка диалогов к существам: по имени (name tag) и/или типу существа. */
final class Bindings {
	static class Binding {
		String dialogue;
		String name;
		String entityType;
	}

	private static List<Binding> list = new ArrayList<>();

	private Bindings() {
	}

	static void load(Path file) {
		list = new ArrayList<>();
		if (!Files.exists(file)) {
			return;
		}
		try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			List<Binding> loaded = new Gson().fromJson(r, new TypeToken<List<Binding>>() { }.getType());
			if (loaded != null) {
				list = loaded;
			}
		} catch (Exception e) {
			DialogueMenuMod.LOGGER.warn("bindings.json: {}", e.toString());
		}
	}

	/** Возвращает id диалога для существа или null. */
	static String match(Entity entity) {
		String type = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
		String custom = entity.hasCustomName() ? entity.getCustomName().getString().trim() : null;
		for (Binding b : list) {
			if (b == null || b.dialogue == null || (b.name == null && b.entityType == null)) {
				continue;
			}
			if (b.entityType != null && !b.entityType.equalsIgnoreCase(type)) {
				continue;
			}
			if (b.name != null && (custom == null || !b.name.trim().equalsIgnoreCase(custom))) {
				continue;
			}
			return b.dialogue;
		}
		return null;
	}
}
