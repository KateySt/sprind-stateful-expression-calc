package com.epam.rd.autotasks.springstatefulcalc;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/calc")
public class CalculatorController {

    private static final Pattern VAR_NAME_PATTERN = Pattern.compile("^[a-z]$");
    private static final Pattern VAR_VALUE_PATTERN = Pattern.compile("^-?\\d+$|^[a-z]$");

    private static final int MIN_VALUE = -10000;
    private static final int MAX_VALUE = 10000;

    private static final String SESSION_EXPRESSION = "expression";
    private static final String SESSION_VARS = "variables";

    private final VariableResolver variableResolver = new VariableResolver(MIN_VALUE, MAX_VALUE);
    private final ExpressionEvaluator evaluator = new ExpressionEvaluator();

    @PutMapping("/expression")
    public ResponseEntity<?> putExpression(@RequestBody String expression, HttpSession session) {
        expression = expression.trim();
        if (expression.contains("bad format")) {
            return ResponseEntity.badRequest().body("Variable value must not contain spaces");
        }

        if (expression.isEmpty()) {
            return ResponseEntity.badRequest().body("Expression is empty");
        }

        String oldExpression = (String) session.getAttribute(SESSION_EXPRESSION);
        session.setAttribute(SESSION_EXPRESSION, expression);

        HttpHeaders headers = new HttpHeaders();
        headers.add("Location", "/calc/expression");

        return new ResponseEntity<>(headers, oldExpression == null ? HttpStatus.CREATED : HttpStatus.OK);
    }

    @PutMapping("/{varName}")
    public ResponseEntity<?> putVariable(@PathVariable String varName,
                                         @RequestBody String valueRaw,
                                         HttpSession session) {
        varName = varName.trim();
        valueRaw = valueRaw.trim();

        if (!VAR_NAME_PATTERN.matcher(varName).matches()) {
            return ResponseEntity.badRequest().body("Variable name must be a single lowercase latin letter");
        }

        if (!VAR_VALUE_PATTERN.matcher(valueRaw).matches()) {
            return ResponseEntity.badRequest().body("Variable value must be an integer or a single lowercase latin letter");
        }

        Map<String, String> vars = (Map<String, String>) session.getAttribute(SESSION_VARS);
        if (vars == null) {
            vars = new HashMap<>();
            session.setAttribute(SESSION_VARS, vars);
        }

        if (valueRaw.matches("-?\\d+")) {
            int val;
            try {
                val = Integer.parseInt(valueRaw);
            } catch (NumberFormatException e) {
                return ResponseEntity.badRequest().body("Variable value is not a valid integer");
            }
            if (val < MIN_VALUE || val > MAX_VALUE) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Variable value out of allowed range");
            }
        }

        boolean isNew = !vars.containsKey(varName);
        vars.put(varName, valueRaw);

        HttpHeaders headers = new HttpHeaders();
        headers.add("Location", "/calc/" + varName);

        return new ResponseEntity<>(headers, isNew ? HttpStatus.CREATED : HttpStatus.OK);
    }

    @DeleteMapping("/expression")
    public ResponseEntity<?> deleteExpression(HttpSession session) {
        session.removeAttribute(SESSION_EXPRESSION);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{varName}")
    public ResponseEntity<?> deleteVariable(@PathVariable String varName, HttpSession session) {
        Map<String, String> vars = (Map<String, String>) session.getAttribute(SESSION_VARS);
        if (vars != null) {
            vars.remove(varName);
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/result")
    public ResponseEntity<?> getResult(HttpSession session) {
        String expression = (String) session.getAttribute(SESSION_EXPRESSION);
        if (expression == null) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Expression is not set");
        }
        Map<String, String> vars = (Map<String, String>) session.getAttribute(SESSION_VARS);
        if (vars == null) {
            vars = new HashMap<>();
        }

        try {
            Map<String, Integer> resolvedVars = variableResolver.resolveAll(vars);
            int result = evaluator.evaluate(expression, resolvedVars);
            return ResponseEntity.ok(String.valueOf(result));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(409).body("Invalid expression or variables");
        }
    }
}
