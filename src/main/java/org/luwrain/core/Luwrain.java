// SPDX-License-Identifier: BUSL-1.1
// Copyright 2012-2026 Michael Pozhidaev <msp@luwrain.org>

package org.luwrain.core;

import java.util.*;
import java.io.File;
import java.nio.file.*;
import java.util.concurrent.*;

import org.luwrain.core.events.*;
import org.luwrain.speech.Channel;

/**
 * The main facade for applications and extensions running inside the
 * LUWRAIN environment.
 * <p>
 * Most operations are delegated to the LUWRAIN core. The core guarantees
 * that all calls are thread-safe and that access control rules are
 * enforced. A new instance of this interface is created by the core for
 * each newly launched application and for each loaded extension. This
 * allows the environment to identify which application or extension
 * initiated a particular request.
 * <p>
 * Applications receive their instance through
 * {@link Application#onLaunchApp(Luwrain)}. Extensions receive their
 * instance through the arguments of the methods they override.
 * <p>
 * The instance must be kept confidential. It must not be passed to other
 * applications or extensions, and it must not be retained after the owning
 * application or extension is closed.
 * <p>
 * An extension and the applications launched by it receive different
 * instances of this interface. This distinction is necessary because an
 * extension is loaded only once, while several instances of the same
 * application class may run at the same time.
 * <p>
 * Different instances may provide different levels of access. This design
 * keeps extension operations precise and transparent.
 *
 * @see Application
 * @see Extension
 */
public interface Luwrain extends PropertiesBase, HookContainer
{
    static public final String
	PATH_SYS_DATA_DIR = "SYS_DATA_DIR",
	PATH_SYS_JS_DIR = "SYS_JS_DIR",
	PROP_DIR_DATA = "luwrain.dir.data",
	PROP_DIR_JS = "luwrain.dir.js",
	PROP_DIR_USERHOME = "luwrain.dir.userhome",
	PROP_DIR_SOUNDS = "luwrain.dir.sounds";

    public enum AnnouncementType { ALERT, CHAT, REGULAR};
    public enum MessageType { 	ALERT, ANNOUNCEMENT, DONE, ERROR, NONE, OK, REGULAR, UNAVAILABLE };
    public enum AreaTextType { REGION, WORD, LINE, SENTENCE, URL };
    public enum SpeakableTextType { NONE, NATURAL, PROGRAMMING };
    public enum AreaAttr { DIRECTORY, UNIREF, URL, UNIREF_UNDER_HOT_POINT, URL_UNDER_HOT_POINT};
    public enum JobFlags { TRACKING };

    /**
     * Persists the given configuration object.
     * <p>
     * The object is stored by the configuration subsystem of the core using
     * the runtime class of the object as the key.
     *
     * @param <C>  the class of the configuration object
     * @param conf the configuration object to save; must not be {@code null}
     * @throws NullPointerException if {@code conf} is {@code null}
     */
    <C> void saveConf(C conf);

    /**
     * Loads a configuration object of the specified class.
     * <p>
     * If no previously saved configuration exists, this method returns
     * {@code null}.
     *
     * @param <C> the class of the configuration object
     * @param cl  the class of the configuration object; must not be {@code null}
     * @return the loaded configuration object, or {@code null} if not available
     * @throws NullPointerException if {@code cl} is {@code null}
     */
    <C> C loadConf(Class<C> cl);

    /**
     * Atomically updates a configuration object of the given class.
     * <p>
     * The provided {@link ConfigUpdate} function receives the current
     * configuration, or a newly created one if none exists, and modifies it.
     *
     * @param <C>         the class of the configuration object
     * @param configClass the class of the configuration object; must not be {@code null}
     * @param func        the update function; must not be {@code null}
     * @throws NullPointerException if any argument is {@code null}
     */
    <C> void updateConf(Class<C> configClass, ConfigUpdate<C> func);

    /**
     * Resolves a well-known directory.
     * <p>
     * The special value {@code "~"} returns the user home directory. Values
     * starting with {@code "var:"} are resolved against the user variable
     * directory and created if necessary.
     *
     * @param type the directory identifier; must not be {@code null}
     * @return the resolved directory path, or {@code null} if the identifier is unknown
     * @throws NullPointerException if {@code type} is {@code null}
     */
    String getDir(String type);

    /**
     * Announces the currently active area to the user.
     * <p>
     * This typically speaks the area name and plays a short announcement
     * sound. Must be called from the main core thread only.
     */
    void announceActiveArea();

