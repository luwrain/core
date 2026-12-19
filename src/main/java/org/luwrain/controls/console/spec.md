# ConsoleArea Specification

This document describes the purpose, structure, and usage of `ConsoleArea` and its helper class `ConsoleUtils` in the LUWRAIN project.

## 1. Overview

`ConsoleArea` is a reusable visual area that combines two things:

- A scrollable list of model items.
- An editable input line that is always visible either at the top or at the bottom of the area.

The list items and the input line are presented as a single `Lines` implementation, so the surrounding navigation and window machinery treats `ConsoleArea` like any other area.

`ConsoleArea` is generic over the list item type `E`.

Package:

- `org.luwrain.controls.ConsoleArea<E>`

Related helper:

- `org.luwrain.controls.ConsoleUtils`

`ConsoleUtils` provides ready-made `ConsoleArea.Model<E>` implementations for arrays and lists.

## 2. Type hierarchy and implemented contracts

`ConsoleArea<E>`:

- Extends `NavigationArea`.
- Implements `EmbeddedEditLines`.

Because it extends `NavigationArea`, it inherits area navigation behavior and the `regionPoint` field used by the embedded edit control.

Because it implements `EmbeddedEditLines`, it integrates with the `EmbeddedEdit` class, which handles cursor movement and editing inside the input line.

## 3. Nested types

### 3.1 InputPos

```java
public enum InputPos {TOP, BOTTOM}
```

Determines where the input line is placed:

- `TOP` means the input line is the first line of the area.
- `BOTTOM` means the input line is the last line of the area.

The default value used by `Params` is `TOP`.

### 3.2 Model

```java
public interface Model<E>
{
    int getItemCount();
    E getItem(int index);
}
```

The data source for list items.

- `getItemCount()` returns the number of items.
- `getItem(int index)` returns the item at the given zero-based index.

The model is not modified by `ConsoleArea`.

### 3.3 Appearance

```java
public interface Appearance<E>
{
    void announceItem(E item);
    String getTextAppearance(E item);
}
```

Controls how list items are shown and spoken.

- `announceItem(E item)` is called when an item should be announced to the user.
- `getTextAppearance(E item)` returns the textual representation of an item for display.

### 3.4 ClickHandler

```java
public interface ClickHandler<E>
{
    boolean onConsoleClick(ConsoleArea area, int index, E obj);
}
```

Called when the user activates a list item, usually with Enter while the hot point is on an item.

- `index` is the model index of the activated item.
- `obj` is the item object.
- The return value follows the normal LUWRAIN event-handling convention: `true` means the event was consumed.

### 3.5 InputHandler

```java
public interface InputHandler
{
    public enum Result {REJECTED, OK, CLEAR_INPUT}

    Result onConsoleInput(ConsoleArea area, String text);
}
```

Called when the user submits the input line, usually with Enter while the hot point is in the input line.

- `area` is the console area that received the input.
- `text` is the current input text.

`Result` values:

- `REJECTED` means the input was not accepted and the input line is left unchanged.
- `OK` means the input was accepted and the input line is left unchanged.
- `CLEAR_INPUT` means the input was accepted and the input line should be cleared.

### 3.6 Params

```java
static public class Params<E>
{
    public ControlContext context = null;
    public String name = "";
    public Model<E> model = null;
    public Appearance<E> appearance = null;
    public ClickHandler<E> clickHandler = null;
    public InputHandler inputHandler = null;
    public InputPos inputPos = InputPos.TOP;
    public String inputPrefix = ">";
}
```

`Params` is the configuration object passed to the `ConsoleArea` constructor.

Fields:

- `context` - required control context.
- `name` - required area name.
- `model` - required list item model.
- `appearance` - required item appearance.
- `clickHandler` - optional item activation handler.
- `inputHandler` - optional input submission handler.
- `inputPos` - input line position, default `TOP`.
- `inputPrefix` - text shown before the entered input, default `">"`.

## 4. Fields

The class has these fields:

