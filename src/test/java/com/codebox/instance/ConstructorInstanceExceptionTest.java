/*
 * SPDX-License-Identifier: Apache-2.0
 * See LICENSE file for details.
 *
 * Copyright 2012-2026 hazendaz
 *
 * Portions of initial baseline code (getter/setter test) by Rob Dawson (CodeBox)
 */
package com.codebox.instance;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;

/**
 * The Class ConstructorInstanceExceptionTest.
 */
class ConstructorInstanceExceptionTest {

    /**
     * The Class AbstractClass triggers InstantiationException (abstract class).
     */
    abstract static class AbstractClass {

        /**
         * Instantiates a new abstract class.
         */
        public AbstractClass() {
        }
    }

    /**
     * The private constructor is inaccessible to ConstructorInstance.
     */
    static class PrivateConstructorClass {

        /**
         * Instantiates a new private constructor class.
         */
        private PrivateConstructorClass() {
        }
    }

    /**
     * The Class ThrowsOnConstruct triggers InvocationTargetException (constructor throws).
     */
    static class ThrowsOnConstruct {

        /**
         * Instantiates a new throws on construct.
         */
        public ThrowsOnConstruct() {
            throw new RuntimeException("fail");
        }
    }

    /**
     * The Class PublicCtorClass.
     */
    static class PublicCtorClass {
        /**
         * Instantiates a new public ctor class.
         */
        public PublicCtorClass() {
        }
    }

    /**
     * The Class UtilityClass.
     */
    static final class UtilityClass {
        /**
         * Instantiates a new utility class.
         */
        private UtilityClass() {
        }
    }

    /**
     * Instantiates a new constructor instance exception test.
     */
    ConstructorInstanceExceptionTest() {
    }

    /**
     * Test new instance instantiation exception.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testNewInstanceInstantiationException() throws Exception {
        Constructor<?> ctor = AbstractClass.class.getDeclaredConstructor();
        final AssertionFailedError failure = Assertions.assertThrows(AssertionFailedError.class,
                () -> ConstructorInstance.newInstance(ctor));
        Assertions.assertTrue(failure.getMessage().contains(InstantiationException.class.getName()));
    }

    /**
     * Test new instance invocation target exception.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testNewInstanceInvocationTargetException() throws Exception {
        Constructor<?> ctor = ThrowsOnConstruct.class.getDeclaredConstructor();
        final AssertionFailedError failure = Assertions.assertThrows(AssertionFailedError.class,
                () -> ConstructorInstance.newInstance(ctor));
        Assertions.assertTrue(failure.getMessage().contains(InvocationTargetException.class.getName()));
    }

    /**
     * Test new instance success.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testNewInstanceSuccess() throws Exception {
        Constructor<?> ctor = PublicCtorClass.class.getDeclaredConstructor();
        Assertions.assertInstanceOf(PublicCtorClass.class, ConstructorInstance.newInstance(ctor));
    }

    /**
     * Test new instance with inaccessible constructor throws assertion failure.
     *
     * @throws Exception
     *             the exception
     */
    @Test
    void testNewInstanceWithInaccessibleConstructorThrowsAssertionFailure() throws Exception {
        Constructor<?> ctor = PrivateConstructorClass.class.getDeclaredConstructor();
        final AssertionFailedError failure = Assertions.assertThrows(AssertionFailedError.class,
                () -> ConstructorInstance.newInstance(ctor));
        Assertions.assertTrue(failure.getMessage().contains(IllegalAccessException.class.getName()));
    }

    /**
     * Test inaccessible utility class.
     */
    @Test
    void testInaccessibleUtilityClass() {
        Assertions.assertDoesNotThrow(() -> ConstructorInstance.inaccessible(UtilityClass.class));
    }

}
