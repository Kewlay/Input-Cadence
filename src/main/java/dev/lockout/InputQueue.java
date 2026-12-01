package dev.lockout;

import java.util.ArrayDeque;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;

public final class InputQueue {
    private static final int ATTACK = -1;
    private final ArrayDeque<Integer> inputs = new ArrayDeque<>();
    private int pendingAttacks;
    public boolean isEmpty() { return inputs.isEmpty(); }
    public void attack() {
        inputs.addLast(ATTACK);
        pendingAttacks++;
    }
    public void select(int slot) { inputs.addLast(slot); }
    public void drain(IntConsumer select, Runnable attack) {
        while (!inputs.isEmpty()) {
            int input=inputs.removeFirst();
            if (input==ATTACK) {
                pendingAttacks--;
                attack.run();
            }
            else select.accept(input);
        }
    }
    // Called on one fresh input pass. Match only [attack, hotkey].
    public void alignSingleSwap(IntPredicate useVanillaOrder) {
        if (pendingAttacks == 1 && inputs.size() == 2 && inputs.getFirst() == ATTACK
                && useVanillaOrder.test(inputs.getLast())) {
            inputs.addFirst(inputs.removeLast());
        }
    }
    // Vanilla resolves slot keys before the attack key in a single-click input pass.
    // Keep multi-attack combos in click order and honor a switch away from the spear.
    public void alignChargeSwap(IntConsumer select, IntPredicate chargeGated) {
        if (pendingAttacks != 1) return;
        int last = inputs.getLast();
        if (last == ATTACK || !chargeGated.test(last)) return;
        while (!inputs.isEmpty()) {
            int input = inputs.removeFirst();
            if (input == ATTACK) pendingAttacks--;
            else select.accept(input);
        }
        attack();
    }
    public void finishEarly(IntConsumer select, IntPredicate chargeGated) {
        while (!inputs.isEmpty() && inputs.peekFirst() != ATTACK) {
            if (pendingAttacks != 0 && chargeGated.test(inputs.peekFirst())) return;
            select.accept(inputs.removeFirst());
        }
    }
    public void finishSelections(IntConsumer select) {
        while (!inputs.isEmpty() && inputs.peekFirst() != ATTACK) select.accept(inputs.removeFirst());
    }
    public void clear() {
        inputs.clear();
        pendingAttacks = 0;
    }

    // Stop after one attack so its slot stays selected through vanilla dispatch.
    public boolean prepare(IntConsumer select, BooleanSupplier ready) {
        while (!inputs.isEmpty()) {
            int input = inputs.removeFirst();
            if (input == ATTACK) {
                pendingAttacks--;
                return ready.getAsBoolean();
            }
            select.accept(input);
        }
        return false;
    }
}
