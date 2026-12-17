# LUWRAIN Core Interfaces and Implementation

This document describes the logic found in the following files:

- Action.java
- AppManager.java
- Area.java
- AreaLayout.java
- Areas.java
- Application.java
- Base.java
- Command.java
- CommandManager.java
- Config.java
- Configs.java
- Core.java
- Event.java
- EventQueue.java
- EventResponse.java
- Extension.java
- ExtensionObject.java
- ExtensionsManager.java
- HotPoint.java
- HotPointControl.java
- LineMarks.java
- Lines.java
- Luwrain.java
- LuwrainImpl.java
- MarkedLines.java
- MonoApp.java
- MutableLines.java
- Shortcut.java

Only these files were read when this specification was written. References to other types are mentioned only as they appear in the read files.

## Deprecated approaches

The following legacy approaches are deprecated and must not be used in new code:

- `Luwrain.getProperty(String)` and `Luwrain.getFileProperty(String)` have been removed. Property lookup is now handled by dedicated methods such as `Luwrain.getPath(String)` for well-known paths and `Luwrain.getString(String)` for well-known strings. The `PropertiesBase` interface is retained only as a compatibility marker for `OperatingSystem.init(PropertiesBase)`.
- The custom logging helpers previously declared in `Base` have been removed. All core logging must now use log4j through a class-local `Logger` obtained from `LogManager.getLogger()`.

## Area

Area is the fundamental entity of the LUWRAIN interface. It represents any interactive working object, such as editable text, a table, a tree view, or a form.

Area extends Lines and HotPoint. This means an Area provides a visual representation as a sequence of lines and exposes a special point called the hot point.

The hot point is a generalization of a cursor. It is meaningful for visual content and tells low-vision users where the focus inside the Area should be.

The core normally does not produce speech announcements automatically when dealing with Areas. Each Area is responsible for its own speech announcements. When content changes, the Area updates its visual representation through getLine and getLineCount and announces changes separately.

If an Area changes its content, name, or hot point position, it must notify the core using:

- onAreaNewContent
- onAreaNewName
- onAreaNewHotPoint

The general rules for Areas are:

- An Area never knows whether it is visible on the screen. It should expect to always be visible.
- An Area never knows whether it is active. It should expect to always be active.
- Areas cannot be nested or composite.
- An Area can appear on the screen only through a single window. To show the same document in different windows, use different Areas.
- An Area cannot return zero lines for its visual representation. An empty Area consists of one empty line.
- An Area may request how many lines should be considered visible on the screen, but it never knows which exact lines are visible.
- The real length of a line on the screen is unknown because it depends on tab expansion.

The Area interface declares these methods:

- getAreaName
- getHotPointX
- getHotPointY
- onInputEvent
- onSystemEvent
- onAreaQuery
- getAreaActions

## Lines

Lines is the basic visual representation contract. It declares:

- getLineCount
- getLine

## HotPoint

HotPoint declares the position of the focused point inside an Area:

- getHotPointX
- getHotPointY

## HotPointControl

HotPointControl extends HotPoint and adds mutable, transactional control over the hot point position:

- beginHotPointTrans
- endHotPointTrans
- getHotPointX
- setHotPointX
- getHotPointY
- setHotPointY

The begin and end transaction methods suggest that hot point changes can be grouped, although the exact effect is not visible from this interface alone.

## MarkedLines

MarkedLines extends Lines and allows each line to carry marks:

- getLineMarks

## LineMarks

LineMarks describes marks associated with a line:

- getMarks returns the marks.
- findAtPos returns marks at a given position.
- filter returns a new LineMarks containing only marks matching a predicate.
- transform applies a transformation function to every mark.

The nested Mark interface describes a single mark with:

- getType, returning WEAK or EXPANDABLE
- getPosFrom and getPosTo
- getMarkObject
- repos, which creates a repositioned copy of the mark

The nested MarkObject is an empty marker interface used as the payload type for a mark.

## MutableLines

MutableLines extends Lines and adds mutable operations:

- update accepts an Updating callback that receives the MutableLines instance
- getLinesAsArray returns the lines as an array
- getLines returns the lines as a List
- setLines replaces all lines
- add appends a line
- add inserts a line at an index
- removeLine removes a line at an index
- setLine changes one line
- clear removes all lines

## Action

Action is an immutable action descriptor. It contains:

- name
- title
- inputEvent, which may be null

The two-argument constructor creates an Action without an associated input event. The three-argument constructor creates an Action with an input event.

Name and title must be non-null and non-empty.

## AreaLayout

AreaLayout describes how up to three Areas are arranged on the screen for one application.

