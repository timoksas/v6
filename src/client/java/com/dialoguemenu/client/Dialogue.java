package com.dialoguemenu.client;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Модель JSON-файла диалога. Все поля необязательны, у них есть значения по умолчанию. */
public class Dialogue {
	public String speaker = "";
	/** neon | classic | parchment */
	public String preset = "neon";
	/** Переопределение цветов, например {"border": "#FF0000"}. */
	public Map<String, String> theme = new HashMap<>();
	public Layout layout = new Layout();
	/** Портрет по умолчанию для всех узлов. */
	public Portrait portrait;
	/** Звук «печати» букв, например minecraft:block.note_block.hat */
	public String typeSound;
	/** Ставить ли игру на паузу (только в одиночной игре). */
	public boolean pause = false;
	public String start = "start";
	public Map<String, Node> nodes = new LinkedHashMap<>();

	public static class Layout {
		/** top_left | top_right | center */
		public String choices = "top_left";
		/** right | left | none */
		public String portrait = "right";
		/** Ширина кнопок в процентах ширины экрана. */
		public int choiceWidth = 34;
		public int choiceHeight = 26;
		/** Высота нижней рамки; 0 = автоматически. */
		public int boxHeight = 0;
		/** Скорость печати, символов в секунду. */
		public int textSpeed = 40;
	}

	public static class Portrait {
		/** Имя PNG-файла из config/dialoguemenu/portraits/ */
		public String file;
		/** Либо текстура из ресурспака, например "mypack:textures/gui/npc.png" */
		public String texture;
		public int width;
		public int height;
	}

	public static class Node {
		/** Переопределяет имя говорящего для этого узла. */
		public String speaker;
		public Portrait portrait;
		public String text = "";
		public List<Choice> choices = new ArrayList<>();
		/** Куда перейти по клику, если вариантов нет. Нет поля = закрыть диалог. */
		public String next;
		/** Команды, которые выполняются при входе в узел. */
		public List<String> commands;
		public String sound;
	}

	public static class Choice {
		public String text = "";
		/** Узел, на который переходим. Если не указан, диалог закрывается. */
		@SerializedName("goto")
		public String target;
		/** Открыть другой диалог (закрыв этот). */
		public String open;
		public List<String> commands;
		public String sound;
	}
}
