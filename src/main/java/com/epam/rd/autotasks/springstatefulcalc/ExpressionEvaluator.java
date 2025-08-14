package com.epam.rd.autotasks.springstatefulcalc;

import java.util.*;

public class ExpressionEvaluator {

    public int evaluate(String expr, Map<String, Integer> vars) {
        String replacedExpr = expr;
        for (Map.Entry<String, Integer> entry : vars.entrySet()) {
            replacedExpr = replacedExpr.replaceAll("\\b" + entry.getKey() + "\\b", entry.getValue().toString());
        }
        replacedExpr = replacedExpr.trim();

        String[] tokens = tokenize(replacedExpr);
        String[] rpn = toRPN(tokens);
        return evalRPN(rpn);
    }

    private String[] tokenize(String expr) {
        List<String> tokens = new ArrayList<>();
        int i = 0;
        while (i < expr.length()) {
            char c = expr.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if ("+-*/()".indexOf(c) >= 0) {
                if (c == '-') {
                    boolean unary = (tokens.isEmpty()
                            || "(".equals(tokens.get(tokens.size() - 1))
                            || "+-*/".contains(tokens.get(tokens.size() - 1)));
                    if (unary) {
                        tokens.add("u-");
                        i++;
                        continue;
                    }
                }
                tokens.add(String.valueOf(c));
                i++;
                continue;
            }
            if (Character.isDigit(c)) {
                int j = i;
                while (j < expr.length() && Character.isDigit(expr.charAt(j))) j++;
                tokens.add(expr.substring(i, j));
                i = j;
                continue;
            }
            throw new IllegalArgumentException("Invalid token in expression: '" + c + "'");
        }
        return tokens.toArray(new String[0]);
    }

    private String[] toRPN(String[] tokens) {
        List<String> output = new ArrayList<>();
        Deque<String> ops = new ArrayDeque<>();

        Map<String, Integer> prec = new HashMap<>();
        prec.put("u-", 4);
        prec.put("*", 3);
        prec.put("/", 3);
        prec.put("+", 2);
        prec.put("-", 2);

        Map<String, Boolean> rightAssoc = new HashMap<>();
        rightAssoc.put("u-", true);

        for (String t : tokens) {
            if (t.matches("\\d+")) {
                output.add(t);
            } else if (prec.containsKey(t)) {
                while (!ops.isEmpty()) {
                    String top = ops.peek();
                    if ("(".equals(top)) break;
                    int pTop = prec.getOrDefault(top, 0);
                    int pT = prec.getOrDefault(t, 0);
                    if ((rightAssoc.getOrDefault(t, false) && pT < pTop) ||
                            (!rightAssoc.getOrDefault(t, false) && pT <= pTop)) {
                        output.add(ops.pop());
                    } else break;
                }
                ops.push(t);
            } else if ("(".equals(t)) {
                ops.push(t);
            } else if (")".equals(t)) {
                boolean found = false;
                while (!ops.isEmpty()) {
                    String top = ops.pop();
                    if ("(".equals(top)) {
                        found = true;
                        break;
                    } else {
                        output.add(top);
                    }
                }
                if (!found) throw new IllegalArgumentException("Mismatched parentheses");
            } else {
                throw new IllegalArgumentException("Unknown token: " + t);
            }
        }

        while (!ops.isEmpty()) {
            String top = ops.pop();
            if ("(".equals(top) || ")".equals(top)) throw new IllegalArgumentException("Mismatched parentheses");
            output.add(top);
        }

        return output.toArray(new String[0]);
    }

    private int evalRPN(String[] rpn) {
        Deque<Integer> stack = new ArrayDeque<>();
        for (String t : rpn) {
            if (t.matches("\\d+")) {
                stack.push(Integer.parseInt(t));
            } else if ("u-".equals(t)) {
                if (stack.isEmpty()) throw new IllegalArgumentException("Unary minus error");
                stack.push(-stack.pop());
            } else if ("+-*/".contains(t)) {
                if (stack.size() < 2) throw new IllegalArgumentException("Binary operation error");
                int b = stack.pop();
                int a = stack.pop();
                switch (t) {
                    case "+": stack.push(a + b); break;
                    case "-": stack.push(a - b); break;
                    case "*": stack.push(a * b); break;
                    case "/":
                        if (b == 0) throw new IllegalStateException("Division by zero");
                        stack.push(a / b);
                        break;
                }
            } else {
                throw new IllegalArgumentException("Unknown RPN token: " + t);
            }
        }
        if (stack.size() != 1) throw new IllegalArgumentException("Invalid expression");
        return stack.pop();
    }
}
