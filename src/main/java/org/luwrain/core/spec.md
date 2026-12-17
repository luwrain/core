# LUWRAIN Core

This document is a detailed internal specification of the `org.luwrain.core` package and its immediate subpackages. It is written from direct inspection of the source files and is intended to be comprehensive enough that future work can be done without re-reading every file.

The project is the core of LUWRAIN, an accessible environment and application framework. The core manages applications, visual areas, speech, braille, sound, events, extensions, jobs, configuration, and the main event loop.

## 1. Package overview

The code lives under `org.luwrain.core` and these related packages:

- `org.luwrain.core` - core contracts and implementation.
- `org.luwrain.core.events` - input and system event classes.
- `org.luwrain.core.events.resp` - event response implementations.
- `org.luwrain.core.queries` - area query classes.
- `org.luwrain.core.listening` - continuous reading/listening support.
- `org.luwrain.core.sound` - sound icon and background sound management.
- `org.luwrain.core.speech` - speech text preprocessing and event response speech.
- `org.luwrain.core.roles` - role marker interfaces.
- `org.luwrain.core.util` - startup and profile helpers.

The main entry point is `org.luwrain.core.LauncherImpl`, which implements a launcher interface, parses command-line arguments, prepares directories, and starts the core.

## 2. Startup

### 2.1 LauncherImpl

`LauncherImpl` implements a launcher interface and provides the static `launch(String[] args)` method.

Behavior:

- Parses arguments with `Args.parse(args)`.
- Determines the application directory, data directory, user home directory, and user data directory.
- If `--print-dirs` is present, prints those directories and returns.
- Otherwise creates `Launch` and calls `run()`, then calls `System.exit` with the returned code.

Windows-specific behavior:

- `WIN_APP_DATA` is read from the `APPDATA` environment variable.
- `WIN_USER_PROFILE` is read from the `USERPROFILE` environment variable.
- The Windows user data directory name is `Luwrain`.
- On non-Windows systems, the user data directory is `~/.local/luwrain/default`.

### 2.2 Launch

`Launch` is a package-private class that builds the `Config` object and starts `Core`.

Constructor:

- Accepts parsed arguments and the resolved directories.
- Sets `appDir`, `dataDir`, `userDataDir`, `userHomeDir`.
- Sets `jsDir` to `appDir/js`.
- Sets `packsDir` to `userDataDir/packs`.
- Sets `userVarDir` to `userDataDir/var`.
- Sets `soundsDir` to `dataDir/sounds`.
- Logs Java version and vendor.
- Calls `new JniLoader().autoload(...)`.
- Rejects an empty language by calling `System.exit(1)`.
- Stores the current context class loader as the core class loader.

`run()`:

- Opens a `Configs` instance rooted at `userDataDir/conf`.
- If `--conf-keys` is present, prints sorted configuration keys and returns 0.
- If `--delete-conf-key` is present, deletes that key and returns 0 or 1.
- Calls `initOs()`.
- Calls `initInteraction()`.
- Calls `initTimeZone()`.
- Constructs and runs `Core`.
- Closes the interaction in a `finally` block.
- Catches all throwables, logs them as fatal, prints a fatal message to stderr, and returns 1.

`initOs()`:

- Loads `OperatingSystem` implementations through `ServiceLoader`.
- If more than one is found, requires the `--os` argument to choose one by class name or simple class name.
- Calls `os.init(null)`.
- Throws if no OS instance or initialization fails.

`initInteraction()`:

- Loads `Interaction` implementations through `ServiceLoader`.
- Requires exactly one implementation.
- Loads `Interaction.Params` from configuration, creates and saves defaults if absent.
- Calls `interaction.init(params, os)`.

`initTimeZone()`:

- Loads `org.luwrain.io.json.CommonSettings`.
- If a time zone is configured, sets the JVM default time zone.

### 2.3 Standalone

`Standalone` detects standalone mode by checking whether a file named `standalone` exists and is a regular file.

It resolves the data directory:

- On Windows with `APPDATA`, uses `APPDATA/<winDataDirName>`.
- On Windows with `USERPROFILE`, uses `USERPROFILE/Local Settings/Application Data/<winDataDirName>`.
- On Unix, uses `user.home/.<unixDataDirName>`.

### 2.4 JniLoader

`JniLoader` loads native libraries from resources.

- Path pattern: `org/luwrain/jni/<os.name>/<sun.arch.data.model>/`.
- Autoload reads `autoload.txt` from that resource path and loads each listed library.
- `load` copies the resource to a temporary file, calls `System.load`, and deletes the file on exit.
- `loadByShortName` first tries `System.loadLibrary`, then falls back to platform naming:
  - Linux: `lib<name>.so`
  - Windows: `<name>.dll`
- All logging is log4j.

## 3. Configuration

### 3.1 Config

`Config` is a Lombok `@Data` `@NoArgsConstructor` class.

Fields:

- `File appDir`
- `File dataDir`
- `File userHomeDir`
- `File userDataDir`
- `File configsDir`
- `File jsDir`
- `File packsDir`
- `File soundsDir`
- `File userVarDir`
- `String lang`
- `Args args`
- `Configs configs`
- `ClassLoader coreClassLoader`
- `Interaction interaction`
- `OperatingSystem operatingSystem`

### 3.2 Args

`Args` is a JCommander-based argument holder.

Supported options:

- `-s`, `--speech` - preferred speech engine.
- `--speech-param` - speech engine parameters, variable arity.
- `--def-speech` - default speech engine.
- `--def-speech-param` - default speech engine parameters.
- `--lang` - preferred UI language.
- `--os` - preferred operating system interface.
- `--app-dir` - distribution directory.
- `--std-keys` - use standard global key layout.
- `--print-dirs` - print directories and exit.
- `--conf-keys` - print configuration keys and exit.
- `--delete-conf-key` - delete a configuration key.
- `-h`, `--help` - print help and exit.

### 3.3 CmdLine

`CmdLine` is a small command-line helper:

- `used(String option)` checks whether an exact option is present.
- `getFirstArg(String prefix)` returns the first value after a prefix.
- `getArgs(String prefix)` returns all values after a prefix.

### 3.4 Configs

`Configs` implements `AutoCloseable`.

- Stores configuration objects in an H2 MVStore file named `configs.mvdb` in the configuration directory.
- Uses Gson for JSON serialization.
- The MVStore map is named `main`.
- Public methods are synchronized.
- `getKeys()` returns map keys.
- `load(Class)` deserializes by class name, or returns null.
- `save(Object)` serializes under the object's class name.
- `delete(Class)` and `delete(String)` remove entries.
- `update(Class, ConfigUpdate)` loads or creates an instance, applies the callback, and saves.
- `close()` closes the MVStore.

Known issue:

- `update` currently uses the deprecated `Class.newInstance()`.

### 3.5 ConfigUpdate

`ConfigUpdate<C>` is a single-method interface:

- `void update(C conf)`

### 3.6 Settings

`Settings` is a legacy constants-and-interfaces holder.

It declares path constants:

- `UI_PATH`, `HELP_SECTIONS_PATH`, `NETWORK_PATH`, `DATETIME_PATH`, `FILE_TYPES_APP_INFO_PATH`, `FILE_TYPES_PATH`, `GLOBAL_KEYS_PATH`, `SPEECH_PATH`, `BRAILLE_PATH`, `CURRENT_SOUND_SCHEME_PATH`, `INTERACTION_PARAMS_PATH`, `I18N_PATH`, `PERSONAL_INFO_PATH`, `BACKGROUND_SOUNDS_PATH`, `DESKTOP_UNIREFS_PATH`.

