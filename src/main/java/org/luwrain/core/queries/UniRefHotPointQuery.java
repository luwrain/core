// SPDX-License-Identifier: BUSL-1.1
// Copyright 2012-2026 Michael Pozhidaev <msp@luwrain.org>

package org.luwrain.core.queries;

import org.luwrain.core.*;

public final class UniRefHotPointQuery extends AreaQuery
{
    private String uniRef = null;

    public UniRefHotPointQuery()
    {
	super(UNIREF_HOT_POINT);
    }

    public void answer(String uniRef)
    {
	NullCheck.notEmpty(uniRef, "uniRef");
	secondResponseCheck();
	this.uniRef = uniRef;
responseTaken();
    }

    @Override public String getAnswer()
    {
	return uniRef;
    }
}
