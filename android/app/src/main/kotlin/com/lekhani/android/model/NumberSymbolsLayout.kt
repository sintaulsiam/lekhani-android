package com.lekhani.android.model

/**
 * Number & Symbol Layouts
 * Provides dedicated Number & Symbol layers across all typing modes:
 * - [numericLayout]: Primary digits (1..0) with Bengali digits hint, common punctuation, currency
 * - [bengaliNumericLayout]: Native Bengali numerals (১..০) with English digits hint (State 2)
 * - [moreSymbolsLayout]: Extended mathematical operators, brackets, currency symbols (৳, €, ¥, £, ₹),
 *   copyright/trademark signs, tab, cursor nav, and typographic glyphs (State 3).
 */
object NumberSymbolsLayout {

    /** Primary Number & Common Symbols layer (accessible via ?123 key in English mode) */
    val numericLayout: KeyboardLayout = KeyboardLayout(
        name = "Numbers & Symbols",
        rows = listOf(
            // Row 1: English digits with Bengali digit hints
            listOf(
                Ch("1", shifted = "১", hint = "১"),
                Ch("2", shifted = "২", hint = "২"),
                Ch("3", shifted = "৩", hint = "৩"),
                Ch("4", shifted = "৪", hint = "৪"),
                Ch("5", shifted = "৫", hint = "৫"),
                Ch("6", shifted = "৬", hint = "৬"),
                Ch("7", shifted = "৭", hint = "৭"),
                Ch("8", shifted = "৮", hint = "৮"),
                Ch("9", shifted = "৯", hint = "৯"),
                Ch("0", shifted = "০", hint = "০"),
            ),
            // Row 2: Standard currency / math symbols
            listOf(
                Ch("@"), Ch("#"), Ch("$", shifted = "৳", hint = "৳"), Ch("%"), Ch("&"),
                Ch("*"), Ch("-"), Ch("+"), Ch("("), Ch(")"),
            ),
            // Row 3: More symbols toggle, punctuations, and backspace
            listOf(
                Key(
                    label = "=\\<", shiftedLabel = "=\\<",
                    action = KeyAction.SwitchMoreSymbols, shiftedAction = KeyAction.SwitchMoreSymbols,
                    widthWeight = 1.32f, contentDesc = "More symbols",
                ),
                Ch("!"), Ch("\""), Ch("'"), Ch(":"), Ch(";"), Ch("/"), Ch("?"),
                Key(
                    label = "⌫", shiftedLabel = "⌫",
                    action = KeyAction.Backspace, shiftedAction = KeyAction.Backspace,
                    widthWeight = 1.32f, contentDesc = "Backspace",
                ),
            ),
        ),
        spacebarRow = listOf(
            Key(
                label = "ABC", shiftedLabel = "ABC",
                action = KeyAction.SwitchAlpha, shiftedAction = KeyAction.SwitchAlpha,
                widthWeight = 1.3f, contentDesc = "Alphabet",
            ),
            Key(
                label = "", shiftedLabel = "",
                action = KeyAction.SwitchNumpad, shiftedAction = KeyAction.SwitchNumpad,
                widthWeight = 1.0f, contentDesc = "Number PIN pad",
            ),
            Key(
                label = "১২৩", shiftedLabel = "১২৩",
                action = KeyAction.ToggleBengaliDigits, shiftedAction = KeyAction.ToggleBengaliDigits,
                widthWeight = 1.0f, contentDesc = "Bengali digits",
            ),
            Key(
                label = "Space", shiftedLabel = "Space",
                action = KeyAction.Space, shiftedAction = KeyAction.Space,
                widthWeight = 3.4f, contentDesc = "Space",
            ),
            Key(
                label = ".", shiftedLabel = ".",
                action = KeyAction.Character("."), shiftedAction = KeyAction.Character("."),
                widthWeight = 1.0f, contentDesc = "Period",
            ),
            Key(
                label = "↵", shiftedLabel = "↵",
                action = KeyAction.Enter, shiftedAction = KeyAction.Enter,
                widthWeight = 1.3f, contentDesc = "Enter",
            ),
        ),
    )

