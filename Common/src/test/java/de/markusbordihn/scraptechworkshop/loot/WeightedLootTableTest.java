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

package de.markusbordihn.scraptechworkshop.loot;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WeightedLootTableTest {

  private static final long SEED = 42;
  private static final int DRAWS = 100_000;

  private static WeightedLootTable.Entry<String> entry(String item, int weight) {
    return new WeightedLootTable.Entry<>(item, weight);
  }

  private static Map<String, Long> draw(WeightedLootTable<String> lootTable) {
    RandomSource random = RandomSource.create(SEED);
    return IntStream.range(0, DRAWS)
        .mapToObj(draw -> lootTable.generate(random))
        .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
  }

  @Test
  @DisplayName("Draws every entry as often as its weight says")
  void drawsByWeight() {
    WeightedLootTable<String> lootTable =
        new WeightedLootTable<>(entry("iron", 70), entry("copper", 20), entry("gold", 10));

    Map<String, Long> drawnCounts = draw(lootTable);

    assertAll(
        () -> assertEquals(0.7, (double) drawnCounts.get("iron") / DRAWS, 0.01),
        () -> assertEquals(0.2, (double) drawnCounts.get("copper") / DRAWS, 0.01),
        () -> assertEquals(0.1, (double) drawnCounts.get("gold") / DRAWS, 0.01));
  }

  @Test
  @DisplayName("Never draws an entry with weight zero")
  void skipsZeroWeight() {
    WeightedLootTable<String> lootTable =
        new WeightedLootTable<>(entry("first", 0), entry("iron", 5), entry("last", 0));

    assertEquals(Map.of("iron", (long) DRAWS), draw(lootTable));
  }

  @Test
  @DisplayName("Draws every entry equally often if the owner set all weights to zero")
  void drawsEqually() {
    WeightedLootTable<String> lootTable =
        WeightedLootTable.withEqualChancesIfNoWeightIsSet(entry("iron", 0), entry("gold", 0));

    assertAll(
        () -> assertEquals(50.0, lootTable.getProbability(0)),
        () -> assertEquals(50.0, lootTable.getProbability(1)));
  }

  @Test
  @DisplayName("Reports the probability in percent")
  void reportsProbability() {
    WeightedLootTable<String> lootTable =
        new WeightedLootTable<>(entry("iron", 30), entry("gold", 10));

    assertAll(
        () -> assertEquals(75.0, lootTable.getProbability(0)),
        () -> assertEquals(25.0, lootTable.getProbability(1)),
        () -> assertThrows(IndexOutOfBoundsException.class, () -> lootTable.getProbability(2)));
  }

  @Test
  @DisplayName("Refuses tables that cannot give anything")
  void refusesUnusableTables() {
    assertAll(
        () -> assertThrows(IllegalArgumentException.class, WeightedLootTable<String>::new),
        () ->
            assertThrows(
                IllegalArgumentException.class, () -> new WeightedLootTable<>(entry("iron", 0))),
        () -> assertThrows(IllegalArgumentException.class, () -> entry("iron", -1)));
  }
}
