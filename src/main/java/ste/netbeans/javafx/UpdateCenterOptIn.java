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

import atlantafx.base.theme.NordDark;
import atlantafx.base.theme.NordLight;
import atlantafx.base.theme.Theme;
import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.prefs.Preferences;
import javax.swing.UIManager;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import org.netbeans.api.autoupdate.UpdateUnitProvider;
import org.netbeans.api.autoupdate.UpdateUnitProviderFactory;
import org.netbeans.api.progress.ProgressHandle;
import org.openide.modules.ModuleInfo;
import org.openide.modules.Modules;
import org.openide.util.NbPreferences;
import org.openide.util.RequestProcessor;

/**
 * Offers the user to add an update center to the IDE, with a JavaFX dialog
 * styled with AtlantaFX (light or dark, following the IDE).
 * <p>
 * Call it from the plugin when the IDE is showing, for example:
 * <pre>
 * &#64;OnShowing
 * public class UpdateCenterSetup implements Runnable {
 *     public void run() {
 *         new UpdateCenterOptIn("https://example.com/updates.xml", "My Plugins")
 *             .ask(UpdateCenterSetup.class);
 *     }
 * }
 * </pre>
 * All plugins using the same URL share one update center:
 * <ul>
 * <li>enabling, disabling or removing it in Tools &rarr; Plugins &rarr;
 * Settings applies to all of them;</li>
 * <li>once the update center is registered and enabled nobody asks again;</li>
 * <li>if it is registered but disabled, the user is asked whether to enable
 * it;</li>
 * <li>if it is not registered, each plugin asks again regardless of earlier
 * answers, so it can still be added later;</li>
 * <li>only one question is shown at a time.</li>
 * </ul>
 */
public final class UpdateCenterOptIn {

    private static final Logger LOG = Logger.getLogger(UpdateCenterOptIn.class.getName());
    private static final RequestProcessor RP = new RequestProcessor(UpdateCenterOptIn.class);

    private static final String PREFERENCES_ROOT = "ste/netbeans/updatecenter/";

    private final URL url;
    private final String name;
    private final String id;
    private final Image image;

    /**
     * @param url URL of the update center catalogue
     * @param name name shown to the user; if plugins use different names for
     * the same URL, the first one registering it wins
     *
     * @throws IllegalArgumentException if the URL is missing or malformed, or
     * the name is blank
     */
    public UpdateCenterOptIn(final String url, final String name) {
        this(url, name, null);
    }

    /**
     * Same as {@link #UpdateCenterOptIn(String, String)}, showing an image in
     * place of the question mark.
     *
     * @param url URL of the update center catalogue
     * @param name name shown to the user
     * @param image image to show in the dialog, or null for none
     */
    public UpdateCenterOptIn(final String url, final String name, final Image image) {
        if (url == null || name == null || name.isBlank()) {
            throw new IllegalArgumentException("url and name are required");
        }
        try {
            this.url = URI.create(url).toURL();
        } catch (IOException x) {
            throw new IllegalArgumentException("invalid url " + url, x);
        }
        this.name = name;
        this.image = image;

        final String key = url.replaceFirst("^\\w+:/*", "").replaceAll("[^A-Za-z0-9]+", ".");
        this.id = (key.length() <= 80)
                ? key
                : key.substring(0, 70) + "." + Integer.toHexString(url.hashCode());
    }

    /**
     * Asks the user whether to add the update center if it is not registered.
     * Must be called when the IDE is showing.
     *
     * @param plugin any class of the calling plugin
     */
    public void ask(final Class<?> plugin) {
        final ModuleInfo module = Modules.getDefault().ownerOf(plugin);
        final String version = String.valueOf(module.getSpecificationVersion());

        ask(module.getCodeNameBase(), version,
            question -> askUser(module.getDisplayName() + " v" + version, question));
    }

    /**
     * Enables or disables the update center, registering it first if needed.
     *
     * @param enabled true to enable, false to disable
     */
    public void setEnabled(final boolean enabled) {
        final UpdateUnitProvider existing = provider();

        if (existing != null) {
            existing.setEnable(enabled);
            LOG.info(() -> "Update center '" + name + "' (" + url + ") "
                + (enabled ? "enabled" : "disabled"));
        } else if (enabled) {
            register();
            LOG.info(() -> "Update center '" + name + "' (" + url + ") added and enabled");
        } else {
            LOG.info(() -> "Update center '" + name + "' (" + url
                + ") is not registered; nothing to disable");
        }
    }

    // ------------------------------------------------------ for testing only

