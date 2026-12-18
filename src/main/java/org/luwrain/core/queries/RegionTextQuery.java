// SPDX-License-Identifier: BUSL-1.1
// Copyright 2012-2026 Michael Pozhidaev <msp@luwrain.org>

package org.luwrain.core.queries;

import org.luwrain.core.*;
import static java.util.Objects.*;

public final class RegionTextQuery extends AreaQuery
{
    private String regionText = null;

    public RegionTextQuery()
    {
	super(REGION_TEXT);
    }

    public void response(String text)
    {
	requireNonNull(text, "text can't be null");
	secondResponseCheck();
	this.regionText = text;
responseTaken();
    }

    @Override public String getAnswer()
    {
	return regionText;
    }
}
