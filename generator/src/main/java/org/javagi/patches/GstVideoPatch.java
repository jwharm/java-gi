/* Java-GI - Java language bindings for GObject-Introspection-based libraries
 * Copyright (C) 2022-2026 Jan-Willem Harmannij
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

package org.javagi.patches;

import org.javagi.gir.Namespace;
import org.javagi.gir.Repository;
import org.javagi.util.Patch;

public class GstVideoPatch implements Patch {
    @Override
    public void patchRepository(Repository repository) {
        Namespace ns = repository.namespace();
        if (!"GstVideo".equals(ns.name()))
            return;

        // Fix type of VideoFormatInfo.component.components parameter
        for (var func : ns.select("VideoFormatInfo", "component")) {
            if (! func.select("components", "*#type").isEmpty())
                func.withAttribute("java-gi-skip", "1");
        }
    }
}
