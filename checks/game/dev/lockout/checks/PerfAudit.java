package dev.lockout.checks;

import com.sun.management.ThreadMXBean;
import dev.lockout.Input;
import dev.lockout.InputQueue;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.screens.Screen;

/** Opt-in measurements on the 1.21.11 client thread. Results are descriptive, not pass/fail thresholds. */
final class PerfAudit {
    static final boolean ENABLED = Boolean.getBoolean("cadence.perfCheck");
    private static final ThreadMXBean THREAD = ManagementFactory.getPlatformMXBean(ThreadMXBean.class);
    private static volatile int checksum;
    private static int selected;

    static void menu(Minecraft client, Screen menu, String tab) {
        var state = new GuiRenderState();
        var graphics = new GuiGraphics(client, state, 0, 0);
        sample(tab, 1500, () -> {
            state.reset();
            menu.render(graphics, -1, -1, 0);
        });
        state.reset();
    }

    static void input() {
        sample("idle-input-hooks", 1_500_000, PerfAudit::idleTick);
        var queue = new InputQueue();
        sample("two-click-combo", 750_000, () -> {
            queue.select(3);
            queue.attack();
            queue.select(1);
            queue.attack();
            queue.alignChargeSwap(PerfAudit::select, slot -> slot == 5);
            if (queue.prepare(PerfAudit::select, () -> true)) checksum += selected;
            queue.finishEarly(PerfAudit::select, slot -> slot == 5);
            if (queue.prepare(PerfAudit::select, () -> true)) checksum += selected;
        });
        sample("32-charge-slot-presses", 150_000, () -> {
            for (int i = 0; i < 32; i++) queue.select(5);
            queue.finishEarly(PerfAudit::select, slot -> slot == 5);
            checksum += selected;
        });
    }

    private static void select(int slot) {
        selected = slot;
    }

    // The audit JVM keeps this boundary so its optimizer cannot fold consecutive empty ticks together.
    private static void idleTick() {
        Input.active();
        Input.prepare(0);
        Input.finish();
    }

    private static void sample(String name, int operations, Runnable work) {
        double[] elapsed = new double[7];
        double[] allocated = new double[elapsed.length];
        long measuredCpu = 0;
        for (int batch = -3; batch < elapsed.length; batch++) {
            long start = System.nanoTime();
            long startCpu = THREAD.getCurrentThreadCpuTime();
            long startBytes = THREAD.getCurrentThreadAllocatedBytes();
            for (int i = 0; i < operations; i++) work.run();
            long bytes = THREAD.getCurrentThreadAllocatedBytes() - startBytes;
            long cpu = THREAD.getCurrentThreadCpuTime() - startCpu;
            long nanos = System.nanoTime() - start;
            if (batch >= 0) {
                elapsed[batch] = (double) nanos / operations;
                allocated[batch] = (double) bytes / operations;
                measuredCpu += cpu;
            }
        }
        Arrays.sort(elapsed);
        Arrays.sort(allocated);
        double cpuPerOp = (double) measuredCpu / (elapsed.length * operations);
        System.out.printf(Locale.ROOT, "CADENCE-AUDIT %s %.1f ns/op %.1f CPU-ns/op %.1f B/op%n",
                name, elapsed[elapsed.length / 2], cpuPerOp, allocated[allocated.length / 2]);
    }
}
