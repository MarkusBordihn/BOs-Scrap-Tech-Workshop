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

package de.markusbordihn.scraptechworkshop.client.renderer.blockentity.windturbine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BladeRotationTest {

  private static final int TICKS = 20;
  private static final int WIND_SPEED = 100;
  private static final float EXPECTED_DEGREES = 150.0F;

  @ParameterizedTest(name = "{0} frames per tick")
  @DisplayName("The blades turn equally fast at every frame rate")
  @ValueSource(ints = {1, 3, 12})
  void isIndependentOfTheFrameRate(int framesPerTick) {
    BladeRotation bladeRotation = new BladeRotation(0.0F, 0.0);
    for (int frame = 1; frame <= TICKS * framesPerTick; frame++) {
      bladeRotation = bladeRotation.advanceTo((double) frame / framesPerTick, WIND_SPEED);
    }

    assertEquals(EXPECTED_DEGREES, bladeRotation.degrees(), 0.01F);
  }

  @Test
  @DisplayName("The blades stand still without wind and when the time jumps back")
  void standsStill() {
    BladeRotation bladeRotation = new BladeRotation(90.0F, 50.0);

    assertEquals(90.0F, bladeRotation.advanceTo(80.0, 0).degrees());
    assertEquals(90.0F, bladeRotation.advanceTo(10.0, WIND_SPEED).degrees());
  }
}
