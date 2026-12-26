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
import java.util.ArrayList;
import java.util.List;

import lombok.Data;

/**
 * The Class SerializableListBean.
 */
@Data
public class SerializableListBean implements Serializable {

    /** The Constant serialVersionUID. */
    private static final long serialVersionUID = 1L;

    /** Serialization depends on the elements added to this list. */
    private final List<Object> list;

    /**
     * Initialize the list.
     */
    public SerializableListBean() {
        this.list = new ArrayList<>();
    }

}
