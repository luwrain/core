// SPDX-License-Identifier: BUSL-1.1
// Copyright 2012-2026 Michael Pozhidaev <msp@luwrain.org>

package org.luwrain.ai;

import java.util.*;

import dev.langchain4j.data.message.*;
import dev.langchain4j.memory.*;
import dev.langchain4j.memory.chat.*;
import dev.langchain4j.model.chat.*;
import dev.langchain4j.model.openai.*;
import dev.langchain4j.service.*;
    

import org.luwrain.core.*;
import org.luwrain.core.events.*;
import org.luwrain.controls.*;
import org.luwrain.controls.console.*;

import static java.util.Objects.*;

/**
 * A console area for AI chat: a scrollable list of chat entries
 * with an editable input line.
 */
public class AreaAiChat extends ConsoleArea<ChatMessage> implements ConsoleArea.InputHandler
{
                private final ChatMemory chatMemory = MessageWindowChatMemory.withMaxMessages(1000);
    private final ChatModel model;
    private final Assistant assistant;
    private final Area area;
    private final Luwrain luwrain;
    private final AreaWrapperFactory.Cancelling cancelling;

    public AreaAiChat(Area area, Luwrain luwrain,
		      AreaWrapperFactory.Cancelling cancelling, org.luwrain.settings.ai.Config config)
    {
	this(defaultParams(luwrain), area, luwrain, cancelling, config);
    }

    public AreaAiChat(Params<ChatMessage> params, Area area, Luwrain luwrain,
		      AreaWrapperFactory.Cancelling cancelling, org.luwrain.settings.ai.Config config)
    {
	super(params);
	requireNonNull(area, "area can't be null");
	requireNonNull(cancelling, "cancelling can't be null");
	requireNonNull(config, "config can't be null");
	this.area = area;
	this.luwrain = requireNonNull(luwrain, "luwrain can't be null");
	this.cancelling = cancelling;
	setConsoleInputHandler(this);
	this.model = OpenAiChatModel.builder()
	.baseUrl(config.getOpenAiEndpoint())
	.apiKey(config.getOpenAiApiKey())
	.modelName(config.getOpenAiModel())
	.build();
	this.assistant = AiServices.builder(Assistant.class)
        .chatModel(model)
        .chatMemory(chatMemory)
	.systemMessage(config.getSystemPrompt())
        .build();
    }

    private static Params<ChatMessage> defaultParams(Luwrain luwrain)
    {
	requireNonNull(luwrain, "luwrain can't be null");
	final Params<ChatMessage> params = new Params<>();
	params.context = new DefaultControlContext(luwrain);
	params.name = "AI Chat";
	params.inputPrefix = "AI>";
	params.model = new ListModel<ChatMessage>(new ArrayList<>());
	params.appearance = new DefaultAppearance(params.context);
	return params;
    }

    @Override public InputHandler.Result onConsoleInput(ConsoleArea area,String text)
    {
	luwrain.message(assistant.chat(text));
	updateConsoleItems();
		return InputHandler.Result.CLEAR_INPUT;
    }

    @Override public boolean onInputEvent(InputEvent event)
    {
	requireNonNull(event, "event");
	if (!event.isModified() && event.isSpecial())
	    switch(event.getSpecial())
	    {
	    case ESCAPE:
		return close();
	    default:
		return super.onInputEvent(event);
	    }
	return super.onInputEvent(event);
    }

    private void updateConsoleItems()
    {
	final var l = ((ListModel<ChatMessage>)getConsoleModel()).getSource();
	l.clear();
	l.addAll(chatMemory.messages());
    }

    private boolean close()
    {
	cancelling.disableAreaWrapper();
	luwrain.onNewAreaLayout();
	return true;
    }

    /**
     * Default appearance that shows and announces the entry text.
     */
    static public final class DefaultAppearance implements Appearance<ChatMessage>
    {
	private final ControlContext context;

	public DefaultAppearance(ControlContext context)
	{
	    this.context = requireNonNull(context, "context can't be null");
	}

	@Override public void announceItem(ChatMessage item)
	{
	    requireNonNull(item, "item can't be null");

	}

	@Override public String getTextAppearance(ChatMessage item)
	{
	    requireNonNull(item, "item can't be null");
	    return item.toString();
	}
    }

    interface Assistant
    {
	String chat(
		    @dev.langchain4j.service.UserMessage String message);
    }
}