    /**
     * Executes the given callable on the main core thread and returns its
     * result.
     * <p>
     * If the current thread is already the main core thread, the callable is
     * executed immediately. Otherwise it is enqueued and the calling thread
     * waits until the main core thread has processed it.
     *
     * @param callable the operation to execute; must not be {@code null}
     * @return the result produced by the callable, or {@code null} if the
     *         operation did not produce a result
     * @throws NullPointerException if {@code callable} is {@code null}
     */
    Object callUiSafely(Callable callable);

    /**
     * Closes the application associated with this instance.
     * <p>
     * This method must be called from the main core thread.
     */
    void closeApp();

    /**
     * Opens the standard crash reporting application with the supplied crash
     * application object.
     *
     * @param app the crash application; must not be {@code null}
     */
    void crash(org.luwrain.app.crash.App app);

    /**
     * Opens the standard crash reporting application for the supplied
     * exception.
     *
     * @param e the exception to report; must not be {@code null}
     */
    void crash(Throwable e);

    /**
     * Runs the ANNOUNCEMENT hook chain.
     * <p>
     * The announcement is processed asynchronously on the main core thread.
     *
     * @param text      the announcement text; must not be {@code null}
     * @param type      the announcement type; must not be {@code null}
     * @param component the component name; must not be {@code null} or empty
     * @param category  the category name; must not be {@code null} or empty
     * @param args      optional additional arguments, or {@code null}
     * @return always {@code true}
     */
    boolean announcement(String text, AnnouncementType type, String component, String category, Map<String, String> args);

    /**
     * Returns the requested attribute of the active area.
     * <p>
     * If the area cannot provide the requested attribute, a reasonable
     * fallback is returned where possible. In particular, the
     * {@link AreaAttr#DIRECTORY} attribute never returns {@code null}; it
     * returns the user home directory if the area does not report a current
     * directory.
     *
     * @param attr the attribute to obtain; must not be {@code null}
     * @return the attribute value, or {@code null} if it is unavailable
     */
    String getActiveAreaAttr(AreaAttr attr);

    /**
     * Returns the requested text fragment from the active area.
     *
     * @param type               the fragment type; must not be {@code null}
     * @param issueErrorMessage  whether to announce an error if no active area exists
     * @return the requested text, or {@code null} if unavailable
     */
    String getActiveAreaText(AreaTextType type, boolean issueErrorMessage);

    /**
     * Returns the names of all registered application shortcuts, sorted
     * alphabetically.
     *
     * @return the shortcut names; never {@code null}
     */
    String[] getAllShortcutNames();

    /**
     * Returns the directory where the application may safely store its
     * auxiliary data.
     * <p>
     * The returned directory, when not {@code null}, always exists and
     * belongs to the current user. Different users get different directories
     * for the same application. Applications are identified by a short
     * string. Names starting with {@code "luwrain."} are discouraged because
     * they are typically used by applications from the standard LUWRAIN
     * distribution.
     *
     * @param appName the short application identifier
     * @return the application data directory, or {@code null} if it cannot be created
     */
    Path getAppDataDir(String appName);

    /**
     * Creates a temporary file.
     *
     * @param prefix the file name prefix; must not be {@code null}
     * @return the created temporary file
     */
    java.io.File createTempFile(String prefix);

    /**
     * Returns the visible height of the supplied area, in characters.
     * <p>
     * May return {@code -1} if the area is not currently shown on the screen.
     *
     * @param area the area; must not be {@code null}
     * @return the visible height, or {@code -1} if the area is not visible
     */
    int getAreaVisibleHeight(Area area);

    /**
     * Returns the visible width of the supplied area, in characters.
     * <p>
     * May return {@code -1} if the area is not currently shown on the screen.
     *
     * @param area the area; must not be {@code null}
     * @return the visible width, or {@code -1} if the area is not visible
     */
    int getAreaVisibleWidth(Area area);

    /**
     * Returns the system clipboard.
     *
     * @return the clipboard; never {@code null}
     */
    Clipboard getClipboard();

    /**
     * Returns the names of loaded speech factories.
     *
     * @return the factory names
     */
    String[] xGetLoadedSpeechFactories();

    /**
     * Returns the current media player, if one is loaded.
     *
     * @return the player, or {@code null} if no player is available
     */
    org.luwrain.player.Player getPlayer();

