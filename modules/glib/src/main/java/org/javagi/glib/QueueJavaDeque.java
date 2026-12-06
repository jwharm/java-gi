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

package org.javagi.glib;

import org.gnome.glib.List;
import org.gnome.glib.Queue;
import org.jspecify.annotations.Nullable;

import java.util.*;

/**
 * Use a GQueue as a Java Deque.
 */
public class QueueJavaDeque<T> extends AbstractQueue<T> implements Deque<T> {
    private final Queue<T> gqueue;

    public QueueJavaDeque(Queue<T> gqueue) {
        this.gqueue = gqueue;
    }

    /**
     * Create a new empty QueueJavaDeque.
     *
     * @param type the type of the elements, for example `String.class`
     */
    public QueueJavaDeque(java.lang.reflect.Type type) {
        this.gqueue = new Queue<>(type);
    }

    /**
     * Create a new QueueJavaDeque and copy the elements from {@code other}
     * into it.
     *
     * @param type the type of the elements, for example `String.class`
     * @param other a Collection to copy into the new GQueue
     */
    public QueueJavaDeque(java.lang.reflect.Type type, Collection<T> other) {
        this.gqueue = new Queue<>(type);
        addAll(other);
    }

    /**
     * Return the wrapped GQueue.
     *
     * @return the GQueue
     */
    public Queue<T> asQueue() {
        return gqueue;
    }

    @Override
    public int size() {
        return gqueue.getLength();
    }

    @Override
    public @Nullable T peekFirst() {
        return gqueue.peekHead();
    }

    @Override
    public @Nullable T peekLast() {
        return gqueue.peekTail();
    }

    @Override
    public @Nullable T removeFirst() {
        return gqueue.popHead();
    }

    @Override
    public @Nullable T removeLast() {
        return gqueue.popTail();
    }

    @Override
    public void addFirst(@Nullable T t) {
        gqueue.pushHead(t);
    }

    @Override
    public void addLast(@Nullable T t) {
        gqueue.pushTail(t);
    }

    @Override public @Nullable T peek()                { return peekFirst();       }
    @Override public @Nullable T getFirst()            { return peekFirst();       }
    @Override public @Nullable T getLast()             { return peekLast();        }

    @Override public @Nullable T pop()                 { return removeFirst();     }
    @Override public @Nullable T poll()                { return removeFirst();     }
    @Override public @Nullable T pollFirst()           { return removeFirst();     }
    @Override public @Nullable T pollLast()            { return removeLast();      }

    @Override public void    push(@Nullable T t)       { addFirst(t);              }
    @Override public boolean offer(@Nullable T t)      { addLast(t);  return true; }
    @Override public boolean offerFirst(@Nullable T t) { addFirst(t); return true; }
    @Override public boolean offerLast(@Nullable T t)  { addLast(t);  return true; }

    @Override
    public boolean removeFirstOccurrence(@Nullable Object o) {
        var iter = iterator();
        while (iter.hasNext()) {
            if (Objects.equals(iter.next(), o)) {
                iter.remove();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean removeLastOccurrence(@Nullable Object o) {
        var iter = descendingIterator();
        while (iter.hasNext()) {
            if (Objects.equals(iter.next(), o)) {
                iter.remove();
                return true;
            }
        }
        return false;
    }

    @Override
    public Iterator<T> iterator() {
        return new GQueueIterator(true);
    }

    @Override
    public Iterator<T> descendingIterator() {
        return new GQueueIterator(false);
    }

    private class GQueueIterator implements Iterator<T> {
        /*
         * `last` is the element that was last returned to the user.
         * `next` initially points to the list head.
         */
        @Nullable List<T> last = null;
        @Nullable List<T> next = gqueue.peekHeadLink();
        private final boolean ascending;

        private GQueueIterator(boolean ascending) {
            this.ascending = ascending;
        }

        @Override
        public boolean hasNext() {
            return next != null;
        }

        @Override
        public @Nullable T next() {
            if (next == null)
                throw new IndexOutOfBoundsException();
            last = next;
            next = ascending ? next.readNext() : next.readPrev();
            return last.readData();
        }

        @Override
        public void remove() {
            if (last == null)
                throw new IllegalStateException();

            List<T> head = gqueue.readHead();
            if (last.equals(head))
                gqueue.writeHead(head.readNext());

            List<T> tail = gqueue.readTail();
            if (last.equals(tail))
                gqueue.writeTail(tail.readPrev());

            int length = gqueue.readLength();
            gqueue.writeLength(length - 1);

            last.deleteLink(last);
            last = null;
        }
    }
}
