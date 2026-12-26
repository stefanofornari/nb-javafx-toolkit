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

import org.openide.windows.OnShowing;

/**
 * Offers the update center of the JavaFX Toolkit for NetBeans itself.
 */
@OnShowing
public class UpdateCenterSetup implements Runnable {

    static final String URL = "https://nb-ste-plugins.stefanofornari.workers.dev/updates";
    static final String NAME = "Ste Plugin Update Center";

    @Override
    public void run() {
        new UpdateCenterOptIn(URL, NAME).ask(UpdateCenterSetup.class);
    }
}
