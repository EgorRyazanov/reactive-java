package loans.models;

import java.util.List;
import java.util.Objects;
import java.util.Spliterator;
import java.util.function.Consumer;

public final class LoanBatchingSpliterator implements Spliterator<Loan> {
    private final List<Loan> list;
    private int index;
    private final int fence;
    private final int minBatch;

    public LoanBatchingSpliterator(List<Loan> list) {
        this(list, 0, list.size(), 4_096);
    }
    public LoanBatchingSpliterator(List<Loan> list, int index, int fence, int minBatch) {
        this.list = Objects.requireNonNull(list);
        this.index = index;
        this.fence = fence;
        this.minBatch = Math.max(256, minBatch);
    }

    @Override
    public Spliterator<Loan> trySplit() {
        int lo = index, hi = fence, remaining = hi - lo;
        if (remaining <= minBatch) return null;
        int mid = lo + (remaining >>> 1);
        index = mid;
        return new LoanBatchingSpliterator(list, lo, mid, minBatch);
    }

    @Override
    public boolean tryAdvance(Consumer<? super Loan> action) {
        Objects.requireNonNull(action);
        if (index < fence) {
            action.accept(list.get(index++));
            return true;
        }
        return false;
    }

    @Override
    public void forEachRemaining(Consumer<? super Loan> action) {
        Objects.requireNonNull(action);
        int i = index, f = fence;
        if (i < f) {
            index = f;
            for (; i < f; i++) action.accept(list.get(i));
        }
    }

    @Override public long estimateSize() { return fence - index; }

    @Override public int characteristics() {
        return ORDERED | SIZED | SUBSIZED | NONNULL;
    }
}