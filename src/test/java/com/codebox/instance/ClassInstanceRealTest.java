/*
 * SPDX-License-Identifier: Apache-2.0
 * See LICENSE file for details.
 *
 * Copyright 2012-2026 hazendaz
 *
 * Portions of initial baseline code (getter/setter test) by Rob Dawson (CodeBox)
 */
package com.codebox.instance;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * The Class ClassInstanceRealTest.
 */
class ClassInstanceRealTest {

    /**
     * The Class AbstractClass.
     */
    abstract static class AbstractClass {

        /**
         * Instantiates a new abstract class.
         */
        public AbstractClass() {
        }
    }

    /**
     * The Class DeprecatedOnlyConstructor.
     */
    static class DeprecatedOnlyConstructor {
        /**
         * Instantiates a new deprecated only constructor.
         */
        @Deprecated
        public DeprecatedOnlyConstructor() {
        }
    }

    /**
     * Instantiates a new class instance real test.
     */
    ClassInstanceRealTest() {
    }

    /**
     * New instance throws assertion failed error on instantiation exception.
     */
    @Test
    void newInstanceThrowsAssertionFailedErrorOnInstantiationException() {
        ClassInstance<AbstractClass> classInstance = new ClassInstance<>();
        Assertions.assertThrows(org.opentest4j.AssertionFailedError.class,
                () -> classInstance.newInstance(AbstractClass.class));
    }

    /**
     * New instance returns null when class is null.
     */
    @Test
    void newInstanceReturnsNullWhenClassIsNull() {
        ClassInstance<AbstractClass> classInstance = new ClassInstance<>();
        Assertions.assertNull(classInstance.newInstance(null));
    }

    /**
     * New instance returns null when only deprecated constructors exist.
     */
    @Test
    void newInstanceReturnsNullWhenOnlyDeprecatedConstructorsExist() {
        ClassInstance<DeprecatedOnlyConstructor> classInstance = new ClassInstance<>();
        Assertions.assertNull(classInstance.newInstance(DeprecatedOnlyConstructor.class));
    }

}
