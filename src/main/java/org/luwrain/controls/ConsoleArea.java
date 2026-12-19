// SPDX-License-Identifier: BUSL-1.1
// Copyright 2012-2026 Michael Pozhidaev <msp@luwrain.org>

package org.luwrain.controls;

import org.luwrain.core.*;
import org.luwrain.core.events.*;
import org.luwrain.core.queries.*;
import org.luwrain.i18n.LangStatic;//FIXME:deleting

import static java.util.Objects.*;
import static org.luwrain.core.DefaultEventResponse.*;

/**
 * A visual area that combines a list of model items with a single editable
 * input line.
 *
 * <p>The input line can be placed either at the top or at the bottom of the
 * area. The list items and the input line are exposed as a single
 * {@code Lines} implementation, so this area can be used anywhere a regular
 * area is expected.</p>
 *
 * <p>The area does not modify the model. It uses {@link Model} to read items,
 * {@link Appearance} to display and announce them, {@link ClickHandler} to
 * react to item activation, and {@link InputHandler} to process text
 * submitted from the input line.</p>
 *
 * @param <E> the type of items displayed in the list
 */
public class ConsoleArea<E> extends NavigationArea implements  EmbeddedEditLines
{
    /**
     * Position of the editable input line inside the area.
     */
    public enum InputPos {TOP, BOTTOM};

    /**
     * Provides the list items displayed by the console area.
     *
     * @param <E> the type of items in the model
     */
    public interface Model<E>
    {
	/**
	 * Returns the total number of items.
	 *
	 * @return the number of items in the model
	 */
	int getItemCount();

	/**
	 * Returns the item at the specified zero-based index.
	 *
	 * @param index the item index
	 * @return the item at the given index
	 * @throws IllegalArgumentException if the index is out of bounds
	 */
	E getItem(int index);
    }

    /**
     * Controls how list items are displayed and announced.
     *
     * @param <E> the type of items in the list
     */
    public interface Appearance<E> 
    {
	/**
	 * Announces the specified item to the user.
	 *
	 * @param item the item to announce
	 */
	void announceItem(E item);

	/**
	 * Returns the textual representation of the specified item for display.
	 *
	 * @param item the item to render
	 * @return the text representation of the item
	 */
	String getTextAppearance(E item);
    }

    /**
     * Handles activation of a list item.
     *
     * @param <E> the type of items in the list
     */
    public interface ClickHandler<E>
    {
	/**
	 * Called when the user activates a list item.
	 *
	 * @param area the console area that received the activation
	 * @param index the model index of the activated item
	 * @param obj the activated item
	 * @return true if the event has been consumed, false otherwise
	 */
	boolean onConsoleClick(ConsoleArea area, int index, E obj);
    }

    /**
     * Handles text submitted from the input line.
     */
    public interface InputHandler
    {
	/**
	 * Outcome of input processing.
	 */
	public enum Result {REJECTED, OK, CLEAR_INPUT};

	/**
	 * Called when the user submits the input line.
	 *
	 * @param area the console area that received the input
	 * @param text the current input text
	 * @return the result of processing the submitted text
	 */
	Result onConsoleInput(ConsoleArea area, String text);
    }

    /**
     * Configuration for {@link ConsoleArea}.
     *
     * @param <E> the type of items in the list
     */
    static public class Params<E>
    {
	/** The control context. Required. */
	public ControlContext context = null;
	/** The area name. Required. */
	public String name = "";
	/** The item model. Required. */
	public Model<E> model = null;
	/** The item appearance. Required. */
	public Appearance<E> appearance = null;
	/** The optional item activation handler. */
	public ClickHandler<E> clickHandler = null;
	/** The optional input submission handler. */
	public InputHandler inputHandler = null;
	/** The position of the input line. The default is {@link InputPos#TOP}. */
	public InputPos inputPos = InputPos.TOP;
	/** The prefix displayed before the entered input text. */
	public String inputPrefix = ">";
    }