Supported layout types are:

- SINGLE
- LEFT_RIGHT
- TOP_BOTTOM
- LEFT_TOP_BOTTOM
- LEFT_RIGHT_BOTTOM

The class stores a layout type and references to area1, area2, and area3. The number of required Areas depends on the type.

There are several constructors:

- one Area for SINGLE
- two Areas for LEFT_RIGHT or TOP_BOTTOM
- three Areas for LEFT_TOP_BOTTOM or LEFT_RIGHT_BOTTOM
- an Area array constructor that validates the array length against the type

The class provides:

- isValid, which checks that all required Area references are present
- getAreas, which returns the Areas in layout order
- getDefaultArea, which returns area1
- hasArea, which checks whether a given Area is part of the layout
- getNextArea, which returns the next Area cyclically
- getPrevArea, which returns the previous Area cyclically

## Application

Application is a general interface for objects suitable for running in LUWRAIN as an application.

An application provides interactive features through a set of Areas that form a working space.

An Application instance is created by client code with only preliminary initialization. The main initialization happens in onLaunchApp, where the application receives its own Luwrain object. That Luwrain object gives access to core features and identifies the particular application instance.

A single Application class may have multiple instances running at the same time. If only one instance should exist at a time, the application must implement MonoApp instead.

The Application interface declares these methods:

- onAppClose
- getAppName
- getAreaLayout
- onLaunchApp

## MonoApp

MonoApp extends Application and represents an application that should support only one instance at a time.

It declares the Result enum with these values:

- DO_NOTHING
- SECOND_INSTANCE_PERMITTED
- BRING_FOREGROUND

It also declares:

- onMonoAppSecondInstance

When a second instance of a MonoApp is launched, the already running instance is asked how to handle it. The result determines whether the second instance is permitted, ignored, or causes the existing instance to be brought to the foreground.

## Luwrain

Luwrain is the main application interface and facade for applications and extensions running inside LUWRAIN.

Most operations are delegated to the core. The interface ensures thread safety and access control.

The core creates a new Luwrain instance for each newly launched application and for each loaded extension. This lets the environment know which application or extension initiated a request. Applications receive their instance through onLaunchApp. Extensions receive their instance through the arguments of the methods they override.

The instance must be kept confidential.

An extension and the applications launched by it receive different Luwrain instances. This is needed to distinguish multiple instances of the same application, because an extension is loaded only once.

Different Luwrain instances may provide different levels of access. This helps keep extension operations precise and transparent.

Luwrain extends PropertiesBase and HookContainer.

The interface declares constants for system paths and several enums:

- AnnouncementType
- MessageType
- AreaTextType
- SpeakableTextType
- AreaAttr
- JobFlags

The interface provides many methods, including:

- saveConf, loadConf, updateConf
- getDir
- announceActiveArea
- callUiSafely
- closeApp
- crash
- announcement
- getActiveAreaAttr
- getActiveAreaText
- getAllShortcutNames
- getAppDataDir
- createTempFile
- getAreaVisibleHeight and getAreaVisibleWidth
- getClipboard
- getPlayer
- getPath
- getString
- loadScript
- getScreenWidth and getScreenHeight
- getUniRefInfo
- executeBkg
- i18n
- launchApp
- loadSpeechChannel
- message
- createInstance and createInstances
- findFetchers
- onAreaNewBackgroundSound
- onAreaNewHotPoint
- onAreaNewContent
- onAreaNewName
- onNewAreaLayout
- openFile and openFiles
- openHelp
- openUniRef
- openUrl
- playSound
- popup
- registerExtObj
- runCommand
- newJob
- runLaterSync
- runUiSafely
- runWorker
- speak
- speakLetter
- sendBroadcastEvent
- sendInputEvent
- setActiveArea
- setEventResponse
- silence
- staticStr
- getSpeakableText
- unloadDynamicExtension
- xQuit
- xSetSpeechRate and xGetSpeechRate
- xGetSpeechPitch and xSetSpeechPitch
- showGraphical
- getScriptFilesList
- escapeString

## LuwrainImpl

LuwrainImpl is the primary implementation of the Luwrain interface.

It holds a single reference to Core and delegates nearly all operations to it.

The implementation performs argument checks and enforces the main core thread requirement where needed.

Notable behavior:

