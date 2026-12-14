package org.javagi.operations;

import org.javagi.base.TransferOwnership;
import org.javagi.base.TypeReference;
import org.jspecify.annotations.Nullable;

import java.lang.foreign.MemorySegment;

import static org.javagi.base.TransferOwnership.ELEMENTS;
import static org.javagi.base.TransferOwnership.FULL;

public class ManagedOperations<A> implements NativeOperations<A> {
    private NativeOperations<A> operations;
    private TransferOwnership ownership;

    public ManagedOperations(NativeOperations<A> operations, TransferOwnership ownership) {
        this.operations = operations;
        this.ownership = ownership;
    }

    public NativeOperations<A> getOperations() {
        return operations;
    }

    public void setOperations(NativeOperations<A> operations) {
        this.operations = operations;
    }

    public TransferOwnership getOwnership() {
        return ownership;
    }

    public void setOwnership(TransferOwnership ownership) {
        this.ownership = ownership;
    }

    @Override
    public @Nullable A read(@Nullable MemorySegment address) {
        return operations.read(address);
    }

    @Override
    public MemorySegment write(@Nullable A value) {
        if (ownership == ELEMENTS || ownership == FULL)
            return operations.copy(value);
        else
            return operations.write(value);
    }

    @Override
    public void free(@Nullable MemorySegment address) {
        if (ownership == ELEMENTS || ownership == FULL)
            operations.free(address);
    }
}
