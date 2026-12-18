// SPDX-License-Identifier: BUSL-1.1
// Copyright 2012-2026 Michael Pozhidaev <msp@luwrain.org>

package org.luwrain.ai;

import java.util.*;

import dev.langchain4j.agent.tool.*;
import dev.langchain4j.model.chat.request.json.*;

import org.luwrain.core.*;

import static java.util.Objects.*;

public class EditAreaAiOperations implements AreaAiOperations
{
    protected final MutableMarkedLines lines;

    public EditAreaAiOperations(MutableMarkedLines lines)
    {
	this.lines = requireNonNull(lines, "lines can't be null");
    }

    @Override public List<ToolSpecification>     getToolSpecifications()
    {
	final List<ToolSpecification> tools = new ArrayList<>();
	tools.add(getTextTool());
	tools.add(insertTextTool());
	tools.add(deleteTextTool());
	tools.add(moveHotPointTool());
	return tools;
    }

    private ToolSpecification getTextTool()
    {
	return ToolSpecification.builder()
	    .name("getText")
	    .description("Returns the entire text currently present in the edit area")
	    .build();
    }

    private ToolSpecification insertTextTool()
    {
	return ToolSpecification.builder()
	    .name("insertText")
	    .description("Inserts the given text at the current cursor position")
	    .parameters(JsonObjectSchema.builder()
			.addStringProperty("text", "The text to insert")
			.required("text")
			.build())
	    .build();
    }

    private ToolSpecification deleteTextTool()
    {
	return ToolSpecification.builder()
	    .name("deleteText")
	    .description("Deletes the text between the given start and end positions")
	    .parameters(JsonObjectSchema.builder()
			.addIntegerProperty("start", "The start character position")
			.addIntegerProperty("end", "The end character position")
			.required("start", "end")
			.build())
	    .build();
    }

    private ToolSpecification moveHotPointTool()
    {
	return ToolSpecification.builder()
	    .name("moveCursor")
	    .description("Moves the cursor to the given character position")
	    .parameters(JsonObjectSchema.builder()
			.addIntegerProperty("position", "The character position to move the cursor to")
			.required("position")
			.build())
	    .build();
    }
}

