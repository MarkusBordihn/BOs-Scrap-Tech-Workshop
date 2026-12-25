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

package de.markusbordihn.scraptechworkshop.data.energy;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EnergyDataTest {

  private static final int MAXIMUM = 5000;

  private static EnergyData energyData(int current) {
    return new EnergyData(current, MAXIMUM, EnergyData.DEFAULT_TRANSFER_RATE);
  }

  @ParameterizedTest(name = "{0} mAh plus {1} mAh")
  @DisplayName("Adding stops at the maximum")
  @CsvSource({"100, 200, 300", "4900, 200, 5000", "5000, 1, 5000"})
  void addStopsAtTheMaximum(int current, int amount, int expected) {
    assertEquals(expected, energyData(current).add(amount).current());
  }

  @ParameterizedTest(name = "{0} mAh minus {1} mAh")
  @DisplayName("Consuming stops at zero")
  @CsvSource({"300, 200, 100", "100, 200, 0", "0, 1, 0"})
  void consumeStopsAtZero(int current, int amount, int expected) {
    assertEquals(expected, energyData(current).consume(amount).current());
  }

  @ParameterizedTest(name = "{0} mAh")
  @DisplayName("Setting the energy stays between zero and the maximum")
  @CsvSource({"-1, 0", "2500, 2500", "5001, 5000"})
  void withCurrentStaysInRange(int current, int expected) {
    assertEquals(expected, energyData(0).withCurrent(current).current());
  }

  @ParameterizedTest(name = "{0} mAh")
  @DisplayName("Shows the energy in percent")
  @CsvSource({"0, 0", "2500, 50", "5000, 100"})
  void displaysPercent(int current, int expected) {
    assertEquals(expected, energyData(current).getDisplayEnergy());
  }

  @Test
  @DisplayName("A cell without a maximum shows zero percent")
  void handlesAMissingMaximum() {
    assertEquals(0, new EnergyData(10, 0, 1).getDisplayEnergy());
  }

  @Test
  @DisplayName("Knows when it is empty, full or strong enough")
  void answersItsState() {
    assertAll(
        () -> assertTrue(energyData(0).isEmpty()),
        () -> assertFalse(energyData(1).isEmpty()),
        () -> assertTrue(energyData(MAXIMUM).isFull()),
        () -> assertFalse(energyData(MAXIMUM - 1).isFull()),
        () -> assertTrue(energyData(10).hasEnergy(10)),
        () -> assertFalse(energyData(10).hasEnergy(11)));
  }
}
