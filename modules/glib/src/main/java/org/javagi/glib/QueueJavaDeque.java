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

import java.util.AbstractQueue;
import java.util.Deque;
import java.util.Iterator;

/**
 * Use a GQueue as a Java Deque.
 */
public class QueueJavaDeque<T> extends AbstractQueue<T> implements Deque<T> {
    private final Queue<T> gqueue;

    public QueueJavaDeque(Queue<T> gqueue) {
        this.gqueue = gqueue;
    }

    @Override
    public int size() {
        return gqueue.getLength();
    }

    @Override
    public T peekFirst() {
        return gqueue.peekHead();
    }

    @Override
    public T peekLast() {
        return gqueue.peekTail();
    }

    @Override
    public T removeFirst() {
        return gqueue.popHead();
    }

    @Override
    public T removeLast() {
        return gqueue.popTail();
    }

    @Override
    public void addFirst(T t) {
        gqueue.pushHead(t);
    }

    @Override
    public void addLast(T t) {
        gqueue.pushTail(t);
    }

    @Override public T peek()                { return peekFirst();       }
    @Override public T getFirst()            { return peekFirst();       }
    @Override public T getLast()             { return peekLast();        }

    @Override public T pop()                 { return removeFirst();     }
    @Override public T poll()                { return removeFirst();     }
    @Override public T pollFirst()           { return removeFirst();     }
    @Override public T pollLast()            { return removeLast();      }

    @Override public void    push(T t)       { addFirst(t);              }
    @Override public boolean offer(T t)      { addFirst(t); return true; }
    @Override public boolean offerFirst(T t) { addFirst(t); return true; }
    @Override public boolean offerLast(T t)  { addLast(t);  return true; }

    @Override
    @SuppressWarnings("unchecked") // it's checked
    public boolean removeFirstOccurrence(Object o) {
        try {
            return gqueue.remove((T) o);
        } catch (ClassCastException _) {
            return false;
        }
    }

    /*
     * GQueue doesn't have a `remove()` function that starts searching from the
     * tail, so we walk through the GSList backwards and use `remove_link()`.
     */
    @Override
    public boolean removeLastOccurrence(Object o) {
        List<T> curr = gqueue.peekTailLink();
        while (curr != null) {
            if (o.equals(curr.readData())) {
                List<T> prev = curr.readPrev();
                if (prev != null) {
                    prev.removeLink(curr);
                    return true;
                } else {
                    gqueue.popHead();
                    return true;
                }
            }
            curr = curr.readPrev();
        }
        return false;
    }

    @Override
    public Iterator<T> iterator() {
        return new GQueueIterator();
    }

    @Override
    public Iterator<T> descendingIterator() {
        return new GQueueDescendingIterator();
    }

    private class GQueueIterator implements Iterator<T> {
        /*
         * The iterator tracks the previous, current and next list nodes:
         *
         * {earlier elements <-> } prev <-> curr <-> next <-> {later elements}
         *
         * `curr` is the element that was last returned to the user.
         * `next` initially points to the list head.
         */
        @Nullable List<T> prev = null;
        @Nullable List<T> curr = null;
        @Nullable List<T> next = gqueue.peekHeadLink();

        @Override
        public boolean hasNext() {
            return next != null;
        }

        @Override
        public T next() {
            if (next == null)
                throw new IndexOutOfBoundsException();

            prev = curr;
            curr = next;
            next = next.readNext();
            return curr.readData();
        }

        @Override
        public void remove() {
            if (curr == null)
                throw new IllegalStateException();

            if (prev != null) {
                prev.removeLink(curr);
                curr = prev;
                prev = prev.readPrev();
            } else {
                // Remove head
                curr = null;
                gqueue.popHead(); // Update Queue head
            }
        }
    }

    private class GQueueDescendingIterator implements Iterator<T> {
        /*
         * This iterator works the same as GQueueIterator above, but iterates
         * backwards.
         */
        @Nullable List<T> prev = null;
        @Nullable List<T> curr = null;
        @Nullable List<T> next = gqueue.peekTailLink();

        @Override
        public boolean hasNext() {
            return next != null;
        }

        @Override
        public T next() {
            if (next == null)
                throw new IndexOutOfBoundsException();

            prev = curr;
            curr = next;
            next = next.readPrev(); // go backwards
            return curr.readData();
        }

        @Override
        public void remove() {
            if (curr == null)
                throw new IllegalStateException();

            if (next != null) {
                next.removeLink(curr); // `next` is the *previous* node in the GSList
                curr = next;
                next = next.readPrev(); // go backwards
            } else {
                curr = null;
                gqueue.popTail();
            }
        }
    }
}