- `String areaName` - the area name.
- `Model<E> consoleModel` - the item model.
- `Appearance<E> consoleAppearance` - the item appearance, final.
- `ClickHandler<E> consoleClickHandler` - optional click handler.
- `InputHandler consoleInputHandler` - optional input handler.
- `EmbeddedEdit edit` - the embedded edit control for the input line, final.
- `InputPos inputPos` - the input position, final.
- `String enteringPrefix` - the prefix shown before the input text.
- `String enteringText` - the current input text.

## 5. Construction and initialization

The constructor takes a `Params<E>` object.

It performs these steps:

1. Calls `super(params.context)` to initialize `NavigationArea`.
2. Validates that `params` and the required fields `model`, `appearance`, `name`, `inputPos`, and `inputPrefix` are not null.
3. Stores the configuration fields.
4. Creates the `EmbeddedEdit` instance:

```java
this.edit = new EmbeddedEdit(context, this, this, regionPoint, 0, 0);
```

The area passes itself both as the `EmbeddedEditLines` implementation and as the related area.

5. Calls `refresh()` to initialize the content and clamp the hot point.
6. Calls `moveHotPointToInput()` to place the initial hot point inside the input line.

Important detail: the constructor dereferences `params.context` in the `super` call before the explicit `requireNonNull(params, ...)` check. If `params` itself is null, the `super` call fails first. This is a known minor weakness of the current implementation.

## 6. Line model

### 6.1 Line count

```java
@Override public int getLineCount()
{
    return consoleModel.getItemCount() + 2;
}
```

The area always reports one extra line in addition to the model items and the input line. The last reported line is empty.

### 6.2 Line content

```java
@Override public String getLine(int index)
```

Behavior depends on `inputPos`.

For `TOP`:

- Index 0 is the input line: `enteringPrefix + enteringText`.
- Indexes 1 through `itemCount` map to model items `0` through `itemCount - 1`.
- Other indexes return an empty string.

For `BOTTOM`:

- Indexes 0 through `itemCount - 1` map to model items.
- Index `itemCount` is the input line.
- Other indexes return an empty string.

### 6.3 Input line index

```java
protected int getEnteringLineIndex()
```

Returns the line index of the input line:

- `TOP` returns 0.
- `BOTTOM` returns `consoleModel.getItemCount()`.

### 6.4 Mapping a visible line to a model item

```java
public int getExistingItemIndexOnLine(int lineIndex)
```

Returns the model item index for the given visible line index, or -1 if the line is not a model item.

For `TOP`:

- Line 0 is the input line, so it returns -1.
- Lines 1 and above map to `lineIndex - 1` when that value is less than `itemCount`.

For `BOTTOM`:

- Lines below `itemCount` map directly to themselves.
- The input line and later lines return -1.

## 7. Selection

```java
public int getSelectedIndex()
```

Returns the model item index under the current hot point, or -1 if the hot point is not on a model item.

```java
public E selected()
```

Returns the currently selected item, or null when there is no selected item.

## 8. Input line management

### 8.1 Moving the hot point to the input line

```java
public void moveHotPointToInput()
```

Sets the hot point to the input line at the position immediately after the prefix:

```java
setHotPoint(enteringPrefix.length(), getEnteringLineIndex());
```

### 8.2 Changing the prefix

```java
public void setInputPrefix(String prefix)
```

Validates that the prefix is not null, stores it, and calls `refresh()`.

### 8.3 Changing the input text

```java
public void setInput(String value)
```

Validates that the value is not null, stores it, and calls `refresh()`.

### 8.4 Refresh

```java
public void refresh()
```

Refreshes the embedded edit offset, notifies the context about new content, and clamps the hot point to valid bounds.

Steps:

1. Calls `edit.setNewOffset(enteringPrefix.length(), getEnteringLineIndex())`.
2. Calls `context.onAreaNewContent(this)`.
3. If the hot point Y is at or beyond the line count, moves it to the last line.
4. If the hot point X is beyond the current line length, moves it to the line length.

## 9. Embedded edit integration

`ConsoleArea` implements `EmbeddedEditLines` with these methods:

