// SPDX-License-Identifier: BUSL-1.1
// Copyright 2012-2026 Michael Pozhidaev <msp@luwrain.org>

package org.luwrain.core;

import org.luwrain.core.events.*;

/**
 * A fundamental entity of the LUWRAIN user interface. An area is an
 * abstraction of any working object that can be presented to a user: an
 * editable text, a table, a tree view, a form and so on.
 *
 * <p>
 * An {@code Area} combines two contracts: {@link Lines} supplies the
 * textual visual representation of the object, while {@link HotPoint}
 * supplies the position of the focused point (the "hot point") inside
 * this representation. The hot point is a generalization of the cursor.
 * It is meaningful for visual content only and tells low-vision users
 * where inside the area they should currently be focused.
 * </p>
 *
 * <p>
 * An area also behaves as an event recipient. It receives low-level input
 * through {@link #onInputEvent(InputEvent)}, system commands through
 * {@link #onSystemEvent(SystemEvent)}, and structured queries through
 * {@link #onAreaQuery(AreaQuery)}.
 * </p>
 *
 * <p>
 * Dealing with areas, the LUWRAIN core usually does not produce any speech
 * announcements automatically. Every area should do it on its own,
 * depending on the desired application behaviour. If a change occurs in an
 * area, the area should update the visual representation returned by
 * {@link #getLine(int)} and {@link #getLineCount()} and, if necessary,
 * perform the speech announcements separately.
 * </p>
 *
 * <p>
 * When an area changes its content, its name or the hot point position, it
 * must notify the core using {@code onAreaNewContent()},
 * {@code onAreaNewName()} and {@code onAreaNewHotPoint()} methods of the
 * {@link Luwrain} class. Otherwise the application may become inconsistent
 * from the user's point of view.
 * </p>
 *
 * <p>All areas should conform to the following rules:</p>
 * <ul>
 * <li>An area never knows whether it is visible on the screen; it should
 * expect that it is always visible.</li>
 * <li>The same applies to the activity status: an area should expect that
 * it is always active.</li>
 * <li>Areas may not be nested or composite.</li>
 * <li>An area may be presented on the screen only through a single window;
 * if the same document should be shown in several windows, the developer
 * should use different area instances.</li>
 * <li>An area must not return zero number of lines for its visual
 * representation; an empty area consists of a single empty line.</li>
 * <li>An area may request how many lines it expects to be visible on the
 * screen (this is needed, for example, for "page down" and "page up"
 * processing), but it never knows exactly which lines are visible.</li>
 * <li>The real length of a line on the screen is unknown because tab
 * expansion is unknown.</li>
 * </ul>
 *
 * @see Lines
 * @see HotPoint
 * @see InputEvent
 * @see SystemEvent
 * @see AreaQuery
 * @see Luwrain
 */
public interface Area extends Lines, HotPoint
{
    /**
     * Returns the human-readable name of this area.
     *
     * <p>
     * The name is normally used by the core in window titles and in speech
     * announcements identifying the area. It should be short, stable and
     * localized when possible. The returned value is expected to be
     * non-{@code null}.
     * </p>
     *
     * @return the name of this area
     */
    String getAreaName();

    /**
     * Returns the horizontal coordinate of the hot point.
     *
     * <p>
     * The coordinate is expressed in characters within the line whose index
     * is returned by {@link #getHotPointY()}. The returned value should be
     * valid for the current visual representation supplied by the
     * {@link Lines} contract.
     * </p>
     *
     * @return the zero-based character position of the hot point inside
     * the line
     */
    int getHotPointX();

    /**
     * Returns the vertical coordinate of the hot point.
     *
     * <p>
     * The coordinate is the zero-based index of the line that contains the
     * hot point. Together with {@link #getHotPointX()} it identifies a
     * single focused position inside the area.
     * </p>
     *
     * @return the zero-based index of the line containing the hot point
     */
    int getHotPointY();

    /**
     * Handles a low-level input event addressed to this area.
     *
     * <p>
     * Input events are produced by the keyboard and carry either a special
     * key or a non-special character along with the pressed modifiers. The
     * implementation may translate them into changes of its state, move the
     * hot point, perform speech announcements and so on.
     * </p>
     *
     * @param event the input event to process; must not be {@code null}
     * @return {@code true} if the event has been consumed by this area,
     * {@code false} otherwise
     * @see InputEvent
     */
    boolean onInputEvent(InputEvent event);

    /**
     * Handles a system event addressed to this area.
     *
     * <p>
     * System events represent high-level commands such as copy, paste,
     * save, refresh and similar actions. The implementation should check
     * the event code and perform the requested operation when it
     * recognizes it.
     * </p>
     *
     * @param event the system event to process; must not be {@code null}
     * @return {@code true} if the event has been handled by this area,
     * {@code false} otherwise
     * @see SystemEvent
     */
    boolean onSystemEvent(SystemEvent event);

    /**
     * Answers a query addressed to this area.
     *
     * <p>
     * The query is passed as an {@link AreaQuery} instance. If this area
     * recognizes the query and can provide the requested information, it
     * should fill the query with an answer and return {@code true}.
     * Returning {@code true} without providing an answer is not enough:
     * the core also checks whether the query actually has an answer.
     * </p>
     *
     * @param areaQuery the query to answer; must not be {@code null}
     * @return {@code true} if this area recognized and answered the query,
     * {@code false} otherwise
     * @see AreaQuery
     */
    boolean onAreaQuery(AreaQuery areaQuery);

    /**
     * Returns the actions currently available in this area.
     *
     * <p>
     * These actions are presented to the user, for example, in a context
     * menu or an action list. The set of actions may depend on the current
     * state of the area.
     * </p>
     *
     * @return the array of actions available in the current state of the
     * area
     * @see Action
     */
    Action[] getAreaActions();
}

