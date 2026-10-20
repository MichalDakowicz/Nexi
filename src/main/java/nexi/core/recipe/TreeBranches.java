package nexi.core.recipe;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Set;

/** Folding hides only paths below that node; shared inputs remain visible through other open parents. */
public final class TreeBranches {
    private TreeBranches() {}

    public static <T> Set<T> visible(MaterialPlan.Plan<T> plan, Set<T> folded) {
        var byResource = new LinkedHashMap<T, MaterialPlan.Node<T>>();
        plan.nodes().forEach(node -> byResource.put(node.resource(), node));
        var visible = new LinkedHashSet<T>();
        var pending = new ArrayDeque<T>();
        if (byResource.containsKey(plan.root())) pending.addLast(plan.root());
        while (!pending.isEmpty()) {
            T resource = pending.removeFirst();
            if (!visible.add(resource) || folded.contains(resource)) continue;
            var node = byResource.get(resource);
            if (node != null) node.choice().formula().ifPresent(recipe -> recipe.inputs().forEach(input -> pending.addLast(input.resource())));
        }
        return Collections.unmodifiableSet(visible);
    }
}