    /** Pure English Numeric & Symbols layer (dedicated for English QWERTY mode) */
    val englishNumericLayout: KeyboardLayout = KeyboardLayout(
        name = "English Numbers & Symbols",
        rows = listOf(
            // Row 1: Clean English digits (no Bengali hints)
            listOf(
                Ch("1"), Ch("2"), Ch("3"), Ch("4"), Ch("5"),
                Ch("6"), Ch("7"), Ch("8"), Ch("9"), Ch("0"),
            ),
            // Row 2: Standard currency & math symbols ($ instead of ৳)
            listOf(
                Ch("@"), Ch("#"), Ch("$"), Ch("%"), Ch("&"),
                Ch("*"), Ch("-"), Ch("+"), Ch("("), Ch(")"),
            ),
            // Row 3: More symbols toggle, punctuations, and backspace
            listOf(
                Key(
                    label = "=\\<", shiftedLabel = "=\\<",
                    action = KeyAction.SwitchMoreSymbols, shiftedAction = KeyAction.SwitchMoreSymbols,
                    widthWeight = 1.32f, contentDesc = "More symbols",
                ),
                Ch("!"), Ch("\""), Ch("'"), Ch(":"), Ch(";"), Ch("/"), Ch("?"),
                Key(
                    label = "⌫", shiftedLabel = "⌫",
                    action = KeyAction.Backspace, shiftedAction = KeyAction.Backspace,
                    widthWeight = 1.32f, contentDesc = "Backspace",
                ),
            ),
        ),
        spacebarRow = listOf(
            Key(
                label = "ABC", shiftedLabel = "ABC",
                action = KeyAction.SwitchAlpha, shiftedAction = KeyAction.SwitchAlpha,
                widthWeight = 1.3f, contentDesc = "Alphabet",
            ),
            Key(
                label = "", shiftedLabel = "",
                action = KeyAction.SwitchNumpad, shiftedAction = KeyAction.SwitchNumpad,
                widthWeight = 1.0f, contentDesc = "Number PIN pad",
            ),
            Key(
                label = ",", shiftedLabel = ",",
                action = KeyAction.Character(","), shiftedAction = KeyAction.Character(","),
                widthWeight = 1.0f, contentDesc = "Comma",
            ),
            Key(
                label = "Space", shiftedLabel = "Space",
                action = KeyAction.Space, shiftedAction = KeyAction.Space,
                widthWeight = 3.4f, contentDesc = "Space",
            ),
            Key(
                label = ".", shiftedLabel = ".",
                action = KeyAction.Character("."), shiftedAction = KeyAction.Character("."),
                widthWeight = 1.0f, contentDesc = "Period",
            ),
            Key(
                label = "↵", shiftedLabel = "↵",
                action = KeyAction.Enter, shiftedAction = KeyAction.Enter,
                widthWeight = 1.3f, contentDesc = "Enter",
            ),
        ),
    )

