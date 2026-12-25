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

package de.markusbordihn.scraptechworkshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClientClassReferenceTest {

  private static final String MOD_PACKAGE = "de/markusbordihn/scraptechworkshop/";
  private static final String MOD_CLIENT_PACKAGE = MOD_PACKAGE + "client/";
  private static final List<String> GAME_CLIENT_PACKAGES =
      List.of("net/minecraft/client/", "com/mojang/blaze3d/");
  private static final Set<String> CLASSES_WITH_CLIENT_BRANCH =
      Set.of(
          MOD_PACKAGE + "block/entity/hololog/HoloCubeBlockEntity",
          MOD_PACKAGE + "item/hololog/HoloPadItem");

  private static Set<String> commonClassesReferencing(List<String> packages) {
    Path classDirectory = classDirectory();
    try (Stream<Path> files = Files.walk(classDirectory)) {
      List<Path> commonClasses =
          files
              .filter(file -> file.toString().endsWith(".class"))
              .filter(file -> !className(classDirectory, file).startsWith(MOD_CLIENT_PACKAGE))
              .toList();
      assertFalse(commonClasses.isEmpty(), "No classes found in " + classDirectory);
      return commonClasses.stream()
          .filter(file -> packages.stream().anyMatch(constantPool(file)::contains))
          .map(file -> className(classDirectory, file))
          .collect(Collectors.toCollection(TreeSet::new));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static Path classDirectory() {
    try {
      return Path.of(Constants.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    } catch (URISyntaxException e) {
      throw new IllegalStateException(e);
    }
  }

  private static String className(Path classDirectory, Path file) {
    return classDirectory
        .relativize(file)
        .toString()
        .replace('\\', '/')
        .replaceFirst("(\\$.*)?\\.class$", "");
  }

  private static String constantPool(Path file) {
    try {
      return Files.readString(file, StandardCharsets.ISO_8859_1);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @Test
  @DisplayName("No class outside the client package uses a class that is missing on a server")
  void commonClassesUseNoGameClientClasses() {
    assertEquals(Set.of(), commonClassesReferencing(GAME_CLIENT_PACKAGES));
  }

  @Test
  @DisplayName("Only classes with a separate client branch use the client package of the mod")
  void onlyKnownClassesUseTheClientPackage() {
    assertEquals(CLASSES_WITH_CLIENT_BRANCH, commonClassesReferencing(List.of(MOD_CLIENT_PACKAGE)));
  }
}
