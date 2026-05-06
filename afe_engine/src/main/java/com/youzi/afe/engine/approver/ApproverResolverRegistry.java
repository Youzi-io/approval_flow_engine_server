package com.youzi.afe.engine.approver;

import com.youzi.afe.engine.exception.ProcessEngineException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class ApproverResolverRegistry {
    private final Map<String, ApproverResolver> resolvers;

    public ApproverResolverRegistry(List<ApproverResolver> resolvers) {
        this.resolvers = resolvers.stream().collect(Collectors.toMap(ApproverResolver::type, Function.identity()));
    }

    public ApproverResolver get(String type) {
        ApproverResolver resolver = resolvers.get(type);
        if (resolver == null) {
            throw new ProcessEngineException("Unsupported approver type: " + type);
        }
        return resolver;
    }
}