    /**
     * Resolves a well-known path.
     * <p>
     * Supported identifiers are {@code "~"} for the user home directory,
     * {@link #PATH_SYS_DATA_DIR} for the system data directory,
     * {@link #PATH_SYS_JS_DIR} for the system JavaScript directory, and
     * values starting with {@code "var:"} or {@code "VAR:"} for directories
     * under the user variable directory.
     *
     * @param pathId the path identifier; must not be {@code null}
     * @return the resolved path, or {@code null} if the identifier is unknown
     */
    String getPath(String pathId);

    /**
     * Resolves a well-known string.
     * <p>
     * Supported identifiers start with {@code "static:"} or
     * {@code "STATIC:"} and refer to static internationalized strings.
     *
     * @param strId the string identifier; must not be {@code null}
     * @return the resolved string, or {@code null} if the identifier is unknown
     */
    String getString(String strId);

    /**
     * Loads a script.
     *
     * @param scriptSource the script source; must not be {@code null}
     * @return the identifier of the loaded script
     * @throws ExtensionException if the script cannot be loaded
     */
    String loadScript(ScriptSource scriptSource) throws ExtensionException;

    /**
     * Returns the screen width in characters.
     *
     * @return the screen width
     */
    int getScreenWidth();

    /**
     * Returns the screen height in characters.
     *
     * @return the screen height
     */
    int getScreenHeight();

    /**
     * Returns information about the supplied universal reference.
     *
     * @param uniRef the universal reference; must not be {@code null}
     * @return the reference information; never {@code null}
     */
    UniRefInfo getUniRefInfo(String uniRef);

    /**
     * Executes the given runnable in a background thread.
     * <p>
     * If the runnable throws an exception, the crash reporting application is
     * opened.
     *
     * @param runnable the operation to execute; must not be {@code null}
     */
    void executeBkg(Runnable runnable);

    /**
     * Returns the internationalization helper.
     *
     * @return the i18n helper; never {@code null}
     */
    org.luwrain.i18n.I18n i18n();

    /**
     * Launches an application by its shortcut name without arguments.
     *
     * @param shortcutName the shortcut name; must not be {@code null}
     */
    void launchApp(String shortcutName);

    /**
     * Launches an application by its shortcut name with arguments.
     *
     * @param shortcutName the shortcut name; must not be {@code null}
     * @param args         the arguments; must not be {@code null}
     */
    void launchApp(String shortcutName, String[] args);

    /**
     * Loads a speech channel.
     *
     * @param engineName the engine name; must not be {@code null} or empty
     * @param params     the engine parameters; must not be {@code null}
     * @return the loaded channel, or {@code null} if the engine is unavailable
     * @throws org.luwrain.speech.SpeechException if the channel cannot be loaded
     */
    org.luwrain.speech.Channel loadSpeechChannel(String engineName, String params) throws org.luwrain.speech.SpeechException;

    /**
     * Displays a regular message.
     *
     * @param text the message text; must not be {@code null}
     */
    void message(String text);

    /**
     * Displays a message with the specified type.
     *
     * @param text        the message text; must not be {@code null}
     * @param messageType the message type; must not be {@code null}
     */
    void message(String text, MessageType messageType);

    /**
     * Displays a message with the specified sound.
     *
     * @param text  the message text; must not be {@code null}
     * @param sound the sound to play; must not be {@code null}
     */
    void message(String text, Sounds sound);

    /**
     * Creates an object instance through registered object factories.
     *
     * @param <T> the expected object type
     * @param c   the requested class; must not be {@code null}
     * @return the created object, or {@code null} if no factory could create it
     */
    <T> T createInstance(Class<T> c);

    /**
     * Creates all available instances of the requested class.
     *
     * @param <T> the expected object type
     * @param c   the requested class; must not be {@code null}
     * @return the list of created instances; never {@code null}
     */
    <T> List<T> createInstances(Class<T> c);

    /**
     * Returns file fetchers that can handle the supplied URL.
     *
     * @param url the URL; must not be {@code null} or empty
     * @return the matching fetchers; never {@code null}
     */
    FileFetcher[] findFetchers(String url);

    /**
     * Notifies the environment that the background sound of the area has
     * changed.
     *
     * @param area the area; must not be {@code null}
     */
    void onAreaNewBackgroundSound(Area area);

    /**
     * Notifies the environment that the area has a new hot point position.
     * <p>
     * This method updates the visual position of the hot point on the screen
     * for low-vision users. It does not produce any speech announcement; the
     * area is responsible for announcing the new position itself.
     *
     * @param area the area; must not be {@code null}
     */
    void onAreaNewHotPoint(Area area);