Nested interfaces:

- `PersonalInfo`
- `Network`
- `DateTime`
- `I18n`
- `InteractionParams`
- `HotKey`
- `MainMenuSection`
- `BackgroundSounds`
- `SoundScheme`
- `Braille`
- `SpeechParams`

These are largely legacy property-style interfaces.

### 3.7 Registry

`Registry` is an interface for hierarchical string/integer/boolean settings.

Constants:

- `INVALID`, `INTEGER`, `STRING`, `BOOLEAN`.

Methods include directory and value manipulation plus static helpers `join` and `nextFreeNum`.

## 4. Core abstractions

### 4.1 Lines

`Lines` is the basic visual representation contract:

- `int getLineCount()`
- `String getLine(int index)`

### 4.2 HotPoint

`HotPoint` declares a focused point inside an area:

- `int getHotPointX()`
- `int getHotPointY()`

### 4.3 HotPointControl

`HotPointControl` extends `HotPoint` and adds mutable control:

- `void beginHotPointTrans()`
- `void endHotPointTrans()`
- `int getHotPointX()`
- `void setHotPointX(int value)`
- `int getHotPointY()`
- `void setHotPointY(int value)`

### 4.4 MarkedLines

`MarkedLines` extends `Lines`:

- `LineMarks getLineMarks(int index)`

### 4.5 LineMarks

`LineMarks` describes marks associated with a line:

- `Mark[] getMarks()`
- `Mark[] findAtPos(int pos)`
- `LineMarks filter(Predicate<Mark> cond)`
- `void transform(Function<Mark, Mark> transformation)`

Nested `MarkObject` is an empty marker interface.

Nested `Mark`:

- `Type getType()` where `Type` is `WEAK` or `EXPANDABLE`.
- `int getPosFrom()`
- `int getPosTo()`
- `MarkObject getMarkObject()`
- `Mark repos(int newPosFrom, int newPosTo)`

### 4.6 MutableLines

`MutableLines` extends `Lines` and adds:

- `void update(Updating updating)`
- `String[] getLinesAsArray()`
- `List<String> getLines()`
- `void setLines(String[] lines)`
- `boolean add(String line)`
- `void add(int index, String line)`
- `void removeLine(int index)`
- `void setLine(int index, String line)`
- `void clear()`

Nested `Updating` has `void update(MutableLines lines)`.

### 4.7 MutableMarkedLines

`MutableMarkedLines` extends `MarkedLines` and `MutableLines`:

- `void setLineMarks(int index, LineMarks lineMarks)`

### 4.8 Area

`Area` extends `Lines` and `HotPoint`.

Methods:

- `String getAreaName()`
- `int getHotPointX()`
- `int getHotPointY()`
- `boolean onInputEvent(InputEvent event)`
- `boolean onSystemEvent(SystemEvent event)`
- `boolean onAreaQuery(AreaQuery areaQuery)`
- `Action[] getAreaActions()`

Important rules documented in the interface:

- An area never knows whether it is visible; it should expect to always be visible.
- An area never knows whether it is active; it should expect to always be active.
- Areas cannot be nested or composite.
- An area can appear on the screen only through a single window. Different windows require different areas.
- An empty area consists of one empty line.
- An area may request how many lines should be visible but never knows exactly which lines are visible.
- The real line length on screen is unknown because tab expansion is unknown.

### 4.9 Action

`Action` is a final immutable descriptor:

- `String name`
- `String title`
- `InputEvent inputEvent` - may be null.

Constructors:

- `Action(String name, String title)`
- `Action(String name, String title, InputEvent event)`

Both name and title must be non-null and non-empty.

### 4.10 AreaScriptAttr

`AreaScriptAttr` is an interface with:

- `MapScriptObject getAreaScriptAttr()`

It is used for script access to area attributes.

## 5. Application model

### 5.1 Application

`Application` is the top-level interface:

- `void onAppClose()`
- `String getAppName()`
- `AreaLayout getAreaLayout()`
- `InitResult onLaunchApp(Luwrain luwrain)`

An application instance is created with only preliminary initialization. The main initialization happens in `onLaunchApp`.

### 5.2 MonoApp

`MonoApp` extends `Application`.

Nested enum `Result`:

- `DO_NOTHING`
- `SECOND_INSTANCE_PERMITTED`
- `BRING_FOREGROUND`

Method:

- `Result onMonoAppSecondInstance(Application app)`

### 5.3 Desktop

`Desktop` is a marker interface extending `Application`.

### 5.4 AreaLayout

`AreaLayout` describes how up to three areas are arranged.

Nested enum `Type`:

- `SINGLE`
- `LEFT_RIGHT`
- `TOP_BOTTOM`
- `LEFT_TOP_BOTTOM`
- `LEFT_RIGHT_BOTTOM`

Public static constants mirror the enum values.

Fields:

- `Type layoutType`
- `Area area1`
- `Area area2`
- `Area area3`

Constructors:

- `AreaLayout(Area area)` for `SINGLE`.
- `AreaLayout(Type, Area, Area)` for two-area layouts.
- `AreaLayout(Type, Area, Area, Area)` for three-area layouts.
- `AreaLayout(Type, Area[])` validates the required array length.

Methods:

- `isValid()` checks that all required area references are present.
- `getAreas()` returns the areas in layout order.
- `getDefaultArea()` returns `area1`.
- `hasArea(Area)` checks membership.
- `getNextArea(Area)` returns the next area cyclically.
- `getPrevArea(Area)` returns the previous area cyclically.

Known issue: `hasArea` handles `SINGLE`, `LEFT_TOP_BOTTOM`, and `LEFT_RIGHT_BOTTOM`, but does not handle `LEFT_RIGHT` or `TOP_BOTTOM`, where it returns false.

### 5.5 AreaLayoutHelper

`AreaLayoutHelper` helps applications manage a basic layout plus an optional additional area and an optional temporary layout.

Nested enum `Position`:

- `LEFT`, `RIGHT`, `TOP`, `BOTTOM`

Nested interface `UpdateNotification`:

- `void onLayoutUpdate()`

Methods allow setting a basic area or layout, opening and closing an additional area, opening and closing a temporary layout, and obtaining the effective layout.

Static helpers:

- `activateNextArea(Luwrain, AreaLayout, Area)`
- `activatePrevArea(Luwrain, AreaLayout, Area)`

### 5.6 AreaLayoutSwitch

`AreaLayoutSwitch` keeps an ordered list of layouts and switches between them:

- `int getCurrentIndex()`
- `void add(AreaLayout layout)`
- `boolean show(int index)`
- `AreaLayout getCurrentLayout()`

## 6. Popups and window structure

### 6.1 Popup

`Popup` extends `Area`.

Nested enums:

- `Flags` - `NO_MULTIPLE_COPIES`
- `Position` - `TOP`, `BOTTOM`, `LEFT`, `RIGHT`

Methods:

- `boolean isPopupActive()`
- `Luwrain getLuwrainObject()`
- `Set<Flags> getPopupFlags()`

Popups initiate a nested event loop.

### 6.2 OpenedPopup

`OpenedPopup` records a currently open popup:

- `Application app` - may be null for a shell popup.
- `int index` - popup index within the owning `LaunchedAppPopups`.
- `Popup.Position position`
- `Base.PopupStopCondition stopCondition`
- `Set<Popup.Flags> flags`

### 6.3 LaunchedAppPopups