    /** Native Bengali Numerals (১..০) layout — State 2 */
    val bengaliNumericLayout: KeyboardLayout = KeyboardLayout(
        name = "Bengali Numbers",
        rows = listOf(
            // Row 1: Bengali digits with English digit hints
            listOf(
                Ch("১", shifted = "1", hint = "1"),
                Ch("২", shifted = "2", hint = "2"),
                Ch("৩", shifted = "3", hint = "3"),
                Ch("৪", shifted = "4", hint = "4"),
                Ch("৫", shifted = "5", hint = "5"),
                Ch("৬", shifted = "6", hint = "6"),
                Ch("৭", shifted = "7", hint = "7"),
                Ch("৮", shifted = "8", hint = "8"),
                Ch("৯", shifted = "9", hint = "9"),
                Ch("০", shifted = "0", hint = "0"),
            ),
            // Row 2: Standard and Bengali currency / math symbols
            listOf(
                Ch("@"), Ch("#"), Ch("৳"), Ch("%"), Ch("&"),
                Ch("*"), Ch("-"), Ch("+"), Ch("("), Ch(")"),
            ),
            // Row 3: More symbols toggle, punctuations, and backspace
            listOf(
                Key(
                    label = "=\\<", shiftedLabel = "=\\<",
                    action = KeyAction.SwitchMoreSymbols, shiftedAction = KeyAction.SwitchMoreSymbols,
                    widthWeight = 1.32f, contentDesc = "More symbols",
                ),
                Ch("!"), Ch("\""), Ch("'"), Ch(":"), Ch(";"), Ch("/"), Ch("?"),
                Key(
                    label = "⌫", shiftedLabel = "⌫",
                    action = KeyAction.Backspace, shiftedAction = KeyAction.Backspace,
                    widthWeight = 1.32f, contentDesc = "Backspace",
                ),
            ),
        ),
        spacebarRow = listOf(
            Key(
                label = "ABC", shiftedLabel = "ABC",
                action = KeyAction.SwitchAlpha, shiftedAction = KeyAction.SwitchAlpha,
                widthWeight = 1.3f, contentDesc = "Alphabet",
            ),
            Key(
                label = "", shiftedLabel = "",
                action = KeyAction.SwitchNumpad, shiftedAction = KeyAction.SwitchNumpad,
                widthWeight = 1.0f, contentDesc = "Number PIN pad",
            ),
            Key(
                label = "123", shiftedLabel = "123",
                action = KeyAction.ToggleBengaliDigits, shiftedAction = KeyAction.ToggleBengaliDigits,
                widthWeight = 1.0f, contentDesc = "English digits",
            ),
            Key(
                label = "স্পেস", shiftedLabel = "স্পেস",
                action = KeyAction.Space, shiftedAction = KeyAction.Space,
                widthWeight = 3.4f, contentDesc = "Space",
            ),
            Key(
                label = ".", shiftedLabel = "।", hintLabel = "।",
                action = KeyAction.Character("."), shiftedAction = KeyAction.Character("।"),
                longPressAction = KeyAction.Character("।"),
                widthWeight = 1.0f, contentDesc = "Period",
            ),
            Key(
                label = "↵", shiftedLabel = "↵",
                action = KeyAction.Enter, shiftedAction = KeyAction.Enter,
                widthWeight = 1.3f, contentDesc = "Enter",
            ),
        ),
    )

