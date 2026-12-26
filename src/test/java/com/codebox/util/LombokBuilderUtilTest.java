/*
 * SPDX-License-Identifier: Apache-2.0
 * See LICENSE file for details.
 *
 * Copyright 2012-2026 hazendaz
 *
 * Portions of initial baseline code (getter/setter test) by Rob Dawson (CodeBox)
 */
package com.codebox.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codebox.bean.JavaBeanTester;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import org.junit.jupiter.api.Test;

/**
 * The Class LombokBuilderUtilTest.
 */
class LombokBuilderUtilTest {

    /**
     * The Class NoBuilder.
     */
    static class NoBuilder {

        /**
         * Instantiates a new no builder.
         */
        NoBuilder() {
        }
    }

    /**
     * The Class WithBuilder.
     */
    static class WithBuilder {

        /**
         * Instantiates a new with builder.
         */
        WithBuilder() {
        }

        /**
         * Builder.
         *
         * @return the with builder
         */
        public static WithBuilder builder() {
            return new WithBuilder();
        }
    }

    /**
     * The Class WithNonStaticBuilder.
     */
    static class WithNonStaticBuilder {
        /**
         * Instantiates a new with non static builder.
         */
        WithNonStaticBuilder() {
        }

        /**
         * Builder.
         *
         * @return the with non static builder
         */
        public WithNonStaticBuilder builder() {
            return new WithNonStaticBuilder();
        }
    }

    /**
     * The Class WithStaticBuilderWithParams.
     */
    static class WithStaticBuilderWithParams {
        /**
         * Instantiates a new with static builder with params.
         */
        WithStaticBuilderWithParams() {
        }

        /**
         * Builder.
         *
         * @param arg
         *            the arg
         *
         * @return the with static builder with params
         */
        public static WithStaticBuilderWithParams builder(String arg) {
            return new WithStaticBuilderWithParams();
        }
    }

    /**
     * Instantiates a new lombok builder util test.
     */
    LombokBuilderUtilTest() {
    }

    /**
     * Test get lombok builder method returns null when no builder.
     */
    @Test
    void testGetLombokBuilderMethodReturnsNullWhenNoBuilder() {
        assertNull(LombokBuilderUtil.getLombokBuilderMethod(NoBuilder.class));
    }

    /**
     * Test get lombok builder method returns method when present.
     */
    @Test
    void testGetLombokBuilderMethodReturnsMethodWhenPresent() {
        Method method = LombokBuilderUtil.getLombokBuilderMethod(WithBuilder.class);
        assertNotNull(method);
        assertEquals("builder", method.getName());
        assertTrue(Modifier.isStatic(method.getModifiers()));
        assertEquals(0, method.getParameterCount());
    }

    /**
     * Test get lombok builder method returns null when builder is not static.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testGetLombokBuilderMethodReturnsNullWhenBuilderNotStatic() throws Exception {
        Method method = WithNonStaticBuilder.class.getMethod("builder");
        assertFalse(Modifier.isStatic(method.getModifiers()));
        assertEquals(0, method.getParameterCount());
        assertNull(LombokBuilderUtil.getLombokBuilderMethod(WithNonStaticBuilder.class));
    }

    /**
     * Test get lombok builder method returns null when builder has parameters.
     */
    @Test
    void testGetLombokBuilderMethodReturnsNullWhenBuilderHasParams() {
        assertNull(LombokBuilderUtil.getLombokBuilderMethod(WithStaticBuilderWithParams.class));
    }

    /**
     * Test private constructor.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testPrivateConstructor() throws Exception {
        JavaBeanTester.builder(LombokBuilderUtil.class).testPrivateConstructor();
    }

}
