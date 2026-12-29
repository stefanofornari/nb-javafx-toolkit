/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2015-2025 Andres Almiray
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * PATCHED by nb-javafx-toolkit from Ikonli 12.4.0: the font is loaded from the
 * handler's resource stream instead of Font.loadFont(url.toExternalForm()).
 * Inside NetBeans the resource URL comes from the module class loader and
 * JavaFX cannot open it: loadFont silently returns null, the icon font family
 * is never registered and icons are rendered with a fallback (CJK) font.
 */
package org.kordamp.ikonli.javafx;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javafx.scene.text.Font;
import org.kordamp.ikonli.FontLoader;
import org.kordamp.ikonli.IkonHandler;

public class JavaFXFontLoader implements FontLoader {
    private static final Map<String, Font> FONTS = new ConcurrentHashMap<>();
    private static final FontLoader INSTANCE = new JavaFXFontLoader();

    @Override
    public void loadFont(IkonHandler handler) {
        handler.setFont(register(handler));
    }

    /**
     * PATCHED: registers the handler's font with JavaFX without touching the
     * handler, whose font may belong to another toolkit (e.g. ikonli-swing).
     */
    static Font register(IkonHandler handler) {
        URL url = handler.getFontResource();
        String key = url != null ? url.toExternalForm() : handler.getFontFamily();
        return FONTS.computeIfAbsent(key, k -> load(handler));
    }

    private static Font load(IkonHandler handler) {
        try (InputStream in = handler.getFontResourceAsStream()) {
            if (in == null) {
                throw new IllegalStateException("icon font resource not found for " + handler.getFontFamily());
            }
            Font font = Font.loadFont(in, 16);
            if (font == null) {
                throw new IllegalStateException("cannot load icon font " + handler.getFontFamily());
            }
            return font;
        } catch (IOException x) {
            throw new UncheckedIOException(x);
        }
    }

    public static FontLoader getInstance() {
        return INSTANCE;
    }
}
