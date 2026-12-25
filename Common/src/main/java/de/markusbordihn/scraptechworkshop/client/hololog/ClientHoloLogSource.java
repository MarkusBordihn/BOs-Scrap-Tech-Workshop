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

package de.markusbordihn.scraptechworkshop.client.hololog;

import de.markusbordihn.scraptechworkshop.data.hololog.ClasspathHoloLogSource;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

public class ClientHoloLogSource extends ClasspathHoloLogSource {

  private static Optional<Resource> getResource(final ResourceLocation resourceLocation) {
    return Minecraft.getInstance().getResourceManager().getResource(resourceLocation);
  }

  @Override
  public String getLanguageCode() {
    return Minecraft.getInstance().getLanguageManager().getSelected().split("_")[0];
  }

  @Override
  public boolean exists(final ResourceLocation resourceLocation) {
    return getResource(resourceLocation).isPresent() || super.exists(resourceLocation);
  }

  @Override
  public Optional<InputStream> open(final ResourceLocation resourceLocation) throws IOException {
    Optional<Resource> resource = getResource(resourceLocation);
    return resource.isPresent()
        ? Optional.of(resource.get().open())
        : super.open(resourceLocation);
  }
}