    /** The area name. */
    protected String areaName = "";
    /** The item model. */
    protected Model<E> consoleModel;
    /** The item appearance. */
    protected final Appearance<E> consoleAppearance;
    /** The optional item activation handler. */
    protected ClickHandler<E> consoleClickHandler = null;
    /** The optional input submission handler. */
    protected InputHandler consoleInputHandler = null;
    /** The embedded edit control used for the input line. */
    protected final EmbeddedEdit edit;
    /** The position of the input line. */
    protected final InputPos inputPos;

    /** The prefix displayed before the entered input text. */
    protected String enteringPrefix = "";
    /** The current input text. */
    protected String enteringText = "";

    /**
     * Creates a new console area using the supplied parameters.
     *
     * @param params the area configuration; must not be null and must contain
     * non-null values for {@code context}, {@code model}, {@code appearance},
     * {@code name}, {@code inputPos}, and {@code inputPrefix}
     */
    public ConsoleArea(Params<E> params)
    {
	super(params.context);
	requireNonNull(params, "params can't be null");
	NullCheck.notNull(params.model, "params.model");
	NullCheck.notNull(params.appearance, "params.appearance");
	NullCheck.notNull(params.name, "params.name");
	NullCheck.notNull(params.inputPos, "params.inputPos");
	NullCheck.notNull(params.inputPrefix, "params.inputPrefix");
	this.inputPos = params.inputPos;
	this.consoleModel = params.model;
	this.consoleAppearance = params.appearance;
	this.consoleClickHandler = params.clickHandler;
	this.consoleInputHandler = params.inputHandler;
	this.enteringPrefix = params.inputPrefix;
	this.areaName = params.name;
	this.edit = new EmbeddedEdit(context, this, this, regionPoint, 0, 0);
	refresh();
	moveHotPointToInput();
    }

    /**
     * Sets the handler invoked when a list item is activated.
     *
     * @param clickHandler the click handler; may be null to disable item activation
     */
    public void setConsoleClickHandler(ClickHandler<E> clickHandler)
    {
	this.consoleClickHandler = clickHandler;
    }

    /**
     * Sets the handler invoked when the input line is submitted.
     *
     * @param inputHandler the input handler; may be null to disable input processing
     */
    public void setConsoleInputHandler(InputHandler inputHandler)
    {
	this.consoleInputHandler = inputHandler;
    }

    //TODO: Javadoc
    public Model<E> getConsoleModel()
    {
	return consoleModel;
    }

    /**
     * Moves the hot point to the input line at the position immediately after
     * the input prefix.
     */
    public void moveHotPointToInput()
    {
	setHotPoint(enteringPrefix.length(), getEnteringLineIndex());
    }

    /**
     * Sets the prefix displayed before the entered input text.
     *
     * @param prefix the new input prefix; must not be null
     */
    public void setInputPrefix(String prefix)
    {
	requireNonNull(prefix, "prefix can't be null");
	this.enteringPrefix = prefix;
	refresh();
    }

    /**
     * Sets the current input text.
     *
     * @param value the new input text; must not be null
     */
    public void setInput(String value)
    {
	requireNonNull(value, "value can't be null");
	this.enteringText = value;
	refresh();
    }

    /**
     * Refreshes the visible content and clamps the hot point to valid bounds.
     *
     * <p>This method should be called after the model or the input line is
     * changed in a way that affects the area layout.</p>
     */
    public void refresh()
    {
	edit.setNewOffset(enteringPrefix.length(), getEnteringLineIndex());
	context.onAreaNewContent(this);
	if (getHotPointY() >= getLineCount())
	    setHotPointY(getLineCount() - 1);
	final String line = getLine(getHotPointY());
	if (getHotPointX() > line.length())
	    setHotPointX(line.length());
    }

    /**
     * Returns the model item index under the current hot point.
     *
     * @return the selected item index, or -1 if the hot point is not on a model item
     */
    public int getSelectedIndex()
    {
	return getExistingItemIndexOnLine(getHotPointY());
    }

    /**
     * Returns the item under the current hot point.
     *
     * @return the selected item, or null if there is no selected item
     */
    public E selected()
    {
	final int index = getSelectedIndex();
	return index >= 0?consoleModel.getItem(index):null;
    }