    void ask(
        final String plugin,
        final String version,
        final Function<String, CompletableFuture<Boolean>> confirm
    ) {
        final UpdateUnitProvider existing = provider();

        if (existing != null && existing.isEnabled()) {
            LOG.info(() -> "Not asking " + plugin + " v" + version + " to add update center '"
                + name + "' (" + url + "): already registered and enabled");
            return;
        }

        if (System.getProperty(sessionProperty()) != null) {
            LOG.info(() -> "Not asking " + plugin + " v" + version + " about update center '"
                + name + "' (" + url + "): a question is already open");
            return;
        }

        final boolean enabling = existing != null;
        LOG.info(() -> (enabling
                ? "Asking " + plugin + " v" + version + " to enable disabled update center '"
                : "Asking " + plugin + " v" + version + " to add update center '")
            + name + "' (" + url + ")");
        final String question = (enabling
            ? "The \"" + name + "\" update center is installed but disabled.\n\n"
                + "Enable it so NetBeans can install and update this and other plugins from\n"
                + url
            : "Add the \"" + name + "\" update center?\n\n"
                + "It lets NetBeans install and update this and other plugins from\n"
                + url)
            + "\n\nYou can enable, disable or remove it at any time in "
            + "Tools > Plugins > Settings.";
        final CompletableFuture<Boolean> answer;
        try {
            answer = confirm.apply(question);
        } catch (RuntimeException x) {
            LOG.log(Level.WARNING, "Could not ask " + plugin + " v" + version
                + " about update center '" + name + "' (" + url + ")", x);
            return;
        }
        if (answer == null) {
            LOG.warning(() -> "Could not ask " + plugin + " v" + version
                + " about update center '" + name + "' (" + url
                + "): no question was shown");
            return;
        }
        System.setProperty(sessionProperty(), plugin);

        answer.whenComplete((accepted, error) -> {
            System.clearProperty(sessionProperty());
            if (error != null) {
                LOG.log(Level.WARNING, "Could not ask " + plugin + " v" + version
                    + " about update center '" + name + "' (" + url + ")", error);
                return;
            }
            if (Boolean.TRUE.equals(accepted)) {
                LOG.info(() -> (enabling
                        ? "User accepted enabling update center '"
                        : "User accepted update center '")
                    + name + "' (" + url + ") for " + plugin + " v" + version);
                setEnabled(true);
            } else {
                LOG.info(() -> (enabling
                        ? "User declined enabling update center '"
                        : "User declined update center '")
                    + name + "' (" + url + ") for " + plugin + " v" + version);
            }
        });
    }

    String sessionProperty() {
        return "ste.netbeans.javafx.updatecenter.asked." + id;
    }

    Preferences preferences() {
        return NbPreferences.root().node(PREFERENCES_ROOT + id);
    }

    // --------------------------------------------------------- private methods

    /** The registered update center, matched by URL or code name, or null */
    private UpdateUnitProvider provider() {
        return UpdateUnitProviderFactory.getDefault().getUpdateUnitProviders(false).stream()
            .filter(provider -> id.equals(provider.getName())
                || url.toString().equals(String.valueOf(provider.getProviderURL())))
            .findFirst()
            .orElse(null);
    }

    /** Registers the update center and refreshes its catalog off the EDT */
    private void register() {
        final UpdateUnitProvider provider =
            UpdateUnitProviderFactory.getDefault().create(id, name, url);
        provider.setEnable(true);

        RP.post(() -> {
            final ProgressHandle handle = ProgressHandle.createHandle("Refreshing " + name + "...");
            handle.start();
            try {
                provider.refresh(handle, true);
                LOG.info(() -> "Refreshed update center '" + name + "' (" + url + ")");
            } catch (IOException x) {
                LOG.log(Level.WARNING, "Failed to refresh " + url, x);
            } finally {
                handle.finish();
            }
        });
    }

    /** The dialog; to be called in the JavaFX thread */
    Alert dialog(final String title, final String question, final boolean dark) {
        final Alert dialog =
            new Alert(Alert.AlertType.CONFIRMATION, question, ButtonType.YES, ButtonType.NO);
        dialog.setTitle(title);
        dialog.setHeaderText(null);
        if (image != null) {
            dialog.setGraphic(new ImageView(image));
        }
        // only this dialog: the application stylesheet is shared by all plugins
        dialog.getDialogPane().getScene().setUserAgentStylesheet(stylesheet(dark));
        // do not truncate the text
        dialog.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);

        return dialog;
    }

    /**
     * Not to be called in the JavaFX thread: on macOS, Swing initialising in
     * another thread waits for it, which ends in a deadlock.
     */
    boolean isDarkIDE() {
        return UIManager.getBoolean("nb.dark.theme");
    }

    private String stylesheet(final boolean dark) {
        final Theme theme = dark ? new NordDark() : new NordLight();

        // resolved here: JavaFX may not see the classes of this module
        return theme.getClass().getResource(theme.getUserAgentStylesheet()).toExternalForm();
    }

    /** Shows the dialog without blocking the caller */
    private CompletableFuture<Boolean> askUser(final String title, final String question) {
        final CompletableFuture<Boolean> answer = new CompletableFuture<>();
        final boolean dark;
        try {
            dark = isDarkIDE();  // Swing: read it before changing thread
            ensureJavaFXStarted();
        } catch (Throwable x) {
            answer.completeExceptionally(x);
            return answer;
        }

        try {
            Platform.runLater(() -> {
                try {
                    final Alert dialog = dialog(title, question, dark);
                    // the IDE window is Swing and cannot own the dialog: keep it in sight
                    ((Stage) dialog.getDialogPane().getScene().getWindow()).setAlwaysOnTop(true);

                    final boolean accepted =
                        dialog.showAndWait().filter(ButtonType.YES::equals).isPresent();
                    RP.post(() -> answer.complete(accepted));  // off the JavaFX thread
                } catch (Throwable x) {
                    RP.post(() -> answer.completeExceptionally(x));
                }
            });
        } catch (RuntimeException x) {
            answer.completeExceptionally(x);
        }

        return answer;
    }

    /**
     * The toolkit can be installed while the IDE is running, when its
     * {@code OnStart} has not run yet: start JavaFX here if needed.
     */
    private static void ensureJavaFXStarted() {
        try {
            Platform.startup(() -> {});
            Platform.setImplicitExit(false);
            LOG.info(() -> "Started the JavaFX toolkit for the update center dialog");
        } catch (IllegalStateException alreadyStarted) {
            // JavaFX toolkit already initialized
        }
    }
}
