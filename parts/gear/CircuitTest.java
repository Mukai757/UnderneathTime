package cn.mukai.underneathtime.gear;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static cn.mukai.underneathtime.gear.Rune.*;

public final class CircuitTest {
    private static int checks;

    private static void near(double expected, double actual, String description) {
        checks++;
        if (Math.abs(expected - actual) > 1e-7) throw new AssertionError(description + " expected " + expected + ", got " + actual);
    }

    private static void check(boolean test, String desc) {
        checks++;
        if (!test) throw new AssertionError(desc);
    }

    private static Circuit c(Rune... values) { return Circuit.evaluate(Arrays.asList(values)); }

    public static void main(String[] args) {
        near(4, Circuit.capacity(0, false), "base slots");
        near(8, Circuit.capacity(2, false), "max slots");
        near(3, Circuit.capacity(1, true), "amplify halves current slots");
        near(2, Circuit.capacity(-2, true), "negative depth");
        near(8, Circuit.capacity(999, false), "malformed depth");

        var copy = c(OVERCLOCK, COPY);
        near(2, copy.level(OVERCLOCK), "copy benefit");
        near(8, copy.extraCost(), "copy also pays both side effects");
        var tail = c(OVERCLOCK, REGROW);
        near(1.34, tail.level(OVERCLOCK), "tail regrowth keeps 34% of benefit");
        near(4, tail.extraCost(), "no tail burden");
        var repeat = c(OVERCLOCK, HASTE, LOOP, REGROW);
        near(2.34, repeat.level(OVERCLOCK), "tail copies previous expanded instructions");
        near(2.34, repeat.level(HASTE), "loop repeats all previous instructions");
        near(12, repeat.extraCost(), "tail on loop ignores both burdens");
        var amp = c(OVERCLOCK, AMPLIFY, STABILITY, INVERSION);
        near(3, amp.level(OVERCLOCK), "amplification applies retroactively");
        near(12, amp.outgoingHeat(0), "amplifier multiplies side effects");
        near(3, amp.outgoingHeat(2), "amplified cooling");
        near(3, amp.level(INVERSION), "remaining heat becomes strength");
        near(0, amp.extraCost(), "heat consumed");
        near(1, amp.cost(false, 4), "suit cannot make basic drain free");
        near(8, copy.cost(true, 4), "suit drain and enchantment");
        near(0, c(INVERSION, OVERCLOCK).level(INVERSION), "order matters");
        near(4, c(OVERCLOCK, INVERSION).level(INVERSION), "reverse order works");
        near(8, c(OVERCLOCK, INVERSION, LOOP).level(INVERSION), "loop runs in order");
        near(0, c(OVERCLOCK, INVERSION, LOOP).extraCost(), "loop converts both rounds");
        near(0, c(RIFT, AURA).level(AURA), "incompatible inlays");
        near(0, c(AURA, RIFT).level(RIFT), "first wins");
        near(1, c(RIFT, STABILITY, AURA).level(AURA), "stability separates opposites");
        check(c(COPY, LOOP).note(1) == Circuit.Note.NO_SOURCE, "empty prefix");
        check(c(AMPLIFY, REGROW).note(1) == Circuit.Note.NO_SOURCE, "structural module is not a pulse");
        check(c(RIFT, AURA, LOOP).note(2) == Circuit.Note.PARTIAL, "partially dormant loop");
        check(c(INVERSION).note(0) == Circuit.Note.COLD, "no heat available");
        check(c(SHIELD, CONVERT).note(1) == Circuit.Note.CONFLICT, "armor conflict");
        check(!WIDTH.accepts(Mount.SWORD) && WIDTH.accepts(Mount.PICKAXE), "tool-specific");
        check(!LANTERN.accepts(Mount.BOOTS) && LANTERN.accepts(Mount.HELMET), "helmet only");
        check(AURA.accepts(Mount.RIFT_DAGGER), "dagger can channel a field");
        for (Rune r : Rune.values()) {
            if (r.opposite() != null) check(r.opposite().opposite() == r, "mutual exclusivity " + r);
            check(!r.accepts(null), "cannot attach to a vanilla item");
        }

        var malformed = new ArrayList<>(Collections.nCopies(500, LOOP));
        malformed.set(0, OVERCLOCK);
        var saturated = Circuit.evaluate(malformed);
        near(128, saturated.steps(), "bounded instruction expansion for malformed NBT");
        near(3, saturated.level(OVERCLOCK), "benefit cap");
        near(36, saturated.extraCost(), "cost cap");

        Random random = new Random(1941201);
        Rune[] all = Rune.values();
        for (int n = 0; n < 25000; n++) {
            List<Rune> slots = new ArrayList<>();
            int count = random.nextInt(9);
            for (int i = 0; i < count; i++) slots.add(all[random.nextInt(all.length)]);
            Circuit first = Circuit.evaluate(slots);
            Circuit second = Circuit.evaluate(List.copyOf(slots));
            check(first.steps() <= 128, "expansion bound");
            check(first.extraCost() >= 0 && first.extraCost() <= 36, "cost range");
            check(first.cost(false, 4) > 0 && first.cost(true, 0) <= 38, "drain range");
            for (Rune rune : slots) {
                near(first.level(rune), second.level(rune), "determinism");
                check(first.level(rune) >= 0 && first.level(rune) <= 8, "non-negative levels");
            }
        }
        System.out.println("Dial circuit: " + checks + " checks passed, 25,000 deterministic randomized chains.");
    }
}