    /** Secondary / Extended Symbols layer (accessible via =\\< key) — State 3 */
    val moreSymbolsLayout: KeyboardLayout = KeyboardLayout(
        name = "More Symbols",
        rows = listOf(
            // Row 1: Tilde, grave, pipe, Taka (hold for ৲), square root, pi, div, mult, curly brackets
            listOf(
                Ch("~"), Ch("`"), Ch("|"), Ch("৳", shifted = "৲", hint = "৲"), Ch("√", shifted = "∑", hint = "∑"),
                Ch("π", shifted = "∞", hint = "∞"), Ch("÷"), Ch("×", shifted = "±", hint = "±"), Ch("{"), Ch("}"),
            ),
            // Row 2: Tab, Pound, Dollar, Euro, caret, degree, underscore, equals, square brackets
            listOf(
                Key(
                    label = "⇥", shiftedLabel = "⇥",
                    action = KeyAction.Tab, shiftedAction = KeyAction.Tab,
                    widthWeight = 1.0f, contentDesc = "Tab",
                ),
                Ch("£"), Ch("$"), Ch("€"), Ch("^"),
                Ch("°"), Ch("_"), Ch("=", shifted = "≠", hint = "≠"), Ch("["), Ch("]"),
            ),
            // Row 3: Back to numeric, cursor left, registered, copyright, trademark, backslash, angle brackets, backspace
            listOf(
                Key(
                    label = "?123", shiftedLabel = "?123",
                    action = KeyAction.SwitchNumeric, shiftedAction = KeyAction.SwitchNumeric,
                    widthWeight = 1.32f, contentDesc = "Numbers and symbols",
                ),
                Key(
                    label = "◀", shiftedLabel = "◀",
                    action = KeyAction.CursorLeft, shiftedAction = KeyAction.CursorLeft,
                    widthWeight = 1.0f, contentDesc = "Cursor left",
                ),
                Key(
                    label = "▶", shiftedLabel = "▶",
                    action = KeyAction.CursorRight, shiftedAction = KeyAction.CursorRight,
                    widthWeight = 1.0f, contentDesc = "Cursor right",
                ),
                Ch("®"), Ch("©"), Ch("™"),
                Ch("\\"), Ch("<", shifted = "≤", hint = "≤"), Ch(">", shifted = "≥", hint = "≥"),
                Key(
                    label = "⌫", shiftedLabel = "⌫",
                    action = KeyAction.Backspace, shiftedAction = KeyAction.Backspace,
                    widthWeight = 1.32f, contentDesc = "Backspace",
                ),
            ),
        ),
        spacebarRow = listOf(
            Key(
                label = "ABC", shiftedLabel = "ABC",
                action = KeyAction.SwitchAlpha, shiftedAction = KeyAction.SwitchAlpha,
                widthWeight = 1.4f, contentDesc = "Alphabet",
            ),
            Key(
                label = ",", shiftedLabel = ",",
                action = KeyAction.Character(","), shiftedAction = KeyAction.Character(","),
                widthWeight = 1.0f, contentDesc = "Comma",
            ),
            Key(
                label = "স্পেস", shiftedLabel = "স্পেস",
                action = KeyAction.Space, shiftedAction = KeyAction.Space,
                widthWeight = 4.2f, contentDesc = "Space",
            ),
            Key(
                label = ".", shiftedLabel = ".",
                action = KeyAction.Character("."), shiftedAction = KeyAction.Character("."),
                widthWeight = 1.0f, contentDesc = "Period",
            ),
            Key(
                label = "↵", shiftedLabel = "↵",
                action = KeyAction.Enter, shiftedAction = KeyAction.Enter,
                widthWeight = 1.4f, contentDesc = "Enter",
            ),
        ),
    )

    /** Dedicated clean 4-column Phone Dialpad layout for TYPE_CLASS_PHONE */
    val phoneDialpadLayout: KeyboardLayout = KeyboardLayout(
        name = "Phone Dialpad",
        rows = listOf(
            // Row 1: 1, 2 (ABC), 3 (DEF), ⌫
            listOf(
                Ch("1", desc = "1"),
                Key("2", hintLabel = "ABC", action = KeyAction.Character("2"), contentDesc = "2 A B C"),
                Key("3", hintLabel = "DEF", action = KeyAction.Character("3"), contentDesc = "3 D E F"),
                Key(
                    label = "⌫", shiftedLabel = "⌫",
                    action = KeyAction.Backspace, shiftedAction = KeyAction.Backspace,
                    widthWeight = 1.0f, contentDesc = "Backspace",
                ),
            ),
            // Row 2: 4 (GHI), 5 (JKL), 6 (MNO), -
            listOf(
                Key("4", hintLabel = "GHI", action = KeyAction.Character("4"), contentDesc = "4 G H I"),
                Key("5", hintLabel = "JKL", action = KeyAction.Character("5"), contentDesc = "5 J K L"),
                Key("6", hintLabel = "MNO", action = KeyAction.Character("6"), contentDesc = "6 M N O"),
                Ch("-", desc = "Minus"),
            ),
            // Row 3: 7 (PQRS), 8 (TUV), 9 (WXYZ), +
            listOf(
                Key("7", hintLabel = "PQRS", action = KeyAction.Character("7"), contentDesc = "7 P Q R S"),
                Key("8", hintLabel = "TUV", action = KeyAction.Character("8"), contentDesc = "8 T U V"),
                Key("9", hintLabel = "WXYZ", action = KeyAction.Character("9"), contentDesc = "9 W X Y Z"),
                Ch("+", desc = "Plus"),
            ),
            // Row 4: *, 0 (+), #, ↵
            listOf(
                Ch("*", desc = "Star"),
                Key("0", shiftedLabel = "+", hintLabel = "+", action = KeyAction.Character("0"), longPressAction = KeyAction.Character("+"), contentDesc = "0, hold for plus"),
                Ch("#", desc = "Pound"),
                Key(
                    label = "↵", shiftedLabel = "↵",
                    action = KeyAction.Enter, shiftedAction = KeyAction.Enter,
                    widthWeight = 1.0f, contentDesc = "Call or Action",
                ),
            ),
        ),
        spacebarRow = listOf(
            Key(
                label = "ABC", shiftedLabel = "ABC",
                action = KeyAction.SwitchAlpha, shiftedAction = KeyAction.SwitchAlpha,
                widthWeight = 1.0f, contentDesc = "Switch to text keyboard",
            ),
            Key(
                label = ",", shiftedLabel = ",",
                action = KeyAction.Character(","), shiftedAction = KeyAction.Character(","),
                widthWeight = 1.0f, contentDesc = "Pause",
            ),
            Key(
                label = "Space", shiftedLabel = "Space",
                action = KeyAction.Space, shiftedAction = KeyAction.Space,
                widthWeight = 1.0f, contentDesc = "Space",
            ),
            Key(
                label = ";", shiftedLabel = ";",
                action = KeyAction.Character(";"), shiftedAction = KeyAction.Character(";"),
                widthWeight = 1.0f, contentDesc = "Wait",
            ),
        ),
    )