    /**
     * Notifies the environment that the area has new content.
     * <p>
     * This method updates the visual representation of the area content. It
     * does not produce any speech announcement; the area is responsible for
     * announcing the changes itself.
     *
     * @param area the area; must not be {@code null}
     */
    void onAreaNewContent(Area area);

    /**
     * Notifies the environment that the area has a new name.
     * <p>
     * This method updates the visual title of the area. It does not produce
     * any speech announcement; the area is responsible for announcing the
     * name change itself.
     *
     * @param area the area; must not be {@code null}
     */
    void onAreaNewName(Area area);

    /**
     * Notifies the environment that the area layout has changed.
     * <p>
     * This method does not produce any announcement.
     */
    void onNewAreaLayout();

    /**
     * Opens a file using the file type launcher.
     *
     * @param fileName the file name; must not be {@code null}
     */
    void openFile(String fileName);

    /**
     * Opens multiple files using the file type launcher.
     *
     * @param fileNames the file names; must not be {@code null} or empty
     */
    void openFiles(String[] fileNames);

    /**
     * Opens a help section.
     *
     * @param sectName the section name; must not be {@code null} or empty
     * @return {@code true} if the section was found and launched
     */
    boolean openHelp(String sectName);

    /**
     * Opens a universal reference.
     *
     * @param uniRef the reference; must not be {@code null}
     * @return {@code true} if the reference was opened successfully
     */
    boolean openUniRef(String uniRef);

    /**
     * Opens a universal reference using its information object.
     *
     * @param uniRefInfo the reference information; must not be {@code null}
     * @return {@code true} if the reference was opened successfully
     */
    boolean openUniRef(UniRefInfo uniRefInfo);

    /**
     * Opens a URL through the URL_OPEN hook chain.
     *
     * @param url the URL; must not be {@code null} or blank
     * @return {@code true} if the URL was handled
     */
    boolean openUrl(String url);

    /**
     * Plays one of the system sounds.
     * <p>
     * This method takes an identifier of the system sound, stops any previous
     * playing, and plays the sound. The exact sound is selected depending on
     * user settings. Sound playing does not interfere with speech.
     *
     * @param sound the sound identifier; must not be {@code null}
     */
    void playSound(Sounds sound);

    /**
     * Plays the specified sound file.
     *
     * @param file the sound file; must not be {@code null}
     */
    void playSound(java.io.File file);

    /**
     * Opens a popup.
     * <p>
     * The popup starts a nested event loop which runs until the popup
     * indicates that it is no longer active.
     *
     * @param popup the popup to open; must not be {@code null}
     */
    void popup(Popup popup);

    /**
     * Registers a new extension object.
     * <p>
     * This operation is allowed only for highly privileged interfaces.
     *
     * @param extObj the object to register; must not be {@code null}
     * @return {@code true} if the object was registered successfully
     * @throws RuntimeException if the current interface is not privileged
     */
    boolean registerExtObj(ExtensionObject extObj);

    /**
     * Runs a context-independent command by its name.
     *
     * @param command the command name; must not be {@code null}
     * @return {@code true} if the command was found and run
     */
    boolean runCommand(String command);

    /**
     * Starts a new job.
     *
     * @param name     the job launcher name; must not be {@code null}
     * @param args     the job arguments; must not be {@code null}
     * @param dir      the working directory; must not be {@code null}
     * @param flags    the job flags; must not be {@code null}
     * @param listener the listener, or {@code null}
     * @return the created job
     */
    Job newJob(String name, String[] args, String dir, Set<JobFlags> flags, Job.Listener listener);

    /**
     * Enqueues a callable, waits for it to be processed by the main core
     * thread, and returns its result.
     * <p>
     * This method must not be called from the main core thread.
     *
     * @param callable the callable; must not be {@code null}
     * @return the result produced by the callable
     */
    Object runLaterSync(Callable callable);

    /**
     * Runs the given runnable safely on the main core thread.
     * <p>
     * If the current thread is already the main core thread, the runnable is
     * executed immediately. Otherwise it is enqueued for later processing.
     *
     * @param runnable the runnable; must not be {@code null}
     */
    void runUiSafely(Runnable runnable);

