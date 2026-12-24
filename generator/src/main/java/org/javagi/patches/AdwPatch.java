package org.javagi.patches;

import org.javagi.gir.Class;
import org.javagi.gir.Repository;
import org.javagi.util.Patch;

public class AdwPatch implements Patch {
    @Override
    public void patchRepository(Repository repository) {
        var ns = repository.namespace();
        if (!"Adw".equals(ns.name()))
            return;

        // Change the return type of ShortcutsSection.add() to boolean for
        // compatibility with the java.util.List interface.
        var shortcutsSection = (Class) ns.select("ShortcutsSection").getFirst();
        shortcutsSection.select("add").forEach(func -> func.attributes().put("java-gi-skip", "1"));
        inject(shortcutsSection, """
            private static final MethodHandle adw_shortcuts_section_add = Interop.downcallHandle(
                    "adw_shortcuts_section_add", FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS), false);

            ///
            /// Adds `item` to this ShortcutsSection.
            ///
            /// @param item the item to add
            /// @return always `true`
            /// @since 1.8
            ///
            public boolean add(ShortcutsItem item) {
                if (item != null) {
                    item.ref();
                }
                try {
                    adw_shortcuts_section_add.invokeExact(handle(),
                            (MemorySegment) (item == null ? MemorySegment.NULL : item.handle()));
                } catch (Throwable _err) {
                    throw new AssertionError(_err);
                }
                ExceptionHandler.propagateExceptions();
                return true;
            }
            """);
    }
}