    /**
     * Returns the model item index corresponding to the specified visible line.
     *
     * @param lineIndex the visible line index
     * @return the model item index, or -1 if the line is not a model item
     * @throws IllegalArgumentException if the line index is negative
     */
    public int getExistingItemIndexOnLine(int lineIndex)
    {
	if (lineIndex < 0)
	    throw new IllegalArgumentException("lineIndex may not be negative (" + lineIndex + ")");
	switch(inputPos)
	{
	case TOP:
	    if (lineIndex == 0)
		return -1;
	    if (lineIndex - 1 < consoleModel.getItemCount())
		return lineIndex - 1;
	    return -1;
	case BOTTOM:
	    if (lineIndex < consoleModel.getItemCount())
		return lineIndex;
	    return -1;
	default:
	    return -1;
	}
    }

    @Override protected boolean onAltHome(InputEvent event)
    {
	requireNonNull(event, "event can't be null");
	if (this.inputPos != InputPos.TOP)
	    return super.onAltHome(event);
	moveHotPointToInput();
	if (enteringText.isEmpty())
	    context.setEventResponse(hint(Hint.EMPTY_LINE)); else
	    if (enteringText.trim().isEmpty())
		context.setEventResponse(hint(Hint.SPACES)); else
		context.setEventResponse(text(enteringText));
	return true;
    }

        @Override protected boolean onAltEnd(InputEvent event)
    {
	requireNonNull(event, "event can't be null");
	if (this.inputPos != InputPos.BOTTOM)
	    return super.onAltEnd(event);
	moveHotPointToInput();
	if (enteringText.isEmpty())
	    context.setEventResponse(DefaultEventResponse.hint(Hint.EMPTY_LINE)); else
	    if (enteringText.trim().isEmpty())
		context.setEventResponse(DefaultEventResponse.hint(Hint.SPACES)); else
		context.setEventResponse(DefaultEventResponse.text(enteringText));
	return true;
    }

    @Override public int getLineCount()
    {
	return consoleModel.getItemCount() + 2;
    }

    @Override public String getLine(int index)
    {
	if (index < 0 || index >= consoleModel.getItemCount() + 1)
	    return "";
	switch(inputPos)
	{
	case TOP:
	    if (index == 0)
		return enteringPrefix + enteringText;
	    if (index - 1< consoleModel.getItemCount())
		return consoleAppearance.getTextAppearance(consoleModel.getItem(index - 1));
	    return "";
	case BOTTOM:
	    if (index < consoleModel.getItemCount())
		return consoleAppearance.getTextAppearance(consoleModel.getItem(index));
	    if (index == consoleModel.getItemCount())
		return enteringPrefix + enteringText;
	    return "";
	default:
	    return "";
	}
    }

    @Override public String getAreaName()
    {
	return areaName;
    }

    @Override public boolean onInputEvent(InputEvent event)
    {
	requireNonNull(event, "event can't be null");
	if (!edit.isPosCovered(getHotPointX(), getHotPointY()) && !event.isSpecial())
	    setHotPoint(enteringPrefix.length() + enteringText.length(), getEnteringLineIndex());
	if (edit.isPosCovered(getHotPointX(), getHotPointY()))
	{
	    if (event.isSpecial() && !event.isModified())
		switch(event.getSpecial())
		{
		case ENTER:
		    return onEnterInEdit();
		}
	    if (edit.onInputEvent(event))
		return true;
	}

    if (event.isSpecial() && !event.isModified())
	switch(event.getSpecial())
	{
	case ENTER:
	    {
		final int index = getExistingItemIndexOnLine(getHotPointY());
		if (index >= 0)
		{
		    if (consoleClickHandler == null)
			return false;
		    return consoleClickHandler.onConsoleClick(this, index, consoleModel.getItem(index));
		}
	    }
	    break;
	}

	return super.onInputEvent(event);
    }

    @Override public boolean onSystemEvent(SystemEvent event)
    {
	requireNonNull(event, "event can't be null");
	if (event.getType() != SystemEvent.Type.REGULAR)
	    return super.onSystemEvent(event);
	if (edit.isPosCovered(getHotPointX(), getHotPointY()) && edit.onSystemEvent(event))
	    return true;
	switch(event.getCode())
	{
	case OK:
	    if (edit.isPosCovered(getHotPointX(), getHotPointY()))
		return onEnterInEdit();
	    return false;
	default:
	    return super.onSystemEvent(event);
	}
    }

