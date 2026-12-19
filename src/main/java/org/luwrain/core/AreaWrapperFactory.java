// SPDX-License-Identifier: BUSL-1.1
// Copyright 2012-2026 Michael Pozhidaev <msp@luwrain.org>

package org.luwrain.core;

public interface AreaWrapperFactory
{
    public interface Cancelling
    {
	void disableAreaWrapper();
    }

    Area createAreaWrapper(Area areaToWrap, Cancelling cancelling);
}