    /** Dedicated clean 4-column Number/PIN Pad layout */
    val numpadPinLayout: KeyboardLayout = KeyboardLayout(
        name = "Number PIN Pad",
        rows = listOf(
            // Row 1: 1, 2, 3, ⌫
            listOf(
                Ch("1", desc = "1"),
                Ch("2", desc = "2"),
                Ch("3", desc = "3"),
                Key(
                    label = "⌫", shiftedLabel = "⌫",
                    action = KeyAction.Backspace, shiftedAction = KeyAction.Backspace,
                    widthWeight = 1.0f, contentDesc = "Backspace",
                ),
            ),
            // Row 2: 4, 5, 6, -
            listOf(
                Ch("4", desc = "4"),
                Ch("5", desc = "5"),
                Ch("6", desc = "6"),
                Ch("-", desc = "Minus"),
            ),
            // Row 3: 7, 8, 9, +
            listOf(
                Ch("7", desc = "7"),
                Ch("8", desc = "8"),
                Ch("9", desc = "9"),
                Ch("+", desc = "Plus"),
            ),
            // Row 4: ., 0, ,, ↵
            listOf(
                Ch(".", desc = "Period"),
                Ch("0", desc = "0"),
                Ch(",", desc = "Comma"),
                Key(
                    label = "↵", shiftedLabel = "↵",
                    action = KeyAction.Enter, shiftedAction = KeyAction.Enter,
                    widthWeight = 1.0f, contentDesc = "Enter",
                ),
            ),
        ),
        spacebarRow = listOf(
            Key(
                label = "ABC", shiftedLabel = "ABC",
                action = KeyAction.SwitchAlpha, shiftedAction = KeyAction.SwitchAlpha,
                widthWeight = 1.0f, contentDesc = "Switch to text keyboard",
            ),
            Key(
                label = "?123", shiftedLabel = "?123",
                action = KeyAction.SwitchNumeric, shiftedAction = KeyAction.SwitchNumeric,
                widthWeight = 1.0f, contentDesc = "Switch to symbols",
            ),
            Key(
                label = "Space", shiftedLabel = "Space",
                action = KeyAction.Space, shiftedAction = KeyAction.Space,
                widthWeight = 1.0f, contentDesc = "Space",
            ),
            Key(
                label = "১২৩", shiftedLabel = "১২৩",
                action = KeyAction.ToggleBengaliDigits, shiftedAction = KeyAction.ToggleBengaliDigits,
                widthWeight = 1.0f, contentDesc = "Switch to Bengali digits",
            ),
        ),
    )

