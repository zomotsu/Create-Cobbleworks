package dev.factoriomon.content.vat;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * Strict matching of the Apothecary Vat (DESIGN.md 22.4), without Minecraft: the contents must be exactly {@code k}
 * copies of one recipe's ingredients, nothing more and nothing less. A mixture of two recipes, or one recipe and a
 * stray item, matches nothing, so the vat never makes the wrong thing from the inputs of a bigger recipe.
 * <p>
 * Solved as a flow: each ingredient needs {@code k} items, each stack gives its count, an item goes to an ingredient
 * it fits. Works for tags that overlap.
 */
public final class VatMatching {
    private VatMatching() {
    }

    /** {@code batches} copies; {@code oneBatch[i]} is the stack ingredient {@code i} takes in the next batch. */
    public record Match(int batches, int[] oneBatch) {
        public static final Match NONE = new Match(0, new int[0]);

        public boolean matches() {
            return batches > 0;
        }
    }

    /**
     * @param ingredients the recipe's ingredients, one per item it takes
     * @param counts      count of each stack (0 for an empty slot)
     * @param fits        whether ingredient {@code i} takes the item of stack {@code s}
     */
    public static Match match(int ingredients, int[] counts, BiPredicate<Integer, Integer> fits) {
        int total = Arrays.stream(counts).sum();
        if (ingredients <= 0 || total == 0 || total % ingredients != 0) {
            return Match.NONE;
        }
        int k = total / ingredients;
        int stacks = counts.length;
        // Nodes: source 0, ingredients 1..n, stacks n+1..n+m, sink n+m+1
        int n = ingredients;
        int size = n + stacks + 2;
        int sink = size - 1;
        int[][] cap = new int[size][size];
        for (int i = 0; i < n; i++) {
            cap[0][1 + i] = k;
            for (int s = 0; s < stacks; s++) {
                if (counts[s] > 0 && fits.test(i, s)) {
                    cap[1 + i][1 + n + s] = k;
                }
            }
        }
        for (int s = 0; s < stacks; s++) {
            cap[1 + n + s][sink] = counts[s];
        }
        int[][] flow = new int[size][size];
        int moved = 0;
        while (true) {
            int[] parent = new int[size];
            Arrays.fill(parent, -1);
            parent[0] = 0;
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            queue.add(0);
            while (!queue.isEmpty() && parent[sink] < 0) {
                int u = queue.poll();
                for (int v = 0; v < size; v++) {
                    if (parent[v] < 0 && cap[u][v] - flow[u][v] > 0) {
                        parent[v] = u;
                        queue.add(v);
                    }
                }
            }
            if (parent[sink] < 0) {
                break;
            }
            int push = Integer.MAX_VALUE;
            for (int v = sink; v != 0; v = parent[v]) {
                push = Math.min(push, cap[parent[v]][v] - flow[parent[v]][v]);
            }
            for (int v = sink; v != 0; v = parent[v]) {
                flow[parent[v]][v] += push;
                flow[v][parent[v]] -= push;
            }
            moved += push;
        }
        if (moved != total) {
            return Match.NONE;
        }
        int[] one = new int[n];
        for (int i = 0; i < n; i++) {
            one[i] = -1;
            for (int s = 0; s < stacks; s++) {
                if (flow[1 + i][1 + n + s] > 0) {
                    one[i] = s;
                    break;
                }
            }
        }
        return new Match(k, one);
    }

    /** {@link #match(int, int[], BiPredicate)} over lists, with a test of ingredient against item. */
    public static <I, T> Match match(List<I> ingredients, List<T> items, List<Integer> counts, BiPredicate<I, T> test) {
        int[] c = counts.stream().mapToInt(Integer::intValue).toArray();
        return match(ingredients.size(), c, (i, s) -> test.test(ingredients.get(i), items.get(s)));
    }
}
