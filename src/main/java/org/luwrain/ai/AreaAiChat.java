// SPDX-License-Identifier: BUSL-1.1
// Copyright 2012-2026 Michael Pozhidaev <msp@luwrain.org>

package org.luwrain.ai;

import java.util.*;

import org.luwrain.core.*;
import org.luwrain.controls.*;

import static java.util.Objects.*;

/**
 * A console area for AI chat: a scrollable list of chat entries
 * with an editable input line.
 */
public class AreaAiChat extends ConsoleArea<AreaAiChat.Entry>
{
    private final Area area;
    private final Luwrain luwrain;
    private final AreaWrapperFactory.Disabling disabling;

    public AreaAiChat(Area area, Luwrain luwrain, AreaWrapperFactory.Disabling disabling)
    {
	this(defaultParams(luwrain), area, luwrain, disabling);
    }

    public AreaAiChat(Params<Entry> params, Area area, Luwrain luwrain, AreaWrapperFactory.Disabling disabling)
    {
	super(params);
	requireNonNull(area, "area can't be null");
	requireNonNull(disabling, "disabling can't be null");
	this.area = area;
	this.luwrain = requireNonNull(luwrain, "luwrain can't be null");
	this.disabling = disabling;
    }

    private static Params<Entry> defaultParams(Luwrain luwrain)
    {
	requireNonNull(luwrain, "luwrain can't be null");
	final Params<Entry> params = new Params<>();
	params.context = new DefaultControlContext(luwrain);
	params.name = "AI Chat";
	params.model = new ConsoleUtils.ListModel<Entry>(new ArrayList<>());
	params.appearance = new DefaultAppearance(params.context);
	return params;
    }

    private boolean close()
    {
	disabling.disableAreaWrapper();
	luwrain.onNewAreaLayout();
	return true;
    }

    /**
     * A single chat entry shown in the console list.
     */
    static public final class Entry
    {
	private final String text;

	public Entry(String text)
	{
	    this.text = requireNonNull(text, "text can't be null");
	}

	public String getText()
	{
	    return text;
	}

	@Override public String toString()
	{
	    return text;
	}
    }

    /**
     * Default appearance that shows and announces the entry text.
     */
    static public final class DefaultAppearance implements Appearance<Entry>
    {
	private final ControlContext context;

	public DefaultAppearance(ControlContext context)
	{
	    this.context = requireNonNull(context, "context can't be null");
	}

	@Override public void announceItem(Entry item)
	{
	    requireNonNull(item, "item can't be null");
	    context.say(item.getText());
	}

	@Override public String getTextAppearance(Entry item)
	{
	    requireNonNull(item, "item can't be null");
	    return item.getText();
	}
    }
}

