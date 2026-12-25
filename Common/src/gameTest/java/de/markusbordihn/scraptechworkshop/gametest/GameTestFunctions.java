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

package de.markusbordihn.scraptechworkshop.gametest;

import de.markusbordihn.scraptechworkshop.Constants;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.StructureUtils;
import net.minecraft.gametest.framework.TestFunction;

public final class GameTestFunctions {

  public static final String TEMPLATE = Constants.MOD_ID + ":gametest.3x3x3";

  private static final List<Class<?>> TEST_CLASSES =
      List.of(
          BlockDropTest.class,
          BlockModelTest.class,
          CollectorStationTest.class,
          ConfigOptionTest.class,
          CookingRecipeTest.class,
          DecorationTest.class,
          EnergyCellTest.class,
          EnergyDistributionTest.class,
          FishingTest.class,
          FloatingScrapCollectorTest.class,
          HoloLogTest.class,
          MachineMenuTest.class,
          MultitoolTest.class,
          RechargeStationTest.class,
          RecipeUnlockTest.class,
          RecyclerRecipeTest.class,
          RecyclerTest.class,
          ScrapBoxTest.class,
          ScrapDropTest.class,
          ScrapLootTest.class,
          ScrapPileTest.class,
          ScrapRobotTest.class,
          SurvivalSourceTest.class,
          VanillaIntegrationTest.class,
          WindTurbineTest.class);

  private GameTestFunctions() {}

  public static Collection<TestFunction> create(Class<?>... loaderTestClasses) {
    List<Class<?>> testClasses = new ArrayList<>(TEST_CLASSES);
    testClasses.addAll(List.of(loaderTestClasses));
    List<TestFunction> testFunctions = new ArrayList<>();
    for (Class<?> testClass : testClasses) {
      Arrays.stream(testClass.getDeclaredMethods())
          .filter(testMethod -> testMethod.isAnnotationPresent(GameTest.class))
          .sorted(Comparator.comparing(Method::getName))
          .forEach(testMethod -> testFunctions.add(createTestFunction(testMethod)));
    }
    return testFunctions;
  }

  private static TestFunction createTestFunction(Method testMethod) {
    GameTest gameTest = testMethod.getAnnotation(GameTest.class);
    String className = testMethod.getDeclaringClass().getSimpleName().toLowerCase(Locale.ROOT);
    return new TestFunction(
        gameTest.batch(),
        className + "." + testMethod.getName().toLowerCase(Locale.ROOT),
        gameTest.template(),
        StructureUtils.getRotationForRotationSteps(gameTest.rotationSteps()),
        gameTest.timeoutTicks(),
        gameTest.setupTicks(),
        gameTest.required(),
        gameTest.requiredSuccesses(),
        gameTest.attempts(),
        helper -> invoke(testMethod, helper));
  }

  private static void invoke(Method testMethod, Object... arguments) {
    try {
      testMethod.invoke(null, arguments);
    } catch (InvocationTargetException e) {
      if (e.getCause() instanceof RuntimeException runtimeException) {
        throw runtimeException;
      }
      throw new IllegalStateException(e.getCause());
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException("Unable to invoke game test " + testMethod, e);
    }
  }
}