`LaunchedAppPopups` manages popup wrappings for one application or the shell.

- `List<OpenedArea> popupWrappings`
- `int addPopup(Area popup)` returns the new popup index.
- `void closeLastPopup()`
- `Area getNativeAreaOfPopup(int index)`
- `Area getFrontAreaOfPopup(int index)`
- `Area getCorrespondingFrontArea(Area area)`
- `OpenedArea getAreaWrapping(Area area)`
- `void sendBroadcastEvent(SystemEvent event)`

### 6.4 OpenedArea

`OpenedArea` is a wrapper around a natural area.

Fields:

- `Area area`
- `Area wrapper` - initially null; may be a review or security wrapper.

Methods:

- `boolean hasArea(Area area)` returns true if the argument is the natural area or the current wrapper.
- `Area getFrontArea()` returns the wrapper if set, otherwise the natural area.
- `void disableAreaWrapper()` clears the wrapper.

`OpenedArea` implements `AreaWrapperFactory.Disabling`.

### 6.5 AreaWrapperFactory

`AreaWrapperFactory` is an interface for creating area wrappers.

Nested `Disabling`:

- `void disableAreaWrapper()`

Method:

- `Area createAreaWrapper(Area area, Disabling disabling)`

### 6.6 Tile

`Tile` represents a window cell in the tiling system.

Fields:

- `Application app` - may be null.
- `Area area`
- `boolean popup`
- `Popup.Position popupPos`
- `int x`, `int y`, `int width`, `int height` - geometry including title bar.
- `int scrolledVert`, `int scrolledHoriz`

Constructors:

- `Tile(Application, Area)` for a regular area.
- `Tile(Application, Area, Popup.Position)` for a popup.

Methods:

- `markInvisible()` sets geometry to zero.
- `isVisible()`
- `valid()` currently aliases `isVisible()`.

### 6.7 Tiles

`Tiles` is a binary tree of window nodes.

Nested classes:

- `Orientation` - `HORIZ`, `VERT`.
- `Node` - abstract base.
- `CompositeNode` - internal node with orientation and two children.
- `LeafNode` - leaf holding a `Tile`.

Layout construction methods:

- `createSingle`
- `createLeftRight`
- `createTopBottom`
- `createLeftTopBottom`
- `createLeftRightBottom`
- `createHorizontally`
- `createVertically`

Popup addition methods:

- `addTop`
- `addBottom`
- `addLeftSide`
- `addRightSide`

Other methods:

- `replace`
- `clear`
- `getObjects` returns all leaf tiles.
- `enumerate` visits leaves.
- `countLeaves`
- `getRoot`, `isLeaf`, `getLeafCount`, `getBranch1`, `getBranch2`, `getOrientation`, `getLeafObject`

### 6.8 TileVisitor

`TileVisitor` is a package-private interface:

- `void onTile(Object obj)`

### 6.9 WindowManager

`WindowManager` draws tiles using the `Interaction` object.

Responsibilities:

- Maintains `visibleObjs`, the array of currently visible tiles.
- `redraw()` recalculates geometry and draws all windows.
- `redrawArea(Area)` redraws a single visible area if it is already on screen.
- `getAreaVisibleHeight(Area)` and `getAreaVisibleWidth(Area)` return `-1` when the area is not visible.
- `calculateGeom` reserves the top line and bottom line for notifications and messages.
- `calculateGeomImpl` recursively splits space between leaves, drawing horizontal or vertical splitter lines.
- `calculateGeomWithPopup` handles popup placement and sizes popups based on line count and maximum line width.
- `calculateScrolling` scrolls based on the hot point.
- `drawWindow` draws the area title and visible lines, and sets the visual hot point.

Known issues:

- The top and bottom reservation comments contain FIXMEs.
- `getAreaVisibleWidth` checks `win.height <= 1` even though it computes width; this is suspicious.
- `MAX_TOP_BOTTOM_POPUP_HEIGHT` is 7.

### 6.10 TilesManager

`TilesManager` manages which area is currently active and whether a popup is active.

Fields:

- `AppManager apps`
- `boolean activePopup`

Methods:

- `setPopupActive()`
- `updatePopupState()`
- `getActiveArea()`
- `isPopupActive()`
- `activateNextArea()`
- `getWindows()` builds the `Tiles` tree for the active app plus the top popup if open.
- `isPopupOpened()`
- `constructLayoutOfApp(Application)`

A popup is considered opened only when its owning app is active, except environment popups whose owner is null.

## 7. The Luwrain facade

### 7.1 Luwrain

`Luwrain` is the main facade for applications and extensions. It extends `PropertiesBase` and `HookContainer`.

A separate instance is created for every application and every extension. It must be kept confidential. Extensions and the applications they launch receive different instances.

Constants:

- `PATH_SYS_DATA_DIR = "SYS_DATA_DIR"`
- `PATH_SYS_JS_DIR = "SYS_JS_DIR"`
- `PROP_DIR_DATA = "luwrain.dir.data"`
- `PROP_DIR_JS = "luwrain.dir.js"`
- `PROP_DIR_USERHOME = "luwrain.dir.userhome"`
- `PROP_DIR_SOUNDS = "luwrain.dir.sounds"`

Enums:

- `AnnouncementType` - `ALERT`, `CHAT`, `REGULAR`
- `MessageType` - `ALERT`, `ANNOUNCEMENT`, `DONE`, `ERROR`, `NONE`, `OK`, `REGULAR`, `UNAVAILABLE`
- `AreaTextType` - `REGION`, `WORD`, `LINE`, `SENTENCE`, `URL`
- `SpeakableTextType` - `NONE`, `NATURAL`, `PROGRAMMING`
- `AreaAttr` - `DIRECTORY`, `UNIREF`, `URL`, `UNIREF_UNDER_HOT_POINT`, `URL_UNDER_HOT_POINT`
- `JobFlags` - `TRACKING`

Methods are documented individually in `Luwrain.java` and cover configuration, paths, areas, speech, sounds, events, commands, jobs, scripts, popups, and extension object registration.

### 7.2 PropertiesBase

`PropertiesBase` is now a deprecated empty marker interface.

Previously it declared `getProperty(String)` and `getFileProperty(String)`. These were removed as a deprecated approach. `Luwrain.getPath` and `Luwrain.getString` are the replacements.

`PropertiesBase` is retained only because `OperatingSystem.init(PropertiesBase)` uses it.

### 7.3 HookContainer

`HookContainer` declares the hook-running contract:

- `boolean runHooks(String hookName, HookRunner runner)`

Nested:

- `enum HookResult` - `CONTINUE`, `BREAK`
- `interface Hook` - `Object run(Object[] args)`
- `interface HookRunner` - `HookResult runHook(Hook hook)`

### 7.4 LuwrainImpl

`LuwrainImpl` is the package-private implementation of `Luwrain`.

It holds one `Core` reference and delegates most operations.

Notable behavior:

- `saveConf`, `loadConf`, `updateConf` delegate to `core.configs`.
- `getDir("~")` returns the user home directory.
- `getDir("var:...")` creates and returns a directory under `userVarDir`.
- `getActiveAreaText` requires the main core thread and uses `AreaText`.
- `getActiveAreaAttr` asks the active area using the appropriate query.
- `announcement` runs the `ANNOUNCEMENT` hook chain on the UI thread.
- `sendBroadcastEvent` and `sendInputEvent` enqueue events.
- `getAppDataDir` creates `userDataDir/appdata/<appName>`.
- `getPath` supports `"~"`, `PATH_SYS_DATA_DIR`, `PATH_SYS_JS_DIR`, and `var:`/`VAR:`.
- `getString` supports `static:`/`STATIC:`.
- `crash` launches the crash app.
- `message` writes braille text and delegates to `core.message`.
- `createInstance` iterates registered `ObjFactory` extensions.
- `createInstances` delegates to `extensions.load(Class)`.
- `findFetchers` filters `FileFetcher` extensions by `canHandleUrl`.
- `onAreaNewHotPoint`, `onAreaNewContent`, `onAreaNewName`, and `onAreaNewBackgroundSound` resolve the effective front area and redraw or update sound.
- `openFile` and `openFiles` delegate to `fileTypes.launch`.
- `openHelp` resolves a help section URL and launches `reader`.
- `popup` validates the popup Luwrain object and calls `core.popup`.
- `runCommand`, `newJob`, `runWorker` delegate to the appropriate manager.
- `speak` and `speakLetter` delegate to `core.speech`; space and tab become immediate hints.
- `setActiveArea` resolves the owning app and requests a layout update.
- `openUniRef`, `getUniRefInfo`, `openUrl` use the UniRef and hook subsystems.
- `runUiSafely` runs directly on the main core thread or enqueues otherwise.
- `runLaterSync` enqueues a callable event and waits; it now rejects being called from the main core thread to avoid deadlock.
- `executeBkg` starts a new thread and reports exceptions.
- `registerExtObj` is allowed only for the privileged system object.
- `loadSpeechChannel` delegates to `core.speech`.
- `getSpeakableText` delegates to i18n.
- `loadScript` delegates to `core.loadScript`.
- `createTempFile` delegates to `tempFiles`.

## 8. Base and the main event loop

### 8.1 Base

`Base` is an abstract class implementing `EventConsumer`.

Fields:

- `Config conf`
- `Args args`
- `Configs configs`
- `Luwrain luwrain` - the privileged system interface object.
- `HelpSections helpSects`
- `String lang`
- `Thread mainCoreThread`
- `InterfaceManager interfaces`
- `ExtensionsManager extensions`
- `ObjRegistry objRegistry`
- `TempFiles tempFiles`
- `CommandManager commands`
- `EventQueue eventQueue`
- `MainStopCondition mainStopCondition`
- `EventResponse eventResponse`
- `WorkersTracking workers`
- `JobsManager jobs`
- `I18nImpl i18n`
- `Speech speech`
- `SpeakingText speakingText`
- `BrailleImpl braille`
- `org.luwrain.core.sound.Manager soundManager`
- `FileTypes fileTypes`
- `Clipboard clipboard`
- `AnnouncementType announcement`

The constructor initializes these from `Config`.

Core thread helpers:

- `isMainCoreThread()`
- `mainCoreThreadOnly()` throws if not on the main core thread.

Event loop:

- `eventLoop(StopCondition)` repeatedly clears announcement and event response, picks an event, calls `onEvent`, marks the event processed, and either processes an event response or announces.

Logging is log4j only.

`MainStopCondition` is a stop condition with `stop()`.

`PopupStopCondition` combines a parent and a popup condition and can be cancelled.

### 8.2 EventConsumer

`EventConsumer` declares:

- `void enqueueEvent(org.luwrain.core.Event event)`

### 8.3 EventQueue

`EventQueue` is synchronized.

- Maximum length is 1024.
- `putEvent` drops events when full and logs a warning.
- `pickEvent` waits until an event is available.

### 8.4 Event

`Event` has:

- a volatile processed flag.
- a synchronization object.

Methods:

- `markAsProcessed()` is package-final and wakes waiting threads.
- `waitForBeProcessed()` blocks until processed and must not be called on the main core thread.

### 8.5 EventResponse

`EventResponse` is the response to a processed event.

Nested `Speech`:

- `void speak(String[] fragments)`
- `void speakLetter(char letter)`

Method:

- `void announce(Luwrain luwrain, EventResponse.Speech speech, CommonSettings sett)`

### 8.6 DefaultEventResponse

`DefaultEventResponse` provides static factory methods:

- `text(String)`
- `text(Sounds, String)`
- `letter(char)`
- `hint(Hint)`
- `hint(Hint, String)`
- `listItem(String)`
- `listItem(String, Suggestions)`
- `listItem(Sounds, String, Suggestions)`
- `treeItem(...)`

### 8.7 Areas

`Areas` extends `Base` and adds:

- `AppManager apps`
- `TilesManager tiles`
- `WindowManager windowManager`

Methods:

- `onNewAreasLayout()` updates popup state, redraws, and updates background sound.
- `updateBackgroundSound(Area)` queries the active area for a `BackgroundSoundQuery` and plays or stops the background sound.
- `getFrontAreaFor(Luwrain, Area)` resolves an area to its effective front area.

### 8.8 EventDispatching

`EventDispatching` extends `Areas`.

Fields:

- `GlobalKeys globalKeys`
- `Listening listening`
- `AtomicBoolean idleEventCancelling`

Methods:

- `onEvent` dispatches `RunnableEvent`, `CallableEvent`, `InputEvent`, and `SystemEvent`.
- `announce` announces the active app or area.
- `onInputEvent` translates input and processes hot keys, area actions, and area input.
- `installIdleEvent` enqueues an idle event after one second.
- `systemHotKey` handles global keys and special keys.
- `announceActiveApp` and `announceActiveArea`.
- Nested `RunnableEvent` and `CallableEvent` classes.

## 9. Core

`Core` extends `EventDispatching`.

Fields:

- `ClassLoader classLoader`
- `OperatingSystem os`
- `Interaction interaction`
- `Conversations conversations`
- `WavePlayers.Player wavePlayer`
- `UniRefProcManager uniRefProcs`
- `EventResponse.Speech eventResponseSpeech`
- `org.luwrain.player.Player player`
- `Application desktop`
- `volatile boolean wasInputEvents`
- `CommonSettings commonSett`

Constructor initializes the OS, interaction, conversations, and event response speech.

`run()`:

1. Calls `init()`.
2. Starts input event acceptance.
3. Redraws the window manager.
4. Starts workers.
5. Runs the `STARTUP` hook chain.
6. Runs the main event loop.
7. Finishes workers.
8. Plays shutdown sound.
9. Sleeps for 3000 milliseconds.
10. Stops input event acceptance.
11. Closes extensions.

`init()`:

- Loads extensions.
- Initializes objects.
- Loads core scripts.
- Initializes i18n.
- Initializes speech.
- Loads global keys.
- Loads file types.
- Loads the player.
- Loads the desktop.
- Loads or creates common settings.

`loadPlayer()`:

- Loads `org.luwrain.player.Factory` from extensions and `ServiceLoader`.
- Uses the first factory.
- Sets `player` to null if no factory or if creation fails.

`loadDesktop()`:

- Loads `Desktop` through `ServiceLoader`.
- Picks the first one.
- Calls `onLaunchApp` with a new Luwrain object.
- Registers it with `AppManager.setDesktopApp`.
- Throws if no desktop or desktop initialization fails.

Application lifecycle:

- `launchApp(String shortcutName, String[] args)` looks up the shortcut in `ObjRegistry`, prepares the application instances, and launches each one.
- `launchApp(Application app)` checks `MonoApp` behavior, requests a Luwrain object, calls `onLaunchApp`, validates the `InitResult`, and registers the app with `AppManager`.
- `launchAppCrash` handles crash applications.
- `closeApp(Luwrain)` closes the application, or quits when the desktop is closed.