    /** Native Bengali numerals clean 4-column Number/PIN Pad layout */
    val bengaliNumpadPinLayout: KeyboardLayout = KeyboardLayout(
        name = "Bengali Number PIN Pad",
        rows = listOf(
            // Row 1: ১, ২, ৩, ⌫
            listOf(
                Ch("১", desc = "১"),
                Ch("২", desc = "২"),
                Ch("৩", desc = "৩"),
                Key(
                    label = "⌫", shiftedLabel = "⌫",
                    action = KeyAction.Backspace, shiftedAction = KeyAction.Backspace,
                    widthWeight = 1.0f, contentDesc = "Backspace",
                ),
            ),
            // Row 2: ৪, ৫, ৬, -
            listOf(
                Ch("৪", desc = "৪"),
                Ch("৫", desc = "৫"),
                Ch("৬", desc = "৬"),
                Ch("-", desc = "Minus"),
            ),
            // Row 3: ৭, ৮, ৯, +
            listOf(
                Ch("৭", desc = "৭"),
                Ch("৮", desc = "৮"),
                Ch("৯", desc = "৯"),
                Ch("+", desc = "Plus"),
            ),
            // Row 4: ., ০, ,, ↵ (hold , for ।)
            listOf(
                Ch(".", desc = "Period"),
                Ch("০", desc = "০"),
                Key(",", shiftedLabel = "।", hintLabel = "।", action = KeyAction.Character(","), longPressAction = KeyAction.Character("।"), contentDesc = "Comma, hold for Dari"),
                Key(
                    label = "↵", shiftedLabel = "↵",
                    action = KeyAction.Enter, shiftedAction = KeyAction.Enter,
                    widthWeight = 1.0f, contentDesc = "Enter",
                ),
            ),
        ),
        spacebarRow = listOf(
            Key(
                label = "ABC", shiftedLabel = "ABC",
                action = KeyAction.SwitchAlpha, shiftedAction = KeyAction.SwitchAlpha,
                widthWeight = 1.0f, contentDesc = "Switch to text keyboard",
            ),
            Key(
                label = "?123", shiftedLabel = "?123",
                action = KeyAction.SwitchNumeric, shiftedAction = KeyAction.SwitchNumeric,
                widthWeight = 1.0f, contentDesc = "Switch to symbols",
            ),
            Key(
                label = "স্পেস", shiftedLabel = "স্পেস",
                action = KeyAction.Space, shiftedAction = KeyAction.Space,
                widthWeight = 1.0f, contentDesc = "Space",
            ),
            Key(
                label = "123", shiftedLabel = "123",
                action = KeyAction.ToggleBengaliDigits, shiftedAction = KeyAction.ToggleBengaliDigits,
                widthWeight = 1.0f, contentDesc = "Switch to English digits",
            ),
        ),
    )

    /** Strict 4-row PIN/OTP numeric keypad (ASCII digits only, no punctuation or Bengali digit trap) */
    val pinOnlyNumpadLayout: KeyboardLayout = KeyboardLayout(
        name = "PIN Pad",
        rows = listOf(
            listOf(
                Ch("1", desc = "1"),
                Ch("2", desc = "2"),
                Ch("3", desc = "3"),
                Key(
                    label = "⌫", shiftedLabel = "⌫",
                    action = KeyAction.Backspace, shiftedAction = KeyAction.Backspace,
                    widthWeight = 1.0f, contentDesc = "Backspace",
                ),
            ),
            listOf(
                Ch("4", desc = "4"),
                Ch("5", desc = "5"),
                Ch("6", desc = "6"),
                Key(
                    label = "◀", shiftedLabel = "◀",
                    action = KeyAction.CursorLeft, shiftedAction = KeyAction.CursorLeft,
                    widthWeight = 1.0f, contentDesc = "Cursor left",
                ),
            ),
            listOf(
                Ch("7", desc = "7"),
                Ch("8", desc = "8"),
                Ch("9", desc = "9"),
                Key(
                    label = "▶", shiftedLabel = "▶",
                    action = KeyAction.CursorRight, shiftedAction = KeyAction.CursorRight,
                    widthWeight = 1.0f, contentDesc = "Cursor right",
                ),
            ),
        ),
        spacebarRow = listOf(
            Key(
                label = "ABC", shiftedLabel = "ABC",
                action = KeyAction.SwitchAlpha, shiftedAction = KeyAction.SwitchAlpha,
                widthWeight = 1.0f, contentDesc = "Switch to text keyboard",
            ),
            Key(
                label = "0", shiftedLabel = "0",
                action = KeyAction.Character("0"), shiftedAction = KeyAction.Character("0"),
                widthWeight = 2.0f, contentDesc = "0",
            ),
            Key(
                label = "↵", shiftedLabel = "↵",
                action = KeyAction.Enter, shiftedAction = KeyAction.Enter,
                widthWeight = 1.0f, contentDesc = "Done",
            ),
        ),
    )

