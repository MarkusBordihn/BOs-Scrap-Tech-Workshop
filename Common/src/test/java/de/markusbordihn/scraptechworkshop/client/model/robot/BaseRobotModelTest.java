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

package de.markusbordihn.scraptechworkshop.client.model.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.markusbordihn.scraptechworkshop.entity.robot.BaseRobotEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BaseRobotModelTest {

  private static final float LONG_DISTANCE = 500.0F;

  private final BaseRobotModel<BaseRobotEntity> model =
      new BaseRobotModel<>(BaseRobotModel.createBodyLayer().bakeRoot());

  private float wheelRotation(float distance, float speed) {
    this.model.animateMovement(distance, speed, 0.0F, 0.0F);
    return this.model.left_front_wheel.xRot;
  }

  @Test
  @DisplayName("The wheels do not jump or turn back when the robot slows down after a long way")
  void wheelsKeepTheirRotationWhenSlowingDown() {
    float rotationWhileDriving = this.wheelRotation(LONG_DISTANCE, 0.5F);

    assertEquals(rotationWhileDriving, this.wheelRotation(LONG_DISTANCE, 0.4F));
    assertEquals(rotationWhileDriving, this.wheelRotation(LONG_DISTANCE, 0.0F));
  }

  @Test
  @DisplayName("The wheels turn on while the robot drives")
  void wheelsTurnWhileDriving() {
    assertTrue(
        this.wheelRotation(LONG_DISTANCE + 1.0F, 0.5F) > this.wheelRotation(LONG_DISTANCE, 0.5F));
  }
}
