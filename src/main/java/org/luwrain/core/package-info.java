// SPDX-License-Identifier: BUSL-1.1
// Copyright 2012-2026 Michael Pozhidaev <msp@luwrain.org>

/**
 * Core contracts and implementation of LUWRAIN, an accessible environment
 * and application framework.
 * <p>
 * The core manages applications, visual areas, speech, braille, sound,
 * events, extensions, jobs, configuration, and the main event loop.
 * <p>
 * The main entry point is {@code org.luwrain.core.LauncherImpl}, which
 * implements a launcher interface, parses command-line arguments, prepares
 * directories, and starts the core through {@code Launch} and {@code Core}.
 * <p>
 * Related packages include:
 * <ul>
 * <li>{@code org.luwrain.core.events} for input and system event classes</li>
 * <li>{@code org.luwrain.core.events.resp} for event response implementations</li>
 * <li>{@code org.luwrain.core.queries} for area query classes</li>
 * <li>{@code org.luwrain.core.listening} for continuous reading and listening support</li>
 * <li>{@code org.luwrain.core.sound} for sound icon and background sound management</li>
 * <li>{@code org.luwrain.core.speech} for speech text preprocessing and event response speech</li>
 * <li>{@code org.luwrain.core.roles} for role marker interfaces</li>
 * <li>{@code org.luwrain.core.util} for startup and profile helpers</li>
 * </ul>
 * <p>
 * Key abstractions in this package are:
 * <ul>
 * <li>{@code Lines}, {@code HotPoint}, {@code HotPointControl},
 * {@code MarkedLines}, {@code LineMarks}, {@code MutableLines}, and
 * {@code MutableMarkedLines}, which describe visual content and the focused
 * point inside an area</li>
 * <li>{@code Area} and {@code Action}, which are the basic visible-area and
 * action contracts</li>
 * <li>{@code Application}, {@code MonoApp}, and {@code Desktop}, which define
 * the application model</li>
 * <li>{@code AreaLayout}, {@code AreaLayoutHelper}, and
 * {@code AreaLayoutSwitch}, which describe how areas are arranged</li>
 * <li>{@code Popup}, {@code OpenedPopup}, {@code LaunchedAppPopups}, and
 * {@code OpenedArea}, which support popups and window wrapping</li>
 * <li>{@code Tile}, {@code Tiles}, {@code TileVisitor}, {@code WindowManager},
 * and {@code TilesManager}, which implement the tiling window system</li>
 * </ul>
 * <p>
 * The {@code Luwrain} interface is the main facade for applications and
 * extensions. Its implementation, {@code LuwrainImpl}, delegates most
 * operations to {@code Core}. A separate {@code Luwrain} instance is created
 * for every application and every extension, and such instances must be kept
 * confidential.
 * <p>
 * The main event loop is implemented by {@code Base}, with event processing
 * in {@code EventDispatching}, area and window management in {@code Areas},
 * and final initialization and lifecycle handling in {@code Core}.
 * {@code EventQueue} serializes events and {@code EventResponse} describes
 * the response to a processed event.
 * <p>
 * The package also contains application and object management, commands,
 * shortcuts, extensions, jobs, file types, help sections, the UniRef
 * subsystem, search support, clipboard access, media resource players, and
 * the low-level {@code Interaction} and {@code OperatingSystem} contracts.
 * <p>
 * Threading model: the core is strongly thread-sensitive. Most core
 * operations must run on the main core thread. {@code Base.mainCoreThreadOnly()}
 * throws when called from another thread. {@code LuwrainImpl.runUiSafely}
 * runs directly on the main core thread or enqueues a runnable event, while
 * {@code LuwrainImpl.runLaterSync} must not be called from the main core
 * thread because it waits for completion.
 * <p>
 * Deprecated approaches: the legacy {@code getProperty} and
 * {@code getFileProperty} methods have been removed. Well-known paths and
 * strings must be obtained through {@code Luwrain.getPath} and
 * {@code Luwrain.getString}. {@code PropertiesBase} is retained only as a
 * compatibility marker for {@code OperatingSystem.init(PropertiesBase)}.
 * All core logging must use log4j through a class-local {@code Logger}
 * obtained from {@code LogManager.getLogger()}.
 */
package org.luwrain.core;

