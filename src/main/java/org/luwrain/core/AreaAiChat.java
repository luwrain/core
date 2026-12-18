// SPDX-License-Identifier: BUSL-1.1
// Copyright 2012-2026 Michael Pozhidaev <msp@luwrain.org>

package org.luwrain.core;

import org.luwrain.core.*;
import org.luwrain.core.events.*;
import org.luwrain.core.queries.*;
import org.luwrain.util.*;

import static java.util.Objects.*;

public class AreaAiChat
{
    private final Area area;
    private final Luwrain luwrain;
    private final AreaWrapperFactory.Disabling disabling;

    public AreaAiChat(Area area, Luwrain luwrain, AreaWrapperFactory.Disabling disabling)
    {
	requireNonNull(area, "area can't be null");
	requireNonNull(disabling, "disabling can't be null");
	this.area = area;
	this.luwrain = requireNonNull(luwrain, "luwrain can't be null");
	this.disabling = disabling;
    }

    private boolean close()
    {
disabling.disableAreaWrapper();
	luwrain.onNewAreaLayout();
	return true;
    }
}
