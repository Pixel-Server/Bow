package com.example.bowboost;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Einfache Konfiguration in config/bowboost.properties.
 * speedLevel: 0 = kein Speed, 1 = Speed I, 2 = Speed II
 * release0/1/2: Tick nach dem Sprung, an dem der Bogen losgelassen wird (je nach Speed-Stufe)
 * chargeStart: Tick nach dem Sprung, an dem das Spannen des Bogens beginnt
 * lookPitch: Blickwinkel beim Loslassen (-90 = senkrecht nach oben)
 */
public final class BowBoostConfig {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("bowboost.properties");

	public static int speedLevel = 0;
	public static int[] release = {7, 7, 6};
	public static int chargeStart = 1;
	public static float lookPitch = -90.0f;
	public static int lookTicks = 4;

	private BowBoostConfig() {
	}

	public static void load() {
		if (!Files.exists(FILE)) {
			save();
			return;
		}
		Properties p = new Properties();
		try (Reader r = Files.newBufferedReader(FILE)) {
			p.load(r);
			speedLevel = clamp(parseInt(p, "speedLevel", speedLevel), 0, 2);
			release[0] = clamp(parseInt(p, "release0", release[0]), 2, 30);
			release[1] = clamp(parseInt(p, "release1", release[1]), 2, 30);
			release[2] = clamp(parseInt(p, "release2", release[2]), 2, 30);
			chargeStart = clamp(parseInt(p, "chargeStart", chargeStart), 0, 20);
			lookTicks = clamp(parseInt(p, "lookTicks", lookTicks), 1, 10);
			lookPitch = Math.max(-90.0f, Math.min(90.0f, parseFloat(p, "lookPitch", lookPitch)));
		} catch (IOException | RuntimeException e) {
			BowBoostClient.LOGGER.warn("Konnte Config nicht lesen, nutze Standardwerte", e);
		}
	}

	public static void save() {
		Properties p = new Properties();
		p.setProperty("speedLevel", Integer.toString(speedLevel));
		p.setProperty("release0", Integer.toString(release[0]));
		p.setProperty("release1", Integer.toString(release[1]));
		p.setProperty("release2", Integer.toString(release[2]));
		p.setProperty("chargeStart", Integer.toString(chargeStart));
		p.setProperty("lookPitch", Float.toString(lookPitch));
		p.setProperty("lookTicks", Integer.toString(lookTicks));
		try (Writer w = Files.newBufferedWriter(FILE)) {
			p.store(w, "Bow Boost - Tick-Werte sind Ticks nach dem Sprung (20 Ticks = 1 Sekunde)");
		} catch (IOException e) {
			BowBoostClient.LOGGER.warn("Konnte Config nicht speichern", e);
		}
	}

	private static int parseInt(Properties p, String key, int def) {
		String v = p.getProperty(key);
		return v == null ? def : Integer.parseInt(v.trim());
	}

	private static float parseFloat(Properties p, String key, float def) {
		String v = p.getProperty(key);
		return v == null ? def : Float.parseFloat(v.trim());
	}

	private static int clamp(int v, int min, int max) {
		return Math.max(min, Math.min(max, v));
	}
}
