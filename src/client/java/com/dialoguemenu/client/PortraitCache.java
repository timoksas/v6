package com.dialoguemenu.client;

import com.dialoguemenu.DialogueMenuMod;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

/** Загружает портреты (PNG из папки конфига или текстуры ресурспака) и запоминает их. */
final class PortraitCache {
	record Entry(ResourceLocation id, int w, int h) {
	}

	private static final Map<String, Entry> CACHE = new HashMap<>();
	private static final Set<ResourceLocation> DYNAMIC = new HashSet<>();

	private PortraitCache() {
	}

	static Entry get(Dialogue.Portrait p) {
		if (p == null) {
			return null;
		}
		String key = p.file != null ? "f:" + p.file : p.texture != null ? "t:" + p.texture : null;
		if (key == null) {
			return null;
		}
		if (CACHE.containsKey(key)) {
			return CACHE.get(key);
		}
		Entry e = load(p);
		CACHE.put(key, e);
		return e;
	}

	private static Entry load(Dialogue.Portrait p) {
		Minecraft mc = Minecraft.getInstance();
		try {
			if (p.file != null) {
				Path path = DialogueManager.configDir().resolve("portraits").resolve(p.file);
				try (InputStream in = Files.newInputStream(path)) {
					NativeImage img = NativeImage.read(in);
					ResourceLocation id = ResourceLocation.fromNamespaceAndPath(DialogueMenuMod.MOD_ID, "portrait/" + safe(p.file));
					mc.getTextureManager().register(id, new DynamicTexture(img));
					DYNAMIC.add(id);
					return new Entry(id, img.getWidth(), img.getHeight());
				}
			}
			ResourceLocation id = ResourceLocation.tryParse(p.texture);
			if (id == null) {
				return null;
			}
			int w = p.width > 0 ? p.width : 128;
			int h = p.height > 0 ? p.height : 128;
			Optional<Resource> res = mc.getResourceManager().getResource(id);
			if (res.isPresent()) {
				try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
					w = img.getWidth();
					h = img.getHeight();
				}
			}
			return new Entry(id, w, h);
		} catch (Exception ex) {
			DialogueMenuMod.LOGGER.warn("Не удалось загрузить портрет {}: {}", p.file != null ? p.file : p.texture, ex.toString());
			return null;
		}
	}

	/** Имена ресурсов в Minecraft только из a-z0-9/._- , поэтому кириллицу и пробелы заменяем. */
	private static String safe(String name) {
		String s = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
		return s + "_" + Integer.toHexString(name.hashCode());
	}

	static void clear() {
		Minecraft mc = Minecraft.getInstance();
		for (ResourceLocation id : DYNAMIC) {
			mc.getTextureManager().release(id);
		}
		DYNAMIC.clear();
		CACHE.clear();
	}
}
