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

import static com.github.stefanbirkner.systemlambda.SystemLambda.restoreSystemProperties;
import static org.assertj.core.api.BDDAssertions.then;

import org.junit.jupiter.api.Test;

class FXVersionTest {

    @Test
    void fxVersionReadsJdkAndJavafxSystemProperties() throws Exception {
        restoreSystemProperties(() -> {
            System.setProperty("java.vendor", "Test Vendor");
            System.setProperty("java.vm.vendor", "Test VM Vendor");
            System.setProperty("java.vm.name", "Test VM");
            System.setProperty("java.runtime.version", "Test Runtime");
            System.setProperty("javafx.version", "Test JavaFX");

            then(new FXVersion())
                    .isEqualTo(new FXVersion("Test Vendor", "Test VM Vendor", "Test VM", "Test Runtime", "Test JavaFX"));
        });
    }

}
