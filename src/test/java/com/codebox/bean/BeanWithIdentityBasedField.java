/*
 * SPDX-License-Identifier: Apache-2.0
 * See LICENSE file for details.
 *
 * Copyright 2012-2026 hazendaz
 *
 * Portions of initial baseline code (getter/setter test) by Rob Dawson (CodeBox)
 */
package com.codebox.bean;

import java.io.Serializable;

import lombok.Data;

/**
 * The Class BeanWithIdentityBasedField.
 */
@Data
public class BeanWithIdentityBasedField implements Serializable {

    /** The Constant serialVersionUID. */
    private static final long serialVersionUID = 1L;

    /** EmptyBean inherits identity equality from Object. */
    private final EmptyBean emptyBean;

    /**
     * Initialize the identity-based field.
     */
    public BeanWithIdentityBasedField() {
        this.emptyBean = new EmptyBean();
    }

}
