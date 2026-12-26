/**
 * Copyright 2026 the original author or authors from the JavaFX Toolkit for
 * NetBeans project (Jeddict project (https://nb-javafx-toolkit.github.io/).
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 */
package ste.netbeans.javafx;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javax.swing.UIManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.netbeans.api.autoupdate.UpdateUnitProvider;
import org.netbeans.api.autoupdate.UpdateUnitProviderFactory;
import org.openide.util.NbPreferences;

import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class UpdateCenterOptInTest {

    private static final String URL = "https://example.com/plugins/updates.xml";
    private static final String OTHER_URL = "https://example.org/updates.xml";

    private static Boolean javaFX;

    private final List<String> questions = new ArrayList<>();

    @BeforeEach
    void before() throws Exception {
        providers().forEach(UpdateUnitProviderFactory.getDefault()::remove);
        final var autoupdate = NbPreferences.root().node("/org/netbeans/modules/autoupdate");
        for (final String child: autoupdate.childrenNames()) {
            autoupdate.node(child).removeNode();
        }
        for (final String url: List.of(URL, OTHER_URL)) {
            center(url).preferences().clear();
        }
        nextSession();
    }

    @Test
    void url_and_name_are_required() {
        thenThrownBy(() -> new UpdateCenterOptIn(null, "a")).isInstanceOf(IllegalArgumentException.class);
        thenThrownBy(() -> new UpdateCenterOptIn("not a url", "a")).isInstanceOf(IllegalArgumentException.class);
        thenThrownBy(() -> new UpdateCenterOptIn(URL, " ")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nothing_is_registered_without_consent() {
        start("one", "1.0", false);

        then(providers()).isEmpty();
        then(questions.get(0))
            .contains("Tools > Plugins > Settings").contains(URL).contains("Test Center");
    }

    @Test
    void accepting_registers_one_enabled_update_center_for_all_plugins() {
        start("one", "1.0", true);
        nextSession();
        start("two", "1.0", true);
        start("one", "1.1", true);

        then(questions).hasSize(1);
        then(providers()).hasSize(1).allMatch(UpdateUnitProvider::isEnabled);
        then(providers().get(0).getProviderURL().toString()).isEqualTo(URL);
    }

    @Test
    void different_urls_are_independent() {
        start("one", "1.0", true);
        center(OTHER_URL).ask("two", "1.0", question -> answer(true));

        then(providers()).hasSize(2);
    }

    @Test
    void declining_does_not_hold_when_update_center_is_missing() {
        start("one", "1.0", false);
        start("two", "1.0", true);
        nextSession();
        start("one", "1.0", true);
        start("two", "1.0", true);

        then(questions).hasSize(2);
        then(providers()).hasSize(1).allMatch(UpdateUnitProvider::isEnabled);
    }

    @Test
    void asks_again_after_a_no() {
        start("one", "1.0", false);
        nextSession();
        start("one", "1.0", true);

        then(questions).hasSize(2);
        then(providers()).hasSize(1);
    }

    @Test
    void each_plugin_asks_when_update_center_is_missing() {
        start("one", "1.0", false);
        start("two", "1.0", false);

        then(questions).hasSize(2);
        then(providers()).isEmpty();
    }

    @Test
    void asks_to_enable_disabled_update_center() {
        start("one", "1.0", true);
        center(URL).setEnabled(false);
        questions.clear();
        nextSession();
        start("two", "1.0", true);

        then(questions).hasSize(1);
        then(questions.get(0))
            .contains("installed but disabled").contains(URL).contains("Test Center");
        then(providers()).hasSize(1).allMatch(UpdateUnitProvider::isEnabled);
    }

    @Test
    void declining_to_enable_keeps_update_center_disabled() {
        start("one", "1.0", true);
        center(URL).setEnabled(false);
        questions.clear();
        nextSession();
        start("two", "1.0", false);

        then(questions).hasSize(1);
        then(providers()).hasSize(1).allMatch(p -> !p.isEnabled());
    }

    @Test
    void asks_again_after_the_update_center_is_removed() {
        start("one", "1.0", true);
        providers().forEach(UpdateUnitProviderFactory.getDefault()::remove);
        nextSession();
        start("two", "1.0", false);

        then(questions).hasSize(2);
        then(providers()).isEmpty();
    }

    @Test
    void no_question_when_already_added_by_url() throws Exception {
        UpdateUnitProviderFactory.getDefault().create("by_hand", "Mine", URI.create(URL).toURL());

        start("one", "1.0", true);

        then(questions).isEmpty();
        then(providers()).hasSize(1);
    }

    @Test
    void failed_question_does_not_count_as_asked() {
        center(URL).ask("one", "1.0", question -> {
            throw new IllegalStateException("Toolkit not initialized");
        });

        start("one", "1.0", true);

        then(questions).hasSize(1);
        then(providers()).hasSize(1).allMatch(UpdateUnitProvider::isEnabled);
    }

    @Test
    void async_question_failure_does_not_count_as_asked() {
        final CompletableFuture<Boolean> failed = new CompletableFuture<>();
        failed.completeExceptionally(new IllegalStateException("Toolkit not initialized"));

        center(URL).ask("one", "1.0", question -> failed);

        start("two", "1.0", true);

        then(questions).hasSize(1);
        then(providers()).hasSize(1).allMatch(UpdateUnitProvider::isEnabled);
    }

    @Test
    void legacy_asked_and_accepted_markers_do_not_block_asking() {
        center(URL).preferences().put("asked.one", "1.0");
        center(URL).preferences().putBoolean("accepted", true);

        start("one", "1.0", true);

        then(questions).hasSize(1);
        then(providers()).hasSize(1);
    }

    @Test
    void dialog_asks_yes_or_no() throws Exception {
        startJavaFX();

        final Alert dialog = inJavaFX(() -> center(URL).dialog("a title", "a question", false));

        then(dialog.getTitle()).isEqualTo("a title");
        then(dialog.getContentText()).isEqualTo("a question");
        then(dialog.getButtonTypes()).containsExactly(ButtonType.YES, ButtonType.NO);
    }

    @Test
    void dialog_is_styled_with_atlantafx() throws Exception {
        startJavaFX();

        then(stylesheetOfDialog(false)).endsWith("atlantafx/base/theme/nord-light.css");
        then(stylesheetOfDialog(true)).endsWith("atlantafx/base/theme/nord-dark.css");
    }

    @Test
    void theme_follows_the_ide() {
        then(center(URL).isDarkIDE()).isFalse();
        UIManager.put("nb.dark.theme", true);
        try {
            then(center(URL).isDarkIDE()).isTrue();
        } finally {
            UIManager.put("nb.dark.theme", null);
        }
    }

    @Test
    void image_is_shown_in_the_dialog() throws Exception {
        startJavaFX();
        final WritableImage image = new WritableImage(8, 8);

        final Alert dialog = inJavaFX(
            () -> new UpdateCenterOptIn(URL, "Test Center", image).dialog("a title", "a question", false)
        );

        then(((ImageView) dialog.getGraphic()).getImage()).isSameAs(image);
    }

    // --------------------------------------------------------- private methods

    private String stylesheetOfDialog(final boolean dark) throws Exception {
        return inJavaFX(
            () -> center(URL).dialog("a title", "a question", dark)
                .getDialogPane().getScene().getUserAgentStylesheet()
        );
    }

    /** JavaFX needs a display: the dialog specs are skipped without one */
    private void startJavaFX() {
        if (javaFX == null) {
            javaFX = true;
            try {
                Platform.startup(() -> {});
                Platform.setImplicitExit(false);
            } catch (IllegalStateException x) {
                // already started
            } catch (UnsupportedOperationException x) {
                javaFX = false;
            }
        }
        // after a failed startup any further call to Platform would hang
        assumeTrue(javaFX, "no display available");
    }

    private <T> T inJavaFX(final Supplier<T> supplier) throws Exception {
        return CompletableFuture.supplyAsync(supplier, Platform::runLater).get(10, TimeUnit.SECONDS);
    }

    private CompletableFuture<Boolean> answer(final boolean answer) {
        return CompletableFuture.completedFuture(answer);
    }

    private UpdateCenterOptIn center(final String url) {
        return new UpdateCenterOptIn(url, "Test Center");
    }

    private void start(final String plugin, final String version, final boolean answer) {
        center(URL).ask(plugin, version, question -> {
            questions.add(question);
            return answer(answer);
        });
    }

    private void nextSession() {
        System.clearProperty(center(URL).sessionProperty());
        System.clearProperty(center(OTHER_URL).sessionProperty());
    }

    private List<UpdateUnitProvider> providers() {
        return UpdateUnitProviderFactory.getDefault().getUpdateUnitProviders(false);
    }
}
