#unreleased - v0.1.2
- Patched Ikonli `FontIcon` and `StackedFontIcon` to use the public `javafx.css.StyleConverter` converters; `org.netbeans.libs.javafx` does not export `javafx.css.converter`, so styling any icon failed with `NoClassDefFoundError: javafx/css/converter/SizeConverter`
- Patched Ikonli `JavaFXFontLoader` to load icon fonts from the resource stream; inside NetBeans `Font.loadFont(url)` silently failed on module class loader URLs and icons were drawn with a fallback (CJK) font
- Patched Ikonli `FontIcon` to always register its font with `JavaFXFontLoader`; `IkonResolverProvider` keeps the `FontLoader` of its first caller, so once `ikonli-swing` resolved an icon the JavaFX icon fonts were never loaded

#20261227 - v0.1.1
- Added UpdateCenterOptIn to offer plugin update centers
- Added UpdateCenterSetup to offer the JavaFX Toolkit update center
- Fixed NetBeans dependency verification failure on java.lang.Module
- Bumped ControlsFX to v11.2.7
- Bumped AnimateFX to v1.3.0

#20261120 - v0.1.0
- Added retrieval and logging of the JDK and JavaFX versions
- Exposed `FXVersion` and `JFXPanel.fxVersion()`
- Fixed typo in the "JavaFX already initialized" log message
- Bumped Java source and target to 21
- Declared the dependency on the NetBeans JavaFX implementation explicitly
- Fixed GPG signing configuration
- Fixed deadlock on macOS reading the IDE theme from the JavaFX thread

#20260711 - v0.0.9
- Bumped JavaFX to v23.0.2
- Reverted the changes that made the module independent from the NetBeans JavaFX implementation

#20260709 - v0.0.8 - ABORTED
- Bumped JavaFX to v21.0.11
- Removed dependency on Netbeans JavaFX implementation to avoid conflicts and issues with classpaths

#20260626 - v0.0.7
- Improved installation sequence to address https://github.com/apache/netbeans/issues/9453

#20260606 - v0.0.6
- Bumped versions:
  - FormsFX v26.0.4
  - PreferencesFX v26.0.5
- Added CommonsFX v0.0.1
- Removed classes now in CommonsFX

#20260601 - 0.0.5
- Exposed some more packages

#20260601 - 0.0.4
- Bumped versions:
  - FormsFX v26.0.3
  - PreferencesFX v26.0.4
- Fixed #4 Improve category and description in plug-ins panel
- Implemented MappedList
- New Iconli icon pack:
  bootstrapicons-pack
- Downgraded required ava source version to 17

#20260427 - initial revision

- First version bundles the following libraries:
  - **JavaFX** v21.0.10
    - org.javafx:javafx-base
    - org.javafx:javafx-controls
    - org.javafx:javafx-fxml
    - org.javafx:javafx-graphics
    - org.javafx:javafx-media
    - org.javafx:javafx-swing
  - **FormsFX** v26.0.2
    - ste.github.stefanofornari:formsfx
  - **PreferencesFX** v26.0.2
    - ste.github.stefanofornari:preferencesfx
  - **ControlsFX** v11.2.3
    - org.controlsfx:controlsfx
  - **AnimateFX** v1.2.4
    - io.github.typhon0.AnimateFX
  - **Ikonli Icons Pack** v12.4.0
    - org.kordamp.ikonli:ikonly-core
    - org.kordamp.ikonli:ikonli-material-pack
    - org.kordamp.ikonli:ikonli-javafx
  - **AtlantaFX** v2.1.0
    - io.github.mkpaz:atlantafx-base
