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

public final class EnergyConverter {

  private static final long FORGE_ENERGY_PER_FIVE_MILLIAMPERE_HOURS = 16L;
  private static final long FIVE_MILLIAMPERE_HOURS = 5L;

  private EnergyConverter() {}

  public static int milliampereHourToForgeEnergy(int milliampereHour) {
    return (int)
        (milliampereHour * FORGE_ENERGY_PER_FIVE_MILLIAMPERE_HOURS / FIVE_MILLIAMPERE_HOURS);
  }

  public static int milliampereHourToForgeEnergyRoundedUp(int milliampereHour) {
    return (int)
        ((milliampereHour * FORGE_ENERGY_PER_FIVE_MILLIAMPERE_HOURS + FIVE_MILLIAMPERE_HOURS - 1)
            / FIVE_MILLIAMPERE_HOURS);
  }

  public static int forgeEnergyToMilliampereHour(int forgeEnergy) {
    return (int) (forgeEnergy * FIVE_MILLIAMPERE_HOURS / FORGE_ENERGY_PER_FIVE_MILLIAMPERE_HOURS);
  }

  public static int forgeEnergyToMilliampereHourRoundedUp(int forgeEnergy) {
    return (int)
        ((forgeEnergy * FIVE_MILLIAMPERE_HOURS + FORGE_ENERGY_PER_FIVE_MILLIAMPERE_HOURS - 1)
            / FORGE_ENERGY_PER_FIVE_MILLIAMPERE_HOURS);
  }
}
