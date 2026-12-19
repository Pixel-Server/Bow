package com.example.bowboost;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Ablauf nach Tastendruck (Ticks gezaehlt ab dem Sprung):
 *   0                 Sprung (waehrend du sprintest -> Sprint-Sprung)
 *   chargeStart       Bogen beginnt sich zu spannen (Rechtsklick wird gehalten)
 *   release - lookTicks  Blick gleitet weich nach oben (lookPitch)
 *   release              Bogen wird losgelassen (Boost-Moment, ca. am Hoehepunkt des Sprungs)
 *   danach               Blick gleitet zurueck, Tasten werden freigegeben
 * Der Release-Tick haengt von der gewaehlten Speed-Stufe ab (keine / I / II).
 */
public class BowBoostClient implements ClientModInitializer {
	public static final Logger LOGGER = LoggerFactory.getLogger("bowboost");

	private static final String[] SPEED_NAMES = {"kein Speed", "Speed I", "Speed II"};

	private KeyBinding triggerKey;
	private KeyBinding cycleSpeedKey;
	private KeyBinding laterKey;
	private KeyBinding earlierKey;

	private boolean running = false;
	private int tick = 0;
	private int releaseTick = 7;
	private float savedPitch = 0f;
	private int savedSlot = 0;
	private boolean switchedSlot = false;
	private boolean sprintWasHeld = false;

	@Override
	public void onInitializeClient() {
		BowBoostConfig.load();

		KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("bowboost", "main"));
		triggerKey = KeyBindingHelper.registerKeyBinding(
			new KeyBinding("key.bowboost.trigger", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, category));
		cycleSpeedKey = KeyBindingHelper.registerKeyBinding(
			new KeyBinding("key.bowboost.cycle_speed", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, category));
		laterKey = KeyBindingHelper.registerKeyBinding(
			new KeyBinding("key.bowboost.later", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UP, category));
		earlierKey = KeyBindingHelper.registerKeyBinding(
			new KeyBinding("key.bowboost.earlier", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_DOWN, category));

		ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
	}

	private void onTick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null) {
			running = false;
			return;
		}

		while (cycleSpeedKey.wasPressed()) {
			BowBoostConfig.speedLevel = (BowBoostConfig.speedLevel + 1) % 3;
			BowBoostConfig.save();
			int lvl = BowBoostConfig.speedLevel;
			player.sendMessage(Text.literal("Bow Boost: " + SPEED_NAMES[lvl]
				+ " (Loslassen bei Tick " + BowBoostConfig.release[lvl] + ")"), true);
		}
		while (laterKey.wasPressed()) {
			adjustRelease(player, +1);
		}
		while (earlierKey.wasPressed()) {
			adjustRelease(player, -1);
		}

		if (running) {
			runSequence(client, player);
			// Tastendruck waehrend der Sequenz verbrauchen
			while (triggerKey.wasPressed()) {
				// ignorieren
			}
			return;
		}

		while (triggerKey.wasPressed()) {
			start(client, player);
		}
	}

	private void adjustRelease(ClientPlayerEntity player, int delta) {
		int lvl = BowBoostConfig.speedLevel;
		BowBoostConfig.release[lvl] = Math.max(2, Math.min(30, BowBoostConfig.release[lvl] + delta));
		BowBoostConfig.save();
		player.sendMessage(Text.literal("Bow Boost (" + SPEED_NAMES[lvl] + "): Loslassen bei Tick "
			+ BowBoostConfig.release[lvl]), true);
	}

	private void start(MinecraftClient client, ClientPlayerEntity player) {
		if (client.currentScreen != null) {
			return;
		}
		if (!player.isOnGround()) {
			player.sendMessage(Text.literal("Bow Boost: Du musst auf dem Boden stehen"), true);
			return;
		}
		if (!player.isSprinting()) {
			player.sendMessage(Text.literal("Bow Boost: Du musst sprinten"), true);
			return;
		}

		// Bogen in die Hand nehmen (Hotbar), falls noetig
		savedSlot = player.getInventory().getSelectedSlot();
		switchedSlot = false;
		if (!player.getMainHandStack().isOf(Items.BOW)) {
			int bowSlot = -1;
			for (int i = 0; i < 9; i++) {
				if (player.getInventory().getStack(i).isOf(Items.BOW)) {
					bowSlot = i;
					break;
				}
			}
			if (bowSlot == -1) {
				player.sendMessage(Text.literal("Bow Boost: Kein Bogen in der Hotbar"), true);
				return;
			}
			player.getInventory().setSelectedSlot(bowSlot);
			switchedSlot = true;
		}

		savedPitch = player.getPitch();
		sprintWasHeld = client.options.sprintKey.isPressed();
		releaseTick = BowBoostConfig.release[BowBoostConfig.speedLevel];
		tick = 0;
		running = true;
	}

	private static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}

	private static float ease(float t) {
		t = Math.max(0f, Math.min(1f, t));
		return t * t * (3f - 2f * t); // smoothstep: sanfter Start und sanftes Ende
	}

	private void runSequence(MinecraftClient client, ClientPlayerEntity player) {
		GameOptions o = client.options;

		if (tick == 0) {
			// Sprung: Sprint-Taste halten, damit der Sprint-Sprung zaehlt
			o.sprintKey.setPressed(true);
			o.jumpKey.setPressed(true);
		} else if (tick == 1) {
			o.jumpKey.setPressed(false);
		}

		if (tick >= BowBoostConfig.chargeStart && tick < releaseTick) {
			o.useKey.setPressed(true); // Bogen spannen
		}

		// Blick gleitet in natuerlicher Geschwindigkeit nach oben und danach zurueck
		int look = Math.max(1, Math.min(BowBoostConfig.lookTicks, releaseTick));
		int rotStart = releaseTick - look;
		if (tick >= rotStart && tick <= releaseTick) {
			float t = (tick - rotStart + 1) / (float) (look + 1);
			player.setPitch(lerp(savedPitch, BowBoostConfig.lookPitch, ease(t)));
		} else if (tick > releaseTick && tick <= releaseTick + look + 1) {
			float t = (tick - releaseTick) / (float) (look + 1);
			player.setPitch(lerp(BowBoostConfig.lookPitch, savedPitch, ease(t)));
		}

		if (tick == releaseTick) {
			o.useKey.setPressed(false); // loslassen
		}

		if (tick >= releaseTick + look + 2) {
			o.sprintKey.setPressed(sprintWasHeld);
			o.useKey.setPressed(false);
			o.jumpKey.setPressed(false);
			player.setPitch(savedPitch);
			if (switchedSlot) {
				player.getInventory().setSelectedSlot(savedSlot);
			}
			running = false;
			return;
		}

		tick++;
	}
}
