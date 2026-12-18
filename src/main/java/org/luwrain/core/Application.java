// SPDX-License-Identifier: BUSL-1.1
// Copyright 2012-2026 Michael Pozhidaev <msp@luwrain.org>

package org.luwrain.core;

/**
 * A general interface for objects suitable for running in LUWRAIN as an
 * application.
 *
 * <p>
 * Applications in LUWRAIN are objects which provide interactive features
 * to users. They offer a set of interactive {@link Area areas} forming a
 * working space. The arrangement of these areas is described by an
 * {@link AreaLayout} returned from {@link #getAreaLayout()}.
 * </p>
 *
 * <p>
 * An application instance is created by client code with only preliminary
 * initialization. The main initialization happens in
 * {@link #onLaunchApp(Luwrain)} after a reference to a {@link Luwrain}
 * object is obtained. This {@code Luwrain} object gives access to core
 * features and also serves as an identifier of a particular application
 * instance.
 * </p>
 *
 * <p>
 * Each application class may have multiple instances running
 * simultaneously. However, the LUWRAIN core can maintain so-called mono
 * applications that support only one instance at any given time (for
 * example, it is pointless to run several control panels). If an
 * application must be a mono application, it should implement the
 * {@link MonoApp} interface instead of this one.
 * </p>
 *
 * @see Area
 * @see AreaLayout
 * @see Luwrain
 * @see MonoApp
 * @since 1.0
 */
public interface Application
{
    /**
     * Notifies the application that it is being closed.
     *
     * <p>
     * This method is called by the core when the application is no longer
     * needed. The implementation should release all resources it has
     * acquired, stop background activity and perform any other required
     * cleanup. After this method returns, the core may discard all
     * references to this application instance.
     * </p>
     */
    void onAppClose();

    /**
     * Returns the human-readable name of this application.
     *
     * <p>
     * The name is used for announcements, application switching and
     * similar purposes. It should be short, localized when possible and
     * stable during the application lifetime.
     * </p>
     *
     * @return the application name
     */
    String getAppName();

    /**
     * Returns the current layout of interactive areas provided by this
     * application.
     *
     * <p>
     * The layout describes up to three areas and how they are arranged on
     * the screen. The returned layout must be valid, that is, its
     * {@link AreaLayout#isValid()} method should return {@code true}.
     * </p>
     *
     * @return the current area layout of the application
     * @see AreaLayout
     */
    AreaLayout getAreaLayout();

    /**
     * Performs the main initialization of this application instance.
     *
     * <p>
     * This method is called once by the core after the application object
     * has been created and a dedicated {@link Luwrain} facade has been
     * prepared for it. All substantial initialization should happen here
     * rather than in the constructor. The supplied {@code luwrain} object
     * must be used as the application's own interface to the core and must
     * be kept confidential.
     * </p>
     *
     * @param luwrain the LUWRAIN facade prepared specifically for this
     * application instance; must not be {@code null}
     * @return the initialization result; must not be {@code null}
     * @see InitResult
     * @see Luwrain
     */
    InitResult onLaunchApp(Luwrain luwrain);
}

