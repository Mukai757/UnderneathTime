package cn.mukai.underneathtime.gear;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * Pure, bounded, left-to-right evaluation. COPY and REGROW operate on the previous
 * slot's expanded instructions, not merely on its physical item. LOOP snapshots
 * the prefix once. Even a malformed eight-slot stack cannot expand past 128 steps.
 */
final class Circuit {
    static final int MAX = 8;
    static final int BASE = 4;
    static final int CAP = 86_400;
    static final Circuit EMPTY = evaluate(List.of());

    enum Note { OK, NO_SOURCE, CONFLICT, PARTIAL, COLD }

    private record Op(Rune rune, double power, double heat) {
        Op tail() { return new Op(rune, power * .34, 0); }
    }

    private final double[] strength = new double[Rune.values().length];
    private final Note[] notes = new Note[MAX];
    private final double[] outgoingHeat = new double[MAX];
    private double heat;
    private int steps;

    private Circuit() {}

    static int capacity(int depth, boolean amplified) {
        int base = BASE + 2 * Math.max(0, Math.min(2, depth));
        return amplified ? base / 2 : base;
    }

    static Circuit evaluate(List<Rune> slots) {
        Circuit result = new Circuit();
        int size = Math.min(slots.size(), MAX);
        int factor = slots.subList(0, size).contains(Rune.AMPLIFY) ? 3 : 1;
        List<Op> prefix = new ArrayList<>();
        List<Op> last = List.of();
        EnumSet<Rune> active = EnumSet.noneOf(Rune.class);
        for (int i = 0; i < size; i++) {
            Rune rune = slots.get(i);
            List<Op> current = switch (rune) {
                case COPY -> last;
                case REGROW -> last.stream().map(Op::tail).toList();
                case LOOP -> List.copyOf(prefix);
                case AMPLIFY -> List.of(); // hardware setting, not a repeatable pulse
                default -> List.of(new Op(rune, factor, rune.heat * factor));
            };
            int blocked = 0;
            boolean cold = false;
            for (Op op : current) {
                Rune effect = op.rune;
                Rune opposite = effect.opposite();
                if (opposite != null && active.contains(opposite)) {
                    blocked++;
                    continue;
                }
                if (effect == Rune.STABILITY) {
                    result.heat = Math.max(0, result.heat - 3 * op.power);
                    active.clear();
                } else if (effect == Rune.INVERSION) {
                    double converted = Math.min(result.heat, 4 * op.power);
                    if (converted <= 0) cold = true;
                    result.heat -= converted;
                    result.strength[effect.ordinal()] += converted;
                } else {
                    result.heat += op.heat;
                    result.strength[effect.ordinal()] += op.power;
                    active.add(effect);
                }
            }
            result.notes[i] = current.isEmpty()
                    ? (rune == Rune.AMPLIFY ? Note.OK : Note.NO_SOURCE)
                    : blocked == current.size() ? Note.CONFLICT
                    : blocked > 0 ? Note.PARTIAL
                    : cold && current.size() == 1 ? Note.COLD : Note.OK;
            result.outgoingHeat[i] = result.heat;
            prefix.addAll(current);
            last = current;
        }
        result.steps = prefix.size();
        return result;
    }

    Note note(int slot) { return notes[slot]; }

    int outgoingHeat(int slot) { return roundHeat(outgoingHeat[slot]); }

    int extraCost() { return roundHeat(heat); }

    /** Damp the final load after a two-piece or full suit bonus. Base drain always remains. */
    int cost(boolean enchanted, int pieces) {
        int damp = Math.min(2, Math.max(0, pieces) / 2);
        return (enchanted ? 2 : 1) + Math.max(0, extraCost() - damp);
    }

    private static int roundHeat(double heat) {
        return Math.min(36, (int) Math.ceil(Math.max(0, heat) - 1e-6));
    }

    double level(Rune rune) {
        return Math.min(strength[rune.ordinal()], switch (rune) {
            case INVERSION -> 8;
            case PRESERVATION -> 4;
            default -> 3;
        });
    }

    boolean has(Rune rune) { return level(rune) > 0; }

    int grade(Rune rune) {
        double level = level(rune);
        return level == 0 ? 0 : Math.max(1, (int) Math.floor(level + 1e-6));
    }

    int steps() { return steps; }

    /** Fractional copies are fully reflected in continuous effects. */
    double bladeBoost() { return 1.4 + .20 * level(Rune.OVERCLOCK) + .08 * level(Rune.INVERSION); }
    double miningBoost() { return 1.4 + .45 * level(Rune.OVERCLOCK) + .14 * level(Rune.INVERSION); }
    double armourFraction() { return .20 + .025 * level(Rune.OVERCLOCK) + .01 * level(Rune.INVERSION); }
}
