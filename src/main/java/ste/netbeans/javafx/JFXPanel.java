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

package ste.netbeans.javafx;

import java.util.concurrent.CompletableFuture;
import javafx.application.HostServices;

/**
 *
 */
public class JFXPanel extends javafx.embed.swing.JFXPanel {
    public static final String CSS = JFXPanel.class.getResource("bridge.css").toExternalForm();

    protected final static CompletableFuture<HostServices> hostServices = new CompletableFuture<>();

    public static FXVersion fxVersion() {
        return new FXVersion(
                System.getProperty("java.vendor"),
                System.getProperty("java.vm.vendor"),
                System.getProperty("java.vm.name"),
                System.getProperty("java.runtime.version"),
                System.getProperty("javafx.version"));
    }

    public HostServices hostServices() {
        try {
            return hostServices.get();
        } catch (Exception x) {
            throw new RuntimeException(x);
        }
    }

    public JFXPanel() {
        super();
    }
}
