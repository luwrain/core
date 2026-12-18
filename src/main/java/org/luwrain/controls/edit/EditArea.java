// SPDX-License-Identifier: BUSL-1.1
// Copyright 2012-2026 Michael Pozhidaev <msp@luwrain.org>

package org.luwrain.controls.edit;

import java.util.*;
import java.util.concurrent.atomic.*;
import org.apache.logging.log4j.*;

import org.luwrain.core.*;
import org.luwrain.core.queries.*;
import org.luwrain.core.events.*;
import org.luwrain.controls.*;
import org.luwrain.ai.*;
import org.luwrain.script.core.*;
import org.luwrain.script.controls.*;

import static org.luwrain.core.NullCheck.*;

import static java.util.Objects.*;
import static java.util.stream.Collectors.*;
import static org.luwrain.script.Hooks.*;

public class EditArea extends NavigationArea
{
    static private final Logger log = LogManager.getLogger();

public interface Appearance extends MultilineEdit.Appearance
{
    void announceLine(int index, String line);
}

    public interface ChangeListener
    {
	void onEditChange(EditArea editArea, MarkedLines lines, HotPoint hotPoint);
    }

    public interface EditUpdating
    {
	boolean editUpdate(MutableMarkedLines lines, HotPointControl hotPoint);
    }

    public interface InputEventListener
    {
	boolean onEditAreaInputEvent(EditArea area, InputEvent event);
    }

    public interface EditFactory
    {
	MultilineEdit newMultilineEdit(MultilineEdit.Params params);
    }

    static public final class Params
    {
	public Params() {}
	public Params(ControlContext context)
	{
	    requireNonNull(context, "context can't be null");
	    this.context = context;
	    this.appearance = new DefaultEditAreaAppearance(context);
	    this.inputEventListeners = new ArrayList<>();
	    this.inputEventListeners.add(
					 (edit, event) -> edit.update( (lines, hotPoint) -> chainOfResponsibilityNoExc(context, TEXT_INPUT_ML, new Object[]{
			    //			    new EditAreaObj(edit, lines),
			    			    new EditUpdateObj(lines, hotPoint),
			    new InputEventObj(event)
						 })));
	    this.inputEventListeners.add(
					 					 (edit, event) -> edit.update( (lines, hotPoint) -> chainOfResponsibilityNoExc(context, TEXT_INPUT_SL, new Object[]{
			    			    new EditSingleLineUpdateObj(lines, hotPoint),
			    new InputEventObj(event)
			}))


		);
	}

	public ControlContext context;
	public Appearance appearance;
	public String name = "";
	public MutableMarkedLines content;
	public List<ChangeListener> changeListeners;
		public List<InputEventListener> inputEventListeners;
	public EditFactory editFactory;
	public EditAreaAiOperations aiOperations;
    }

    protected final MutableMarkedLines content;
    protected final MultilineEditTranslator translator;
    protected final Appearance appearance;
    protected String areaName = "";
    protected final List<ChangeListener> changeListeners = new ArrayList<>();
    protected final MultilineEdit edit;
    protected final List<InputEventListener> inputEventListeners;
    protected final EditAreaAiOperations aiOperations;

    public EditArea(Params params)
    {
	super(params.context);
	requireNonNull(params, "params can't be null");
	requireNonNull(params.appearance, "params.appearance can't be null");
	requireNonNull(params.name, "params.name can't be null");
	this.areaName = params.name;
	this.content = params.content != null?params.content:new MutableMarkedLinesImpl();
	this.appearance = params.appearance;
	if (params.changeListeners != null)
	    this.changeListeners.addAll(params.changeListeners);
	this.translator = new MultilineEditTranslator(content, this);
	this.edit = createEdit(params);
	if (params.inputEventListeners != null)
	    this.inputEventListeners = new ArrayList<>(params.inputEventListeners); else
	    this.inputEventListeners = new ArrayList<>();
	this.aiOperations = params.aiOperations;
    }

public void setChangeListeners(List<ChangeListener> listeners)
{
requireNonNull(listeners, "listeners can't be null");
this.changeListeners.clear();
this.changeListeners.addAll(listeners);
}