    /** Dedicated 4-column Date/Time keypad for TYPE_CLASS_DATETIME */
    val dateTimeNumpadLayout: KeyboardLayout = KeyboardLayout(
        name = "Date & Time Pad",
        rows = listOf(
            listOf(
                Ch("1", desc = "1"),
                Ch("2", desc = "2"),
                Ch("3", desc = "3"),
                Key(
                    label = "⌫", shiftedLabel = "⌫",
                    action = KeyAction.Backspace, shiftedAction = KeyAction.Backspace,
                    widthWeight = 1.0f, contentDesc = "Backspace",
                ),
            ),
            listOf(
                Ch("4", desc = "4"),
                Ch("5", desc = "5"),
                Ch("6", desc = "6"),
                Ch("/", desc = "Slash"),
            ),
            listOf(
                Ch("7", desc = "7"),
                Ch("8", desc = "8"),
                Ch("9", desc = "9"),
                Ch(":", desc = "Colon"),
            ),
            listOf(
                Ch("-", desc = "Dash"),
                Ch("0", desc = "0"),
                Ch(".", desc = "Period"),
                Key(
                    label = "↵", shiftedLabel = "↵",
                    action = KeyAction.Enter, shiftedAction = KeyAction.Enter,
                    widthWeight = 1.0f, contentDesc = "Enter",
                ),
            ),
        ),
        spacebarRow = listOf(
            Key(
                label = "ABC", shiftedLabel = "ABC",
                action = KeyAction.SwitchAlpha, shiftedAction = KeyAction.SwitchAlpha,
                widthWeight = 1.0f, contentDesc = "Switch to text keyboard",
            ),
            Key(
                label = "?123", shiftedLabel = "?123",
                action = KeyAction.SwitchNumeric, shiftedAction = KeyAction.SwitchNumeric,
                widthWeight = 1.0f, contentDesc = "Switch to symbols",
            ),
            Key(
                label = "Space", shiftedLabel = "Space",
                action = KeyAction.Space, shiftedAction = KeyAction.Space,
                widthWeight = 2.0f, contentDesc = "Space",
            ),
        ),
    )

