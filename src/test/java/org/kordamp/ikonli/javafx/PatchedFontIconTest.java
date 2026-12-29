/*
 * Copyright 2026 the original author or authors from the nb-javafx-toolkit
 * project (https://stefanofornari.github.io/nb-javafx-toolkit)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.kordamp.ikonli.javafx;

import static org.assertj.core.api.BDDAssertions.then;

import java.util.List;
import javafx.css.CssMetaData;
import javafx.css.StyleConverter;
import javafx.css.Styleable;
import org.junit.jupiter.api.Test;

/**
 * The patched icons must not need {@code javafx.css.converter}, which
 * {@code org.netbeans.libs.javafx} does not export.
 */
public class PatchedFontIconTest {

    @Test
    public void font_icon_uses_public_style_converters() {
        then(converter(FontIcon.getClassCssMetaData(), "-fx-icon-size")).isSameAs(StyleConverter.getSizeConverter());
        then(converter(FontIcon.getClassCssMetaData(), "-fx-icon-color")).isSameAs(StyleConverter.getPaintConverter());
    }

    @Test
    public void stacked_font_icon_uses_public_style_converters() {
        then(converter(StackedFontIcon.getClassCssMetaData(), "-fx-icon-size")).isSameAs(StyleConverter.getSizeConverter());
        then(converter(StackedFontIcon.getClassCssMetaData(), "-fx-icon-color")).isSameAs(StyleConverter.getPaintConverter());
    }

    @Test
    public void patched_classes_do_not_reference_javafx_css_converter() throws Exception {
        for (Class<?> c : List.of(FontIcon.class, StackedFontIcon.class)) {
            try (var in = c.getResourceAsStream(c.getSimpleName() + ".class")) {
                then(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.ISO_8859_1))
                        .doesNotContain("javafx/css/converter");
            }
        }
    }

    private static StyleConverter<?, ?> converter(List<CssMetaData<? extends Styleable, ?>> metadata, String property) {
        return metadata.stream()
                .filter(m -> property.equals(m.getProperty()))
                .findFirst().orElseThrow()
                .getConverter();
    }
}