- getDir returns the user home directory for type "~". For types starting with "var:" it resolves and creates a directory under the user variable directory.
- getActiveAreaText gets the active Area and asks AreaText for the requested text.
- getActiveAreaAttr handles DIRECTORY, UNIREF, UNIREF_UNDER_HOT_POINT, URL, and URL_UNDER_HOT_POINT by creating the appropriate query and asking the active Area.
- announcement builds a map of arguments and runs the ANNOUNCEMENT hook chain safely on the UI thread.
- getAppDataDir resolves the application data directory under the user data directory and creates it.
- getPath supports "~", PATH_SYS_DATA_DIR, PATH_SYS_JS_DIR, and paths starting with "var:" or "VAR:".
- getString supports strings starting with "static:" or "STATIC:" by returning the corresponding static i18n string.
- onAreaNewHotPoint, onAreaNewContent, onAreaNewName, and onAreaNewBackgroundSound find the effective front Area for this Luwrain instance and request the window manager to redraw it or update its background sound.
- openFile and openFiles delegate to the file type launcher.
- openHelp resolves a help section URL and launches the reader application.
- popup validates the popup Luwrain object, determines whether it is a popup without an application, finds the owning Application, and calls the core popup handling with a stop condition based on popup.isPopupActive.
- speak and speakLetter delegate to the speech subsystem. speakLetter handles space and tab as immediate hints and checks i18n for special character names.
- setActiveArea finds the Application for this Luwrain instance, sets the active Area for that Application, and requests a new Area layout.
- openUrl runs the URL_OPEN hook chain.
- runUiSafely executes the runnable directly when already on the main core thread, otherwise it enqueues a runnable event.
- runLaterSync enqueues a callable event, waits for it to be processed, and returns its result. It must not be called from the main core thread.
- callUiSafely calls the callable directly when on the main core thread, otherwise delegates to runLaterSync.
- executeBkg runs the runnable in a new thread and calls crash if an exception occurs.
- registerExtObj is allowed only for privileged interfaces, meaning the current instance must be the core system object.
- runHooks delegates to the extensions manager.
- createTempFile delegates to the temporary files manager.

## Base

Base is an abstract class implementing EventConsumer and containing the shared infrastructure of the core.

It holds the configuration, arguments, configs manager, the system Luwrain object, help sections, and the language.

It also owns the main core thread and several managers:

- InterfaceManager
- ExtensionsManager
- ObjRegistry
- TempFiles
- CommandManager
- EventQueue
- WorkersTracking
- JobsManager
- i18n
- Speech
- SpeakingText
- Braille
- sound manager
- FileTypes
- Clipboard

The Base constructor initializes these components using the supplied Config.

The main event loop is implemented in eventLoop. It repeatedly:

- clears the announcement and event response
- picks the next event from the event queue
- calls onEvent
- marks the event as processed
- if an event response was set during processing, processes it, otherwise announces using the supplied stop condition
- catches and logs any processing failure

Base also provides:

- enqueueEvent to place events into the queue
- noAppsMessage and areaInaccessibleMessage
- eventNotProcessedMessage
- printMemInfo
- setAreaIntroduction and setAppIntroduction
- getLang and getClipboard
- setEventResponse
- isMainCoreThread and mainCoreThreadOnly
- getInstalledPacksDirs
- unloadDynamicExtension
- unsafeOperation and unsafeAreaOperation
- MainStopCondition and PopupStopCondition

MainStopCondition is a simple stop condition that stays active until stop is called.

PopupStopCondition combines a parent stop condition and a popup-specific stop condition. It continues only while it is not cancelled and both underlying conditions allow continuation.

## Areas

Areas is an abstract class that extends Base and adds the management of applications, tiles, and windows.

It owns:

- AppManager apps
- TilesManager tiles
- WindowManager windowManager

The constructor creates these managers and passes the interaction object from the configuration to the WindowManager.

Areas provides:

- onNewAreasLayout, which updates popup state, redraws the window manager, and updates the background sound
- updateBackgroundSound, which asks the active Area for a BackgroundSoundQuery and plays the returned sound or stops background sound
- getFrontAreaFor, which resolves a given Area to the effective front Area for a Luwrain instance

When updating the background sound, if a specific Area was requested and is not the active Area, nothing happens. If the active Area provides a background sound, it is played. Otherwise, when a popup is active the popup background sound is played, otherwise background sound is stopped.

## Core

Core is the central class of LUWRAIN. It extends EventDispatching.

Core owns:

- the class loader
- the operating system object
- the interaction object
- the conversations object
- a wave player
- the UniRefProc manager
- the event response speech helper
- the player reference
- the desktop Application reference
- a flag tracking whether input events were received
- common settings

The Core constructor initializes these from the supplied Config.

The run method:

- calls init
- starts accepting input events
- redraws the window manager
- starts workers
- runs the STARTUP hook chain
- runs the main event loop
- finishes workers
- plays the shutdown sound
- waits for a short delay
- stops accepting input events
- closes extensions