Popups:

- `popup(Application, Area, Position, StopCondition, Set<Popup.Flags>)` adds a popup, runs a nested event loop, then closes the popup.

Other methods:

- `message` draws text on the last screen line, optionally plays a sound, and speaks.
- `fontSizeInc` and `fontSizeDec`.
- `runCommand`.
- `startAreaListening` and `stopAreaListening`.
- `getAreaVisibleHeightIface`, `getAreaVisibleWidthIface`, `getScreenWidthIface`, `getScreenHeightIface`.
- `onSwitchNextAppCommand` and `onSwitchNextAreaCommand`.

Known issues:

- `startAreaListening` currently sets `this.listening = null` before calling `listening.start()`, which would cause a null dereference. This area is unfinished.
- Some error messages in `launchApp` are hardcoded in Russian.
- The `initResult` check order in `launchApp(Application)` dereferences `initResult` before checking for null.

## 10. Application management

### 10.1 AppManager

`AppManager` tracks launched applications, the desktop, and popups.

Fields:

- `LaunchedApp desktopApp`
- `ArrayList<LaunchedApp> apps`
- `int activeAppIndex`
- `LaunchedAppPopups shell`
- `List<OpenedPopup> popups`

Methods:

- `setDesktopApp`
- `getLaunchedApps`
- `setActiveApp`
- `isActiveApp`
- `getActiveApp`
- `newApp`
- `removeApp`
- `switchNextApp`
- `updateAppAreaLayout`
- `setActiveAreaForApp`
- `getFrontActiveAreaForActiveApp`
- `addNewPopup`
- `closeLastPopup`
- `isLastPopupDiscontinued`
- `hasAnyPopup`
- `hasPopupOfApp`
- `getAppOfLastPopup`
- `getFrontAreaOfTopPopup`
- `getFrontAreaLayout`
- `isAppLaunched`
- `getCorrespondingEffectiveArea` overloads
- `getAreaWrapping`
- `setAreaWrapper`
- `getPositionOfTopPopup`
- `onNewPopupOpening`
- `sendBroadcastEvent`

The desktop is considered active when no regular application is active.

### 10.2 LaunchedApp

`LaunchedApp` extends `LaunchedAppPopups`.

Fields:

- `Application app`
- `Application activeAppBeforeLaunch`
- `AreaLayout.Type layoutType`
- `Area[] areas`
- `OpenedArea[] areaWrappings`
- `int activeAreaIndex`

Methods:

- `init()` validates the initial layout and creates wrappings.
- `refreshAreaLayout()` preserves the previously active area if possible.
- `removeReviewWrappers()`
- `setActiveArea(Area)`
- `getFrontActiveArea()`
- `getCorrespondingFrontArea(Area)`
- `getAreaWrapping(Area)`
- `getFrontAreaLayout()`
- `sendBroadcastEvent(SystemEvent)`

## 11. Commands

### 11.1 Command

`Command` is a context-independent named action:

- `String getName()`
- `void onCommand(Luwrain luwrain)`

### 11.2 CommandManager

`CommandManager` stores commands in a `HashMap<String, Entry>`.

- `add` rejects empty or duplicate names.
- `run` calls `onCommand` and invokes `luwrain.crash` on exceptions.
- `getCommandNames` returns sorted names.
- `deleteByInstance` removes all commands associated with a Luwrain object.

Nested `Entry` holds `luwrain`, `name`, and `command`.

### 11.3 DefaultCommand

`DefaultCommand` is an abstract convenience class:

- `DefaultCommand(String name)` validates and trims the name.
- `onCommand` delegates to `onCommandImpl` and calls `luwrain.crash` on throwables.
- Abstract method: `void onCommandImpl(Luwrain luwrain) throws Throwable`.

### 11.4 SimpleShortcutCommand

`SimpleShortcutCommand` implements `Command`:

- Holds `cmdName` and `shortcutName`.
- `getName()` returns the command name.
- `onCommand` calls `luwrain.launchApp(shortcutName)`.

### 11.5 Commands

`Commands` is a package-private factory of built-in commands.

Built-in commands include:

- `main-menu`
- `search`
- `ok`
- `cancel`
- `close`
- `gc`
- `save`
- `open`
- `announce`
- `refresh`
- `announce-line`
- `region-point`
- `copy`
- `copy-all`
- `cut`
- `clear-region`
- `paste`
- `clear`
- `help`
- `switch-next-app`
- `switch-next-area`
- `font-size-inc`
- `font-size-dec`
- `jobs`
- `calendar`
- `calc`
- `console`
- `context-menu`
- `copy-uri-area`
- `copy-uri-hot-point`
- `copy-url-area`
- `copy-url-hot-point`
- `speech-pitch-inc`
- `speech-pitch-dec`
- `speech-speed-inc`
- `speech-speed-dec`
- `listen`
- `say-current-word`
- `properties`
- `run`

Non-standalone commands include `control-panel`.

Many commands have hardcoded Russian messages and FIXME comments.

## 12. Shortcuts

### 12.1 Shortcut

`Shortcut` extends `ExtensionObject`.

Nested enum `Flags`:

- `MULTIPLE_ARGS`
- `URL_ARGS`

Methods:

- `Application[] prepareApp(String[] args)`
- `Set<Flags> getShortcutFlags()`
- `String[] getFileExtensions()`

### 12.2 DefaultShortcut

`DefaultShortcut` implements `Shortcut`:

- Holds `shortcutName`, `appClass`, `flags`, and `fileExtensions`.
- `prepareApp` creates a new instance using the no-argument constructor.
- Returns an empty array on failure and logs the error.

### 12.3 SingleArgShortcut

`SingleArgShortcut` implements `Shortcut`:

- Holds `shortcutName` and `appClass`.
- `prepareApp` requires at least one argument and creates the app using a `String` constructor.
- Returns an empty array on failure.

## 13. Extensions and object registry

### 13.1 Extension

`Extension` is the native extension interface:

- `String init(Luwrain luwrain)`
- `Command[] getCommands(Luwrain luwrain)`
- `ExtensionObject[] getExtObjects(Luwrain luwrain)`
- `void i18nExtension(Luwrain luwrain, I18nExtension i18nExt)`
- `Factory[] getControlPanelFactories(Luwrain luwrain)`
- `UniRefProc[] getUniRefProcs(Luwrain luwrain)`
- `void close()`

### 13.2 ExtensionObject

`ExtensionObject` is the base extension object interface:

- `String getExtObjName()`

### 13.3 EmptyExtension

`EmptyExtension` provides no-op implementations of `Extension`.

### 13.4 ExtensionsManager

`ExtensionsManager` implements `AutoCloseable`.

Nested `Entry`:

- `Extension ext`
- `Luwrain luwrain`
- `String id` - a random UUID.
- `ExtensionObject[] extObjects`

Fields:

- `Base base`
- `InterfaceManager interfaces`
- `List<Entry> extensions`

Methods:

- `load(InterfaceRequest, ClassLoader)` loads native extensions through `ServiceLoader`.
- `load(Class)` loads service instances of a class.
- `loadFromExtensions(Class)` collects extension objects assignable to a class.
- `close()` closes all extensions and releases interfaces.
- `getLoadedExtObjects(Class)` returns matching loaded extension objects.
- `runHooks(String, HookRunner)` runs hooks through extensions implementing `HookContainer`.
- `getScriptFiles(String)` finds JavaScript extension files by component name prefix.

Nested `InterfaceRequest`:

- `Luwrain getInterfaceObj(Extension ext)`

