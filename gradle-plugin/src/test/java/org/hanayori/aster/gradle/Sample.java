package org.hanayori.aster.gradle;

import org.hanayori.aster.component.Inject;

public class Sample {

    @Inject
    Object service;

    public Sample() {
    }

    public Sample(String name) {
        super();
    }

    public Sample(int count) {
        this(new Sample[0].length == 0 ? "x" : "y");
    }
}
