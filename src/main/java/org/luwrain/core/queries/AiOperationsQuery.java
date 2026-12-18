// SPDX-License-Identifier: BUSL-1.1
// Copyright 2012-2026 Michael Pozhidaev <msp@luwrain.org>

package org.luwrain.core.queries;

import org.luwrain.core.*;
import org.luwrain.ai.*;
import static java.util.Objects.*;

public final class AiOperationsQuery extends AreaQuery
{
    private AreaAiOperations aiOperations;

    public AiOperationsQuery()
    {
	super(AI_OPERATIONS);
    }

    public void response(AreaAiOperations aiOperations)
    {
	requireNonNull(aiOperations, "aiOperations can't be null");
	secondResponseCheck();
	this.aiOperations = aiOperations;
responseTaken();
    }

    @Override public AreaAiOperations getAnswer()
    {
	return aiOperations;
    }
}