    val bengaliDedicatedNumberRow: List<Key> = listOf(
        Key("১", shiftedLabel = "1", hintLabel = "1", action = KeyAction.Character("১"), longPressAction = KeyAction.Character("1"), contentDesc = "Bengali digit 1, hold for English 1"),
        Key("২", shiftedLabel = "2", hintLabel = "2", action = KeyAction.Character("২"), longPressAction = KeyAction.Character("2"), contentDesc = "Bengali digit 2, hold for English 2"),
        Key("৩", shiftedLabel = "3", hintLabel = "3", action = KeyAction.Character("৩"), longPressAction = KeyAction.Character("3"), contentDesc = "Bengali digit 3, hold for English 3"),
        Key("৪", shiftedLabel = "4", hintLabel = "4", action = KeyAction.Character("৪"), longPressAction = KeyAction.Character("4"), contentDesc = "Bengali digit 4, hold for English 4"),
        Key("৫", shiftedLabel = "5", hintLabel = "5", action = KeyAction.Character("৫"), longPressAction = KeyAction.Character("5"), contentDesc = "Bengali digit 5, hold for English 5"),
        Key("৬", shiftedLabel = "6", hintLabel = "6", action = KeyAction.Character("৬"), longPressAction = KeyAction.Character("6"), contentDesc = "Bengali digit 6, hold for English 6"),
        Key("৭", shiftedLabel = "7", hintLabel = "7", action = KeyAction.Character("৭"), longPressAction = KeyAction.Character("7"), contentDesc = "Bengali digit 7, hold for English 7"),
        Key("৮", shiftedLabel = "8", hintLabel = "8", action = KeyAction.Character("৮"), longPressAction = KeyAction.Character("8"), contentDesc = "Bengali digit 8, hold for English 8"),
        Key("৯", shiftedLabel = "9", hintLabel = "9", action = KeyAction.Character("৯"), longPressAction = KeyAction.Character("9"), contentDesc = "Bengali digit 9, hold for English 9"),
        Key("০", shiftedLabel = "0", hintLabel = "0", action = KeyAction.Character("০"), longPressAction = KeyAction.Character("0"), contentDesc = "Bengali digit 0, hold for English 0"),
    )

    val englishDedicatedNumberRow: List<Key> = listOf(
        Key("1", shiftedLabel = "১", hintLabel = "১", action = KeyAction.Character("1"), longPressAction = KeyAction.Character("১"), contentDesc = "Digit 1, hold for Bengali ১"),
        Key("2", shiftedLabel = "২", hintLabel = "২", action = KeyAction.Character("২"), longPressAction = KeyAction.Character("২"), contentDesc = "Digit 2, hold for Bengali ২"),
        Key("3", shiftedLabel = "৩", hintLabel = "৩", action = KeyAction.Character("৩"), longPressAction = KeyAction.Character("৩"), contentDesc = "Digit 3, hold for Bengali ৩"),
        Key("4", shiftedLabel = "৪", hintLabel = "৪", action = KeyAction.Character("৪"), longPressAction = KeyAction.Character("৪"), contentDesc = "Digit 4, hold for Bengali ৪"),
        Key("5", shiftedLabel = "৫", hintLabel = "৫", action = KeyAction.Character("৫"), longPressAction = KeyAction.Character("৫"), contentDesc = "Digit 5, hold for Bengali ৫"),
        Key("6", shiftedLabel = "৬", hintLabel = "৬", action = KeyAction.Character("৬"), longPressAction = KeyAction.Character("৬"), contentDesc = "Digit 6, hold for Bengali ৬"),
        Key("7", shiftedLabel = "৭", hintLabel = "৭", action = KeyAction.Character("৭"), longPressAction = KeyAction.Character("৭"), contentDesc = "Digit 7, hold for Bengali ৭"),
        Key("8", shiftedLabel = "৮", hintLabel = "৮", action = KeyAction.Character("৮"), longPressAction = KeyAction.Character("৮"), contentDesc = "Digit 8, hold for Bengali ৮"),
        Key("9", shiftedLabel = "৯", hintLabel = "৯", action = KeyAction.Character("৯"), longPressAction = KeyAction.Character("৯"), contentDesc = "Digit 9, hold for Bengali ৯"),
        Key("0", shiftedLabel = "০", hintLabel = "০", action = KeyAction.Character("0"), longPressAction = KeyAction.Character("০"), contentDesc = "Digit 0, hold for Bengali ০"),
    )

    fun isNumberSymbolsActive(layout: KeyboardLayout?): Boolean =
        layout == numericLayout ||
        layout == bengaliNumericLayout ||
        layout == englishNumericLayout ||
        layout == moreSymbolsLayout ||
        isNumpadLayout(layout)

    fun isNumpadLayout(layout: KeyboardLayout?): Boolean =
        layout == phoneDialpadLayout ||
        layout == numpadPinLayout ||
        layout == bengaliNumpadPinLayout ||
        layout == pinOnlyNumpadLayout ||
        layout == dateTimeNumpadLayout
}

