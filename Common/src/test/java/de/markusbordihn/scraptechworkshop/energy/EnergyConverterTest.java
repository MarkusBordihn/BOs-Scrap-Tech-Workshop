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

package de.markusbordihn.scraptechworkshop.energy;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class EnergyConverterTest {

  @ParameterizedTest(name = "{0} mAh")
  @DisplayName("Converts 5 mAh into 16 FE")
  @CsvSource({"0, 0, 0", "1, 3, 4", "5, 16, 16", "10000, 32000, 32000"})
  void convertsToForgeEnergy(int milliampereHour, int roundedDown, int roundedUp) {
    assertAll(
        () ->
            assertEquals(
                roundedDown, EnergyConverter.milliampereHourToForgeEnergy(milliampereHour)),
        () ->
            assertEquals(
                roundedUp,
                EnergyConverter.milliampereHourToForgeEnergyRoundedUp(milliampereHour)));
  }

  @ParameterizedTest(name = "{0} FE")
  @DisplayName("Gives back no more than it took")
  @ValueSource(ints = {0, 1, 3, 4, 15, 16, 17, 32000, Integer.MAX_VALUE})
  void givesBackNoMoreThanItTook(int forgeEnergy) {
    int milliampereHour = EnergyConverter.forgeEnergyToMilliampereHour(forgeEnergy);
    assertAll(
        () -> assertTrue(milliampereHour >= 0),
        () ->
            assertTrue(
                EnergyConverter.milliampereHourToForgeEnergy(milliampereHour) <= forgeEnergy));
  }

  @Test
  @DisplayName("The largest amount does not overflow")
  void largestAmountDoesNotOverflow() {
    assertAll(
        () ->
            assertEquals(
                671088639, EnergyConverter.forgeEnergyToMilliampereHour(Integer.MAX_VALUE)),
        () ->
            assertEquals(
                671088640,
                EnergyConverter.forgeEnergyToMilliampereHourRoundedUp(Integer.MAX_VALUE)));
  }
}