Known issue: `close()` sets `extensions = null`, which can cause later null dereferences if the manager is used after close.

### 13.5 InterfaceManager

`InterfaceManager` tracks associations between objects and their Luwrain instances.

Fields:

- `Core core`
- `List<Entry> entries`
- `Luwrain systemObj`

Methods:

- `requestNew(Application)`
- `requestNew(Extension)`
- `findApp(Luwrain)`
- `findExt(Luwrain)`
- `release(Luwrain)`
- `forPopupsWithoutApp(Luwrain)`

`forPopupsWithoutApp` returns true for the system object or an extension object.

### 13.6 ObjRegistry

`ObjRegistry` stores named extension objects.

Maps:

- `shortcuts` - name to `Shortcut`.
- `workers` - name to `Worker`.
- `propsProviders` - name to `PropertiesProvider`.

Methods:

- `add(Extension, ExtensionObject)` registers an object by its extension object name if the type is known and the name is not already used.
- `deleteByExt(Extension)` removes entries belonging to an extension.
- `getShortcut`, `getShortcutNames`
- `getWorkers`
- `getPropertiesProviders`
- `takeObjects(Extension, ExtensionObject[])`
- static `issueResultingMessage`

### 13.7 ObjFactory

`ObjFactory` extends `ExtensionObject`:

- `Object newObject(String name)`

### 13.8 SimpleObjFactory

`SimpleObjFactory` implements `ObjFactory`:

- Holds `extName`, `className`, and a `Supplier<Object>`.
- `newObject` returns the supplier result only when the requested class name matches.

### 13.9 Starter and DefaultStarter

`Starter` extends `ExtensionObject`:

- `StarterCategory getCategory()`
- `java.net.URI getUri()`

`DefaultStarter` implements `Starter` and holds a name, category, and URI.

### 13.10 Worker

`Worker` extends `Runnable` and `ExtensionObject`:

- `int getFirstLaunchDelay()`
- `int getLaunchPeriod()`

### 13.11 WorkersTracking

`WorkersTracking` schedules workers.

- `runExplicitly(String)` starts a named worker immediately if not already running.
- `doWork(Worker[])` starts a scheduler thread that launches workers according to their delays and periods.
- `finish()` stops the scheduler.

Each worker is wrapped in a `FutureTask`.

### 13.12 FileFetcher

`FileFetcher` extends `ExtensionObject`:

- `boolean canHandleUrl(String url)`
- `Set<Flags> getFlags()`
- `Fetching fetchUrl(String url, String destDir, String destFileName)`

Nested `Flags` - `RESUMABLE`, `SPECIFIC`.

Nested `Status` - `RUNNING`, `COMPLETED`, `CANCELLED`.

Nested `Fetching`:

- `float getProgress()`
- `boolean isCompleted()`
- `String getDestinationFile()`
- `String getSourceUrl()`

Nested `Listener`:

- `void onFetchingStatus(Fetching, Status, float)`

## 14. Jobs

### 14.1 Job

`Job` interface:

Constants:

- `EXIT_CODE_OK = 0`
- `EXIT_CODE_INVALID = -1`
- `EXIT_CODE_INTERRUPTED = -2`

Nested enum `Status` - `RUNNING`, `FINISHED`.

Methods:

- `String getInstanceName()`
- `Status getStatus()`
- `int getExitCode()`
- `boolean isFinishedSuccessfully()`
- `List<String> getInfo(String infoType)`
- `void stop()`

Nested `Listener`:

- `void onStatusChange(Job job)`
- `void onInfoChange(Job job, String infoType, List<String> value)`

### 14.2 JobLauncher

`JobLauncher` extends `ExtensionObject`.

Nested enum `Flags` - `WITH_SHORTCUT`, `INTERACTIVE_SHORTCUT`.

Nested enum `Status` - `RUNNING`, `FINISHED`.

Methods:

- `Job launch(Job.Listener listener, String[] args, String dir)`
- `Set<Flags> getJobFlags()`

### 14.3 JobsManager

`JobsManager` manages running jobs.

- `run(String name, String[] args, String dir, Job.Listener listener)` finds a `JobLauncher` by extension object name and launches a job.
- It wraps the real job in a public inner `Entry` class that implements both `Job` and `Job.Listener`.
- `Entry` caches `info` values.
- `onStatusChange` forwards to the wrapped listener and calls `onFinish`.
- `onFinish` currently has its notification logic commented out.

### 14.4 EmptyJob

`EmptyJob` is a basic `Job` implementation:

- Supports setting info and stopping with an exit code.
- `stop()` without arguments currently does nothing.

### 14.5 EmptyJobListener

`EmptyJobListener` is a no-op `Job.Listener`.

### 14.6 ErrorJobInstance

`ErrorJobInstance` is a finished job representing an error:

- Always returns status `FINISHED`.
- Exit code is 1.
- `isFinishedSuccessfully()` returns false.
- Provides the error message as `main` info.

## 15. Area queries

### 15.1 AreaQuery

`AreaQuery` extends `Event`.

Query code constants:

- `UNIREF_AREA = 1`
- `UNIREF_HOT_POINT = 2`
- `URL_AREA = 3`
- `URL_HOT_POINT = 4`
- `CURRENT_DIR = 5`
- `BEGIN_LISTENING = 6`
- `BACKGROUND_SOUND = 7`
- `REGION_TEXT = 8`

Methods:

- `int getQueryCode()`
- `abstract Object getAnswer()`
- `boolean hasAnswer()`
- protected `answerTaken()` and `secondAnswerCheck()`
- static `boolean ask(Area, AreaQuery)`

Known issue: `ask` requires both `onAreaQuery` to return true and `hasAnswer()` to be true.

### 15.2 Query classes

Query classes exist for:

- `CurrentDirQuery`
- `UniRefAreaQuery`
- `UniRefHotPointQuery`
- `UrlAreaQuery`
- `UrlHotPointQuery`
- `RegionTextQuery`
- `BackgroundSoundQuery`
- `BeginListeningQuery`

They are used by `LuwrainImpl.getActiveAreaAttr`, `AreaText`, `Areas.updateBackgroundSound`, and `listening.CompatArea`.

## 16. Events

### 16.1 Event base

`Event` is described in section 8.4.

### 16.2 InputEvent

`InputEvent` extends `Event`.

Nested enums:

- `Modifiers` - `ALT`, `SHIFT`, `CONTROL`
- `Special` - includes arrows, navigation keys, function keys, modifier keys, alternative arrow and edit keys.

Fields:

- `boolean isSpecial`
- `Special special`
- `char nonSpecialChar`
- `boolean shiftPressed`
- `boolean controlPressed`
- `boolean altPressed`

Many constructors exist for special keys, non-special characters, and explicit modifier states.

Methods:

- `equals(InputEvent)` compares logical key identity, including keyboard layout translation.
- `isSpecial()`, `getChar()`, `getSpecial()`
- `isModified()`
- `withShift()`, `withShiftOnly()`
- `withControl()`, `withControlOnly()`
- `withAlt()`, `withAltOnly()`
- `translateSpecial(String)`
- static keyboard layout accessors.

### 16.3 SystemEvent

`SystemEvent` represents system events.

It has nested `Type` and `Code`. Codes include `OK`, `CANCEL`, `CLOSE`, `SAVE`, `REFRESH`, `ANNOUNCE_LINE`, `REGION_POINT`, `CLIPBOARD_COPY`, `CLIPBOARD_COPY_ALL`, `CLIPBOARD_CUT`, `CLIPBOARD_PASTE`, `CLEAR`, `CLEAR_REGION`, `HELP`, `PROPERTIES`, `INTRODUCE`, `IDLE`, `FONT_SIZE_CHANGED`, and others.