```java
@Override public void setEmbeddedEditLine(int x, int y, String line)
```

Stores the supplied text as the current input text and refreshes the area.

```java
@Override public String getEmbeddedEditLine(int x, int y)
```

Returns the current input text.

The `x` and `y` parameters are accepted for interface compatibility but are not used in the current implementation because the console area has exactly one input line.

## 10. Event handling

### 10.1 InputEvent

`onInputEvent` implements this logic:

1. If the hot point is not inside the edit area and the event is not a special key, move the hot point to the end of the current input text.
2. If the hot point is inside the edit area:
   - If the event is an unmodified special `ENTER`, call `onEnterInEdit()`.
   - If `edit.onInputEvent(event)` handles the event, return true.
3. If the event is an unmodified special `ENTER` outside the edit area:
   - Resolve the item index under the hot point.
   - If the index is valid, call `consoleClickHandler.onConsoleClick(...)` when a handler exists.
   - If no handler exists, return false.
4. Otherwise delegate to `super.onInputEvent(event)`.

This means that ordinary text input goes to the embedded edit control only when the hot point is already inside the input line. If the hot point is elsewhere and the user types a non-special character, the hot point is first moved to the input line.

### 10.2 SystemEvent

`onSystemEvent` handles regular system events.

1. Non-regular events are passed to the superclass.
2. If the hot point is inside the edit area and `edit.onSystemEvent(event)` handles it, return true.
3. For code `OK`:
   - If the hot point is inside the edit area, call `onEnterInEdit()`.
   - Otherwise return false.
4. Other codes are passed to the superclass.

### 10.3 AreaQuery

`onAreaQuery` first gives the embedded edit control a chance to handle the query when the hot point is inside the edit area. Otherwise it delegates to the superclass.

## 11. Enter handling

### 11.1 Enter in the input line

```java
protected boolean onEnterInEdit()
```

This method is called when Enter is pressed while the hot point is in the input line.

It performs the following:

1. Returns false if there is no input handler or if the input text is empty.
2. Calls `consoleInputHandler.onConsoleInput(this, enteringText)`.
3. If the returned result is null, returns false.
4. On `REJECTED`, returns false and leaves the input unchanged.
5. On `CLEAR_INPUT`, sets `enteringText` to an empty string.
6. On `OK`, leaves the input unchanged.
7. Calls `refresh()` and returns true.

Because the switch statement only has an explicit case for `REJECTED` and `CLEAR_INPUT`, `OK` falls through to the common `refresh()` and `return true` path.

### 11.2 Enter on a list item

When Enter is pressed outside the input line, the area resolves the model item under the hot point and invokes the click handler.

## 12. Navigation overrides

`ConsoleArea` overrides several navigation methods from `NavigationArea`.

### 12.1 onMoveDown

When moving down:

1. The hot point Y is clamped to the valid line count.
2. If the hot point is already on the last valid line, the area announces `NO_LINES_BELOW`.
3. If there is only one valid line, the announcement includes the text of the first non-empty line.
4. Otherwise the hot point moves down by one line, the hot point X is reset to 0, the context is notified with `onAreaNewHotPoint`, and the new line is announced.

### 12.2 onMoveUp

Symmetric to `onMoveDown`, but moving upward and announcing `NO_LINES_ABOVE` at the top.

### 12.3 onAltHome

For `InputPos.TOP`, `Alt+Home` moves the hot point to the input line and announces the current input text:

- Empty text announces `Hint.EMPTY_LINE`.
- Whitespace-only text announces `Hint.SPACES`.
- Otherwise the input text is spoken.

For `InputPos.BOTTOM`, it delegates to the superclass.

### 12.4 onAltEnd

For `InputPos.BOTTOM`, `Alt+End` moves the hot point to the input line and announces the current input text using the same empty, whitespace, or text logic.

For `InputPos.TOP`, it delegates to the superclass.

## 13. Announcement

```java
@Override public void announceLine(int index, String line)
```

Announces a line based on `inputPos`.

For `BOTTOM`:

