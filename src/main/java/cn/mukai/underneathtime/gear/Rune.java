package cn.mukai.underneathtime.gear;

import java.util.Locale;

/**
 * One physical inlay. Positive heat is the extra number of seconds drawn per second
 * in accelerated mode. A zero-heat inlay is not necessarily passive.
 */
enum Rune {
    COPY(0), REGROW(0), LOOP(0), AMPLIFY(0),
    STABILITY(0), INVERSION(0), REPAIR(0), OVERCLOCK(4),
    GREED(0), EXECUTION(0), CHALLENGE(0), LAUNCH(1), RIFT(2), COMBO(1), AURA(2), CORROSION(1),
    CRUSH(0), REVERSAL(0), TRANSPORT(1), HEAT(1), WIDTH(2), BYPRODUCT(1),
    CONVERT(0), KNOWLEDGE(0), PRESERVATION(0), STATIC_TIME(0), SHIELD(2), SPEED(1),
    HASTE(2), PURGE(1), LANTERN(1), MAGNET(1), EVADE(2), JUMP(1);

    final int heat;
    final String id;

    Rune(int heat) {
        this.heat = heat;
        this.id = "module_" + name().toLowerCase(Locale.ROOT);
    }

    boolean accepts(Mount mount) {
        if (mount == null) return false;
        return switch (this) {
            case COPY, REGROW, LOOP, AMPLIFY, STABILITY, INVERSION, REPAIR, OVERCLOCK -> true;
            case GREED, EXECUTION, CHALLENGE, LAUNCH, RIFT, COMBO, AURA, CORROSION -> mount.blade();
            case CRUSH, REVERSAL, TRANSPORT, HEAT, WIDTH, BYPRODUCT -> mount == Mount.PICKAXE;
            case LANTERN -> mount == Mount.HELMET;
            case MAGNET -> mount == Mount.CHESTPLATE;
            case EVADE -> mount == Mount.LEGGINGS;
            case JUMP -> mount == Mount.BOOTS;
            default -> mount.armour();
        };
    }

    String family() {
        return switch (this) {
            case COPY, REGROW, LOOP, AMPLIFY, STABILITY, INVERSION, REPAIR, OVERCLOCK -> "all";
            case GREED, EXECUTION, CHALLENGE, LAUNCH, RIFT, COMBO, AURA, CORROSION -> "blade";
            case CRUSH, REVERSAL, TRANSPORT, HEAT, WIDTH, BYPRODUCT -> "pickaxe";
            case LANTERN -> "helmet";
            case MAGNET -> "chestplate";
            case EVADE -> "leggings";
            case JUMP -> "boots";
            default -> "armour";
        };
    }

    boolean passive() {
        return switch (this) {
            case COPY, REGROW, LOOP, AMPLIFY, STABILITY, GREED, EXECUTION, CHALLENGE,
                    REVERSAL, CONVERT, KNOWLEDGE, PRESERVATION, STATIC_TIME -> true;
            default -> false;
        };
    }

    Rune opposite() {
        return switch (this) {
            case CHALLENGE -> GREED;
            case GREED -> CHALLENGE;
            case AURA -> RIFT;
            case RIFT -> AURA;
            case CRUSH -> HEAT;
            case HEAT -> CRUSH;
            case CONVERT -> SHIELD;
            case SHIELD -> CONVERT;
            default -> null;
        };
    }
}
