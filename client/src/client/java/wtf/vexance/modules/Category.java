package wtf.vexance.modules;

import java.util.ArrayList;
import java.util.List;

public final class Category {
    public final String name;
    public final String icon;
    public final List<Module> modules = new ArrayList<>();

    public Category(String name, String icon) {
        this.name = name;
        this.icon = icon;
    }
}
