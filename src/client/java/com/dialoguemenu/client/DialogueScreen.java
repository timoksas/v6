package com.dialoguemenu.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

public class DialogueScreen extends Screen {
	private final Dialogue dialogue;
	private final Theme theme;
	private Dialogue.Node node;
	private boolean started;

	private final List<List<String>> pages = new ArrayList<>();
	private int page;
	private List<String> lines = new ArrayList<>();
	private int totalChars;
	private float shown;
	private int selected;
	private int tickCount;
	private int lastBlip;
	private int lastMx = -1;
	private int lastMy = -1;

	private int boxX, boxY, boxW, boxH;
	private int textX, textY, textW, nameX, nameY, nameW, nameLineY;
	private int pX, pY, pW, pH;
	private PortraitCache.Entry portrait;
	private final List<int[]> rects = new ArrayList<>();

	public DialogueScreen(Dialogue dialogue) {
		super(Component.literal(dialogue.speaker == null ? "" : dialogue.speaker));
		this.dialogue = dialogue;
		this.theme = new Theme(dialogue);
		this.node = dialogue.nodes.get(dialogue.start);
	}

	@Override
	protected void init() {
		layout();
		wrap();
		if (!started) {
			started = true;
			playSound(node.sound, 1.0F, 1.0F);
			runCommands(node.commands);
		}
	}

	private void startNode(String id) {
		Dialogue.Node n = dialogue.nodes.get(id);
		if (n == null) {
			onClose();
			return;
		}
		node = n;
		page = 0;
		selected = 0;
		lastBlip = 0;
		layout();
		wrap();
		shown = 0;
		playSound(n.sound, 1.0F, 1.0F);
		runCommands(n.commands);
	}

	private String speaker() {
		return resolve(node.speaker != null ? node.speaker : dialogue.speaker);
	}

	private String resolve(String s) {
		if (s == null) {
			return "";
		}
		String player = minecraft != null && minecraft.player != null ? minecraft.player.getName().getString() : "Игрок";
		return s.replace("{player}", player);
	}

	private boolean onLastPage() {
		return page >= pages.size() - 1;
	}

	private void choose(int i) {
		if (i < 0 || i >= node.choices.size()) {
			return;
		}
		Dialogue.Choice c = node.choices.get(i);
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
		playSound(c.sound, 1.0F, 1.0F);
		runCommands(c.commands);
		if (c.open != null && !c.open.isBlank()) {
			DialogueManager.queueOpen(c.open.trim());
			onClose();
			return;
		}
		if (c.target != null && dialogue.nodes.containsKey(c.target)) {
			startNode(c.target);
		} else {
			onClose();
		}
	}

	private void advance() {
		if (node.next != null && dialogue.nodes.containsKey(node.next)) {
			startNode(node.next);
		} else {
			onClose();
		}
	}

	private void setPage(int p) {
		page = Math.max(0, Math.min(p, pages.size() - 1));
		lines = pages.get(page);
		totalChars = 0;
		for (String l : lines) {
			totalChars += l.length();
		}
		shown = 0;
		lastBlip = 0;
	}

	private void primaryAction() {
		if (shown < totalChars) {
			shown = totalChars;
		} else if (!onLastPage()) {
			setPage(page + 1);
		} else if (!node.choices.isEmpty()) {
			choose(selected);
		} else {
			advance();
		}
	}

	private void runCommands(List<String> commands) {
		if (commands == null || minecraft == null || minecraft.player == null) {
			return;
		}
		for (String raw : commands) {
			String cmd = resolve(raw).trim();
			while (cmd.startsWith("/")) {
				cmd = cmd.substring(1);
			}
			if (!cmd.isEmpty()) {
				minecraft.player.connection.sendCommand(cmd);
			}
		}
	}

