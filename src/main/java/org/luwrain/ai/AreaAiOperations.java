// SPDX-License-Identifier: BUSL-1.1
// Copyright 2012-2026 Michael Pozhidaev <msp@luwrain.org>

package org.luwrain.ai;

import java.util.*;
import dev.langchain4j.agent.tool.*;

public interface AreaAiOperations
{
    List<ToolSpecification>     getToolSpecifications();
}
