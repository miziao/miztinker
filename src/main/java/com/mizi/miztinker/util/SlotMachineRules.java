package com.mizi.miztinker.util;

import java.util.Objects;
import java.util.function.IntUnaryOperator;

/** Pure draw and reward rules; saved symbol IDs do not depend on the selected language. */
public final class SlotMachineRules {
    public static final int DRAW_WEIGHT = 1000;

    public enum Symbol {
        CHERRY("cherry", 194, 0xE64A4A),
        LEMON("lemon", 194, 0xF5EA55),
        CLOVER("clover", 149, 0x53C96B),
        BELL("bell", 149, 0xF49A38),
        DIAMOND("diamond", 119, 0x53A9EF),
        TREASURE("treasure", 119, 0xEFC443),
        SEVEN("seven", 75, 0xA87445),
        SIX("six", 1, 0xAB70D6);

        private final String key;
        private final int weight;
        private final int color;

        Symbol(String key, int weight, int color) {
            this.key = key;
            this.weight = weight;
            this.color = color;
        }

        public String translationKey() { return "tooltip.miztinker.slot_machine.symbol." + key; }
        public int weight() { return weight; }
        public int color() { return color; }
    }

    private static final Symbol[] SYMBOLS = Symbol.values();

    private SlotMachineRules() { }

    public static Symbol symbolAt(int draw) {
        if (draw < 0 || draw >= DRAW_WEIGHT) throw new IllegalArgumentException("Draw is outside the symbol table");
        for (Symbol symbol : SYMBOLS) {
            if (draw < symbol.weight()) return symbol;
            draw -= symbol.weight();
        }
        throw new IllegalStateException("Symbol weights do not add up to the draw range");
    }

    public static Result draw(IntUnaryOperator random) {
        return new Result(symbolAt(random.applyAsInt(DRAW_WEIGHT)), symbolAt(random.applyAsInt(DRAW_WEIGHT)),
                symbolAt(random.applyAsInt(DRAW_WEIGHT)));
    }

    public record Result(Symbol first, Symbol second, Symbol third) {
        public Result {
            Objects.requireNonNull(first);
            Objects.requireNonNull(second);
            Objects.requireNonNull(third);
        }

        public int count(Symbol symbol) {
            return (first == symbol ? 1 : 0) + (second == symbol ? 1 : 0) + (third == symbol ? 1 : 0);
        }

        public int encode() { return (first.ordinal() * SYMBOLS.length + second.ordinal()) * SYMBOLS.length + third.ordinal(); }

        public static Result decode(int value) {
            if (value < 0 || value >= SYMBOLS.length * SYMBOLS.length * SYMBOLS.length) return null;
            return new Result(SYMBOLS[value / (SYMBOLS.length * SYMBOLS.length)],
                    SYMBOLS[value / SYMBOLS.length % SYMBOLS.length], SYMBOLS[value % SYMBOLS.length]);
        }

        public int tickHealing() {
            return switch (count(Symbol.CHERRY)) { case 1 -> 1; case 2 -> 10; case 3 -> 100; default -> 0; };
        }

        public float hitHealing(float maximumHealth) {
            return count(Symbol.CHERRY) == 3 ? maximumHealth * 0.1f : tickHealing();
        }

        public int experiencePoints() {
            return switch (count(Symbol.LEMON)) { case 1 -> 50; case 2 -> 200; default -> 0; };
        }

        public int experienceLevels() { return count(Symbol.LEMON) == 3 ? 100 : 0; }

        public int luckLevel() {
            return switch (count(Symbol.CLOVER)) { case 1 -> 3; case 2 -> 10; case 3 -> 666; default -> 0; };
        }

        public float bellRatio() {
            return switch (count(Symbol.BELL)) { case 1 -> 0.03f; case 2 -> 0.1f; case 3 -> 0.5f; default -> 0; };
        }

        public boolean blocksDamage(float maximumHealth, float damage) {
            if (!(damage > 0) || !(maximumHealth > 0)) return false;
            return switch (count(Symbol.DIAMOND)) {
                case 1 -> damage <= maximumHealth * 0.1;
                case 2 -> damage <= maximumHealth * 0.5;
                case 3 -> damage < maximumHealth * 100.0;
                default -> false;
            };
        }

        public int treasureChance() {
            return switch (count(Symbol.TREASURE)) { case 1 -> 1; case 2 -> 10; case 3 -> 50; default -> 0; };
        }

        public int damageMultiplier() {
            return switch (count(Symbol.SEVEN)) { case 1 -> 7; case 2 -> 77; case 3 -> 777; default -> 1; };
        }

        public boolean destroysTool() { return count(Symbol.SIX) == 3; }
    }
}
