package com.afrifootball.datafoundation.mockdata.generator;

import java.util.List;
import java.util.Random;
import java.util.function.ToIntFunction;

/** Small weighted-random helpers shared by the generator classes. */
final class RandomUtil {

    private RandomUtil() {
    }

    static <T> T weightedPick(Random random, List<T> items, ToIntFunction<T> weightFn) {
        int total = items.stream().mapToInt(weightFn).sum();
        int target = random.nextInt(total);
        int cumulative = 0;
        for (T item : items) {
            cumulative += weightFn.applyAsInt(item);
            if (target < cumulative) {
                return item;
            }
        }
        return items.get(items.size() - 1);
    }

    static <T> T pick(Random random, List<T> items) {
        return items.get(random.nextInt(items.size()));
    }

    static boolean chance(Random random, double probability) {
        return random.nextDouble() < probability;
    }

    static int between(Random random, int minInclusive, int maxInclusive) {
        return minInclusive + random.nextInt(maxInclusive - minInclusive + 1);
    }

    static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    /** 70/20/10 MOCK/UNVERIFIED/VERIFIED - the default spread used across most mock rows. */
    static String verificationStatus(Random random) {
        double r = random.nextDouble();
        if (r < 0.70) {
            return "MOCK";
        } else if (r < 0.90) {
            return "UNVERIFIED";
        } else {
            return "VERIFIED";
        }
    }
}
