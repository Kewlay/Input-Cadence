import dev.lockout.InputQueue;
import java.util.ArrayList;
import java.util.List;

public class QueueCheck {
    public static void main(String[] args) {
        var q = new InputQueue();
        var slots = new ArrayList<Integer>();
        q.select(3); q.attack(); q.select(7); q.attack();
        assert !q.prepare(slots::add, () -> false);
        q.finishSelections(slots::add);
        assert slots.equals(List.of(3,7));
        assert q.prepare(slots::add, () -> true);
        assert !q.prepare(slots::add, () -> true);
        slots.clear();
        q.select(3); q.attack(); q.select(7); q.attack();
        assert q.prepare(slots::add, () -> true);
        assert slots.equals(List.of(3));
        assert q.prepare(slots::add, () -> true);
        assert slots.equals(List.of(3,7));
        q.attack();
        assert !q.prepare(slots::add, () -> false);
        assert !q.prepare(slots::add, () -> { throw new AssertionError("Blocked click checked twice"); });
        for (int i = 0; i < 1000; i++) q.attack();
        for (int i = 0; i < 1000; i++) assert q.prepare(slots::add, () -> true);
        assert !q.prepare(slots::add, () -> true);
        q.attack(); q.clear();
        assert !q.prepare(slots::add, () -> true);
    }
}