    /**
     * Runs the named worker explicitly.
     *
     * @param workerName the worker name; must not be {@code null} or blank
     * @return {@code true} if the worker was found and started
     */
    boolean runWorker(String workerName);

    /**
     * Speaks the supplied text.
     *
     * @param text the text; must not be {@code null}
     */
    void speak(String text);

    /**
     * Speaks the supplied text and plays the specified sound.
     *
     * @param text  the text; must not be {@code null}
     * @param sound the sound; must not be {@code null}
     */
    void speak(String text, Sounds sound);

    /**
     * Speaks a single letter.
     *
     * @param letter the letter to speak
     */
    void speakLetter(char letter);

    /**
     * Speaks the supplied text with the specified relative pitch.
     *
     * @param text  the text; must not be {@code null}
     * @param pitch the relative pitch
     */
    void speak(String text, int pitch);

    /**
     * Speaks the supplied text with the specified relative pitch and rate.
     *
     * @param text  the text; must not be {@code null}
     * @param pitch the relative pitch
     * @param rate  the relative rate
     */
    void speak(String text, int pitch, int rate);

    /**
     * Speaks a single letter with the specified relative pitch.
     *
     * @param letter the letter to speak
     * @param pitch  the relative pitch
     */
    void speakLetter(char letter, int pitch);

    /**
     * Speaks a single letter with the specified relative pitch and rate.
     *
     * @param letter the letter to speak
     * @param pitch  the relative pitch
     * @param rate   the relative rate
     */
    void speakLetter(char letter, int pitch, int rate);

    /**
     * Enqueues a broadcast system event.
     *
     * @param event the event; must not be {@code null}
     */
    void sendBroadcastEvent(SystemEvent event);

    /**
     * Enqueues an input event.
     *
     * @param event the event; must not be {@code null}
     */
    void sendInputEvent(InputEvent event);

    /**
     * Sets the new active area of the application.
     * <p>
     * This operation is applicable only to regular areas, not to popup areas.
     * Unlike {@code onAreaNewHotPoint()}, {@code onAreaNewName()} and
     * {@code onAreaNewContent()}, this method produces a proper introduction
     * of the area being activated.
     *
     * @param area the area to activate; must not be {@code null}
     */
    void setActiveArea(Area area);

    /**
     * Sets the response to the event currently being processed.
     * <p>
     * Must be called from the main core thread.
     *
     * @param eventResponse the event response; must not be {@code null}
     */
    void setEventResponse(EventResponse eventResponse);

    /**
     * Stops speech output.
     */
    void silence();

    /**
     * Returns a static internationalized string.
     *
     * @param id the string identifier; must not be {@code null}
     * @return the string; never {@code null}
     */
    String staticStr(org.luwrain.i18n.LangStatic id);

    /**
     * Converts text to its speakable representation.
     *
     * @param text the text; must not be {@code null}
     * @param type the speakable text type; must not be {@code null}
     * @return the speakable representation; never {@code null}
     */
    String getSpeakableText(String text, SpeakableTextType type);

    /**
     * Unloads a dynamically loaded extension.
     *
     * @param extId the extension identifier; must not be {@code null} or empty
     * @return {@code true} if the extension was unloaded
     */
    boolean unloadDynamicExtension(String extId);

    /**
     * Requests the LUWRAIN core to quit.
     *
     * @return always {@code true}
     */
    boolean xQuit();

    /**
     * Sets the speech rate.
     *
     * @param value the new rate
     */
    void xSetSpeechRate(int value);

    /**
     * Returns the current speech rate.
     *
     * @return the speech rate
     */
    int xGetSpeechRate();

    /**
     * Returns the current speech pitch.
     *
     * @return the speech pitch
     */
    int xGetSpeechPitch();

    /**
     * Sets the speech pitch.
     *
     * @param value the new pitch
     */
    void xSetSpeechPitch(int value);

    /**
     * Shows the specified graphical mode.
     *
     * @param graphicalMode the graphical mode; must not be {@code null}
     */
    void showGraphical(Interaction.GraphicalMode graphicalMode);

    /**
     * Returns the list of script files for the specified component.
     *
     * @param componentName the component name; must not be {@code null} or empty
     * @return the script files; never {@code null}
     */
    ScriptFile[] getScriptFilesList(String componentName);

    /**
     * Escapes a string using the specified escaping style.
     *
     * @param style the escaping style; must not be {@code null}
     * @param text  the text; must not be {@code null}
     * @return the escaped string
     */
    String escapeString(String style, String text);
}
