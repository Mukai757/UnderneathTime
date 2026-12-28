package cn.mukai.underneathtime.gear;

/** The hardware carried by an item. This enum and the circuit evaluator are Forge independent. */
enum Mount {
    SWORD, PICKAXE, VOID_DAGGER, RIFT_DAGGER, HELMET, CHESTPLATE, LEGGINGS, BOOTS;

    boolean armour() {
        return this == HELMET || this == CHESTPLATE || this == LEGGINGS || this == BOOTS;
    }

    boolean blade() {
        return this == SWORD || this == VOID_DAGGER || this == RIFT_DAGGER;
    }
}
