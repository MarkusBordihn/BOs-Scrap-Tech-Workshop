/*
 * Copyright 2025 Markus Bordihn
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
 * NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package de.markusbordihn.scraptechworkshop.data.hololog;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import de.markusbordihn.scraptechworkshop.Constants;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class HoloLogParser {
  private static final Logger log = LogManager.getLogger(Constants.LOG_NAME);
  private static final Gson GSON = new Gson();

  private HoloLogParser() {}

  private static ResourceLocation getFile(final ResourceLocation id) {
    return new ResourceLocation(id.getNamespace(), id.getPath() + ".json");
  }

  public static boolean holoLogExists(final HoloLogSource source, final ResourceLocation id) {
    try {
      return source.exists(getFile(id));
    } catch (Exception e) {
      return false;
    }
  }

  public static Optional<HoloLogData> getHoloLog(
      final HoloLogSource source, final ResourceLocation id) {
    try {
      Optional<InputStream> stream = source.open(getFile(id));
      if (stream.isEmpty()) {
        log.error("Hololog not found: {}", id);
        return Optional.empty();
      }

      try (BufferedReader reader =
          new BufferedReader(new InputStreamReader(stream.get(), StandardCharsets.UTF_8))) {
        JsonObject json = GSON.fromJson(reader, JsonObject.class);
        HoloLogData data = HoloLogData.fromJson(json);
        validateLineLengths(data, id);
        log.debug("Parsed hololog: {}", id);
        return Optional.of(data);
      }
    } catch (Exception e) {
      log.error("Failed to load hololog {}: {}", id, e.getMessage(), e);
    }

    return Optional.empty();
  }

  private static void validateLineLengths(
      final HoloLogData holoLogData, final ResourceLocation id) {
    final int MAX_LINE_LENGTH = 65;

    for (int i = 0; i < holoLogData.lines().size(); i++) {
      String text = holoLogData.lines().get(i).text();
      if (text != null && text.length() > MAX_LINE_LENGTH) {
        log.warn(
            "Hololog '{}' line {} exceeds recommended length: {} characters (max {}): \"{}\"",
            id,
            i + 1,
            text.length(),
            MAX_LINE_LENGTH,
            text);
      }
    }
  }
}