    @Override public boolean onAreaQuery(AreaQuery query)
    {
	requireNonNull(query, "query can't be null");
	if (edit.isPosCovered(getHotPointX(), getHotPointY()) && edit.onAreaQuery(query))
	    return true;
	return super.onAreaQuery(query);
    }

    @Override protected boolean onMoveDown(InputEvent event)
    {
	final int count = getValidLineCount();
	this.hotPointY = this.hotPointY < count?hotPointY:count - 1;
	if (hotPointY + 1 >= count)
	{
	    if (count == 1)
		context.setEventResponse(DefaultEventResponse.hint(Hint.NO_LINES_BELOW, context.staticStr(LangStatic.NO_LINES_BELOW) + " " + getLineNotNull(0))); else
		context.setEventResponse(DefaultEventResponse.hint(Hint.NO_LINES_BELOW));
	    return true;
	}
	++this.hotPointY;
	final String nextLine = getLineNotNull(hotPointY);
	this.hotPointX = 0;
	context.onAreaNewHotPoint(this);
	announceLine(hotPointY, nextLine);
	return true;
    }

    @Override protected boolean onMoveUp(InputEvent event)
    {
	final int count = getValidLineCount();
	this.hotPointY = this.hotPointY < count?hotPointY:count - 1;
	if (hotPointY == 0)
	{
	    if (count == 1)
		context.setEventResponse(DefaultEventResponse.hint(Hint.NO_LINES_ABOVE, context.staticStr(LangStatic.NO_LINES_ABOVE) + " " + getLineNotNull(0))); else
		context.setEventResponse(DefaultEventResponse.hint(Hint.NO_LINES_ABOVE));
	    return true;
	}
	--this.hotPointY;
	final String prevLine = getLineNotNull(hotPointY);
	this.hotPointX = 0;
	context.onAreaNewHotPoint(this);
	announceLine(hotPointY, prevLine);
	return true;
    }

    @Override public void setEmbeddedEditLine(int x, int y, String line)
    {
	requireNonNull(line, "line can't be null");
	enteringText = line;
	refresh();
    }

    @Override public String getEmbeddedEditLine(int x,int y)
    {
	return enteringText;
    }

    @Override public void announceLine(int index, String line)
    {
	requireNonNull(line, "line can't be null");
	switch(inputPos)
	{
	case BOTTOM:
	    if (index < consoleModel.getItemCount())
	    {
		consoleAppearance.announceItem(consoleModel.getItem(index));
		return;
	    }
	    if (!line.isEmpty())
		context.say(line ); else
		context.setEventResponse(DefaultEventResponse.hint(Hint.EMPTY_LINE));
	    return;
	case TOP:
	    if (index > 0 && index - 1 < consoleModel.getItemCount())
	    {
		consoleAppearance.announceItem(consoleModel.getItem(index - 1));
		return;
	    }
	    if (!line.isEmpty())
		context.say(line ); else
		context.setEventResponse(DefaultEventResponse.hint(Hint.EMPTY_LINE));
	    return;
	}
    }

    /**
     * Returns the visible line index of the input line.
     *
     * @return the index of the input line for the current {@link #inputPos}
     */
    protected int getEnteringLineIndex()
    {
	switch(inputPos)
	{
	case BOTTOM:
	    return consoleModel.getItemCount();
	case TOP:
	    return 0;
	default:
	    return 0;
	}
    }

    /**
     * Processes Enter while the hot point is inside the input line.
     *
     * <p>If an input handler is set and the input text is not empty, the
     * handler is called with the current input text. The input line is cleared
     * only when the handler returns {@link InputHandler.Result#CLEAR_INPUT}.</p>
     *
     * @return true if the event was consumed, false otherwise
     */
    protected boolean onEnterInEdit()
    {
	if (consoleInputHandler == null || enteringText.isEmpty())
	    return false;
	final InputHandler.Result res = consoleInputHandler.onConsoleInput(this, enteringText);
	if (res == null)
	    return false;
	switch(res)
	{
	case REJECTED:
	    return false;
	case CLEAR_INPUT:
	enteringText = "";
	break;
	}
	refresh();
	return true;
    }
}

