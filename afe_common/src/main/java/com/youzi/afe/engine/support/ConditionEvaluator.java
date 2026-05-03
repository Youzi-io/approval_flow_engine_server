package com.youzi.afe.engine.support;

import com.youzi.afe.engine.exception.ProcessEngineException;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ConditionEvaluator {
    private final ExpressionParser parser = new SpelExpressionParser();

    public boolean evaluate(String expression, Map<String, Object> variables) {
        if (expression == null || expression.isBlank()) {
            return true;
        }
        try {
            StandardEvaluationContext context = new StandardEvaluationContext(variables);
            context.addPropertyAccessor(new MapVariableAccessor());
            Boolean matched = parser.parseExpression(expression).getValue(context, Boolean.class);
            return Boolean.TRUE.equals(matched);
        } catch (Exception e) {
            throw new ProcessEngineException("Condition expression failed: " + expression, e);
        }
    }
}
