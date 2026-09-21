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

package org.javagi.gtk;

import org.javagi.gobject.JavaClosure;
import org.javagi.gobject.types.Types;
import org.gnome.glib.Type;
import org.gnome.gobject.Closure;
import org.gnome.gobject.Value;
import org.gnome.gtk.ClosureExpression;
import org.gnome.gtk.ConstantExpression;
import org.gnome.gtk.Expression;
import org.junit.jupiter.api.Test;

import java.util.function.IntBinaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Evaluate Expressions and check the result
 */
public class ExpressionTest {

    @Test
    public void testConstantExpression() {
        Value value = new Value();
        int input = 100;
        Expression expression = new ConstantExpression(Types.INT, input);
        expression.evaluate(null, value);
        int output = value.getInt();
        assertEquals(input, output);
    }

    @Test
    public void testClosureExpression() {
        Value value = new Value();
        Type integer = Types.INT;
        Closure closure = new JavaClosure((IntBinaryOperator) (a, b) -> a * b)
                                    .ignoreFirstParameter();
        Expression[] params = {
                new ConstantExpression(integer, 2),
                new ConstantExpression(integer, 3)
        };
        Expression expression = new ClosureExpression(integer, closure, params);
        expression.evaluate(null, value);
        int output = value.getInt();
        assertEquals(2 * 3, output);
    }
}
