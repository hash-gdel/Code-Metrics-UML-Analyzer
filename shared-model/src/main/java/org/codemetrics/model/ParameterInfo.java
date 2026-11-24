
package org.codemetrics.model;

import java.util.Objects;

public final class ParameterInfo {
    private final String name;
    private final String typeName;

    public ParameterInfo(String name, String typeName) {
        this.name = Objects.requireNonNull(name);
        this.typeName = Objects.requireNonNull(typeName);
    }

    public String getName() { return name; }
    public String getTypeName() { return typeName; }
}