    protected MultilineEdit createEdit(Params areaParams)
    {
	requireNonNull(areaParams, "areaParams can't be null");
	if (areaParams.editFactory != null)
	{
	    final var params = new MultilineEdit.Params();
	    params.context = context;
	    params.model = translator;
	    params.appearance = areaParams.appearance;
	    params.regionPoint = regionPoint;
	    final var edit = areaParams.editFactory.newMultilineEdit(params);
	    if (edit != null)
		return edit;
	}
	final var params = new MultilineEdit.Params();
	params.context = context;
	params.model = translator;
	params.appearance = areaParams.appearance;
	params.regionPoint = regionPoint;
	return new MultilineEdit(params);
    }

    public MultilineEdit getEdit()
    {
	return edit;
    }

    @Override public int getLineCount()
    {
	final int value = content.getLineCount();
	return value > 0?value:1;
    }

    @Override public String getLine(int index)
    {
	if (index < 0)
	    throw new IllegalArgumentException("index (" + index + ") may not be negative");
	if (index >= content.getLineCount())
	    return "";
	final String line = content.getLine(index);
	return line != null?line:"";
    }

    public void setLine(int index, String line)
    {
	requireNonNull(line, "line can't be null");
	if (index < 0)
	    throw new IllegalArgumentException("index (" + index + ") may not be negative");
	content.setLine(index, line);
	context.onAreaNewContent(this);
    }

    @Override public String getAreaName()
    {
	return areaName;
    }

    public void setAreaName(String areaName)
    {
	NullCheck.notNull(areaName, "areaName");
	this.areaName = areaName;
	context.onAreaNewName(this);
    }

    public List<String> getTextAsList()
    {
	return content.getLines();
    }

    public String[] getText()
    {
	return content.getLinesAsArray();
    }

        public String getText(String lineSeparator)
    {
	requireNonNull(lineSeparator, "lineSeparator");
	return content.getLines().stream().collect(joining(lineSeparator));
    }

    public void setText(String[] lines)
    {
	NullCheck.notNullItems(lines, "lines");
	content.setLines(lines);
	context.onAreaNewContent(this);
	setHotPoint(getHotPointX(), getHotPointY());
    }

    public boolean update(EditUpdating updating)
    {
	requireNonNull(updating, "updating can't be null");
	if (!updating.editUpdate(content, this))
	{
	    redraw();
return false;
	}
	redraw();
notifyChangeListeners();
return true;
    }

    public void clear()
    {
	content.clear();
	context.onAreaNewContent(this);
	setHotPoint(0, 0);
    }

    public MutableMarkedLines getContent()
    {
	return content;
    }

    public void refresh()
    {
	redraw();
	context.onAreaNewName(this);
    }

    @Override public boolean onInputEvent(InputEvent event)
    {
	requireNonNull(event, "event can't be null");
	if (inputEventListeners != null)
	    for(InputEventListener l: inputEventListeners)
		if (l.onEditAreaInputEvent(this, event))
		    return true;
	if (edit.onInputEvent(event))
	{
	    if (translator.commit())
	    {
		refresh();
		notifyChangeListeners();
	    }
	    return true;
	}
	return super.onInputEvent(event);
    }

    @Override public boolean onSystemEvent(SystemEvent event)
    {
	requireNonNull(event, "event can't be null");
	if (edit.onSystemEvent(event))
	{
	    if (translator.commit())
	    {
		refresh();
		notifyChangeListeners();
	    }
	    return true;
	}
	return super.onSystemEvent(event);
    }

    @Override public boolean onAreaQuery(AreaQuery query)
    {
	requireNonNull(query, "query can't be null");
	switch(query.getQueryCode())
	{
	case AreaQuery.AI_OPERATIONS:
	    if (aiOperations == null)
		return false;
	    if (query instanceof AiOperationsQuery aiOperationsQuery)
	    {
		aiOperationsQuery.response(aiOperations);
		return true;
	    }
	    return false;
	}
	if (edit.onAreaQuery(query))
	    return true;
	return super.onAreaQuery(query);
    }

        @Override public void announceLine(int index, String line)
    {
	requireNonNull(line, "line can't be null");
	appearance.announceLine(index, line);
    }

    public Appearance getEditAppearance()
    {
	return this.appearance;
    }

    protected String getTabSeq()
    {
	return "\t";
    }

    protected void notifyChangeListeners()
    {
	for(ChangeListener l: this.changeListeners)
	    l.onEditChange(this, content, this);
    }
}
