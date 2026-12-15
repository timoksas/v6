package com.dialoguemenu.client;

import com.dialoguemenu.DialogueMenuMod;
import com.google.gson.Gson;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/** Хранит все загруженные диалоги и открывает их. */
final class DialogueManager {
	private static final Gson GSON = new Gson();
	private static final Map<String, Dialogue> FILES = new HashMap<>();
	private static final Map<String, Dialogue> PACKS = new HashMap<>();
	private static final List<String> ERRORS = new ArrayList<>();
	private static volatile String pending;

	private DialogueManager() {
	}

	static Path configDir() {
		return FabricLoader.getInstance().getConfigDir().resolve("dialoguemenu");
	}

	/** При первом запуске кладёт примеры в config/dialoguemenu. */
	static void copyDefaults() {
		Path dir = configDir();
		if (Files.exists(dir)) {
			return;
		}
		try {
			Files.createDirectories(dir.resolve("portraits"));
			copy("formik.json", dir.resolve("formik.json"));
			copy("guide.json", dir.resolve("guide.json"));
			copy("bindings.json", dir.resolve("bindings.json"));
			copy("formik.png", dir.resolve("portraits").resolve("formik.png"));
		} catch (IOException e) {
			DialogueMenuMod.LOGGER.warn("Не удалось создать примеры: {}", e.toString());
		}
	}

	private static void copy(String name, Path to) throws IOException {
		try (InputStream in = DialogueManager.class.getResourceAsStream("/assets/dialoguemenu/defaults/" + name)) {
			if (in != null) {
				Files.copy(in, to, StandardCopyOption.REPLACE_EXISTING);
			}
		}
	}

	static void reloadFiles() {
		FILES.clear();
		ERRORS.clear();
		Path dir = configDir();
		if (!Files.isDirectory(dir)) {
			return;
		}
		try (Stream<Path> walk = Files.walk(dir)) {
			List<Path> files = walk
				.filter(p -> p.getFileName().toString().endsWith(".json"))
				.collect(Collectors.toList());
			for (Path p : files) {
				Path rel = dir.relativize(p);
				String relStr = rel.toString().replace('\\', '/');
				if (relStr.equals("bindings.json") || relStr.startsWith("portraits/")) {
					continue;
				}
				String id = relStr.substring(0, relStr.length() - 5).toLowerCase(Locale.ROOT);
				try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
					Dialogue d = parse(r, relStr);
					if (d != null) {
						FILES.put(id, d);
					}
				} catch (Exception e) {
					ERRORS.add(relStr + ": " + shorten(e.getMessage()));
				}
			}
		} catch (IOException e) {
			ERRORS.add("папка конфига: " + shorten(e.getMessage()));
		}
		Bindings.load(dir.resolve("bindings.json"));
	}

	static void reloadPacks(ResourceManager manager) {
		PACKS.clear();
		Map<ResourceLocation, Resource> found = manager.listResources("dialogues", rl -> rl.getPath().endsWith(".json"));
		for (Map.Entry<ResourceLocation, Resource> e : found.entrySet()) {
			ResourceLocation rl = e.getKey();
			String path = rl.getPath();
			String id = (rl.getNamespace() + ":" + path.substring("dialogues/".length(), path.length() - 5)).toLowerCase(Locale.ROOT);
			try (BufferedReader r = e.getValue().openAsReader()) {
				Dialogue d = parse(r, rl.toString());
				if (d != null) {
					PACKS.put(id, d);
				}
			} catch (Exception ex) {
				ERRORS.add(rl + ": " + shorten(ex.getMessage()));
			}
		}
	}

	private static Dialogue parse(Reader r, String label) {
		Dialogue d = GSON.fromJson(r, Dialogue.class);
		if (d == null || d.nodes == null || d.nodes.isEmpty()) {
			ERRORS.add(label + ": нет ни одного узла в \"nodes\"");
			return null;
		}
		if (d.layout == null) {
			d.layout = new Dialogue.Layout();
		}
		if (d.theme == null) {
			d.theme = new HashMap<>();
		}
		if (d.start == null || !d.nodes.containsKey(d.start)) {
			d.start = d.nodes.keySet().iterator().next();
		}
		for (Map.Entry<String, Dialogue.Node> n : d.nodes.entrySet()) {
			Dialogue.Node node = n.getValue();
			if (node == null) {
				node = new Dialogue.Node();
				n.setValue(node);
			}
			if (node.text == null) {
				node.text = "";
			}
			if (node.choices == null) {
				node.choices = new ArrayList<>();
			}
			if (node.next != null && !d.nodes.containsKey(node.next)) {
				ERRORS.add(label + ": узел «" + n.getKey() + "» ведёт на несуществующий «" + node.next + "»");
			}
			for (Dialogue.Choice c : node.choices) {
				if (c.text == null) {
					c.text = "";
				}
				if (c.target != null && !d.nodes.containsKey(c.target)) {
					ERRORS.add(label + ": узел «" + n.getKey() + "», переход «" + c.target + "» не существует");
				}
			}
		}
		return d;
	}

	private static String shorten(String s) {
		if (s == null) {
			return "ошибка";
		}
		return s.length() > 140 ? s.substring(0, 140) + "…" : s;
	}

	static Dialogue get(String id) {
		String key = id.toLowerCase(Locale.ROOT).trim();
		Dialogue d = FILES.get(key);
		return d != null ? d : PACKS.get(key);
	}

	static List<String> ids() {
		TreeSet<String> all = new TreeSet<>(FILES.keySet());
		all.addAll(PACKS.keySet());
		return new ArrayList<>(all);
	}

	static List<String> errors() {
		return ERRORS;
	}

	/** Открытие откладывается до следующего тика: так диалог не закрывается чатом. */
	static void queueOpen(String id) {
		pending = id;
	}

	static void tick(Minecraft mc) {
		String id = pending;
		if (id == null || mc.player == null || mc.level == null) {
			return;
		}
		pending = null;
		Dialogue d = get(id);
		if (d == null) {
			mc.player.displayClientMessage(
				Component.literal("Диалог не найден: " + id + " (список: /dlg list)").withStyle(ChatFormatting.RED), false);
			return;
		}
		mc.setScreen(new DialogueScreen(d));
	}
}
