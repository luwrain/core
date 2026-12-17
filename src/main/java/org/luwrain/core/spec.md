# LUWRAIN Core Interfaces and Implementation

This document describes the logic found in the following files:

- Area.java
- Application.java
- Luwrain.java
- LuwrainImpl.java
- Base.java
- Core.java

Only these files were read when this specification was written. References to other types are mentioned only as they appear in the read files.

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
- getAppDataDir resolves the application data directory under luwrain.dir.appdata and creates it.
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
- runLaterSync enqueues a callable event, waits for it to be processed, and returns its result.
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
- fatal, error, warn, info, and debug logging helpers
- MainStopCondition and PopupStopCondition

MainStopCondition is a simple stop condition that stays active until stop is called.

PopupStopCondition combines a parent stop condition and a popup-specific stop condition. It continues only while it is not cancelled and both underlying conditions allow continuation.

## Core

Core is the central class of LUWRAIN. It extends EventDispatching, which in turn is part of Base's hierarchy as used here.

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

## Summary

The read files show a layered design:

- Area defines interactive visual objects.
- Application defines top-level interactive programs built from Areas.
- Luwrain is a per-application or per-extension facade.
- LuwrainImpl implements that facade by delegating to Core.
- Base provides shared infrastructure and the main event loop.
- Core provides the concrete startup, application lifecycle, popup, message, speech, and command logic.

The system is thread-sensitive. Most core operations must run on the main core thread. Facade methods often check the thread and, if needed, enqueue work to be processed by the main event loop.

