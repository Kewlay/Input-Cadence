package dev.lockout;

import java.util.ArrayDeque;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;

public final class InputQueue {
    private static final int ATTACK = -1;
    private final ArrayDeque<Integer> inputs = new ArrayDeque<>();
    public void attack() { inputs.addLast(ATTACK); }
    public void select(int slot) { inputs.addLast(slot); }
    public void drain(IntConsumer select, Runnable attack) {
        while (!inputs.isEmpty()) {
            int input=inputs.removeFirst();
            if (input==ATTACK) attack.run();
            else select.accept(input);
        }
    }
    // Vanilla resolves slot keys before the attack key in a single-click input pass.
    // Keep multi-attack combos in click order and honor a switch away from the spear.
    public void alignChargeSwap(IntConsumer select, IntPredicate chargeGated) {
        Integer last = inputs.peekLast();
        if (last == null || last == ATTACK || !chargeGated.test(last)) return;
        int clicks = 0;
        for (int input : inputs) if (input == ATTACK && ++clicks > 1) return;
        if (clicks != 1) return;
        while (!inputs.isEmpty()) {
            int input = inputs.removeFirst();
            if (input != ATTACK) select.accept(input);
        }
        attack();
    }
    public void finishEarly(IntConsumer select, IntPredicate chargeGated) {
        while (!inputs.isEmpty() && inputs.peekFirst() != ATTACK) {
            if (chargeGated.test(inputs.peekFirst()) && inputs.contains(ATTACK)) return;
            select.accept(inputs.removeFirst());
        }
    }
    public void finishSelections(IntConsumer select) {
        while (!inputs.isEmpty() && inputs.peekFirst() != ATTACK) select.accept(inputs.removeFirst());
    }
    public void clear() { inputs.clear(); }

    // Stop after one attack so its slot stays selected through vanilla dispatch.
    public boolean prepare(IntConsumer select, BooleanSupplier ready) {
        while (!inputs.isEmpty()) {
            int input = inputs.removeFirst();
            if (input == ATTACK) {
                return ready.getAsBoolean();
            }
            select.accept(input);
        }
        return false;
    }
}
