/*
 * Copyright 2026 Red Hat, Inc. and/or its affiliates.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.jbpm.workflow.instance.node;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.jbpm.process.instance.context.variable.VariableScopeInstance;
import org.jbpm.test.util.AbstractBaseTest;
import org.jbpm.workflow.core.node.RuleSetNode;
import org.junit.Before;
import org.junit.Test;
import org.slf4j.LoggerFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

public class RuleSetNodeInstanceParameterTest extends AbstractBaseTest {

    public void addLogger() {
        logger = LoggerFactory.getLogger(this.getClass());
    }

    private final Map<String, Object> variables = new HashMap<>();
    private RuleSetNodeInstance ruleSetNodeInstance;
    private RuleSetNode ruleSetNode;

    @Before
    public void setup() {
        ruleSetNodeInstance = spy(RuleSetNodeInstance.class);
        ruleSetNode = mock(RuleSetNode.class);
        doReturn(ruleSetNode).when(ruleSetNodeInstance).getRuleSetNode();
        doReturn(Collections.emptyList()).when(ruleSetNode).getInAssociations();
        doReturn(true).when(ruleSetNode).isDMN();
        doAnswer(invocation -> {
            String name = invocation.getArgument(1);
            if (!variables.containsKey(name)) {
                return null;
            }
            VariableScopeInstance scope = mock(VariableScopeInstance.class);
            doReturn(variables.get(name)).when(scope).getVariable(name);
            return scope;
        }).when(ruleSetNodeInstance).resolveContextInstance(any(), any());
    }

    @Test
    public void testExpressionWithValue() {
        variables.put("customer", new Customer("London"));
        assertThat(evaluate("#{customer.?location}")).containsEntry("input", "London");
    }

    @Test
    public void testExpressionWithoutValueResolvesToNull() {
        variables.put("customer", new Customer(null));
        assertThat(evaluate("#{customer.?location}")).containsEntry("input", null);
    }

    @Test
    public void testExpressionOnNullVariableResolvesToNull() {
        variables.put("customer", null);
        assertThat(evaluate("#{customer.?location}")).containsEntry("input", null);
    }

    @Test
    public void testNullVariableResolvesToNull() {
        variables.put("customer", null);
        assertThat(evaluate("#{customer}")).containsEntry("input", null);
    }

    @Test
    public void testExpressionWithoutValueIsOmittedForRuleFlowGroup() {
        doReturn(false).when(ruleSetNode).isDMN();
        variables.put("customer", new Customer(null));
        assertThat(evaluate("#{customer.?location}")).doesNotContainKey("input");
    }

    @Test
    public void testConstantIsPassedUnchanged() {
        assertThat(evaluate("constant")).containsEntry("input", "constant");
    }

    private Map<String, Object> evaluate(String parameter) {
        doReturn(Collections.singletonMap("input", parameter)).when(ruleSetNode).getParameters();
        return ruleSetNodeInstance.evaluateParameters(ruleSetNode);
    }

    public static class Customer {
        private final String location;

        public Customer(String location) {
            this.location = location;
        }

        public String getLocation() {
            return location;
        }
    }
}
