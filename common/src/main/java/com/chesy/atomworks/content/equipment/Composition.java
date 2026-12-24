package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.element.Element;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Mass percentages of the elements in something, the biggest share first. Traces are elements below the scale of the device. */
public record Composition(List<Share> shares, List<Element> traces) {
    public record Share(Element element, float percent) {
    }

    /** Collects parts by weight. */
    public static final class Builder {
        private final Map<Element, Double> weights = new LinkedHashMap<>();
        private final List<Element> traces = new ArrayList<>();

        public Builder add(double weight, Element element) {
            weights.merge(element, weight, Double::sum);
            return this;
        }

        /** Splits the weight of a compound by the mass of its atoms. */
        public Builder add(double weight, String formula) {
            Map<Element, Double> atoms = Formula.atoms(formula);
            double total = atoms.entrySet().stream().mapToDouble(entry -> entry.getKey().mass * entry.getValue()).sum();
            atoms.forEach((element, count) -> add(weight * element.mass * count / total, element));
            return this;
        }

        public Builder add(double weight, Composition other) {
            other.shares.forEach(share -> add(weight * share.percent / 100, share.element));
            return this;
        }

        public Builder trace(Element element) {
            if (!weights.containsKey(element) && !traces.contains(element)) {
                traces.add(element);
            }
            return this;
        }

        public Composition build() {
            double total = weights.values().stream().mapToDouble(Double::doubleValue).sum();
            List<Share> shares = new ArrayList<>();
            weights.forEach((element, weight) -> shares.add(new Share(element, (float) (weight * 100 / total))));
            shares.sort((a, b) -> Float.compare(b.percent, a.percent));
            return new Composition(List.copyOf(shares), List.copyOf(traces));
        }
    }

    /** Reads pairs of weight and formula, for example "70 SiO2, 30 Al2O3". A single formula needs no weight. */
    public static Composition parse(String text) {
        Builder builder = new Builder();
        for (String part : text.split(", ")) {
            int space = part.indexOf(' ');
            if (space < 0) {
                builder.add(1, part);
            } else {
                builder.add(Double.parseDouble(part.substring(0, space)), part.substring(space + 1));
            }
        }
        return builder.build();
    }

    /** Sum of all weights in such a text. */
    public static double weight(String text) {
        double sum = 0;
        for (String part : text.split(", ")) {
            sum += Double.parseDouble(part.substring(0, part.indexOf(' ')));
        }
        return sum;
    }

    public static Composition pure(Element element) {
        return new Composition(List.of(new Share(element, 100)), List.of());
    }
}