`Type` is used by `EventDispatching.onEvent` to distinguish `REGULAR` and `BROADCAST`.

### 16.4 ActionEvent

`ActionEvent` is a system event wrapping an `Action`.

### 16.5 MoveHotPointEvent

`MoveHotPointEvent` requests moving the hot point.

### 16.6 UpdateEvent

`UpdateEvent` represents an update notification.

### 16.7 ListeningFinishedEvent

`ListeningFinishedEvent` is used by `listening.CompatArea` when listening finishes.

### 16.8 Event response implementations

Under `events.resp`:

- `Base`
- `TextResponse`
- `LetterResponse`
- `TreeItemResponse`
- `HintResponse`
- `ListItemResponse`

These implement `EventResponse` and are created through `DefaultEventResponse`.

## 17. Speech

### 17.1 Speech

`Speech` manages speech engines and the default channel.

Constants:

- `PITCH_HINT = -25`
- `PITCH_MESSAGE = -25`

Fields:

- `Args args`
- `Configs configs`
- `ExtensionsManager extensions`
- `Map<String, Engine> engines`
- `Channel defaultChannel`
- `int pitch = 50`
- `int rate = 50`

Methods:

- `init()` loads engines, reads command line or config engine settings, and loads the default channel.
- `loadChannel(String, String)` is currently stubbed and returns null.
- `speak`, `speakEventResponse`, `speakLetter`, `silence`.
- `getRate`, `setRate`, `getPitch`, `setPitch`.

Known issue: the public `loadChannel(String, String)` is unfinished and always returns null.

### 17.2 SpeakingText

`SpeakingText` preprocesses text before speaking.

- `processRegular(String)` runs the `luwrain.speech.text.regular` hook and replaces horizontal whitespace with spaces.
- `processEventResponse(String)` currently delegates to `processRegular`.

### 17.3 SpeakingHook

`SpeakingHook` implements `Luwrain.HookRunner` and allows hooks to replace the text being spoken.

### 17.4 EventResponseSpeech

`EventResponseSpeech` implements `EventResponse.Speech`.

- Joins multiple text parts with comma and space.
- Speaks letters using special character names when available.

## 18. Braille

### 18.1 Braille

`Braille` interface:

- `InitResult init(EventConsumer)`
- `String getDriverName()`
- `int getDisplayWidth()`
- `int getDisplayHeight()`
- `void writeText(String text)`

### 18.2 BrailleImpl

`BrailleImpl` wraps an optional `Braille` implementation.

- `init` loads braille configuration and initializes the driver if enabled.
- `textToSpeak` writes text to the braille display.
- `isActive`, `getDriver`, `getErrorMessage`, `getDisplayWidth`, `getDisplayHeight`.

Known issue: `BrailleImpl.init` is commented out in `Core.init`.

## 19. Sound

### 19.1 Sounds

`Sounds` enum contains system sound identifiers, including alert, announcement, blocked, copied, cut, deleted, done, error, inaccessible, popup, intro, list item, message, and many others.

### 19.2 BkgSounds

`BkgSounds` enum:

- `FETCHING`
- `POPUP`
- `PROGRESS`
- `WIFI`
- `PROPERTIES`
- `SEARCH`
- `STARTING`
- `MAIN_MENU`

### 19.3 sound.Manager

`org.luwrain.core.sound.Manager` manages icon sounds and background sounds.

- `playIcon(Sounds)` and `playIcon(File)`.
- `cancelIcon()`.
- `playBackground(BkgSounds)` and `playBackground(String)`.
- `stopBackground()`.
- `startingMode()` and `stopStartingMode()`.

Volume values are currently hardcoded FIXMEs.

### 19.4 sound.Icons

`Icons` plays icon sounds.

- Loads sounds from config or from classpath resources by converting enum names to `lowercase-with-dashes.wav`.
- Uses `WavePlayers.Simple` to play sound bytes.

### 19.5 sound.Config

`org.luwrain.core.sound.Config` holds maps:

- `Map<Sounds, String> icons`
- `Map<BkgSounds, String> bkg`

### 19.6 sound.BkgPlayer

`BkgPlayer` loops a background sound using a `MediaResourcePlayer`.

- Looks for a player supporting `audio/mpeg`.
- Uses log4j.

## 20. Media and clipboard

### 20.1 MediaResourcePlayer

`MediaResourcePlayer` extends `ExtensionObject`.

Nested:

- `Flags` - empty enum.
- `Result` with `Type` `OK` and `INACCESSIBLE_SOURCE`.
- `Listener` - `onPlayerTime`, `onPlayerFinish`, `onPlayerError`.
- `Params` - `playFromMsec`, `volume`, `flags`.
- `Instance` - `play`, `setVolume`, `stop`.

Method:

- `Instance newMediaResourcePlayer(Luwrain, Listener)`
- `String getSupportedMimeType()`

Known issue: `Result` constructor ignores the passed `Type` and always sets `OK`.

### 20.2 WavePlayers

`WavePlayers` contains Java Sound based players.

Nested `Simple` plays a file or input stream.

Nested `PlayerInstance` implements `MediaResourcePlayer.Instance` and plays a URL in a background thread.

Nested `Player` implements `MediaResourcePlayer` and supports `audio/vnd.wave`.

### 20.3 Clipboard

`Clipboard` implements `ClipboardOwner` and `Supplier<Object>`.

- Stores clipboard objects as `Obj` entries with Gson serialization.
- Can set single or multiple objects.
- `get()` restores objects.
- `getStrings()`, `getString(String)`, `isEmpty()`, `clear()`.
- Uses AWT system clipboard when no internal objects are set.

### 20.4 Suggestions

`Suggestions` enum:

- `CLICKABLE_LIST_ITEM`
- `LIST_ITEM`
- `POPUP_LIST_ITEM`

## 21. UniRef subsystem

### 21.1 UniRefInfo

`UniRefInfo` describes a universal reference.

Fields:

- `boolean available`
- `String value`
- `String type`
- `String addr`
- `String title`

Constructors:

- `UniRefInfo(String value)` for unavailable references.
- `UniRefInfo(String value, String type, String addr, String title)` for available references.

Methods include getters, `toString`, `equals`, `compareTo`, and static `makeValue(type, addr)`.

### 21.2 UniRefProc

`UniRefProc` interface:

- `String getUniRefType()`
- `UniRefInfo getUniRefInfo(String uniRef)`
- `boolean openUniRef(String uniRef, Luwrain luwrain)`

### 21.3 UniRefProcManager

`UniRefProcManager` stores UniRef processors by type.

- `add` rejects empty or duplicate types.
- `getInfo` returns `EMPTY` for empty refs, a static info for unknown types, or asks the registered processor.
- `open` asks the registered processor.

### 21.4 UniRefProcs

`UniRefProcs` provides standard UniRef processors.

Type constants:

- `TYPE_ALIAS = "alias"`
- `TYPE_COMMAND = "command"`
- `TYPE_EMPTY = "empty"`
- `TYPE_FILE = "file"`
- `TYPE_SECTION = "section"`
- `TYPE_STATIC = "static"`
- `TYPE_URL = "url"`

`createStandardUniRefProcs(Luwrain)` returns processors for file, url, static, section, empty, command, and alias.

### 21.5 UniRefUtils

