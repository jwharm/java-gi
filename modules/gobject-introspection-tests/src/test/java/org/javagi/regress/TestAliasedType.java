/* Java-GI - Java language bindings for GObject-Introspection-based libraries
 * Copyright (C) 2026 Jan-Willem Harmannij
 *
 * SPDX-License-Identifier: LGPL-2.1-or-later
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, see <http://www.gnu.org/licenses/>.
 */

package org.javagi.regress;

import org.gnome.gi.regress.AliasedTestBoxed;
import org.gnome.gi.regress.TestBoxed;
import org.gnome.gi.regress.VaListAlias;
import org.junit.jupiter.api.Test;

import java.lang.foreign.MemorySegment;

import static org.gnome.gi.regress.Regress.*;

public class TestAliasedType {
    @Test
    void isNotIntrospectableViaAlias() {
        // This actually needs a `va_list`, which we don't support.
        VaListAlias ok = new VaListAlias(MemorySegment.NULL);
        notIntrospectableViaAlias(ok);
    }

    @Test
    void callerAlloc() {
        AliasedTestBoxed boxed = AliasedTestBoxed.fromTestBoxed(new TestBoxed());
        aliasedCallerAlloc(boxed);
    }
}