- If the line index is below `itemCount`, the corresponding model item is announced through `consoleAppearance.announceItem`.
- Otherwise, if the line is not empty, it is spoken directly with `context.say(line)`.
- Otherwise the area announces `Hint.EMPTY_LINE`.

For `TOP`:

- If the line index is greater than zero and `index - 1` is below `itemCount`, the corresponding model item is announced through `consoleAppearance.announceItem`.
- Otherwise the same empty, spoken, or hint logic is used.

## 14. ConsoleUtils

`ConsoleUtils` is a final utility class containing two static model implementations.

### 14.1 ArrayModel

```java
static public class ArrayModel<E> implements ConsoleArea.Model<E>
```

Wraps a `Source<E>` that provides the item array.

Nested interface:

```java
public interface Source<E>
{
    E[] getItems();
}
```

Methods:

- `getItemCount()` obtains the array and returns its length, or 0 when the array is null.
- `getItem(int index)` obtains the array, throws `IllegalStateException` when it is null, and throws `IllegalArgumentException` when the index is out of bounds.

The array is fetched from `Source` on every call. If the source returns a different array instance or changes the array contents between calls, callers should be aware of that behavior.

### 14.2 ListModel

```java
static public class ListModel<E> implements ConsoleArea.Model<E>
```

Wraps a `List<E>`.

Methods:

- `getItemCount()` returns `source.size()`.
- `getItem(int index)` validates the index and returns `source.get(index)`.

## 15. Usage patterns

### 15.1 Basic construction

Applications typically construct `ConsoleArea` through a context helper method such as `consoleParams(...)`, which supplies the `ControlContext`.

```java
ConsoleArea<Entry> area = new ConsoleArea<>(consoleParams(params -> {
    params.name = appName;
    params.model = new ListModel<>(entries);
    params.appearance = this;
    params.clickHandler = this;
    params.inputHandler = this;
    params.inputPos = ConsoleArea.InputPos.TOP;
    params.inputPrefix = ">";
}));
```

When the context helper is not available, a `Params` object can be created and populated directly.

### 15.2 Using ListModel with a mutable list

`ListModel` is commonly used with an application-owned list. The model reads from the list on every call, so adding or removing list elements followed by `refresh()` updates the visible content.

### 15.3 Handling submitted input

Implement `InputHandler.onConsoleInput` to process the input string and return one of the `Result` values.

A typical flow:

- Validate the text.
- Perform the requested action.
- Return `CLEAR_INPUT` to clear the input line for the next command.

### 15.4 Handling item activation

Implement `ConsoleArea.ClickHandler.onConsoleClick` to respond when the user presses Enter on a list item.

### 15.5 Providing item appearance

Implement `ConsoleArea.Appearance` to control the visible text and the spoken announcement for each item.

The visible text is returned by `getTextAppearance`. The spoken text is produced in `announceItem`, often through an event response such as `listItem(...)`.

### 15.6 Example: top input line

With `InputPos.TOP`:

- The first visible line is the input line.
- Model items appear below it.
- The model item at index 0 is visible at line index 1.

### 15.7 Example: bottom input line

With `InputPos.BOTTOM`:

- Model items appear first.
- The input line appears immediately after the last item.
- The model item at index 0 is visible at line index 0.

## 16. Known quirks and caveats

- The constructor checks `params` for null only after dereferencing `params.context` in the `super` call.
- `getLineCount()` always returns `itemCount + 2`, so there is one trailing blank line beyond the input line and model items.
- The embedded edit `x` and `y` parameters in `setEmbeddedEditLine` and `getEmbeddedEditLine` are ignored because the area has a single input line.
- `refresh()` calls `context.onAreaNewContent(this)` and clamps the hot point, so it should be called after model or input changes that affect layout.
- The input line is not cleared automatically after `InputHandler.Result.OK`; clearing is controlled by the input handler by returning `CLEAR_INPUT`.
- `InputHandler.Result.REJECTED` leaves the input unchanged and returns false from `onEnterInEdit`.
- The behavior of `getSelectedIndex()` depends on the hot point position, not on a separate selection state.

