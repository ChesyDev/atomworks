package com.chesy.atomworks.content.equipment;

import com.chesy.atomworks.element.Element;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Atoms of a chemical formula such as "Ca5(PO4)3F". Elements in brackets with commas share one place, "(Fe,Ni)9S8" counts half of each.
 * Parts with a space between them are mixed. Letters that are no element are skipped.
 */
public final class Formula {
    private static final Map<String, Element> SYMBOLS = new HashMap<>();

    static {
        Element.ALL.forEach(element -> SYMBOLS.put(element.symbol, element));
        SYMBOLS.put("D", Element.of("hydrogen"));
        SYMBOLS.put("T", Element.of("hydrogen"));
    }

    private final String text;
    private int at;

    private Formula(String text) {
        this.text = text;
    }

    public static Map<Element, Double> atoms(String formula) {
        Map<Element, Double> result = new LinkedHashMap<>();
        for (String part : formula.split(" ")) {
            Formula parser = new Formula(part);
            double count = parser.coefficient();
            parser.group().forEach((element, amount) -> result.merge(element, amount * count, Double::sum));
        }
        return result;
    }

    /** Mean mass of one molecule, mixtures count every part once. */
    public static double molarMass(String formula) {
        double mass = 0;
        for (Map.Entry<Element, Double> entry : atoms(formula).entrySet()) {
            mass += entry.getKey().mass * entry.getValue();
        }
        return mass / formula.split(" ").length;
    }

    /** Digits as small numbers below the line, mass numbers above it. */
    public static String pretty(String formula) {
        StringBuilder result = new StringBuilder();
        for (String part : formula.split(" ")) {
            if (!result.isEmpty()) {
                result.append(' ');
            }
            int lead = 0;
            while (lead < part.length() && Character.isDigit(part.charAt(lead))) {
                lead++;
            }
            for (int i = 0; i < part.length(); i++) {
                char c = part.charAt(i);
                if (!Character.isDigit(c) || i < lead && lead < 3) {
                    result.append(c);
                } else if (i < lead) {
                    result.append("\u2070\u00b9\u00b2\u00b3\u2074\u2075\u2076\u2077\u2078\u2079".charAt(c - '0'));
                } else {
                    result.append((char) ('\u2080' + c - '0'));
                }
            }
        }
        return result.toString();
    }

    /** A small number in front counts molecules, a big one like 235 is a mass number. */
    private double coefficient() {
        int start = at;
        double number = number();
        return at > start && number < 100 ? number : 1;
    }

    private double number() {
        int start = at;
        while (at < text.length() && Character.isDigit(text.charAt(at))) {
            at++;
        }
        return at == start ? 1 : Integer.parseInt(text.substring(start, at));
    }

    private Map<Element, Double> group() {
        Map<Element, Double> total = new LinkedHashMap<>();
        Map<Element, Double> option = new LinkedHashMap<>();
        int options = 1;
        while (at < text.length() && text.charAt(at) != ')') {
            char c = text.charAt(at);
            if (c == ',') {
                at++;
                options++;
                option.forEach((element, amount) -> total.merge(element, amount, Double::sum));
                option = new LinkedHashMap<>();
                continue;
            }
            Map<Element, Double> unit;
            if (c == '(') {
                at++;
                unit = group();
                at++;
            } else {
                unit = element();
            }
            double count = number();
            for (Map.Entry<Element, Double> entry : unit.entrySet()) {
                option.merge(entry.getKey(), entry.getValue() * count, Double::sum);
            }
        }
        option.forEach((element, amount) -> total.merge(element, amount, Double::sum));
        int share = options;
        total.replaceAll((element, amount) -> amount / share);
        return total;
    }

    private Map<Element, Double> element() {
        int start = at++;
        while (at < text.length() && Character.isLowerCase(text.charAt(at))) {
            at++;
        }
        Element element = SYMBOLS.get(text.substring(start, at));
        return element == null ? Map.of() : Map.of(element, 1.0);
    }
}
