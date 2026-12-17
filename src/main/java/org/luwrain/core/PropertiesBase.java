// SPDX-License-Identifier: BUSL-1.1
// Copyright 2012-2026 Michael Pozhidaev <msp@luwrain.org>

package org.luwrain.core;

/**
 * Deprecated legacy marker interface.
 * <p>
 * This interface previously declared the {@code getProperty} and
 * {@code getFileProperty} methods. Those methods are now considered a
 * deprecated approach and have been removed from the {@link Luwrain}
 * interface. Property lookup should be done through the dedicated core
 * methods, such as {@link Luwrain#getPath} for well-known paths and
 * {@link Luwrain#getString} for well-known strings.
 * <p>
 * The interface is retained only to keep the signature of
 * {@link OperatingSystem#init(PropertiesBase)} unchanged.
 *
 * @deprecated Do not use this interface for new code.
 */
@Deprecated
public interface PropertiesBase
{
}
