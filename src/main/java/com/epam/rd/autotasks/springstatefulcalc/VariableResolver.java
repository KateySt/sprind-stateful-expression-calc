package com.epam.rd.autotasks.springstatefulcalc;

import java.util.*;

public class VariableResolver {

    private final int minValue;
    private final int maxValue;

    public VariableResolver(int minValue, int maxValue) {
        this.minValue = minValue;
        this.maxValue = maxValue;
    }

    public Map<String, Integer> resolveAll(Map<String, String> vars) {
        Map<String, Integer> resolvedVars = new HashMap<>();
        for (String var : vars.keySet()) {
            resolvedVars.put(var, resolve(var, vars, new HashSet<>()));
        }
        return resolvedVars;
    }

    private int resolve(String var, Map<String, String> vars, Set<String> visited) {
        if (visited.contains(var)) {
            throw new IllegalStateException("Cycle detected in variable definitions");
        }
        visited.add(var);

        String value = vars.get(var);
        if (value == null) {
            throw new IllegalStateException("Variable '" + var + "' is not set");
        }

        if (value.matches("-?\\d+")) {
            int intValue = Integer.parseInt(value);
            if (intValue < minValue || intValue > maxValue) {
                throw new IllegalStateException("Variable value out of range");
            }
            return intValue;
        } else if (value.matches("[a-z]")) {
            return resolve(value, vars, visited);
        } else {
            throw new IllegalStateException("Invalid variable value for '" + var + "'");
        }
    }
}