init performs the following:

- loads extensions
- initializes objects
- loads core scripts
- initializes i18n
- initializes speech
- loads global keys
- loads file types
- loads the player
- loads the desktop
- loads or creates common settings

loadPlayer finds player factories from extensions and the service loader. If a factory is available, it creates a player. Otherwise the player is null.

loadDesktop loads desktop providers through the service loader, picks the first one, launches it, and registers it as the desktop application.

Application launching is implemented in launchApp:

- launchApp(String shortcutName, String[] args) finds the shortcut in the object registry. If not found, it shows an error message. It then prepares the application instances using the shortcut and launches each one.
- launchApp(Application app) checks MonoApp behavior first. If a mono application of the same class is already launched, it asks that application how to handle the second instance. Depending on the result, it either permits the second instance, brings the existing instance to the foreground, or continues.
- For a normal launch it requests a new Luwrain object, calls onLaunchApp, checks the InitResult, registers the new application, releases the Luwrain object on failure, and requests a new Area layout.

launchAppCrash launches a crash application, either from an exception or from an explicit crash application object.

closeApp finds the Application for the given Luwrain instance. If the application is the desktop, it quits. If the application has a popup open, it reports an error. Otherwise it calls onAppClose, removes the application, releases the interface, and requests a new Area layout.

popup adds a new popup Area for the application, activates it, requests a new layout, announces the active Area, runs a nested event loop with the popup stop condition, and then closes the popup.

message writes text to the last screen line, plays an optional sound, and speaks the text.

Core also handles:

- switching to the next application
- switching to the next Area
- announcing the active Area
- updating Area layouts
- font size increase and decrease
- running commands
- starting and stopping Area listening
- getting visible Area height and width
- getting screen width and height

## AppManager

AppManager is responsible for tracking launched applications, the desktop application, and popups.

It keeps:

- the desktop LaunchedApp
- a list of launched applications
- the index of the active application
- a LaunchedAppPopups shell for environment popups
- a list of opened popups

Key behavior:

- setDesktopApp wraps the desktop Application in a LaunchedApp and initializes it.
- getLaunchedApps returns the underlying Application objects.
- setActiveApp makes the given Application active.
- isActiveApp reports whether the given Application is active. The desktop is considered active when no regular application is active.
- getActiveApp returns the active Application or the desktop Application.
- newApp either activates an already launched application or creates a new LaunchedApp, initializes it, remembers which application was active before launch, adds it, and makes it active.
- removeApp removes a LaunchedApp, clears references to it as the previously active application, and chooses a new active application. It prefers the application that was active before the removed one was launched.
- switchNextApp cycles through regular applications. If currently on the desktop, it removes desktop review wrappers and activates the first regular application.
- updateAppAreaLayout refreshes the Area layout for the desktop or a regular application.
- setActiveAreaForApp sets the active Area for an application, for non-popup Areas only.
- getFrontActiveAreaForActiveApp returns the front active Area of the active application or desktop.
- addNewPopup records a popup for an application or the shell and adds an OpenedPopup to the popup stack.
- closeLastPopup removes the most recent popup from the stack and from its owning application or shell.
- isLastPopupDiscontinued reports whether the stop condition of the last popup has ended.
- hasAnyPopup reports whether any popup is open.
- hasPopupOfApp reports whether a particular application has an open popup.
- getAppOfLastPopup returns the Application associated with the most recent popup, or null for a shell popup.
- getFrontAreaOfTopPopup returns the front Area of the top popup.
- getFrontAreaLayout returns the front Area layout for an application.
- isAppLaunched reports whether an application is the desktop or is present in the launched list.
- getCorrespondingEffectiveArea resolves a natural or wrapper Area to the corresponding front Area for an application, or searches across all applications and the shell.
- getAreaWrapping finds the OpenedArea wrapping a given Area across the desktop, applications, and shell.
- setAreaWrapper assigns a wrapper created by an AreaWrapperFactory to the wrapping if it has no wrapper yet.
- getPositionOfTopPopup returns the position of the top popup.
- onNewPopupOpening cancels earlier popups of the same Area class when the new popup is opened with NO_MULTIPLE_COPIES.
- sendBroadcastEvent sends a system event to all launched applications.

## Command

Command is a context-independent named action in the system. It can be assigned to a hotkey and performed regardless of the current application context.

It declares:

- getName
- onCommand

A command may have a native implementation provided through an extension or a JavaScript implementation.

## CommandManager

CommandManager stores commands in a map keyed by command name.

It provides:

- add, which registers a command under its name. Empty names and duplicate names are rejected.
- run, which looks up a command by name, calls onCommand with the associated Luwrain object, and calls crash on that Luwrain object if the command throws.
- getCommandNames, which returns sorted command names.
- deleteByInstance, which removes all commands associated with a given Luwrain object.

Each stored entry keeps the Luwrain object, the command name, and the Command instance.

## Config

Config is a plain data object holding the core configuration. It is annotated with Lombok Data and NoArgsConstructor.

Its fields include directories and files:

- appDir
- dataDir
- userHomeDir
- userDataDir
- configsDir
- jsDir
- packsDir
- soundsDir
- userVarDir

It also contains:

- lang
- args
- configs
- coreClassLoader
- interaction
- operatingSystem

## Configs

Configs is an AutoCloseable persistence layer for configuration objects.

It stores configuration objects in an H2 MVStore file named configs.mvdb in the configuration directory, using Gson for JSON serialization.

It provides:

- getKeys
- load, which deserializes the stored JSON for a class name, or returns null when absent
- save, which serializes an object under its class name
- delete by class
- delete by class name
- update, which loads or creates an instance, applies a ConfigUpdate callback, and saves the result
- close, which closes the MVStore

All public methods are synchronized.

## Event

Event is the base class for events processed by the core.

It has a processed flag and a synchronization object.

- markAsProcessed marks the event processed and wakes all threads waiting on waitForBeProcessed.
- waitForBeProcessed blocks the current thread until the event has been processed. It must not be called from the main core thread because that would hang the system.

## EventQueue

EventQueue is a synchronized queue of events.

It stores events in a LinkedList with a maximum length limit of 1024.

- putEvent adds an event and notifies waiting threads. If the queue is full, the event is dropped and a warning is logged.
- pickEvent waits until an event is available, then removes and returns the first event.

## EventResponse

EventResponse represents a response to a processed event that should be announced.

It declares a nested Speech interface with:

- speak, which speaks text fragments
- speakLetter, which speaks a single letter

It also declares:

- announce, which announces the response using the given Luwrain instance, speech object, and common settings.

## Extension

Extension is the interface implemented by native extensions.

It declares:

- init, which initializes the extension and returns an error message or null on success
- getCommands
- getExtObjects
- i18nExtension
- getControlPanelFactories
- getUniRefProcs
- close

## ExtensionObject

ExtensionObject is the base interface for objects provided by extensions.

It declares:

- getExtObjName

## ExtensionsManager

ExtensionsManager loads and manages extensions. It implements AutoCloseable.

It defines an Entry that holds:

- the Extension
- the Luwrain object
- a randomly generated UUID id
- the ExtensionObject array returned by the extension

It provides:

- load, which loads extensions through ServiceLoader, requests a Luwrain object for each, calls init, and keeps only successfully initialized extensions.
- load, which loads instances of a given class through ServiceLoader.
- loadFromExtensions, which collects extension objects assignable to a class.
- close, which closes all extensions, releases their Luwrain objects, and discards the extension list.
- getLoadedExtObjects, which returns loaded extension objects assignable to a class.
- runHooks, which runs a hook through all extensions that implement HookContainer.
- getScriptFiles, which finds JavaScript extension files for a component in the JS directory and in installed packs. Files must end with .js and have a name prefix matching the component name before the first dash.

ExtensionsManager also declares the InterfaceRequest interface with a single method getInterfaceObj.

## Summary

The read files show a layered design:

- Lines, MarkedLines, MutableLines, LineMarks, HotPoint, and HotPointControl define visual content and focus-point contracts.
- Area defines interactive visual objects.
- Action describes an action that an Area can expose.
- AreaLayout describes how Areas are arranged for an application.
- Application and MonoApp define top-level interactive programs built from Areas.
- Luwrain is a per-application or per-extension facade.
- LuwrainImpl implements that facade by delegating to Core.
- Base provides shared infrastructure and the main event loop.
- Areas extends Base and adds application, tile, and window management.
- Core provides the concrete startup, application lifecycle, popup, message, speech, and command logic.
- AppManager tracks launched applications, the desktop, active areas, and popups.
- Command and CommandManager define and dispatch context-independent commands.
- Shortcut defines how an application is prepared for launch from a shortcut.
- Config and Configs hold and persist configuration.
- Event and EventQueue form the event processing pipeline.
- EventResponse describes how event results are announced.
- Extension, ExtensionObject, and ExtensionsManager describe how native and script extensions are loaded and managed.

The system is thread-sensitive. Most core operations must run on the main core thread. Facade methods often check the thread and, if needed, enqueue work to be processed by the main event loop.