`UniRefUtils` provides helpers:

- `makeUniRef`
- `make(String)`
- `make(File)`
- `make(URL)`
- `make(Luwrain, Object)`
- `make(Luwrain, Object[])`
- `defaultAnnouncement`
- `getDefaultAnnouncementText`
- `makeAlias`
- `isAlias`
- private alias delimiter helpers.

### 21.6 UriProc

`UriProc` is another URI-processing interface:

- `String getUriType()`
- `Instance process(URI, Luwrain)`

Nested `Instance`:

- `String getTitle()`
- `void announce()`
- `void activate()`

## 22. Listening

### 22.1 ListenableArea

`ListenableArea` interface:

- `ListeningInfo onListeningStart()`
- `void onListeningFinish(ListeningInfo)`

Nested `ListeningInfo` holds text, `posX`, and `posY`.

### 22.2 listening.Listening

`Listening` performs continuous reading.

- Constructor loads a listening speech channel from speech settings.
- `start()` handles `ListenableArea`, then `CompatArea`, then `PlainArea`.
- `cancel()` stops and closes the channel.
- `onFinish` advances listening.
- `speak` sends text to the channel and schedules continuation on the UI thread.

Known issue: `this.sett` is set to null and then dereferenced in the constructor.

### 22.3 listening.PlainArea

`PlainArea` implements `ListenableArea` for a regular `Area`.

It reads sentence by sentence from the current hot point, moving the hot point as it goes.

### 22.4 listening.CompatArea

`CompatArea` implements `ListenableArea` using `BeginListeningQuery` and `ListeningFinishedEvent`.

## 23. Search

`Search` implements `Area` and wraps another area to provide an incremental search mode.

- Tracks `hotPointX`, `hotPointY`, and `expression`.
- Handles arrow keys, escape, enter, tab, and character input.
- `onAreaQuery` answers `BACKGROUND_SOUND` with `BkgSounds.SEARCH`.
- Uses `MoveHotPointEvent` when accepting the result.
- Disables its wrapper when closing.

Known issues:

- Several strings are hardcoded in Russian.
- `announceCurrentLine` creates a new `LuwrainImpl(core)` directly, which is a FIXME.

## 24. File types and help

### 24.1 FileTypes

`FileTypes` maps file extensions to shortcut names.

- `load(Configs)` loads `org.luwrain.io.json.FileTypes`.
- `launch(Core, String[])` selects shortcuts for each file, groups files by shortcut, and launches the appropriate applications.
- `selectShortcuts` returns `commander` for directories, `notepad` for unknown or missing files, and the configured shortcut for known extensions.

Known issues:

- `takesMultiple` and `takesUrls` are hardcoded false.
- `runJob` is mostly commented out.

### 24.2 AreaText

`AreaText` extracts text fragments from an area.

- `getWord()` reads the word under the hot point.
- `getRegion()` uses `RegionTextQuery`.
- `LINE`, `SENTENCE`, and `URL` currently return null.

### 24.3 HelpSections

`HelpSections` loads help section URLs from configuration.

- `getSectionUrl(String)` returns null if not found.

### 24.4 TempFiles

`TempFiles` creates temporary files.

- Chooses the temporary directory from `$TMPDIR`, `java.io.tmpdir`, or `user.home`.
- Creates a `.luwrain-` temporary directory.
- `createTempFile(prefix)` creates a file inside that directory and marks it for deletion on exit.

## 25. Interaction and operating system

### 25.1 Interaction

`Interaction` is the low-level screen and input interface.

Nested `Color` and `Params`.

Methods:

- `init(Params, OperatingSystem)`
- `close()`
- `startInputEventsAccepting(EventConsumer)`
- `stopInputEventsAccepting()`
- `setDesirableFontSize(int)`
- `getFontSize()`
- `getWidthInCharacters()`
- `getHeightInCharacters()`
- drawing methods: `startDrawSession`, `clearRect`, `drawText`, `endDrawSession`
- `setHotPoint`
- `drawVerticalLine`, `drawHorizontalLine`
- `showGraphical(GraphicalMode)`

### 25.2 OperatingSystem

`OperatingSystem` interface:

- `InitResult init(PropertiesBase props)`
- `String escapeString(String style, String value)`
- `Braille getBraille()`
- `KeyboardHandler getCustomKeyboardHandler(String subsystem)`

## 26. Roles

### 26.1 roles.Role

`Role` is a marker interface for area roles.

### 26.2 roles.TextEditor

`TextEditor` is a role marker, presumably for editable text areas.

## 27. Utilities

### 27.1 util.Checks

`Checks` detects the UI language.

- Reads `--lang` command-line argument.
- Reads `LUWRAIN_LANG` environment variable.
- Falls back to the default locale.
- Supports `en`, `ru`, and `ro`.
- Uses log4j.

### 27.2 util.UserProfile

`UserProfile` prepares the user profile directory and registry data.

- Creates `var`, `extensions`, `properties`, and `sqlite` directories.
- Copies registry data from `registry.dat` and `registry.<lang>.dat`.

### 27.3 util.RegistryExtractor

`RegistryExtractor` parses registry data files.

- Recognizes `DIR ` and `FILE ` prefixes.
- Writes values into `strings.txt`, `integers.txt`, and `booleans.txt`.

## 28. Deprecated approaches

The following legacy approaches are deprecated and must not be used in new code:

- `Luwrain.getProperty(String)` and `Luwrain.getFileProperty(String)` have been removed. Use `Luwrain.getPath(String)` for well-known paths and `Luwrain.getString(String)` for well-known strings. `PropertiesBase` is retained only as a compatibility marker for `OperatingSystem.init(PropertiesBase)`.
- Custom logging helpers previously declared in `Base` have been removed. All core logging must use log4j through a class-local `Logger` obtained from `LogManager.getLogger()`.

## 29. Known incomplete or suspicious areas

This is a non-exhaustive list of unfinished or suspicious code noticed during inspection:

- `Speech.loadChannel(String, String)` is stubbed and returns null.
- `LuwrainImpl.xGetLoadedSpeechFactories()` always returns an empty array.
- `LuwrainImpl.createInstances` has a TODO about a configurable list.
- `Base.unloadDynamicExtension` is effectively a stub returning true.
- `Core.startAreaListening` sets `listening` to null before use.
- `Core.launchApp(Application)` checks `initResult` before checking for null.
- `Core.init` has braille initialization commented out.
- `Core.run` has a fixed 3000 millisecond sleep after shutdown sound.
- `AreaLayout.hasArea` does not handle two-area layouts.
- `JobsManager.onFinish` has its notification logic commented out.
- `Listening` constructor sets `sett` to null and then dereferences it.
- `MediaResourcePlayer.Result(Type)` ignores the type argument.
- `FileTypes.runJob` is mostly commented out.
- Several user-facing messages are hardcoded in Russian.
- Many classes contain formatting inconsistencies and commented-out code.

## 30. Threading model

The core is strongly thread-sensitive.

- Most core operations must run on the main core thread.
- `Base.mainCoreThreadOnly()` throws if called from another thread.
- `LuwrainImpl.runUiSafely` executes directly on the main core thread or enqueues a runnable event.
- `LuwrainImpl.callUiSafely` calls directly on the main core thread or delegates to `runLaterSync`.
- `LuwrainImpl.runLaterSync` enqueues a callable event and waits; it must not be called from the main core thread.
- `LuwrainImpl.executeBkg` runs work in a new thread and reports failures.
- The event loop itself runs on the main core thread and processes queued events sequentially.