	private void playSound(String id, float pitch, float volume) {
		if (id == null || minecraft == null) {
			return;
		}
		ResourceLocation rl = ResourceLocation.tryParse(id);
		if (rl != null) {
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(rl), pitch, volume));
		}
	}

	@Override
	public void tick() {
		tickCount++;
		if (shown < totalChars) {
			shown = Math.min(totalChars, shown + Math.max(1, dialogue.layout.textSpeed) / 20.0F);
			int s = (int) shown;
			if (dialogue.typeSound != null && s - lastBlip >= 2) {
				lastBlip = s;
				playSound(dialogue.typeSound, 1.6F, 0.35F);
			}
		}
	}

	@Override
	public boolean isPauseScreen() {
		return dialogue.pause;
	}	private void layout() {
		Dialogue.Layout l = dialogue.layout;
		boxH = l.boxHeight > 0 ? l.boxHeight : Math.max(60, Math.min(94, (int) (height * 0.28F)));
		boxX = 3;
		boxW = width - 6;
		boxY = height - boxH - 3;

		Dialogue.Portrait def = node.portrait != null ? node.portrait : dialogue.portrait;
		boolean portraitOff = "none".equalsIgnoreCase(l.portrait);
		boolean portraitLeft = "left".equalsIgnoreCase(l.portrait);
		portrait = portraitOff ? null : PortraitCache.get(def);
		pW = 0;
		pH = 0;
		if (portrait != null) {
			int target = Math.max(56, Math.min(128, (int) (height * 0.44F)));
			float sc = target / (float) Math.max(portrait.w(), portrait.h());
			pW = Math.max(8, (int) (portrait.w() * sc));
			pH = Math.max(8, (int) (portrait.h() * sc));
			pX = portraitLeft ? 16 : width - pW - 16;
			pY = height - pH - 14;
		}

		int leftEdge = boxX + 14;
		int rightEdge = boxX + boxW - 14;
		if (portrait != null) {
			if (portraitLeft) {
				leftEdge = pX + pW + 20;
			} else {
				rightEdge = pX - 16;
			}
		}
		textX = leftEdge;
		textW = Math.max(60, rightEdge - leftEdge);

		String sp = speaker();
		if (sp.isEmpty()) {
			textY = boxY + 12;
		} else {
			nameW = Math.max(80, Math.min(textW, font.width(sp) + 36));
			nameX = textX + 4;
			nameY = boxY + 10;
			nameLineY = nameY + font.lineHeight + 4;
			textY = nameLineY + 9;
		}

		rects.clear();
		int n = node.choices.size();
		if (n > 0) {
			int baseCw = Math.max(110, (int) (width * l.choiceWidth / 100.0F));
			int maxTextW = 0;
			for (Dialogue.Choice c : node.choices) {
				maxTextW = Math.max(maxTextW, font.width("[" + resolve(c.text) + "]"));
			}
			int cw = Math.max(baseCw, Math.min(width - 24, maxTextW + 20));
			int ch = Math.max(16, l.choiceHeight);
			int gap = Math.max(8, ch / 2);
			int totalH = n * ch + (n - 1) * gap;
			int x;
			int y;
			String pos = l.choices == null ? "" : l.choices.toLowerCase(Locale.ROOT);
			if (pos.equals("top_right")) {
				x = width - cw - 12;
				y = 12;
			} else if (pos.equals("center")) {
				x = (width - cw) / 2;
				y = Math.max(12, (boxY - totalH) / 2);
			} else {
				x = 12;
				y = 12;
			}
			for (int i = 0; i < n; i++) {
				rects.add(new int[] {x, y + i * (ch + gap), cw, ch});
			}
		}
	}

	private void wrap() {
		List<String> all = new ArrayList<>();
		for (FormattedText ft : font.getSplitter().splitLines(resolve(node.text), textW, Style.EMPTY)) {
			all.add(ft.getString());
		}
		if (all.isEmpty()) {
			all.add("");
		}
		int lineStep = font.lineHeight + 3;
		int perPage = Math.max(1, (boxY + boxH - 8 - textY) / lineStep);
		float keepShown = shown;
		int keepPage = page;
		pages.clear();
		for (int i = 0; i < all.size(); i += perPage) {
			pages.add(new ArrayList<>(all.subList(i, Math.min(all.size(), i + perPage))));
		}
		setPage(keepPage);
		shown = Math.min(keepShown, totalChars);
	}

	private int hit(int mx, int my) {
		if (!onLastPage()) {
			return -1;
		}
		for (int i = 0; i < rects.size(); i++) {
			int[] r = rects.get(i);
			if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
				return i;
			}
		}
		return -1;
	}

	private void drawOutlinedText(GuiGraphics g, String text, int x, int y, int color) {
		int outline = 0xCC060C12;
		g.drawString(font, text, x - 1, y, outline, false);
		g.drawString(font, text, x + 1, y, outline, false);
		g.drawString(font, text, x, y - 1, outline, false);
		g.drawString(font, text, x, y + 1, outline, false);
		g.drawString(font, text, x, y, color, false);
	}

	private static void rect(GuiGraphics g, int x, int y, int w, int h, int t, int color) {
		g.fill(x, y, x + w, y + t, color);
		g.fill(x, y + h - t, x + w, y + h, color);
		g.fill(x, y + t, x + t, y + h - t, color);
		g.fill(x + w - t, y + t, x + w, y + h - t, color);
	}

	private void corners(GuiGraphics g, int x, int y, int w, int h) {
		int c = theme.corner;
		int len = 8;
		int t = 2;
		g.fill(x - 2, y - 2, x - 2 + len, y - 2 + t, c);
		g.fill(x - 2, y - 2, x - 2 + t, y - 2 + len, c);
		g.fill(x + w + 2 - len, y + h + 2 - t, x + w + 2, y + h + 2, c);
		g.fill(x + w + 2 - t, y + h + 2 - len, x + w + 2, y + h + 2, c);
	}

	private void drawBandage(GuiGraphics g, int x, int y, int w, int h) {
		g.enableScissor(x + 2, y + 2, x + w - 2, y + h - 2);
		var pose = g.pose();
		pose.pushPose();
		pose.translate(x + w - 26, y - 8, 0);
		pose.mulPose(Axis.ZP.rotationDegrees(38.0F));

		int bw = 18;
		int bl = Math.max(w, h) + 40;
		g.fill(-2, 0, bw + 2, bl, 0x55000000);
		g.fill(0, 0, bw, bl, 0xDCEAF4F4);
		g.fill(0, 0, 2, bl, 0xFFFFFFFF);
		g.fill(bw - 2, 0, bw, bl, 0xFFB8C9CC);
		for (int yy = 4; yy < bl; yy += 5) {
			g.fill(3, yy, bw - 3, yy + 1, 0x447A9399);
		}
		int cx = bw / 2;
		int cy = 26;
		g.fill(cx - 1, cy - 4, cx + 1, cy + 4, 0xCCFF595E);
		g.fill(cx - 4, cy - 1, cx + 4, cy + 1, 0xCCFF595E);

		pose.popPose();
		g.disableScissor();
	}

	private void panel(GuiGraphics g, int x, int y, int w, int h, boolean hot) {
		int b = hot ? theme.borderHot : theme.border;
		g.fillGradient(x, y, x + w, y + h, theme.bgTop, theme.bgBottom);
		rect(g, x - 1, y - 1, w + 2, h + 2, 1, (b & 0x00FFFFFF) | 0x55000000);
		rect(g, x, y, w, h, 2, b);
		rect(g, x + 3, y + 3, w - 6, h - 6, 1, theme.inner);
		if (theme.scanlines) {
			for (int yy = y + 4; yy < y + h - 4; yy += 2) {
				g.fill(x + 4, yy, x + w - 4, yy + 1, 0x26000000);
			}
		}
		if (theme.bandages && h > 30) {
			drawBandage(g, x, y, w, h);
		}
		corners(g, x, y, w, h);
	}

	private void drawPortrait(GuiGraphics g) {
		int x0 = pX - 5;
		int y0 = pY - 5;
		int w0 = pW + 10;
		int h0 = pH + 10;
		g.fillGradient(x0, y0, x0 + w0, y0 + h0, theme.portraitBgTop, theme.portraitBgBottom);
		RenderSystem.enableBlend();
		g.blit(portrait.id(), pX, pY, pW, pH, 0.0F, 0.0F, portrait.w(), portrait.h(), portrait.w(), portrait.h());
		if (theme.bandages) {
			drawBandage(g, x0, y0, w0, h0);
		}
		rect(g, x0, y0, w0, h0, 2, theme.portraitBorder);
		rect(g, x0 + 2, y0 + 2, w0 - 4, h0 - 4, 1, theme.portraitLine);
		corners(g, x0, y0, w0, h0);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partialTick) {
		if (mx != lastMx || my != lastMy) {
			lastMx = mx;
			lastMy = my;
			int h = hit(mx, my);
			if (h >= 0) {
				selected = h;
			}
		}

		panel(g, boxX, boxY, boxW, boxH, false);

		String sp = speaker();
		if (!sp.isEmpty()) {
			drawOutlinedText(g, sp, nameX + (nameW - font.width(sp)) / 2, nameY, theme.name);
			g.fill(nameX, nameLineY, nameX + nameW, nameLineY + 2, theme.nameLine);
		}

		int remaining = (int) shown;
		int y = textY;
		for (String line : lines) {
			if (remaining <= 0) {
				break;
			}
			String part = line.length() <= remaining ? line : line.substring(0, remaining);
			drawOutlinedText(g, part, textX, y, theme.text);
			remaining -= line.length();
			y += font.lineHeight + 3;
		}

		boolean typed = shown >= totalChars;
		if (typed && (!onLastPage() || node.choices.isEmpty()) && (tickCount / 10) % 2 == 0) {
			int ax = textX + textW - 8;
			int ay = boxY + boxH - 16;
			g.fill(ax, ay, ax + 7, ay + 1, theme.name);
			g.fill(ax + 1, ay + 1, ax + 6, ay + 2, theme.name);
			g.fill(ax + 2, ay + 2, ax + 5, ay + 3, theme.name);
			g.fill(ax + 3, ay + 3, ax + 4, ay + 4, theme.name);
		}

		if (portrait != null) {
			drawPortrait(g);
		}

		if (onLastPage()) {
			for (int i = 0; i < rects.size(); i++) {
				int[] r = rects.get(i);
				boolean hot = i == selected;
				panel(g, r[0], r[1], r[2], r[3], hot);
				String label = font.plainSubstrByWidth("[" + resolve(node.choices.get(i).text) + "]", r[2] - 12);
				int tw = font.width(label);
				drawOutlinedText(g, label, r[0] + (r[2] - tw) / 2, r[1] + (r[3] - font.lineHeight) / 2 + 1,
					hot ? theme.textHover : theme.text);
			}
		}
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button == 0) {
			int h = hit((int) mx, (int) my);
			if (h >= 0) {
				selected = h;
				choose(h);
			} else if (shown < totalChars) {
				shown = totalChars;
			} else if (!onLastPage()) {
				setPage(page + 1);
			} else if (node.choices.isEmpty()) {
				advance();
			}
			return true;
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_9 && onLastPage()) {
			int i = keyCode - GLFW.GLFW_KEY_1;
			if (i < node.choices.size()) {
				selected = i;
				choose(i);
				return true;
			}
		}
		if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER || keyCode == GLFW.GLFW_KEY_SPACE) {
			primaryAction();
			return true;
		}
		if (onLastPage() && !node.choices.isEmpty()) {
			int n = node.choices.size();
			if (keyCode == GLFW.GLFW_KEY_DOWN) {
				selected = (selected + 1) % n;
				return true;
			}
			if (keyCode == GLFW.GLFW_KEY_UP) {
				selected = (selected + n - 1) % n;
				return true;
			}
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
}

