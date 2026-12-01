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
        // A cleared or transferred click must not block a later charge-gated selection.
        q.select(5);
        q.finishEarly(slots::add, i -> true);
        assert q.isEmpty();
        q.attack();
        q.select(5);
        var target=new InputQueue();
        q.drain(target::select,target::attack);
        slots.clear();
        target.alignChargeSwap(slots::add,i -> true);
        assert slots.equals(List.of(5));
        assert target.prepare(slots::add,() -> true);
        assert target.isEmpty();
        q.select(5);
        q.finishEarly(slots::add,i -> true);
        assert q.isEmpty();
        // A trailing hotkey changes a single click only for a matching swap.
        q.attack(); q.select(6);
        q.alignSingleSwap(i -> false);
        slots.clear();
        assert q.prepare(slots::add,() -> true);
        assert slots.isEmpty();
        q.finishSelections(slots::add);
        assert slots.equals(List.of(6));
        // Two clicks and extra slot changes must keep their original order.
        q.attack(); q.select(6); q.attack();
        q.alignSingleSwap(i -> true);
        slots.clear();
        assert q.prepare(slots::add,() -> true);
        assert slots.isEmpty();
        assert q.prepare(slots::add,() -> true);
        assert slots.equals(List.of(6));
        q.select(3); q.attack(); q.select(6);
        q.alignSingleSwap(i -> true);
        slots.clear();
        assert q.prepare(slots::add,() -> true);
        assert slots.equals(List.of(3));
        q.finishSelections(slots::add);
        assert slots.equals(List.of(3,6));
    }
}
