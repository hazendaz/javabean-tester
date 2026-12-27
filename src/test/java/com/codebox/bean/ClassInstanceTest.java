/*
 * SPDX-License-Identifier: Apache-2.0
 * See LICENSE file for details.
 *
 * Copyright 2012-2026 hazendaz
 *
 * Portions of initial baseline code (getter/setter test) by Rob Dawson (CodeBox)
 */
package com.codebox.bean;

import com.codebox.instance.ClassInstance;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;

/** Exercise constructor access from outside the ClassInstance package. */
class ClassInstanceTest {

    /** Creates the constructor access tests. */
    ClassInstanceTest() {
    }

    /** A public constructor on a package-private class is inaccessible to ClassInstance. */
    static class InaccessibleBean {
        /** Only the declaring class limits access. */
        public InaccessibleBean() {
        }
    }

    /** An abstract class cannot be instantiated even with a public constructor. */
    public abstract static class AbstractBean {
        /** Allow reflection to find the no-argument constructor. */
        public AbstractBean() {
        }
    }

    /** Report the underlying instantiation failure. */
    @Test
    void newInstanceInstantiationException() {
        final AssertionFailedError failure = Assertions.assertThrows(AssertionFailedError.class,
                () -> new ClassInstance<AbstractBean>().newInstance(AbstractBean.class));
        Assertions.assertTrue(failure.getMessage().contains(InstantiationException.class.getName()));
    }

    /** Report the underlying access failure. */
    @Test
    void newInstanceIllegalAccessException() {
        final AssertionFailedError failure = Assertions.assertThrows(AssertionFailedError.class,
                () -> new ClassInstance<InaccessibleBean>().newInstance(InaccessibleBean.class));
        Assertions.assertTrue(failure.getMessage().contains(IllegalAccessException.class.getName()));
    }
}
